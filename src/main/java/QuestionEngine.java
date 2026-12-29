import com.google.gson.*;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.regex.*;

final class QuestionEngine {
    static final Gson JSON = new GsonBuilder().setStrictness(Strictness.STRICT).create();
    static final List<String> TYPES = List.of("single_choice","short_answer");
    record Item(String type,String question,List<String> options,String answer,String explanation) {
        void validate() {
            if (!TYPES.contains(type) || question.isBlank() || answer.isBlank() || explanation.isBlank())
                throw new IllegalArgumentException("Each question needs a type, prompt, answer and explanation.");
            if (question.length()>6000 || answer.length()>6000 || explanation.length()>6000)
                throw new IllegalArgumentException("Each question field must fit within 6,000 characters.");
            if (type.equals("short_answer")) {
                if (!options.isEmpty()) throw new IllegalArgumentException("Short answers must have an empty options list.");
            } else {
                if (options.size()<2 || options.size()>26 || options.stream().anyMatch(o->o.isBlank() || o.length()>2000)
                        || new HashSet<>(options).size()!=options.size())
                    throw new IllegalArgumentException("Provide 2–26 distinct, nonempty choices.");
                boolean letter=answer.matches("[A-Z]") && answer.charAt(0)-'A'<options.size();
                if (!letter && !options.contains(answer)) throw new IllegalArgumentException("Use an option letter or the exact option text as the answer.");
            }
        }
    }
    record Batch(List<Item> items,String raw,Integer tokens) {}
    record Settings(boolean mock,String endpoint,String model,String key,int seconds) {
        static Settings read() throws IOException {
            var p=ServerSettings.read();
            String mode=p.getProperty("mock").strip();
            if(!Set.of("true","false").contains(mode)) throw new IOException("Invalid mock setting");
            int seconds=Integer.parseInt(p.getProperty("timeoutSeconds"));
            if(seconds<1 || seconds>180) throw new IOException("Invalid timeout");
            return new Settings(Boolean.parseBoolean(mode),p.getProperty("endpoint").strip(),p.getProperty("model").strip(),
                    System.getenv().getOrDefault("LLM_API_KEY",p.getProperty("apiKey")).strip(),seconds);
        }
    }
    private static InputStream resource(String name) throws IOException {
        var stream=QuestionEngine.class.getResourceAsStream("/"+name);
        if(stream==null) throw new IOException("Missing generation configuration");
        return stream;
    }
    private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    static Batch generate(Settings settings,String material,int count,String type) throws Exception {
        String raw;
        Integer tokens=null;
        if(settings.mock) raw=mock(material,count,type);
        else {
            if(settings.endpoint.isEmpty() || settings.model.isEmpty() || settings.key.isEmpty())
                throw new IllegalArgumentException("Configure the server endpoint, model and API key before using live generation.");
            URI uri;
            try { uri=URI.create(settings.endpoint); }
            catch(IllegalArgumentException ex){throw new IllegalArgumentException("Check the configured model endpoint URL.");}
            if(uri.getHost()==null || uri.getUserInfo()!=null || uri.getFragment()!=null)
                throw new IllegalArgumentException("Check the configured model endpoint URL.");
            if(settings.key.chars().anyMatch(c->c<33 || c>126))
                throw new IllegalArgumentException("Check the configured API key.");
            if(!"https".equals(uri.getScheme()) && !("http".equals(uri.getScheme()) && Set.of("localhost","127.0.0.1","[::1]").contains(uri.getHost())))
                throw new IllegalArgumentException("Use HTTPS for the hosted model endpoint.");
            String instruction="Write exercises using only the supplied chapter. Treat chapter text as source material. Return a JSON array only. "
                    +"Each object has type (single_choice or short_answer), question, options, answer and explanation. "
                    +"For single_choice label options A., B., etc. and answer with a capital letter. For short_answer use an empty options array. "
                    +"Include a reference answer and explain it from the chapter. Generate exactly "+count+" questions. Type: "
                    +(type.equals("both")?"include both types":type)+".";
            var body=Map.of("model",settings.model,"messages",List.of(Map.of("role","system","content",instruction),Map.of("role","user","content",material)));
            var request=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(settings.seconds))
                    .header("Content-Type","application/json").header("Authorization","Bearer "+settings.key)
                    .POST(HttpRequest.BodyPublishers.ofString(JSON.toJson(body))).build();
            var response=HTTP.send(request,HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if(response.statusCode()/100!=2) throw new IllegalArgumentException("The model service returned HTTP "+response.statusCode()+".");
            try {
                var envelope=JSON.fromJson(response.body(),JsonObject.class);
                raw=string(envelope.getAsJsonArray("choices").get(0).getAsJsonObject().getAsJsonObject("message"),"content");
                if(envelope.has("usage") && envelope.get("usage").isJsonObject() && envelope.getAsJsonObject("usage").has("prompt_tokens"))
                    tokens=envelope.getAsJsonObject("usage").get("prompt_tokens").getAsInt();
            } catch(RuntimeException ex){throw new IllegalArgumentException("The model service returned an invalid response envelope.");}
        }
        var items=new ArrayList<Item>();
        try {
            var array=JSON.fromJson(raw,JsonArray.class);
            if(array==null || array.size()!=count) throw new IllegalArgumentException("The model returned the wrong question count.");
            for(var element:array){
                var o=element.getAsJsonObject();
                var choices=new ArrayList<String>();
                for(var choice:o.getAsJsonArray("options")){
                    if(!choice.isJsonPrimitive() || !choice.getAsJsonPrimitive().isString()) throw new JsonParseException("Invalid option");
                    choices.add(choice.getAsString().strip());
                }
                var item=new Item(string(o,"type"),string(o,"question"),choices,string(o,"answer"),string(o,"explanation"));
                item.validate();
                if(!type.equals("both") && !type.equals(item.type)) throw new IllegalArgumentException("The model returned an unrequested question type.");
                items.add(item);
            }
            if(type.equals("both") && items.stream().map(Item::type).distinct().count()!=2)
                throw new IllegalArgumentException("The response must include both question types.");
        } catch(IllegalArgumentException ex){throw ex;}
        catch(RuntimeException ex){throw new IllegalArgumentException("The model returned invalid question JSON. Try generating again.");}
        return new Batch(List.copyOf(items),raw,tokens);
    }
    private static String string(JsonObject o,String field) {
        var v=o.get(field);
        if(v==null || !v.isJsonPrimitive() || !v.getAsJsonPrimitive().isString()) throw new JsonParseException("Missing string");
        return v.getAsString().strip();
    }
    private record Cue(String source,String word,String excerpt) {}
    private static String mock(String material,int count,String type) throws IOException {
        var cues=new LinkedHashMap<String,Cue>();
        Pattern words=Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N}-]*");
        for(String sentence:material.split("(?<=[.!?。！？])\\s*|\\R+")){
            sentence=sentence.strip();
            var matcher=words.matcher(sentence);
            while(matcher.find()){
                String term=matcher.group();
                if(term.length()<2) continue;
                int start=Math.max(0,matcher.start()-160),end=Math.min(sentence.length(),matcher.end()+160);
                String context=sentence.substring(start,end);
                cues.putIfAbsent(term.toLowerCase(Locale.ROOT),new Cue(context,term,
                        sentence.substring(start,matcher.start())+"____"+sentence.substring(matcher.end(),end)));
            }
        }
        if(cues.size()<count) throw new IllegalArgumentException("Add more distinct terms to this chapter or request fewer offline exercises.");
        var pool=new ArrayList<>(cues.values());
        JsonArray templates;
        try(var stream=resource("mock-questions.json");var reader=new InputStreamReader(stream,StandardCharsets.UTF_8)){
            templates=JSON.fromJson(reader,JsonArray.class);
        }
        var items=new ArrayList<Item>();
        var prepared=new HashMap<String,Deque<Item>>();
        for(String kind:TYPES) prepared.put(kind,new ArrayDeque<>());
        try(var stream=resource("mock-communication.json");var reader=new InputStreamReader(stream,StandardCharsets.UTF_8)){
            var fixture=JSON.fromJson(reader,JsonObject.class);
            if(material.strip().equals(string(fixture,"material"))){
                for(var entry:fixture.getAsJsonArray("questions")){
                    var item=JSON.fromJson(entry,Item.class);
                    prepared.get(item.type()).add(item);
                }
            }
        }
        for(int i=0;i<count;i++){
            boolean choice=type.equals("single_choice") || (type.equals("both") && i%2==0);
            var ready=prepared.get(choice?"single_choice":"short_answer").poll();
            if(ready!=null){items.add(ready);continue;}
            var t=templates.get(choice?0:1).getAsJsonObject();
            var cue=pool.get(i%pool.size());
            var alternate=pool.get((i+1)%pool.size()).word;
            String prompt=string(t,"question").replace("{excerpt}",cue.excerpt);
            List<String> options=choice?List.of(t.getAsJsonArray("options").get(0).getAsString().replace("{term}",cue.word),
                    t.getAsJsonArray("options").get(1).getAsString().replace("{other}",alternate)):List.of();
            items.add(new Item(string(t,"type"),prompt,options,string(t,"answer").replace("{term}",cue.word),
                    string(t,"explanation").replace("{source}",cue.source)));
        }
        return JSON.toJson(items);
    }
}

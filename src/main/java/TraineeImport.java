import jakarta.servlet.http.*;
import java.io.*;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.sql.*;
import java.util.*;

final class TraineeImport {
    private static final Set<String> REQUIRED = Set.of("staff_no","full_name","department");

    static void show(HttpServletRequest req, HttpServletResponse res, String nav, String result) throws IOException {
        TrainingServlet.page(res,"Import trainees",nav+"<h1>Import trainees</h1>"
                +"<p>Upload UTF-8 CSV with one trainee per line. Include <code>staff_no</code>, "
                +"<code>full_name</code> and <code>department</code>. The <code>position</code> column is optional. "
                +"Quote values containing commas and double any quotation marks inside a quoted value.</p>"
                +"<form method='post' enctype='multipart/form-data' class='card p-3 mb-4 col-lg-8'>"
                +TrainingServlet.csrf(req.getSession())+"<label for='file' class='form-label'>CSV file (up to 1 MiB)</label>"
                +"<input id='file' type='file' name='file' class='form-control mb-3' accept='.csv,text/csv' required>"
                +"<div><button class='btn btn-primary'>Import trainees</button> <a class='btn btn-light' href='/admin/trainees'>Back to trainees</a></div></form>"+result);
    }

    static void upload(HttpServletRequest req,HttpServletResponse res,String nav) throws Exception {
        try {
            var file=req.getPart("file");
            if(file==null || file.getSize()==0) throw new IllegalArgumentException("Choose a CSV file containing a header and at least one trainee.");
            String text;
            try(var input=file.getInputStream()) {
                text=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(input.readAllBytes())).toString();
            }
            if(text.startsWith("\uFEFF")) text=text.substring(1);
            show(req,res,nav,importText(text));
        } catch(IllegalArgumentException | CharacterCodingException ex) {
            res.setStatus(422);
            String message=ex instanceof CharacterCodingException?"Save the CSV using UTF-8 encoding.":ex.getMessage();
            show(req,res,nav,"<p class='alert alert-danger' role='alert'>"+AdminCatalogue.esc(message)+"</p>");
        }
    }

    private static String importText(String text) throws Exception {
        var reader=new BufferedReader(new StringReader(text));
        String header=reader.readLine();
        if(header==null) throw new IllegalArgumentException("Missing CSV header.");
        var keys=parseLine(header);
        var unique=new HashSet<>(keys);
        if(unique.size()!=keys.size() || !unique.containsAll(REQUIRED)
                || !Set.of("staff_no","full_name","department","position").containsAll(unique))
            throw new IllegalArgumentException("Check the column names. Each header must appear once.");
        int imported=0, rejected=0, line=1;
        var rows=new StringBuilder();
        try(var db=TrainingDatabase.open()){
            db.setAutoCommit(false);
            try {
                for(String raw; (raw=reader.readLine())!=null;){
                    line++;
                    if(raw.isBlank()) continue;
                    String reason="";
                    try {
                        var cells=parseLine(raw);
                        if(cells.size()!=keys.size()) throw new IllegalArgumentException("Expected "+keys.size()+" columns, found "+cells.size()+".");
                        var values=new HashMap<String,String>();
                        for(int i=0;i<keys.size();i++) values.put(keys.get(i),cells.get(i));
                        reason=AdminCatalogue.TRAINEES.validate(values);
                        if(reason.isEmpty()) AdminCatalogue.TRAINEES.insert(db,values);
                    } catch(IllegalArgumentException ex){ reason=ex.getMessage(); }
                    catch(SQLException ex){
                        if(ex.getErrorCode()!=1062) throw ex;
                        reason=AdminCatalogue.TRAINEES.duplicateMessage();
                    }
                    if(reason.isEmpty()) imported++; else rejected++;
                    rows.append("<tr><td>").append(line).append("</td><td>").append(reason.isEmpty()?"Imported":"Rejected")
                            .append("</td><td>").append(AdminCatalogue.esc(reason)).append("</td></tr>");
                }
                if(imported+rejected==0) throw new IllegalArgumentException("The CSV contains no trainee rows.");
                db.commit();
            } catch(Exception ex){ db.rollback(); throw ex; }
        }
        return "<h2 class='h4'>Import results</h2><p role='status'>"+imported+" imported, "+rejected+" rejected.</p>"
                +"<table class='table'><thead><tr><th>File line</th><th>Result</th><th>Reason</th></tr></thead><tbody>"+rows+"</tbody></table>";
    }

    // Each physical line is independent, so a broken quote cannot swallow later trainees.
    private static List<String> parseLine(String line) {
        var cells=new ArrayList<String>();
        int p=0;
        while(true){
            var value=new StringBuilder();
            if(p<line.length() && line.charAt(p)=='"'){
                p++;
                boolean closed=false;
                while(p<line.length()){
                    char ch=line.charAt(p++);
                    if(ch!='"') value.append(ch);
                    else if(p<line.length() && line.charAt(p)=='"'){ value.append('"'); p++; }
                    else {closed=true; break;}
                }
                if(!closed) throw new IllegalArgumentException("Unclosed quoted field.");
                while(p<line.length() && (line.charAt(p)==' ' || line.charAt(p)=='\t')) p++;
                if(p<line.length() && line.charAt(p)!=',') throw new IllegalArgumentException("Unexpected text after a quoted field.");
            } else {
                while(p<line.length() && line.charAt(p)!=','){
                    char ch=line.charAt(p++);
                    if(ch=='"') throw new IllegalArgumentException("Unexpected quote in an unquoted field.");
                    value.append(ch);
                }
            }
            cells.add(value.toString().strip());
            if(p==line.length()) return cells;
            p++;
        }
    }
}

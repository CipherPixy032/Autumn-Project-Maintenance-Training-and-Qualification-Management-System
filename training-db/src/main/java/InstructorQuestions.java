import jakarta.servlet.http.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.sql.*;
import java.util.*;
import java.io.IOException;

final class InstructorQuestions {
    private static final String CH="/instructor/chapters", GEN="/instructor/generator", PRE="/instructor/preview",
            BANK="/instructor/bank", EDIT=BANK+"/edit", DEL=BANK+"/delete", EXPORT=BANK+"/export";
    static final Set<String> PAGES=Set.of(CH,GEN,PRE,BANK,EDIT,DEL,EXPORT);
    private record Draft(String token,int course,String chapter,List<QuestionEngine.Item> items) {}
    private static String h(String s){return AdminCatalogue.esc(s);}
    private static String p(HttpServletRequest r,String k){return AdminCatalogue.param(r,k);}
    private static int id(HttpServletRequest r,String k){return AdminCatalogue.positive(p(r,k));}
    private static String hidden(String name,Object value){return "<input type='hidden' name='"+name+"' value='"+h(value.toString())+"'>";}
    private static String form(HttpServletRequest req,String path,int course){
        return "<form method='post' action='"+path+"'>"+TrainingServlet.csrf(req.getSession())+hidden("course",course);
    }
    private static String button(String text){return "<button class='btn btn-primary my-2'>"+text+"</button>";}
    private static String option(String value,String text,boolean selected){
        return "<option value='"+h(value)+"'"+(selected?" selected":"")+">"+h(text)+"</option>";
    }
    private static String link(String path,int course,String text){return "<a href='"+path+"?course="+course+"'>"+text+"</a>";}
    private static void render(HttpServletResponse res,String nav,String title,String html) throws IOException {
        TrainingServlet.page(res,title,nav+"<h1>"+title+"</h1>"+html);
    }
    static void handle(HttpServletRequest req,HttpServletResponse res,String nav,int user) throws Exception {
        String path=req.getServletPath();
        boolean post=req.getMethod().equals("POST");
        try(var db=TrainingDatabase.open()){
            var courses=TrainingDatabase.rows(db,"SELECT c.course_id,c.course_code,c.course_title FROM course c WHERE EXISTS "
                    +"(SELECT 1 FROM `class` cl WHERE cl.course_id=c.course_id AND cl.instructor_id=?) ORDER BY c.course_code",user);
            if(courses.isEmpty()){render(res,nav,"Instructor exercises","<p>No courses are assigned to you.</p>");return;}
            int course=(!post && req.getParameter("course")==null)?Integer.parseInt(courses.get(0).get("course_id")):id(req,"course");
            if(courses.stream().noneMatch(c->c.get("course_id").equals(String.valueOf(course)))){
                res.setStatus(403);render(res,nav,"Access denied","<p>Choose an assigned course.</p>");return;
            }
            String subnav="<nav class='d-flex gap-3 mb-4'>"+link(CH,course,"Chapters")+link(GEN,course,"Generator")+link(BANK,course,"Question bank")+"</nav>";
            StringBuilder selector=new StringBuilder("<form class='d-flex align-items-center gap-2 mb-4'><label for='course'>Course</label>"
                    +"<select class='form-select w-auto' id='course' name='course'>");
            for(var c:courses) selector.append(option(c.get("course_id"),c.get("course_code")+" · "+c.get("course_title"),Integer.parseInt(c.get("course_id"))==course));
            selector.append("</select><button class='btn btn-outline-primary'>Select course</button></form>");
            String head=(Set.of(CH,GEN,BANK).contains(path)?selector.toString():"")+subnav;
            try {
                if(path.equals(CH)){
                    if(post){upload(db,req,course);res.sendRedirect(GEN+"?course="+course);return;}
                    render(res,nav,"Training chapters",head+chapters(db,req,course));return;
                }
                if(path.equals(GEN)){
                    if(post){generate(db,req,res,user,course);return;}
                    render(res,nav,"Question generator",head+generator(db,req,course));return;
                }
                if(path.equals(PRE)){preview(db,req,res,nav,head,course,post);return;}
                if(path.equals(BANK) && !post){render(res,nav,"Question bank",head+bank(db,course));return;}
                if(path.equals(EXPORT) && !post){export(db,res,course);return;}
                if(path.equals(EDIT)||path.equals(DEL)){manage(db,req,res,nav,head,course,post);return;}
                res.setStatus(405);render(res,nav,"Method unavailable",head);
            } catch(IllegalArgumentException ex){
                res.setStatus(422);render(res,nav,"Check your request",head+"<p class='alert alert-danger' role='alert'>"+h(ex.getMessage())+"</p>");
            }
        }
    }
    private static String chapters(Connection db,HttpServletRequest req,int course) throws SQLException {
        StringBuilder body=new StringBuilder("<form method='post' enctype='multipart/form-data' class='card p-4 col-lg-8'>"
                +TrainingServlet.csrf(req.getSession())+hidden("course",course)
                +"<label class='form-label'>Chapter title<input class='form-control' name='title' required maxlength='200'></label>"
                +"<label class='form-label'>Upload UTF-8 text (.txt)<input type='file' class='form-control' name='file' accept='.txt,text/plain'></label>"
                +"<label class='form-label'>Or paste chapter text<textarea class='form-control' name='content' rows='6' maxlength='60000'></textarea></label>"
                +button("Save chapter")+"</form><h2 class='h4 mt-4'>Saved chapters</h2>");
        var list=materials(db,course);
        if(list.isEmpty()) return body.append("<p>No chapters uploaded.</p>").toString();
        body.append("<ul>");
        for(var m:list) body.append("<li>").append(h(m.get("chapter_title"))).append("</li>");
        return body.append("</ul>").toString();
    }
    private static List<Map<String,String>> materials(Connection db,int course) throws SQLException {
        return TrainingDatabase.rows(db,"SELECT material_id,chapter_title FROM material WHERE course_id=? ORDER BY material_id DESC",course);
    }
    private static void upload(Connection db,HttpServletRequest req,int course) throws Exception {
        String title=p(req,"title"), content=p(req,"content");
        if(title.isBlank() || title.length()>200) throw new IllegalArgumentException("Enter a chapter title of up to 200 characters.");
        var file=req.getContentType()!=null && req.getContentType().startsWith("multipart/")?req.getPart("file"):null;
        if(file!=null && file.getSize()>0){
            if(!content.isBlank()) throw new IllegalArgumentException("Choose either a text file or pasted text.");
            if(!file.getSubmittedFileName().toLowerCase(Locale.ROOT).endsWith(".txt")) throw new IllegalArgumentException("Choose a UTF-8 .txt file.");
            try(var input=file.getInputStream()){
                content=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(input.readAllBytes())).toString();
            } catch(CharacterCodingException ex){throw new IllegalArgumentException("Save the chapter as UTF-8 plain text.");}
        }
        if(content.startsWith("\uFEFF")) content=content.substring(1);
        content=content.strip();
        if(content.isBlank() || content.length()>60000 || content.indexOf(0)>=0)
            throw new IllegalArgumentException("Provide 1–60,000 characters of plain text.");
        try(var st=TrainingDatabase.query(db,"INSERT INTO material(course_id,chapter_title,content) VALUES(?,?,?)",course,title,content)){st.executeUpdate();}
    }
    private static String generator(Connection db,HttpServletRequest req,int course) throws Exception {
        var list=materials(db,course);
        if(list.isEmpty()) return "<p>Upload a chapter to generate exercises for this course.</p>"+link(CH,course,"Upload chapter");
        var html=new StringBuilder(form(req,GEN,course)).append("<div class='card p-4 col-lg-7'><p>Generation mode: <strong>")
                .append(QuestionEngine.Settings.read().mock()?"Offline mock":"Hosted LLM").append("</strong></p>")
                .append("<label class='form-label'>Chapter<select class='form-select' name='chapter'>");
        for(var m:list) html.append(option(m.get("material_id"),m.get("chapter_title"),false));
        return html.append("</select></label><label class='form-label'>Number of questions<input class='form-control' required type='number' min='3' max='10' value='3' name='count'></label>"
                +"<label class='form-label'>Question type<select class='form-select' name='type'><option value='both'>Mixed</option>"
                +"<option value='single_choice'>Multiple choice</option><option value='short_answer'>Short answer</option></select></label>")
                .append(button("Generate preview")).append("</div></form>").toString();
    }
    private static void generate(Connection db,HttpServletRequest req,HttpServletResponse res,int user,int course) throws Exception {
        int count=id(req,"count");
        String type=p(req,"type");
        if(count<3 || count>10 || !Set.of("both","short_answer","single_choice").contains(type))
            throw new IllegalArgumentException("Select 3–10 questions and a listed question type.");
        var material=TrainingDatabase.rows(db,"SELECT chapter_title,content FROM material WHERE material_id=? AND course_id=?",id(req,"chapter"),course);
        if(material.isEmpty()) throw new IllegalArgumentException("Select a chapter from this course.");
        QuestionEngine.Batch batch;
        try {batch=QuestionEngine.generate(QuestionEngine.Settings.read(),material.get(0).get("content"),count,type);}
        catch(Exception ex){
            String message=ex instanceof java.net.http.HttpTimeoutException?"The model service timed out. Please retry.":
                    ex instanceof IllegalArgumentException && !(ex instanceof NumberFormatException)?ex.getMessage():
                    "Could not generate questions. Check the server configuration and connection.";
            if(ex instanceof InterruptedException) Thread.currentThread().interrupt();
            log(db,user,course,null,null,message);
            throw new IllegalArgumentException(message);
        }
        log(db,user,course,batch.tokens(),batch.raw(),null);
        var draft=new Draft(UUID.randomUUID().toString(),course,material.get(0).get("chapter_title"),batch.items());
        req.getSession().setAttribute("questionDraft",draft);
        res.sendRedirect(PRE+"?course="+course);
    }
    private static void log(Connection db,int user,int course,Integer tokens,String answer,String error) throws SQLException {
        try(var st=TrainingDatabase.query(db,"INSERT INTO assistant_log(user_id,course_id,prompt_tokens,answer,error_text) VALUES(?,?,?,?,?)",
                user,course,tokens,answer,error)){st.executeUpdate();}
    }

    private static QuestionEngine.Item item(HttpServletRequest r,String prefix) {
        String options=p(r,prefix+"options");
        return new QuestionEngine.Item(p(r,prefix+"type"),p(r,prefix+"question"),options.isEmpty()?List.of():
                options.lines().map(String::strip).filter(x->!x.isEmpty()).toList(),p(r,prefix+"answer"),p(r,prefix+"explanation"));
    }
    private static String area(String label,String key,String value,int lines) {
        return "<label class='form-label d-block'>"+label+"<textarea class='form-control' name='"+key+"' rows='"+lines+"'>"+h(value)+"</textarea></label>";
    }
    private static List<String> fieldControls(String prefix,QuestionEngine.Item item) {
        return List.of("<label class='form-label'>Type<select class='form-select' name='"+prefix+"type'>"
                +option("single_choice","Multiple choice",item.type().equals("single_choice"))
                +option("short_answer","Short answer",item.type().equals("short_answer"))+"</select></label>",
                area("Question",prefix+"question",item.question(),3),
                area("Options (one per line)",prefix+"options",String.join("\n",item.options()),3),
                area("Correct answer",prefix+"answer",item.answer(),2),area("Explanation",prefix+"explanation",item.explanation(),3));
    }

    private static void preview(Connection db,HttpServletRequest req,HttpServletResponse res,String nav,String head,int course,boolean post) throws Exception {
        var session=req.getSession();
        synchronized(session){
            var draft=(Draft)session.getAttribute("questionDraft");
            if(draft==null || draft.course!=course || post && !draft.token.equals(p(req,"draft"))){
                res.setStatus(409);render(res,nav,"Preview unavailable",head+"<p>Generate a new preview for this course.</p>");return;
            }
            var values=new ArrayList<QuestionEngine.Item>();
            var kept=new ArrayList<Integer>();
            String error="";
            for(int i=0;i<draft.items.size();i++){
                values.add(post?item(req,"q"+i+"_"):draft.items.get(i));
                if(!post || req.getParameter("keep"+i)!=null) kept.add(i);
            }
            if(post){
                try{
                    if(kept.isEmpty()) throw new IllegalArgumentException("Select at least one question to save.");
                    for(int i:kept) values.get(i).validate();
                } catch(IllegalArgumentException ex){error=ex.getMessage();}
                if(error.isEmpty()){
                    db.setAutoCommit(false);
                    try {
                        for(int i:kept){
                            var q=values.get(i);
                            try(var st=TrainingDatabase.query(db,"INSERT INTO question(course_id,type,question,options,answer,explanation) VALUES(?,?,?,?,?,?)",
                                    course,q.type(),q.question(),QuestionEngine.JSON.toJson(q.options()),q.answer(),q.explanation())){st.executeUpdate();}
                        }
                        db.commit();
                    }catch(SQLException ex){db.rollback();throw ex;}
                    session.removeAttribute("questionDraft");res.sendRedirect(BANK+"?course="+course);return;
                }
                res.setStatus(422);
            }
            var body=new StringBuilder(head).append("<p>Chapter: ").append(h(draft.chapter)).append("</p>");
            if(!error.isEmpty()) body.append("<p class='alert alert-danger'>").append(h(error)).append("</p>");
            body.append(form(req,PRE,course)).append(hidden("draft",draft.token))
                    .append("<div class='table-responsive'><table class='table align-middle' style='min-width:60rem'><thead><tr>");
            for(String col:List.of("Include","Type","Question","Options","Correct answer","Explanation"))
                body.append("<th scope='col'>").append(col).append("</th>");
            body.append("</tr></thead><tbody>");
            for(int i=0;i<values.size();i++){
                body.append("<tr><th scope='row'><label><input type='checkbox' name='keep").append(i).append("' ")
                        .append(kept.contains(i)?"checked":"").append("> Q").append(i+1).append("</label>")
                        .append("<button hidden type='button' class='btn btn-link btn-sm' data-remove>Remove</button></th>");
                for(String control:fieldControls("q"+i+"_",values.get(i))) body.append("<td>").append(control).append("</td>");
                body.append("</tr>");
            }
            body.append("</tbody></table></div>").append(button("Save selected questions")).append("</form>");
            render(res,nav,"Review generated questions",body.toString());
        }
    }
    private static List<Map<String,String>> bankRows(Connection db,int course) throws SQLException {
        return TrainingDatabase.rows(db,"SELECT question_id,type,question,options,answer,explanation FROM question WHERE course_id=? ORDER BY question_id DESC",course);
    }
    private static String bank(Connection db,int course) throws SQLException {
        var data=bankRows(db,course);
        if(data.isEmpty()) return "<p>No saved questions for this course.</p>"+link(GEN,course,"Generate exercises");
        var html=new StringBuilder(link(EXPORT,course,"Export CSV")).append("<ol class='list-group list-group-numbered mt-3'>");
        for(var q:data){
            String ids="?course="+course+"&amp;id="+q.get("question_id");
            html.append("<li class='list-group-item'><strong>").append(h(q.get("question"))).append("</strong><div>")
                    .append(q.get("type").equals("single_choice")?"Multiple choice":"Short answer").append(" · Answer: ").append(h(q.get("answer")))
                    .append("</div><a href='").append(EDIT).append(ids).append("'>Edit</a> · <a href='").append(DEL).append(ids).append("'>Delete</a></li>");
        }
        return html.append("</ol>").toString();
    }
    private static void manage(Connection db,HttpServletRequest req,HttpServletResponse res,String nav,String head,int course,boolean post) throws Exception {
        int key=id(req,"id");
        var data=TrainingDatabase.rows(db,"SELECT * FROM question WHERE course_id=? AND question_id=?",course,key);
        if(data.isEmpty()){res.setStatus(404);render(res,nav,"Question unavailable",head);return;}
        var row=data.get(0);
        boolean delete=req.getServletPath().equals(DEL);
        String start=form(req,delete?DEL:EDIT,course)+hidden("id",key);
        if(delete){
            if(!post){render(res,nav,"Delete question?",head+"<p>"+h(row.get("question"))+"</p>"+start+button("Confirm deletion")+"</form>");return;}
            try(var st=TrainingDatabase.query(db,"DELETE FROM question WHERE question_id=? AND course_id=?",key,course)){st.executeUpdate();}
        } else {
            var q=post?item(req,""):new QuestionEngine.Item(row.get("type"),row.get("question"),
                    List.of(QuestionEngine.JSON.fromJson(row.get("options"),String[].class)),row.get("answer"),row.get("explanation"));
            String error="";
            if(post)try{q.validate();}catch(IllegalArgumentException ex){error=ex.getMessage();res.setStatus(422);}
            if(!post || !error.isEmpty()){
                render(res,nav,"Edit question",head+(error.isEmpty()?"":"<p class='alert alert-danger'>"+h(error)+"</p>")
                        +start+String.join("",fieldControls("",q))+button("Save changes")+"</form>");return;
            }
            try(var st=TrainingDatabase.query(db,"UPDATE question SET type=?,question=?,options=?,answer=?,explanation=? WHERE question_id=? AND course_id=?",
                    q.type(),q.question(),QuestionEngine.JSON.toJson(q.options()),q.answer(),q.explanation(),key,course)){st.executeUpdate();}
        }
        res.sendRedirect(BANK+"?course="+course);
    }
    private static void export(Connection db,HttpServletResponse res,int course) throws Exception {
        var data=bankRows(db,course);
        res.setContentType("text/csv;charset=UTF-8");
        res.setHeader("Content-Disposition","attachment; filename=\"course-"+course+"-questions.csv\"");
        var out=res.getWriter();
        var keys=List.of("type","question","options","answer","explanation");
        out.write(String.join(",",keys)+"\r\n");
        for(var row:data){
            var cells=new ArrayList<String>();
            for(String key:keys){
                String value=row.get(key);
                if(value.stripLeading().matches("(?s)^[=+@-].*")) value="'"+value;
                cells.add("\""+value.replace("\"","\"\"")+"\"");
            }
            out.write(String.join(",",cells)+"\r\n");
        }
    }
}

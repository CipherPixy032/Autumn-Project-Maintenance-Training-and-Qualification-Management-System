import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

final class Classes {
    static final String BASE = "/admin/classes";
    private static final List<String> ATTENDANCE = List.of("pending", "present", "absent");
    private static final String DETAILS = """
            SELECT cl.*, c.course_code, c.course_title, c.pass_mark, u.full_name AS instructor
            FROM `class` cl JOIN course c ON c.course_id=cl.course_id
            JOIN `user` u ON u.user_id=cl.instructor_id
            """;

    private static String h(String text) { return AdminCatalogue.esc(text); }
    private static String p(HttpServletRequest req, String key) { return AdminCatalogue.param(req, key); }
    private static int id(String text) { return AdminCatalogue.positive(text); }

    static void handle(HttpServletRequest req, HttpServletResponse res, String nav) throws Exception {
        String action=req.getServletPath().substring(BASE.length());
        boolean post=req.getMethod().equals("POST");
        int classId=id(p(req,"id"));
        try (var db=TrainingDatabase.open()) {
            if (!post && action.isEmpty()) {
                TrainingServlet.page(res,"Classes",nav+list(db,id(p(req,"course_id")),p(req,"q"))); return;
            }
            if(action.equals("/delete")){
                var matches=TrainingDatabase.rows(db,DETAILS+" WHERE cl.class_id=?",classId);
                if(matches.isEmpty()){ unavailable(res,nav); return; }
                if(post){
                    try(var st=TrainingDatabase.query(db,"DELETE FROM `class` WHERE class_id=? AND enrolled_count=0",classId)){
                        if(st.executeUpdate()==1){res.sendRedirect(BASE);return;}
                    }
                }
                var row=matches.get(0);
                if(post || id(row.get("enrolled_count"))>0){
                    res.setStatus(409);
                    TrainingServlet.page(res,"Class in use",nav+"<h1>Class in use</h1><p>Enrolled trainees have records in this class.</p>");
                } else TrainingServlet.page(res,"Delete class",nav+"<h1>Delete class "+h(row.get("class_no"))+"?</h1>"
                        +"<form method='post' action='"+BASE+"/delete'>"+TrainingServlet.csrf(req.getSession())+hidden("id",classId)
                        +"<button class='btn btn-danger'>Confirm deletion</button> <a href='"+BASE+"'>Cancel</a></form>");
                return;
            }
            boolean schedule=action.equals("/new") || action.equals("/edit");
            boolean roster=post ? Set.of("/enrol","/result").contains(action) : action.equals("/roster");
            if (!schedule && !roster) { unavailable(res,nav); return; }
            Map<String,String> existing=Map.of();
            if (!action.equals("/new")) {
                var matches=TrainingDatabase.rows(db,DETAILS+" WHERE cl.class_id=?",classId);
                if(matches.isEmpty()){ unavailable(res,nav); return; }
                existing=matches.get(0);
            }
            String notice="";
            var values=new HashMap<>(existing);
            if (post) {
                db.setAutoCommit(false);
                try {
                    if(schedule){
                        for(String key:List.of("class_no","course_id","start_date","end_date","instructor_id","location","capacity"))
                            values.put(key,p(req,key));
                        classId=saveClass(db,action.equals("/new")?0:classId,values);
                    } else if(action.equals("/enrol")) enrol(db,classId,id(p(req,"trainee_id")));
                    else saveResult(db,classId,req);
                    db.commit();
                    res.sendRedirect(BASE+"/roster?id="+classId+"&saved=1"); return;
                } catch(Exception ex) {
                    db.rollback();
                    if(ex instanceof IllegalArgumentException) notice=ex.getMessage();
                    else if(ex instanceof SQLException sql && sql.getErrorCode()==1062)
                        notice=schedule?"This class number already exists.":"This trainee is already enrolled.";
                    else if(ex instanceof SQLException sql && "45000".equals(sql.getSQLState()))
                        notice="This class has no seats available.";
                    else throw ex;
                    db.setAutoCommit(true);
                    res.setStatus(422);
                }
            }
            String message=notice.isEmpty()?"":"<p role='alert' class='alert alert-danger'>"+h(notice)+"</p>";
            if(schedule){
                String heading=action.equals("/new")?"Schedule class":"Edit class";
                TrainingServlet.page(res,heading,nav+"<h1>"+heading+"</h1>"+message
                        +form(db,req,action,action.equals("/new")?0:classId,values));
            } else {
                if(!post && "1".equals(p(req,"saved"))) message="<p class='alert alert-success' role='status'>Changes saved.</p>";
                TrainingServlet.page(res,"Class roster",nav+roster(db,req,existing,message));
            }
        }
    }

    static void instructorRecords(HttpServletRequest req,HttpServletResponse res,String nav,int user) throws Exception {
        try(var db=TrainingDatabase.open()){
            if(req.getServletPath().equals("/instructor/classes")){
                var data=TrainingDatabase.rows(db,DETAILS+" WHERE cl.instructor_id=? ORDER BY cl.start_date DESC,cl.class_no",user);
                var html=new StringBuilder(nav+"<h1>My classes</h1><div class='table-responsive'><table class='table'><thead><tr><th>Class results</th><th>Course</th><th>Start date</th><th>Enrolled / capacity</th></tr></thead><tbody>");
                for(var cl:data) html.append("<tr><td><a href='/instructor/results?id=").append(cl.get("class_id")).append("'>").append(h(cl.get("class_no")))
                        .append("</a></td><td>").append(h(cl.get("course_title"))).append("</td><td>").append(cl.get("start_date"))
                        .append("</td><td>").append(cl.get("enrolled_count")).append(" / ").append(cl.get("capacity")).append("</td></tr>");
                html.append("</tbody></table></div>");
                if(data.isEmpty()) html.append("<p>No assigned classes.</p>");
                TrainingServlet.page(res,"My classes",html.toString());return;
            }
            int classId=id(p(req,"id"));
            var classes=TrainingDatabase.rows(db,DETAILS+" WHERE cl.class_id=? AND cl.instructor_id=?",classId,user);
            if(classes.isEmpty()){res.setStatus(404);TrainingServlet.page(res,"Class unavailable",nav+"<h1>Class unavailable</h1>");return;}
            var cl=classes.get(0);
            var roster=TrainingDatabase.rows(db,"SELECT t.trainee_id,t.full_name,t.staff_no,e.attendance,e.score,e.completion_date,q.issue_date FROM enrolment e "
                    +"JOIN trainee t ON t.trainee_id=e.trainee_id JOIN `class` cl ON cl.class_id=e.class_id LEFT JOIN qualification q ON q.enrol_id=e.enrol_id "
                    +"WHERE e.class_id=? AND cl.instructor_id=? ORDER BY t.full_name,t.staff_no",classId,user);
            var html=new StringBuilder(nav+"<h1>Class results</h1><p>"+h(cl.get("class_no"))+" · "+h(cl.get("course_title"))
                    +" · Pass mark "+cl.get("pass_mark")+"</p>");
            if(roster.isEmpty()) html.append("<p>No trainees enrolled yet.</p>");
            else {
                html.append("<div class='table-responsive'><table class='table'><thead><tr><th>Trainee</th><th>Attendance</th><th>Score</th><th>Completion date</th><th>Qualification issued</th></tr></thead><tbody>");
                for(var r:roster){
                    html.append("<tr><td><a href='/trainee-card?id=").append(r.get("trainee_id")).append("'>").append(h(r.get("full_name")))
                            .append(" · ").append(h(r.get("staff_no"))).append("</a></td>");
                    for(String key:List.of("attendance","score","completion_date","issue_date"))
                        html.append("<td>").append(r.get(key).isEmpty()?"—":h(r.get(key))).append("</td>");
                    html.append("</tr>");
                }
                html.append("</tbody></table></div>");
            }
            TrainingServlet.page(res,"Class results",html.toString());
        }
    }

    private static void unavailable(HttpServletResponse res,String nav) throws java.io.IOException {
        res.setStatus(404);
        TrainingServlet.page(res,"Class unavailable",nav+"<h1>Class unavailable</h1><a href='"+BASE+"'>Back to classes</a>");
    }

    private static String courses(Connection db,String selected) throws SQLException {
        return options(TrainingDatabase.rows(db,"SELECT course_id AS id, CONCAT(course_code,' · ',course_title) AS label FROM course ORDER BY course_code"),selected);
    }
    private static String options(List<Map<String,String>> choices,String selected) {
        var html=new StringBuilder();
        for(var choice:choices){
            String value=choice.get("id");
            html.append("<option value='").append(h(value)).append("'").append(value.equals(selected)?" selected":"")
                    .append(">").append(h(choice.get("label"))).append("</option>");
        }
        return html.toString();
    }
    private static String list(Connection db,int courseId,String search) throws SQLException {
        var html=new StringBuilder("<div class='d-flex align-items-center justify-content-between mb-3'><h1>Classes</h1><a class='btn btn-primary' href='"
                +BASE+"/new'>Schedule class</a></div><form class='d-flex align-items-center gap-2 mb-4'><label for='course'>Course</label>"
                +"<select class='form-select w-auto' id='course' name='course_id'><option value=''>All courses</option>")
                .append(courses(db,String.valueOf(courseId))).append("</select><input class='form-control' type='search' name='q' aria-label='Search classes' placeholder='Class, course, instructor or location' value='")
                .append(h(search)).append("'><button class='btn btn-outline-primary'>Filter</button></form>");
        var data=TrainingDatabase.rows(db,DETAILS+" WHERE (?=0 OR cl.course_id=?) AND LOCATE(?,CONCAT_WS(' ',cl.class_no,c.course_code,c.course_title,u.full_name,cl.location))>0 ORDER BY cl.start_date DESC,cl.class_no",courseId,courseId,search);
        if(data.isEmpty()) return html.append("<p>No scheduled classes.</p>").toString();
        html.append("<div class='table-responsive'><table class='table'><thead><tr><th>Class</th><th>Course</th><th>Dates</th>"
                +"<th>Instructor</th><th>Location</th><th>Enrolled / capacity</th></tr></thead><tbody>");
        for(var r:data){
            html.append("<tr><td><a href='").append(BASE).append("/roster?id=").append(r.get("class_id")).append("'>")
                    .append(h(r.get("class_no"))).append("</a></td><td>").append(h(r.get("course_title")))
                    .append("</td><td>").append(r.get("start_date")).append(" to ").append(r.get("end_date")).append("</td><td>")
                    .append(h(r.get("instructor"))).append("</td><td>").append(h(r.get("location"))).append("</td><td>")
                    .append(r.get("enrolled_count")).append(" / ").append(r.get("capacity")).append("</td></tr>");
        }
        return html.append("</tbody></table></div>").toString();
    }

    private static String input(String label,String key,String value,String attributes){
        return "<label class='form-label d-block mb-3'>"+label+"<input class='form-control' name='"+key+"' value='"+h(value)+"' "+attributes+"></label>";
    }
    private static String select(String label,String key,String options){
        return "<label class='form-label d-block mb-3'>"+label+"<select required class='form-select' name='"+key+"'><option value=''>Select…</option>"
                +options+"</select></label>";
    }
    private static String hidden(String name,int value){return "<input type='hidden' name='"+name+"' value='"+value+"'>";}
    private static String form(Connection db,HttpServletRequest req,String action,int classId,Map<String,String> v) throws SQLException {
        var instructors=TrainingDatabase.rows(db,"SELECT user_id AS id, CONCAT(full_name,' (',username,')') AS label FROM `user` WHERE role='instructor' ORDER BY full_name,username");
        return "<form method='post' action='"+BASE+action+"' class='card p-4 col-lg-7'>"+TrainingServlet.csrf(req.getSession())+hidden("id",classId)
                +input("Class number","class_no",v.get("class_no"),"required maxlength='20'")
                +select("Course","course_id",courses(db,v.get("course_id")))
                +select("Instructor","instructor_id",options(instructors,v.get("instructor_id")))
                +input("Start date","start_date",v.get("start_date"),"required type='date'")
                +input("End date","end_date",v.get("end_date"),"required type='date'")
                +input("Location (optional)","location",v.get("location"),"maxlength='100'")
                +input("Capacity","capacity",v.get("capacity"),"required type='number' min='0'")
                +"<div><button class='btn btn-primary'>Save class</button> <a href='"+BASE+"'>Back to classes</a></div></form>";
    }

    private static LocalDate date(String text,String label) {
        try {
            var value=LocalDate.parse(text);
            if(value.getYear()>=1000 && value.getYear()<=9999) return value;
        } catch(DateTimeParseException ignored) {}
        throw new IllegalArgumentException("Enter a valid "+label+".");
    }
    private static int saveClass(Connection db,int classId,Map<String,String> v) throws SQLException {
        String number=v.get("class_no"), location=v.get("location");
        if(number.isBlank() || number.codePointCount(0,number.length())>20) throw new IllegalArgumentException("Enter a class number of 1–20 characters.");
        if(location.codePointCount(0,location.length())>100) throw new IllegalArgumentException("Location exceeds 100 characters.");
        var start=date(v.get("start_date"),"start date");
        var end=date(v.get("end_date"),"end date");
        if(end.isBefore(start)) throw new IllegalArgumentException("End date must be on or after the start date.");
        int capacity;
        try {capacity=Integer.parseInt(v.get("capacity")); if(capacity<0) throw new NumberFormatException();}
        catch(NumberFormatException ex){throw new IllegalArgumentException("Capacity must be a non-negative whole number.");}
        int course=id(v.get("course_id")), instructor=id(v.get("instructor_id"));
        if(TrainingDatabase.rows(db,"SELECT course_id FROM course WHERE course_id=? LOCK IN SHARE MODE",course).isEmpty()) throw new IllegalArgumentException("Choose an existing course.");
        if(TrainingDatabase.rows(db,"SELECT user_id FROM `user` WHERE user_id=? AND role='instructor' LOCK IN SHARE MODE",instructor).isEmpty())
            throw new IllegalArgumentException("Choose an instructor account.");
        if(classId>0){
            var current=TrainingDatabase.rows(db,"SELECT course_id,enrolled_count FROM `class` WHERE class_id=? FOR UPDATE",classId);
            if(current.isEmpty()) throw new IllegalArgumentException("Class no longer exists.");
            var old=current.get(0);
            int enrolled=id(old.get("enrolled_count"));
            if(capacity<enrolled) throw new IllegalArgumentException("Capacity cannot be lower than the number already enrolled.");
            if(enrolled>0 && course!=id(old.get("course_id"))) throw new IllegalArgumentException("Keep the current course once trainees are enrolled.");
            try(var st=TrainingDatabase.query(db,"UPDATE `class` SET class_no=?,course_id=?,instructor_id=?,start_date=?,end_date=?,location=?,capacity=? WHERE class_id=?",
                    number,course,instructor,start,end,location,capacity,classId)){st.executeUpdate();}
            return classId;
        }
        try(var st=TrainingDatabase.query(db,"INSERT INTO `class` (class_no,course_id,instructor_id,start_date,end_date,location,capacity) VALUES (?,?,?,?,?,?,?)",
                number,course,instructor,start,end,location,capacity)){st.executeUpdate();}
        return id(TrainingDatabase.rows(db,"SELECT LAST_INSERT_ID() AS id").get(0).get("id"));
    }

    private static void enrol(Connection db,int classId,int trainee) throws SQLException {
        if(TrainingDatabase.rows(db,"SELECT trainee_id FROM trainee WHERE trainee_id=? AND active=1 LOCK IN SHARE MODE",trainee).isEmpty())
            throw new IllegalArgumentException("Choose an active trainee.");
        try(var st=TrainingDatabase.query(db,"INSERT INTO enrolment (class_id,trainee_id) VALUES (?,?)",classId,trainee)){st.executeUpdate();}
    }
    private static void saveResult(Connection db,int classId,HttpServletRequest req) throws SQLException {
        int enrolId=id(p(req,"enrol_id"));
        String attendance=p(req,"attendance"), scoreText=p(req,"score"), completed=p(req,"completion_date");
        if(!ATTENDANCE.contains(attendance)) throw new IllegalArgumentException("Choose pending, present or absent.");
        BigDecimal score=null;
        if(!scoreText.isEmpty()){
            try {
                score=new BigDecimal(scoreText);
                if(score.scale()>2 || score.scale()<0 || score.signum()<0 || score.compareTo(BigDecimal.valueOf(100))>0) throw new NumberFormatException();
            } catch(NumberFormatException ex){throw new IllegalArgumentException("Score must be 0–100 with up to two decimals.");}
        }
        LocalDate completion=completed.isEmpty()?null:date(completed,"completion date");
        if(TrainingDatabase.rows(db,"SELECT enrol_id FROM enrolment WHERE enrol_id=? AND class_id=? FOR UPDATE",enrolId,classId).isEmpty())
            throw new IllegalArgumentException("This enrolment does not belong to this class.");
        try(var st=TrainingDatabase.query(db,"UPDATE enrolment SET attendance=?,score=?,completion_date=? WHERE enrol_id=? AND class_id=?",
                attendance,score,completion,enrolId,classId)){st.executeUpdate();}
    }

    private static String roster(Connection db,HttpServletRequest req,Map<String,String> cl,String message) throws SQLException {
        int classId=id(cl.get("class_id"));
        String token=TrainingServlet.csrf(req.getSession());
        var html=new StringBuilder("<div class='d-flex align-items-center justify-content-between'><h1>")
                .append(h(cl.get("class_no"))).append("</h1><a href='").append(BASE).append("/edit?id=").append(classId)
                .append("'>Edit schedule</a>").append("0".equals(cl.get("enrolled_count"))?"<a href='"+BASE+"/delete?id="+classId+"'>Delete class</a>":"")
                .append("</div><p>").append(h(cl.get("course_title"))).append(" · ").append(h(cl.get("instructor")))
                .append(" · ").append(cl.get("start_date")).append(" to ").append(cl.get("end_date")).append("</p>")
                .append(message).append("<h2 class='h4'>Enrolment</h2><p>").append(cl.get("enrolled_count")).append(" of ")
                .append(cl.get("capacity")).append(" seats filled</p>");
        if(id(cl.get("enrolled_count"))>=id(cl.get("capacity"))) html.append("<p>Class is full.</p>");
        else {
            var eligible=TrainingDatabase.rows(db,"SELECT trainee_id AS id, CONCAT(staff_no,' · ',full_name) AS label FROM trainee t WHERE active=1 "
                    +"AND NOT EXISTS (SELECT 1 FROM enrolment e WHERE e.trainee_id=t.trainee_id AND e.class_id=?) ORDER BY full_name,staff_no",classId);
            if(eligible.isEmpty()) html.append("<p>No eligible trainees. <a href='/admin/trainees'>View trainees</a></p>");
            else html.append("<form method='post' class='mb-4 col-lg-6' action='").append(BASE).append("/enrol'>").append(token)
                    .append(hidden("id",classId)).append(select("Trainee","trainee_id",options(eligible,"")))
                    .append("<button class='btn btn-primary'>Enrol trainee</button></form>");
        }
        html.append("<h2 class='h4'>Attendance and results</h2><p>Course pass mark: ").append(cl.get("pass_mark")).append("</p>");
        var roster=TrainingDatabase.rows(db,"SELECT e.*,t.staff_no,t.full_name,q.qual_id,q.expiry_date FROM enrolment e JOIN trainee t ON t.trainee_id=e.trainee_id "
                +"LEFT JOIN qualification q ON q.enrol_id=e.enrol_id WHERE e.class_id=? ORDER BY t.full_name,t.staff_no",classId);
        if(roster.isEmpty()) html.append("<p>No trainees enrolled yet.</p>");
        for(var row:roster){
            int enrolId=id(row.get("enrol_id"));
            boolean retry=req.getMethod().equals("POST") && req.getServletPath().endsWith("/result") && enrolId==id(p(req,"enrol_id"));
            String attendance=retry?p(req,"attendance"):row.get("attendance");
            StringBuilder choices=new StringBuilder();
            for(String a:ATTENDANCE) choices.append("<option value='").append(a).append("'").append(a.equals(attendance)?" selected":"")
                    .append(">").append(a).append("</option>");
            String qualification=row.get("qual_id").isEmpty()?"No qualification issued":
                    (row.get("expiry_date").isEmpty()?"Qualified · no expiry":"Qualified until "+row.get("expiry_date"));
            html.append("<form method='post' class='card p-3 mb-3' action='").append(BASE).append("/result'>").append(token)
                    .append(hidden("id",classId)).append(hidden("enrol_id",enrolId)).append("<h3 class='h5'>")
                    .append(h(row.get("full_name"))).append(" · ").append(h(row.get("staff_no"))).append("</h3><p>").append(qualification)
                    .append("</p><div class='row'><div class='col-md-4'>").append(select("Attendance","attendance",choices.toString()))
                    .append("</div><div class='col-md-4'>").append(input("Score","score",retry?p(req,"score"):row.get("score"),"type='number' min='0' max='100' step='0.01'"))
                    .append("</div><div class='col-md-4'>").append(input("Completion date","completion_date",retry?p(req,"completion_date"):row.get("completion_date"),"type='date'"))
                    .append("</div></div><div><button class='btn btn-outline-primary'>Save result</button></div></form>");
        }
        return html.toString();
    }
}

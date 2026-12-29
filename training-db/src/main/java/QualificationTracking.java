import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class QualificationTracking {
    static final Set<String> PAGES = Set.of("/qualifications", "/expiry-report", "/trainee-cards", "/trainee-card");

    private static final String ISSUED = """
            SELECT t.trainee_id,t.staff_no,t.full_name,c.course_code,c.course_title,cl.class_no,
                   q.issue_date,q.expiry_date,q.status
            FROM qualification_status q
            JOIN enrolment e ON e.enrol_id=q.enrol_id
            JOIN `class` cl ON cl.class_id=e.class_id
            JOIN course c ON c.course_id=q.course_id
            JOIN trainee t ON t.trainee_id=q.trainee_id
            WHERE (? IS NULL OR cl.instructor_id=?)
            """;
    private static final String PEOPLE = """
            SELECT t.trainee_id,t.staff_no,t.full_name,t.department,t.position,
                   CASE WHEN t.active=1 THEN 'Active' ELSE 'Inactive' END AS activity
            FROM trainee t
            WHERE (? IS NULL OR EXISTS (
                SELECT 1 FROM enrolment e JOIN `class` cl ON cl.class_id=e.class_id
                WHERE e.trainee_id=t.trainee_id AND cl.instructor_id=?))
            """;
    private static String h(String value) { return TrainingServlet.escape(value); }

    static void show(HttpServletRequest req, HttpServletResponse res, String nav, Integer instructor) throws Exception {
        String path=req.getServletPath();
        String links="<nav aria-label='Qualification tracking' class='d-flex gap-3 flex-wrap mb-4'>"
                +"<a href='/qualifications'>Qualification list</a><a href='/expiry-report'>Expiry report</a>"
                +"<a href='/trainee-cards'>Trainee cards</a></nav>";
        String title;
        String body;
        try(var db=TrainingDatabase.open()){
            switch(path){
                case "/expiry-report" -> {
                    title="Expiry report";
                    var dates=TrainingDatabase.rows(db,"SELECT CURRENT_DATE AS today, DATE_ADD(CURRENT_DATE,INTERVAL 60 DAY) AS cutoff").get(0);
                    var due=TrainingDatabase.rows(db,ISSUED+" AND q.expiry_date <= DATE_ADD(CURRENT_DATE, INTERVAL 60 DAY)"
                            +" ORDER BY q.expiry_date,t.staff_no,q.qual_id",instructor,instructor);
                    var soon=due.stream().filter(r->r.get("status").equals("expiring soon")).toList();
                    var expired=due.stream().filter(r->r.get("status").equals("expired")).toList();
                    body="<h2 class='h4'>Expiring within 60 days ("+soon.size()+")</h2><p>"+dates.get("today")+" through "+dates.get("cutoff")
                            +", inclusive.</p>"+issuedTable(soon,true,"No qualifications expire in this period.")
                            +"<h2 class='h4 mt-4'>Expired ("+expired.size()+")</h2>"
                            +issuedTable(expired,true,"No expired qualifications.");
                }
                case "/trainee-cards" -> {
                    title="Trainee cards";
                    var people=TrainingDatabase.rows(db,PEOPLE+" ORDER BY t.full_name,t.staff_no",instructor,instructor);
                    StringBuilder html=new StringBuilder();
                    for(var person:people) html.append("<tr><td>").append(personLink(person)).append("</td>")
                            .append(cell(person.get("department"))).append(cell(person.get("activity"))).append("</tr>");
                    body=people.isEmpty()?"<p>No trainees to display.</p>":table(html,"Trainee","Department","Status");
                }
                case "/trainee-card" -> {
                    title="Trainee card";
                    int id=AdminCatalogue.positive(AdminCatalogue.param(req,"id"));
                    var matches=TrainingDatabase.rows(db,PEOPLE+" AND t.trainee_id=?",instructor,instructor,id);
                    if(matches.isEmpty()){
                        res.setStatus(404);
                        body="<p>Trainee card unavailable.</p>";
                    } else {
                        var person=matches.get(0);
                        String position=person.get("position");
                        body="<h2 class='h4'>"+h(person.get("full_name"))+"</h2><p>"+h(person.get("staff_no"))+" · "
                                +h(person.get("department"))+(position.isEmpty()?"":" · "+h(position))+" · "+person.get("activity")+"</p>"
                                +"<h2 class='h4 mt-4'>Training history</h2>"+trainingHistory(db,id,instructor)
                                +"<h2 class='h4 mt-4'>Qualification history</h2>"+issuedTable(TrainingDatabase.rows(db,ISSUED
                                +" AND t.trainee_id=? ORDER BY q.issue_date DESC,q.qual_id DESC",instructor,instructor,id),
                                false,"No qualifications issued.");
                    }
                }
                default -> {
                    title="Qualifications";
                    body=issuedTable(TrainingDatabase.rows(db,ISSUED+" ORDER BY t.full_name,t.staff_no,q.issue_date DESC,q.qual_id DESC",
                            instructor,instructor),true,"No qualifications issued.");
                }
            }
        }
        TrainingServlet.page(res,title,nav+"<h1>"+title+"</h1>"+links+body);
    }

    private static String trainingHistory(Connection db,int trainee,Integer instructor) throws SQLException {
        var records=TrainingDatabase.rows(db,"""
                SELECT c.course_code,c.course_title,cl.class_no,cl.start_date,cl.end_date,u.full_name,
                       e.attendance,e.score,e.completion_date
                FROM enrolment e JOIN `class` cl ON cl.class_id=e.class_id
                JOIN course c ON c.course_id=cl.course_id JOIN `user` u ON u.user_id=cl.instructor_id
                WHERE e.trainee_id=? AND (? IS NULL OR cl.instructor_id=?)
                ORDER BY cl.start_date DESC,e.enrol_id DESC
                """,trainee,instructor,instructor);
        if(records.isEmpty()) return "<p>No training records.</p>";
        var html=new StringBuilder();
        for(var r:records) html.append("<tr>").append(course(r)).append(cell(r.get("class_no")))
                .append(cell(r.get("start_date")+" to "+r.get("end_date"))).append(cell(r.get("full_name")))
                .append(cell(r.get("attendance"))).append(cell(r.get("score"))).append(cell(r.get("completion_date"))).append("</tr>");
        return table(html,"Course","Class","Class dates","Instructor","Attendance","Score","Completed");
    }

    private static String issuedTable(List<Map<String,String>> records,boolean showPerson,String empty) {
        if(records.isEmpty()) return "<p>"+empty+"</p>";
        var html=new StringBuilder();
        for(var r:records){
            html.append("<tr>");
            if(showPerson) html.append("<td>").append(personLink(r)).append("</td>");
            html.append(course(r)).append(cell(r.get("class_no"))).append(cell(r.get("issue_date")))
                    .append(cell(r.get("expiry_date").isEmpty()?"No expiry":r.get("expiry_date"))).append("<td>");
            String status=r.get("status");
            String tone=switch(status){case "expired" -> "danger"; case "expiring soon" -> "warning"; default -> "success";};
            html.append("<span class='badge text-bg-").append(tone).append("'>")
                    .append(h(status.substring(0,1).toUpperCase(java.util.Locale.ROOT)+status.substring(1))).append("</span></td></tr>");
        }
        String[] headers=showPerson?new String[]{"Trainee","Course","Class","Issued","Expires","Status"}
                :new String[]{"Course","Class","Issued","Expires","Status"};
        return table(html,headers);
    }

    private static String personLink(Map<String,String> r){
        return "<a href='/trainee-card?id="+r.get("trainee_id")+"'>"+h(r.get("full_name"))+" · "+h(r.get("staff_no"))+"</a>";
    }
    private static String course(Map<String,String> r){return cell(r.get("course_code")+" · "+r.get("course_title"));}
    private static String cell(String value){return "<td>"+(value.isEmpty()?"—":h(value))+"</td>";}
    private static String table(StringBuilder body,String... headers){
        var html=new StringBuilder("<div class='table-responsive'><table class='table align-middle'><thead><tr>");
        for(String header:headers) html.append("<th scope='col'>").append(header).append("</th>");
        return html.append("</tr></thead><tbody>").append(body).append("</tbody></table></div>").toString();
    }
}

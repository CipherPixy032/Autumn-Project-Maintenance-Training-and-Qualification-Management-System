import jakarta.servlet.http.*;
import java.io.IOException;
import java.security.MessageDigest;
import java.sql.*;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class TrainingServlet extends HttpServlet {
    private record Account(int id, String name, String role) {}

    static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static boolean matches(String password, String encoded) throws Exception {
        String[] parts = encoded.split(":");
        if (parts.length != 4 || !parts[0].equals("pbkdf2-sha256") || !parts[1].equals("600000")) return false;
        var spec = new PBEKeySpec(password.toCharArray(), Base64.getDecoder().decode(parts[2]), 600000, 256);
        try {
            byte[] actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return MessageDigest.isEqual(actual, Base64.getDecoder().decode(parts[3]));
        } finally {
            spec.clearPassword();
        }
    }

    static String hashPassword(String password) throws Exception {
        byte[] salt=new byte[16];
        new java.security.SecureRandom().nextBytes(salt);
        var spec=new PBEKeySpec(password.toCharArray(),salt,600000,256);
        try {
            byte[] hash=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return "pbkdf2-sha256:600000:"+Base64.getEncoder().encodeToString(salt)+":"+Base64.getEncoder().encodeToString(hash);
        } finally {spec.clearPassword();}
    }

    static String csrf(HttpSession session) {
        if (session.getAttribute("csrf") == null) session.setAttribute("csrf", UUID.randomUUID().toString());
        return "<input type='hidden' name='csrf' value='" + session.getAttribute("csrf") + "'>";
    }

    static void page(HttpServletResponse res, String title, String content) throws IOException {
        res.setContentType("text/html;charset=UTF-8");
        res.getWriter().print("<!doctype html><html lang='en'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<title>" + title + " | Maintenance Training</title><link rel='stylesheet' href='/bootstrap.css'>"
                + "<link rel='stylesheet' href='/ui.css'><script defer src='/ui.js'></script></head><body>"
                + "<a class='skip' href='#workspace'>Skip to content</a><header class='mast'><div class='frame mast-inner'>"
                + "<a class='brand' href='/'><span class='wing' aria-hidden='true'><i></i><i></i><i></i></span>Training Centre</a>"
                + "<span class='mast-title'>Maintenance training &amp; qualifications</span></div></header><main id='workspace' class='frame'>"
                + content + "</main></body></html>");
    }

    private static void login(HttpServletRequest req, HttpServletResponse res, boolean failed) throws IOException {
        String error = failed ? "<p role='alert' class='alert alert-danger'>Incorrect username or password.</p>" : "";
        page(res, "Sign in", "<section class='entry'><div class='entry-photo'><img src='/hangar.jpg' alt='Civil airliner in a maintenance hangar'>"
                + "<div class='entry-caption'><span class='amber-rule'></span><p>Maintenance training<br>&amp; qualifications</p></div></div>"
                + "<div class='entry-panel'><div class='entry-form'><h1>Sign in</h1><p class='entry-hint'>Use your training centre account.</p>" + error + "<form method='post' action='/login'>"
                + csrf(req.getSession()) + "<label for='username' class='form-label'>Username</label>"
                + "<input class='form-control mb-3' id='username' name='username' autocomplete='username' maxlength='60' required autofocus>"
                + "<label for='password' class='form-label'>Password</label><input class='form-control mb-4' id='password' "
                + "name='password' type='password' autocomplete='current-password' required>"
                + "<button class='btn btn-primary w-100 entry-submit'>Sign in <span aria-hidden='true'>→</span></button></form></div></div></section>");
    }

    private static Account authenticate(String username, String password) throws Exception {
        if (username == null || password == null || username.length() > 60 || password.length() > 1024) return null;
        try (var db = TrainingDatabase.open(); var query = db.prepareStatement(
                "SELECT user_id,full_name,role,password_hash FROM `user` WHERE username=?")) {
            query.setString(1, username.trim());
            try (var rows = query.executeQuery()) {
                if (rows.next() && matches(password, rows.getString("password_hash"))) {
                    String role = rows.getString("role");
                    if (role.equals("admin") || role.equals("instructor"))
                        return new Account(rows.getInt("user_id"), rows.getString("full_name"), role);
                }
            }
        }
        return null;
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse res) throws IOException {
        res.setHeader("Cache-Control", "no-store");
        res.setHeader("X-Content-Type-Options", "nosniff");
        res.setHeader("X-Frame-Options", "DENY");
        req.setCharacterEncoding("UTF-8");
        String path = req.getServletPath();
        String method = req.getMethod();
        String assetType=switch(path) {
            case "/ui.css" -> "text/css;charset=UTF-8";
            case "/ui.js" -> "text/javascript;charset=UTF-8";
            case "/hangar.jpg" -> "image/jpeg";
            default -> null;
        };
        if (assetType!=null && method.equals("GET")) {
            try(var asset=getClass().getResourceAsStream(path)){
                if(asset==null){res.sendError(404);return;}
                res.setContentType(assetType);asset.transferTo(res.getOutputStream());return;
            }
        }
        var session = req.getSession(false);
        var account = session == null ? null : (Account) session.getAttribute("account");
        try {
            var catalogue = AdminCatalogue.forPath(path);
            boolean exercises = InstructorQuestions.PAGES.contains(path);
            if (exercises && account == null) { res.sendRedirect("/login"); return; }
            if (exercises && !account.role().equals("instructor")) { error(res,403,"Access denied"); return; }
            boolean classes = path.equals(Classes.BASE) || path.startsWith(Classes.BASE + "/");
            boolean users = path.equals("/admin/users") || path.equals("/admin/users/edit");
            boolean adminManagement = catalogue != null || classes || users;
            if(account!=null){
                try(var db=TrainingDatabase.open()){
                    var current=TrainingDatabase.rows(db,"SELECT role,full_name FROM `user` WHERE user_id=?",account.id());
                    if(current.isEmpty() || !current.get(0).get("role").equals(account.role())){
                        session.invalidate();res.sendRedirect("/login");return;
                    }
                    account=new Account(account.id(),current.get(0).get("full_name"),account.role());
                }
            }
            if (adminManagement && account == null) { res.sendRedirect("/login"); return; }
            if (adminManagement && !account.role().equals("admin")) { error(res, 403, "Access denied"); return; }
            if (method.equals("POST")) {
                if (!exercises && !adminManagement && !path.equals("/login") && !path.equals("/logout")) {
                    error(res, 405, "Method unavailable"); return;
                }
                if ((path.equals("/admin/trainees/import") || path.equals("/instructor/chapters")) && req.getContentLengthLong() > 1100000) {
                    error(res, 413, "Upload exceeds the file size limit."); return;
                }
                if (session == null || session.getAttribute("csrf") == null
                        || !session.getAttribute("csrf").equals(req.getParameter("csrf"))) {
                    error(res, 403, "Form expired. Open the sign-in page and try again."); return;
                }
                if (catalogue != null) { catalogue.post(req, res, navigation(account, session)); return; }
                if (classes) { Classes.handle(req, res, navigation(account, session)); return; }
                if (users) { UserAccounts.show(req,res,navigation(account,session),account.id()); return; }
                if (exercises) { InstructorQuestions.handle(req,res,navigation(account,session),account.id()); return; }
                if (path.equals("/logout")) {
                    session.invalidate();
                    res.sendRedirect("/login"); return;
                }
                var authenticated = authenticate(req.getParameter("username"), req.getParameter("password"));
                if (authenticated == null) {
                    res.setStatus(401); login(req, res, true); return;
                }
                session.invalidate();
                req.getSession(true).setAttribute("account", authenticated);
                res.sendRedirect("/home"); return;
            }
            if (!method.equals("GET")) { error(res, 405, "Method unavailable"); return; }
            if (path.equals("/bootstrap.css")) {
                try (var css = getClass().getResourceAsStream("/META-INF/resources/webjars/bootstrap/5.3.3/css/bootstrap.min.css")) {
                    if (css == null) { error(res, 404, "Stylesheet unavailable"); return; }
                    res.setContentType("text/css"); css.transferTo(res.getOutputStream()); return;
                }
            }
            if (path.equals("/login") && account == null) { login(req, res, false); return; }
            if (account == null) { res.sendRedirect("/login"); return; }
            if (path.equals("/") || path.equals("/login")) { res.sendRedirect("/home"); return; }

            boolean admin = account.role().equals("admin");
            String nav = navigation(account, session);
            if (users) { UserAccounts.show(req,res,nav,account.id()); return; }
            if (exercises) { InstructorQuestions.handle(req,res,nav,account.id()); return; }
            if (QualificationTracking.PAGES.contains(path)) {
                QualificationTracking.show(req, res, nav, admin ? null : account.id());
                return;
            }
            if (classes) { Classes.handle(req, res, nav); return; }
            if (catalogue != null) { catalogue.get(req, res, nav); return; }
            if (path.equals("/home")) {
                page(res, "Home", nav + "<h1 class='h2'>" + (admin ? "Administrator" : "Instructor")
                        + " home</h1><p>Signed in as " + escape(account.name()) + ".</p>"
                        + dashboard(admin ? null : account.id()));
            } else if (path.equals("/instructor/classes") || path.equals("/instructor/results")) {
                if (admin) { error(res,403,"Access denied"); return; }
                Classes.instructorRecords(req,res,nav,account.id());
            } else { error(res, 404, "Page not found"); }
        } catch (Exception ex) {
            log("Training request failed", ex);
            error(res, 503, "Service unavailable. Please try again shortly.");
        }
    }

    private static String navigation(Account account, HttpSession session) {
        String links = account.role().equals("admin")
                ? "<a href='/admin/trainees'>Trainees</a><a href='/admin/courses'>Courses</a><a href='/admin/classes'>Classes</a><a href='/admin/users'>User accounts</a>"
                : "<a href='/instructor/classes'>My classes</a><a href='/instructor/generator'>Question generator</a><a href='/instructor/bank'>Question bank</a>";
        return "<nav class='workspace-nav' aria-label='Main navigation'><button hidden type='button' id='menu-switch' aria-expanded='false' aria-controls='page-links'>Menu</button>"
                + "<div id='page-links'><a href='/home'>Home</a>" + links + "<a href='/qualifications'>Qualifications</a></div>"
                + "<form action='/logout' method='post'>" + csrf(session) + "<button class='btn btn-outline-secondary btn-sm'>Sign out</button></form></nav>";
    }

    private static String dashboard(Integer instructor) throws SQLException {
        String sql = """
                SELECT
                  (SELECT COUNT(*) FROM trainee t WHERE ? IS NULL OR EXISTS
                   (SELECT 1 FROM enrolment e JOIN `class` cl ON cl.class_id=e.class_id
                    WHERE e.trainee_id=t.trainee_id AND cl.instructor_id=?)) AS trainees,
                  (SELECT COUNT(*) FROM course c WHERE ? IS NULL OR EXISTS
                   (SELECT 1 FROM `class` cl WHERE cl.course_id=c.course_id AND cl.instructor_id=?)) AS courses,
                  (SELECT COUNT(*) FROM `class` WHERE EXTRACT(YEAR_MONTH FROM start_date)=EXTRACT(YEAR_MONTH FROM CURRENT_DATE)
                   AND (? IS NULL OR instructor_id=?)) AS classes,
                  (SELECT COUNT(*) FROM qualification_status q JOIN enrolment e ON e.enrol_id=q.enrol_id
                   JOIN `class` cl ON cl.class_id=e.class_id WHERE q.status='expiring soon'
                   AND (? IS NULL OR cl.instructor_id=?)) AS expiring
                """;
        try(var db=TrainingDatabase.open()){
            var counts=TrainingDatabase.rows(db,sql,instructor,instructor,instructor,instructor,instructor,instructor,instructor,instructor).get(0);
            String[] labels={"Trainees","Courses","Classes starting this month","Qualifications expiring in 60 days"};
            String[] keys={"trainees","courses","classes","expiring"};
            String[] urls={instructor==null?"/admin/trainees":"/trainee-cards", instructor==null?"/admin/courses":"/instructor/classes",
                    instructor==null?"/admin/classes":"/instructor/classes","/expiry-report"};
            var html=new StringBuilder("<div class='metrics'>");
            for(int i=0;i<keys.length;i++) html.append("<a class='metric' href='").append(urls[i]).append("'><span>")
                    .append(labels[i]).append("</span><strong>").append(counts.get(keys[i])).append("</strong><i aria-hidden='true'>↗</i></a>");
            html.append("</div><section class='dashboard-section'><div class='section-head'><h2>Latest classes</h2><a href='")
                    .append(urls[2]).append("'>View classes →</a></div>");
            var classes=TrainingDatabase.rows(db,"SELECT cl.class_id,cl.class_no,c.course_title,cl.start_date,cl.enrolled_count,cl.capacity "
                    +"FROM `class` cl JOIN course c ON c.course_id=cl.course_id WHERE (? IS NULL OR cl.instructor_id=?) "
                    +"ORDER BY cl.start_date DESC,cl.class_id DESC LIMIT 5",instructor,instructor);
            if(classes.isEmpty()) html.append("<p>No classes scheduled.</p>");
            else{
                html.append("<div class='table-responsive'><table class='table'><thead><tr><th>Class</th><th>Course</th><th>Start date</th><th>Enrolled / capacity</th></tr></thead><tbody>");
                for(var cl:classes) html.append("<tr><td><a href='").append(instructor==null?"/admin/classes/roster?id=":"/instructor/results?id=")
                        .append(cl.get("class_id")).append("'>").append(escape(cl.get("class_no"))).append("</a></td><td>")
                        .append(escape(cl.get("course_title"))).append("</td><td>").append(cl.get("start_date")).append("</td><td>")
                        .append(cl.get("enrolled_count")).append(" / ").append(cl.get("capacity")).append("</td></tr>");
                html.append("</tbody></table></div>");
            }
            return html.append("</section>").toString();
        }
    }

    private static void error(HttpServletResponse res, int code, String message) throws IOException {
        res.setStatus(code);
        page(res, "Request details", "<h1 class='h3'>" + message + "</h1><a href='/'>Return to home</a>");
    }
}

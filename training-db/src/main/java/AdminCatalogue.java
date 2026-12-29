import jakarta.servlet.http.*;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;

enum AdminCatalogue {
    TRAINEES("trainee", "Trainees",
            new Field("staff_no","Staff number",20,true), new Field("full_name","Full name",100,true),
            new Field("department","Department",60,true), new Field("position","Position",60,false)),
    COURSES("course", "Courses",
            new Field("course_code","Course code",20,true), new Field("course_title","Course title",150,true),
            new Field("course_type","Course type",40,false), new Field("duration_hours","Duration (hours)",0,true),
            new Field("validity_months","Validity (months)",0,true), new Field("licence_category","Licence category",20,false),
            new Field("pass_mark","Pass mark",0,true));

    record Field(String key, String label, int limit, boolean required) {}
    final String table, title, path, idColumn, columns;
    final List<Field> fields;
    AdminCatalogue(String table, String title, Field... fields) {
        this.table = table; this.title = title; this.path = "/admin/" + title.toLowerCase(Locale.ROOT);
        this.idColumn = table + "_id"; this.fields = List.of(fields);
        columns = this.fields.stream().map(Field::key).collect(Collectors.joining(","));
    }

    static AdminCatalogue forPath(String path) {
        for (var item : values()) if (path.equals(item.path) || path.startsWith(item.path + "/")) return item;
        return null;
    }
    static String esc(String s) { return TrainingServlet.escape(Objects.toString(s, "")); }
    static String param(HttpServletRequest r, String key) { return Objects.toString(r.getParameter(key), "").strip(); }
    static int positive(String s) {
        try { return Math.max(0, Integer.parseInt(s)); } catch (NumberFormatException ex) { return 0; }
    }

    void get(HttpServletRequest r, HttpServletResponse res, String nav) throws Exception {
        String action = r.getServletPath().substring(path.length());
        if (action.equals("/import") && this == TRAINEES) { TraineeImport.show(r,res,nav,""); return; }
        if (action.isEmpty()) { list(r,res,nav); return; }
        if (action.equals("/new")) {
            form(r,res,nav,0,Map.of("pass_mark","70"),""); return;
        }
        if (action.equals("/edit") || action.equals("/delete")) {
            int id = positive(param(r,"id"));
            try (var db = TrainingDatabase.open(); var st = db.prepareStatement(
                    "SELECT " + columns + " FROM " + table + " WHERE " + idColumn + "=?")) {
                st.setInt(1,id);
                try (var row = st.executeQuery()) {
                    if (row.next()) {
                        var values = new LinkedHashMap<String,String>();
                        for (Field field : fields) values.put(field.key,row.getString(field.key));
                        if (action.equals("/edit")) { form(r,res,nav,id,values,""); return; }
                        String description = esc(values.get(fields.get(0).key)) + " &middot; " + esc(values.get(fields.get(1).key));
                        String rule = this == TRAINEES ? "Trainees with training history will be marked inactive."
                                : "Courses with linked records must be kept.";
                        TrainingServlet.page(res,"Confirm deletion",nav + "<h1>Delete " + table + "?</h1><p>" + description
                                + "</p><p>" + rule + "</p><form method='post'>" + TrainingServlet.csrf(r.getSession())
                                + "<input type='hidden' name='id' value='" + id + "'><button class='btn btn-danger'>Confirm deletion</button> "
                                + "<a class='btn btn-light' href='" + path + "'>Cancel</a></form>"); return;
                    }
                }
            }
        }
        missing(res,nav);
    }

    void post(HttpServletRequest r, HttpServletResponse res, String nav) throws Exception {
        String action = r.getServletPath().substring(path.length());
        if (action.equals("/import") && this == TRAINEES) { TraineeImport.upload(r,res,nav); return; }
        if (!Set.of("/new","/edit","/delete").contains(action)) { missing(res,nav); return; }
        int id = action.equals("/new") ? 0 : positive(param(r,"id"));
        if (id == 0 && !action.equals("/new")) { missing(res,nav); return; }
        try (var db = TrainingDatabase.open()) {
            if (action.equals("/delete")) {
                try (var del = db.prepareStatement("DELETE FROM " + table + " WHERE " + idColumn + "=?")) {
                    del.setInt(1,id);
                    if (del.executeUpdate() == 0) { missing(res,nav); return; }
                } catch (SQLException ex) {
                    if (ex.getErrorCode() != 1451) throw ex;
                    if (this == COURSES) {
                        res.setStatus(409);
                        TrainingServlet.page(res,"Course in use",nav + "<h1>Course in use</h1><p>Linked records depend on this course.</p>"
                                + "<a href='" + path + "'>Back to courses</a>"); return;
                    }
                    try (var inactive = db.prepareStatement("UPDATE trainee SET active=0 WHERE trainee_id=?")) {
                        inactive.setInt(1,id); inactive.executeUpdate();
                    }
                    res.sendRedirect(path + "?result=inactive"); return;
                }
                res.sendRedirect(path + "?result=deleted"); return;
            }
            var values = new LinkedHashMap<String,String>();
            for (var f : fields) values.put(f.key,param(r,f.key));
            String error = validate(values);
            if (error.isEmpty()) {
                try {
                    if (id == 0) insert(db,values);
                    else {
                        String assignments = fields.stream().map(f -> f.key+"=?").collect(Collectors.joining(","));
                        try (var st = db.prepareStatement("UPDATE "+table+" SET "+assignments+" WHERE "+idColumn+"=?")) {
                            bind(st,values); st.setInt(fields.size()+1,id);
                            if (st.executeUpdate()==0 && !exists(db,id)) { missing(res,nav); return; }
                        }
                    }
                } catch (SQLException ex) {
                    if (ex.getErrorCode()!=1062) throw ex;
                    error = duplicateMessage();
                }
            }
            if (!error.isEmpty()) { res.setStatus(422); form(r,res,nav,id,values,error); return; }
            res.sendRedirect(path + "?result=saved");
        }
    }

    private boolean exists(Connection db,int id) throws SQLException {
        try (var st=db.prepareStatement("SELECT 1 FROM "+table+" WHERE "+idColumn+"=?")) {
            st.setInt(1,id); try(var rows=st.executeQuery()){ return rows.next(); }
        }
    }
    String duplicateMessage() { return fields.get(0).label + " already exists."; }
    void insert(Connection db, Map<String,String> values) throws SQLException {
        String placeholders = String.join(",",Collections.nCopies(fields.size(),"?"));
        try (var st=db.prepareStatement("INSERT INTO "+table+" ("+columns+") VALUES ("+placeholders+")")) {
            bind(st,values); st.executeUpdate();
        }
    }
    private void bind(PreparedStatement st, Map<String,String> values) throws SQLException {
        int i=1;
        for (var f:fields) {
            String value=values.get(f.key);
            if (value==null || value.isEmpty()) st.setNull(i,Types.VARCHAR);
            else st.setString(i,value);
            i++;
        }
    }
    String validate(Map<String,String> values) {
        List<String> errors = new ArrayList<>();
        for (var f:fields) {
            String v=values.getOrDefault(f.key,"");
            if (v.isBlank()) { if (f.required) errors.add(f.label+" is required."); continue; }
            if (f.limit>0) {
                if(v.codePointCount(0,v.length())>f.limit) errors.add(f.label+" exceeds "+f.limit+" characters.");
            } else if (f.key.equals("pass_mark")) {
                try {
                    BigDecimal n=new BigDecimal(v);
                    if (!v.matches("[0-9]+(\\.[0-9]{1,2})?") || n.compareTo(BigDecimal.valueOf(100))>0)
                        throw new NumberFormatException();
                } catch(NumberFormatException ex) { errors.add("Pass mark must be between 0 and 100 with up to two decimals."); }
            } else {
                int min=f.key.equals("duration_hours") ? 1 : 0;
                try { if(Integer.parseInt(v)<min) throw new NumberFormatException(); }
                catch(NumberFormatException ex) { errors.add(f.label+" must be a whole number of at least "+min+"."); }
            }
        }
        return String.join(" ",errors);
    }
    private void form(HttpServletRequest r,HttpServletResponse res,String nav,int id,Map<String,String> v,String error) throws IOException {
        String heading=(id==0?"Add ":"Edit ")+table;
        var html=new StringBuilder(nav).append("<h1>").append(heading).append("</h1>");
        if(!error.isEmpty()) html.append("<p role='alert' class='alert alert-danger'>").append(esc(error)).append("</p>");
        html.append("<form method='post' class='card p-4 col-lg-7' action='").append(path).append(id==0?"/new":"/edit").append("'>")
                .append(TrainingServlet.csrf(r.getSession())).append("<input type='hidden' name='id' value='").append(id).append("'>");
        for(var f:fields) {
            String attr=f.limit>0 ? "maxlength='"+f.limit+"'" : "type='number' min='"+(f.key.equals("duration_hours")?1:0)+"'";
            if(f.key.equals("pass_mark")) attr+=" max='100' step='0.01'";
            html.append("<label class='form-label' for='").append(f.key).append("'>").append(f.label)
                    .append(f.required?"":" (optional)").append("</label><input class='form-control mb-3' id='")
                    .append(f.key).append("' name='").append(f.key).append("' value='").append(esc(v.get(f.key)))
                    .append("' ").append(attr).append(f.required?" required":"").append(">");
            if(f.key.equals("validity_months")) html.append("<small class='mb-3'>Use 0 for a qualification that never expires.</small>");
        }
        html.append("<div><button class='btn btn-primary'>Save ").append(table).append("</button> <a class='btn btn-light' href='")
                .append(path).append("'>Cancel</a></div></form>");
        TrainingServlet.page(res,heading,html.toString());
    }
    private void list(HttpServletRequest r,HttpServletResponse res,String nav) throws Exception {
        String search=param(r,"q");
        List<Field> searchable=fields.stream().filter(f->f.limit>0).toList();
        String where=" WHERE "+searchable.stream().map(f->"LOCATE(?,COALESCE("+f.key+",''))>0").collect(Collectors.joining(" OR "));
        String base=" FROM "+table+(search.isEmpty()?"":where);
        var html=new StringBuilder(nav).append("<div class='d-flex align-items-center gap-2 mb-3 flex-wrap'><h1 class='me-auto'>").append(title)
                .append("</h1><a class='btn btn-primary' href='").append(path).append("/new'>Add ").append(table).append("</a>");
        if(this==TRAINEES) html.append("<a class='btn btn-outline-primary' href='/admin/trainees/import'>Import CSV</a>");
        html.append("</div>");
        String msg=switch(param(r,"result")) {case "saved"->"Changes saved.";case "deleted"->"Record deleted.";
            case "inactive"->"Trainee marked inactive. Training history retained.";default->"";};
        if(!msg.isEmpty()) html.append("<p role='status' class='alert alert-success'>").append(msg).append("</p>");
        html.append("<form class='d-flex gap-2 mb-3'><input aria-label='Search ").append(title).append("' type='search' class='form-control' name='q' placeholder='")
                .append(this==TRAINEES?"Staff number, name, department or position":"Course code, title, type or licence category")
                .append("' value='").append(esc(search)).append("'><button class='btn btn-outline-primary'>Search</button></form>");
        try(var db=TrainingDatabase.open();var count=db.prepareStatement("SELECT COUNT(*)"+base);
                var rows=db.prepareStatement("SELECT "+idColumn+","+columns+(this==TRAINEES?",active":"")+base+" ORDER BY "+fields.get(0).key+" LIMIT 15 OFFSET ?")) {
            int next=1;
            if(!search.isEmpty()) for(var f:searchable){count.setString(next,search);rows.setString(next++,search);}
            int total;
            try(var rs=count.executeQuery()){rs.next();total=rs.getInt(1);}
            int pages=Math.max(1,(int)Math.ceil(total/15.0));
            int number=Math.max(1,Math.min(positive(param(r,"page")),pages));
            rows.setInt(next,(number-1)*15);
            html.append("<div class='table-responsive'><table class='table align-middle'><thead><tr>");
            for(var f:fields) html.append("<th>").append(f.label).append("</th>");
            if(this==TRAINEES) html.append("<th>Status</th>");
            html.append("<th>Actions</th></tr></thead><tbody>");
            try(var rs=rows.executeQuery()){
                while(rs.next()){
                    html.append("<tr>");
                    for(var f:fields) html.append("<td>").append(esc(rs.getString(f.key))).append("</td>");
                    if(this==TRAINEES) html.append("<td>").append(rs.getBoolean("active")?"Active":"Inactive").append("</td>");
                    int id=rs.getInt(idColumn);
                    html.append("<td class='text-nowrap'>");
                    if(this==TRAINEES) html.append("<a href='/trainee-card?id=").append(id).append("'>History</a> &middot; ");
                    html.append("<a href='").append(path).append("/edit?id=").append(id)
                            .append("'>Edit</a> &middot; <a href='").append(path).append("/delete?id=").append(id).append("'>Delete</a></td></tr>");
                }
            }
            html.append("</tbody></table></div>");
            if(total==0) html.append("<p>No matching records.</p>");
            String link=path+"?q="+URLEncoder.encode(search,StandardCharsets.UTF_8)+"&amp;page=";
            html.append("<nav aria-label='Pagination'>");
            if(number>1) html.append("<a href='").append(link).append(number-1).append("'>Previous</a> ");
            html.append("Page ").append(number).append(" of ").append(pages).append(" &middot; ").append(total).append(" records ");
            if(number<pages) html.append("<a href='").append(link).append(number+1).append("'>Next</a>");
            html.append("</nav>");
        }
        TrainingServlet.page(res,title,html.toString());
    }
    private void missing(HttpServletResponse res,String nav) throws IOException {
        res.setStatus(404);
        TrainingServlet.page(res,"Record unavailable",nav+"<h1>Record unavailable</h1><a href='"+path+"'>Back to "+title+"</a>");
    }
}

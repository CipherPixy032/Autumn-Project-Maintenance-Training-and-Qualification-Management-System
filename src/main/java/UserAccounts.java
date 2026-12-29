import jakarta.servlet.http.*;
import java.sql.*;
import java.util.*;

final class UserAccounts {
    static void show(HttpServletRequest req,HttpServletResponse res,String nav,int actor) throws Exception {
        int id=AdminCatalogue.positive(AdminCatalogue.param(req,"id"));
        boolean editing=req.getServletPath().endsWith("/edit");
        StringBuilder html=new StringBuilder(nav).append("<h1>User accounts</h1>");
        try(var db=TrainingDatabase.open()){
            if(!editing){
                if(!req.getMethod().equals("GET")){res.setStatus(405);return;}
                html.append("<a class='btn btn-primary mb-3' href='/admin/users/edit'>Add account</a><table class='table'><tr><th>Username</th><th>Name</th><th>Role</th><th></th></tr>");
                for(var row:TrainingDatabase.rows(db,"SELECT user_id,username,full_name,role FROM `user` ORDER BY username")){
                    html.append("<tr>");
                    for(String k:List.of("username","full_name","role")) html.append("<td>").append(AdminCatalogue.esc(row.get(k))).append("</td>");
                    html.append("<td><a href='/admin/users/edit?id=").append(row.get("user_id")).append("'>Edit</a></td></tr>");
                }
                TrainingServlet.page(res,"User accounts",html.append("</table>").toString());return;
            }
            var values=new HashMap<String,String>();
            if(id>0){
                var rows=TrainingDatabase.rows(db,"SELECT username,full_name,role FROM `user` WHERE user_id=?",id);
                if(rows.isEmpty()){res.setStatus(404);TrainingServlet.page(res,"Account unavailable",nav+"<p>Account unavailable.</p>");return;}
                values.putAll(rows.get(0));
            }
            if(req.getMethod().equals("POST")){
                for(String key:List.of("username","full_name","role"))values.put(key,AdminCatalogue.param(req,key));
                String name=values.get("full_name"), login=values.get("username"), role=values.get("role");
                String password=Objects.toString(req.getParameter("password"),"");
                try{
                    if(name.isEmpty() || name.length()>100 || login.isEmpty() || login.length()>60 || !Set.of("admin","instructor").contains(role))
                        throw new IllegalArgumentException("Enter a name, username and listed role.");
                    if((id==0 && password.isEmpty()) || password.length()>1024)throw new IllegalArgumentException("Enter a password of up to 1,024 characters.");
                    if(id==actor && !role.equals("admin"))throw new IllegalArgumentException("Keep your current administrator role.");
                    db.setAutoCommit(false);
                    if(id>0){
                        TrainingDatabase.rows(db,"SELECT user_id FROM `user` WHERE user_id=? FOR UPDATE",id);
                        if(role.equals("admin") && !TrainingDatabase.rows(db,"SELECT class_id FROM `class` WHERE instructor_id=? LIMIT 1",id).isEmpty())
                            throw new IllegalArgumentException("Reassign this instructor's classes before changing their role.");
                    }
                    if(id==0){
                        try(var st=TrainingDatabase.query(db,"INSERT INTO `user`(username,full_name,role,password_hash) VALUES(?,?,?,?)",login,name,role,TrainingServlet.hashPassword(password))){st.executeUpdate();}
                    }else{
                        try(var st=TrainingDatabase.query(db,"UPDATE `user` SET username=?,full_name=?,role=? WHERE user_id=?",login,name,role,id)){st.executeUpdate();}
                        if(!password.isEmpty())try(var st=TrainingDatabase.query(db,"UPDATE `user` SET password_hash=? WHERE user_id=?",TrainingServlet.hashPassword(password),id)){st.executeUpdate();}
                    }
                    db.commit();res.sendRedirect("/admin/users");return;
                } catch(IllegalArgumentException | SQLException ex){
                    if(!db.getAutoCommit()) db.rollback();
                    if(ex instanceof SQLException sql && sql.getErrorCode()!=1062)throw sql;
                    res.setStatus(422);html.append("<p class='alert alert-danger'>").append(ex instanceof SQLException?"Username already exists.":AdminCatalogue.esc(ex.getMessage())).append("</p>");
                }
            }
            html.append("<form method='post' class='card col-lg-6 p-4'>").append(TrainingServlet.csrf(req.getSession())).append("<input type='hidden' name='id' value='").append(id).append("'>");
            for(String key:List.of("username","full_name")){
                html.append("<label>").append(key.equals("username")?"Username":"Full name").append("<input class='form-control mb-3' required name='").append(key)
                        .append("' value='").append(AdminCatalogue.esc(values.get(key))).append("'></label>");
            }
            html.append("<label>Role<select class='form-select mb-3' name='role'>");
            for(String role:List.of("instructor","admin"))html.append("<option ").append(role.equals(values.get("role"))?"selected":"").append(">").append(role).append("</option>");
            html.append("</select></label><label>").append(id==0?"Password":"New password (optional)").append("<input class='form-control mb-3' type='password' autocomplete='new-password' name='password'></label><button class='btn btn-primary'>Save account</button></form>");
            TrainingServlet.page(res,"Manage account",html.toString());
        }
    }
}

import java.sql.PreparedStatement;
import java.util.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

final class TrainingDatabase {
    static Connection open() throws SQLException {
        var env = System.getenv();
        Properties settings;
        try { settings = ServerSettings.read(); }
        catch (java.io.IOException ex) { throw new SQLException("Could not read server configuration",ex); }
        DriverManager.setLoginTimeout(8);
        return DriverManager.getConnection(
                env.getOrDefault("DB_URL", settings.getProperty("db.url")),
                env.getOrDefault("DB_USER", settings.getProperty("db.user")), env.getOrDefault("DB_PASSWORD", settings.getProperty("db.password")));
    }
    static PreparedStatement query(Connection db, String sql, Object... args) throws SQLException {
        var st = db.prepareStatement(sql);
        try {
            for (int i=0; i<args.length; i++) st.setObject(i+1, args[i]);
            return st;
        } catch (SQLException ex) { st.close(); throw ex; }
    }

    static List<Map<String,String>> rows(Connection db, String sql, Object... args) throws SQLException {
        var result = new ArrayList<Map<String,String>>();
        try (var st=query(db,sql,args); var rs=st.executeQuery()) {
            var meta=rs.getMetaData();
            while (rs.next()) {
                var row=new HashMap<String,String>();
                for(int i=1;i<=meta.getColumnCount();i++) row.put(meta.getColumnLabel(i), Objects.toString(rs.getString(i),""));
                result.add(row);
            }
        }
        return result;
    }

}

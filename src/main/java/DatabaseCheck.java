import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseCheck {
    public static void main(String[] args) {
        try (Connection db = TrainingDatabase.open();
             Statement query = db.createStatement()) {
            try (ResultSet info = query.executeQuery("SELECT VERSION(), DATABASE(), @@port")) {
                info.next();
                System.out.printf("Connected to %s | database %s | port %d%n",
                        info.getString(1), info.getString(2), info.getInt(3));
            }
            try (ResultSet rows = query.executeQuery("""
                    SELECT t.staff_no, t.full_name, e.attendance, e.score, q.qual_id,
                           q.issue_date, q.expiry_date
                    FROM enrolment e
                    JOIN trainee t ON t.trainee_id = e.trainee_id
                    JOIN `class` c ON c.class_id = e.class_id
                    LEFT JOIN qualification q ON q.enrol_id = e.enrol_id
                    WHERE c.class_no = 'HF-01-2026-1'
                    ORDER BY t.staff_no
                    """)) {
                int count = 0;
                while (rows.next()) {
                    count++;
                    String outcome = rows.getObject("qual_id") == null ? "no qualification"
                            : "issued " + rows.getDate("issue_date") + ", expires "
                            + (rows.getDate("expiry_date") == null ? "never" : rows.getDate("expiry_date"));
                    System.out.printf("%s | %s | %s | %s | %s%n", rows.getString("staff_no"),
                            rows.getString("full_name"), rows.getString("attendance"),
                            rows.getBigDecimal("score"), outcome);
                }
                System.out.printf("%d sample enrolment(s) found.%n", count);
            }
        } catch (SQLException ex) {
            System.err.printf("Database check failed [SQL state %s]: %s%n", ex.getSQLState(), ex.getMessage());
            System.exit(1);
        }
    }
}

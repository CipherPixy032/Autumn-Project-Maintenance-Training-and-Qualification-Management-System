# Maintenance training demonstration

Open `pom.xml` as a Maven project in IntelliJ, sync dependencies and select JDK 17 or newer. The system has been rehearsed on MySQL 8.0.17 and XAMPP MariaDB 10.4.32. The current demonstration runs on a separate XAMPP MariaDB instance.

1. Connect a MySQL client with schema creation privileges. Run `SOURCE training.sql` from the project directory on a fresh server. The script creates `maintenance_training`. Stop if this database already exists.
2. Run `SOURCE demo-data.sql` to add the demonstration records. Repeating this script preserves existing demo rows. Relative expiry dates are set on first insertion.
3. Set `DB_URL` to the JDBC URL of this database (for example `jdbc:mariadb://127.0.0.1:43376/maintenance_training`) and set `DB_USER` and `DB_PASSWORD`. Set `APP_PORT` to an available port. Run `TrainingApp.main`. The existing local demonstration uses HTTP 8081 and database port 43376.
4. Use `demo_admin` / `Admin-Demo-48!` or `demo_instructor` / `Teach-Demo-27!` for this local demonstration. Open `Demonstration report.html` for the rehearsal sequence and acceptance results. Use `demo-trainees.csv` for the mixed import.

The shared server configuration is `src/main/resources/llm.properties`. To supply private settings, set `TRAINING_CONFIG` to an external properties file. The older `LLM_CONFIG` override still works. Database environment variables override their corresponding file settings.

For the specified MySQL 8 deployment, set `db.url=jdbc:mysql://127.0.0.1:3306/maintenance_training?serverTimezone=UTC`, `db.user` and `db.password` in the private file, using the port and account for that server. The local XAMPP demonstration uses the MariaDB JDBC URL in step 3.

Offline generation is enabled by default. The seeded Communication and feedback chapter includes reviewed example questions in prepared JSON. Other chapters generate offline exercises from their uploaded text. For hosted generation, set `mock=false`, `endpoint` (the full chat-completions URL) and `model`. Supply the key in the private file or with `LLM_API_KEY`.

Instructors can open **My classes**, select an assigned class and review its roster and trainee cards. Administrators can search scheduled classes and delete empty classes after confirmation. A class with enrolments retains its training history.

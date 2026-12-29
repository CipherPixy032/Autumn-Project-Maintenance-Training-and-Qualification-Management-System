import java.nio.file.Files;
import org.apache.catalina.startup.Tomcat;
import jakarta.servlet.SessionTrackingMode;
import java.util.Set;

public class TrainingApp {
    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("APP_PORT", "8080"));
        var base = Files.createTempDirectory("maintenance-training-");
        var server = new Tomcat();
        server.setBaseDir(base.toString());
        server.setPort(port);
        server.getConnector().setProperty("address", "127.0.0.1");
        var context = server.addContext("", base.toString());
        context.setSessionTimeout(30);
        context.setUseHttpOnly(true);
        context.addServletContainerInitializer((classes, app) ->
                app.setSessionTrackingModes(Set.of(SessionTrackingMode.COOKIE)), null);
        Tomcat.addServlet(context, "training", new TrainingServlet()).setMultipartConfigElement(
                new jakarta.servlet.MultipartConfigElement(base.toString(), 1048576, 1100000, 65536));
        context.addServletMappingDecoded("/", "training");
        server.start();
        System.out.println("Maintenance Training is open at http://127.0.0.1:" + port + "/");
        server.getServer().await();
    }
}

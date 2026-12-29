import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

final class ServerSettings {
    static Properties read() throws IOException {
        var settings = new Properties();
        try (var defaults = ServerSettings.class.getResourceAsStream("/llm.properties")) {
            if (defaults == null) throw new IOException("Missing server configuration");
            settings.load(defaults);
        }
        String file = System.getenv().getOrDefault("TRAINING_CONFIG", System.getenv("LLM_CONFIG"));
        if (file != null && !file.isBlank()) {
            try (var input = Files.newInputStream(Path.of(file))) { settings.load(input); }
        }
        return settings;
    }
}

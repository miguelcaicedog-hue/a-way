package com.away.core.health;

import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

@RestController
@RequestMapping("/api")
public class VersionController {

    private final String version;

    public VersionController() {
        this.version = cargarVersion();
    }

    @GetMapping("/version")
    public Map<String, Object> version() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("service", "a-way-core");
        body.put("version", version);
        return body;
    }

    private static String cargarVersion() {
        Properties properties = new Properties();
        ClassPathResource resource = new ClassPathResource("app-version.properties");
        if (!resource.exists()) {
            return "unknown";
        }
        try (InputStream input = resource.getInputStream();
             InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException exception) {
            return "unknown";
        }
        String value = properties.getProperty("version");
        if (value == null || value.isBlank() || value.contains("@calver.date@")) {
            return "unknown";
        }
        return value.trim();
    }
}

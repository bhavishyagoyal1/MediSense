package com.medisense;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;

@SpringBootApplication
public class MediSenseApplication {

    private static final Logger log = LoggerFactory.getLogger(MediSenseApplication.class);

    public static void main(String[] args) {
        loadDotEnvIfPresent();
        SpringApplication.run(MediSenseApplication.class, args);
    }

    /**
     * Inspects local and parent directories for a .env file and loads unconfigured
     * variables into System properties without overwriting existing OS environment variables.
     */
    private static void loadDotEnvIfPresent() {
        File[] candidates = {
                new File(".env"),
                new File("../.env"),
                new File(System.getProperty("user.dir", "."), ".env"),
                new File(System.getProperty("user.dir", "."), "../.env")
        };

        for (File candidate : candidates) {
            if (candidate.exists() && candidate.isFile()) {
                log.info("Loading environment variables from detected configuration file: {}", candidate.getAbsolutePath());
                try (BufferedReader reader = new BufferedReader(new FileReader(candidate))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        line = line.trim();
                        if (line.isEmpty() || line.startsWith("#")) {
                            continue;
                        }
                        int eqIdx = line.indexOf('=');
                        if (eqIdx > 0) {
                            String key = line.substring(0, eqIdx).trim();
                            String value = line.substring(eqIdx + 1).trim();

                            // Strip surrounding single or double quotes
                            if ((value.startsWith("\"") && value.endsWith("\"")) ||
                                (value.startsWith("'") && value.endsWith("'"))) {
                                if (value.length() >= 2) {
                                    value = value.substring(1, value.length() - 1);
                                }
                            }

                            // Only set if not already present in OS environment or system properties
                            if (System.getenv(key) == null && System.getProperty(key) == null) {
                                System.setProperty(key, value);
                            }
                        }
                    }
                } catch (IOException e) {
                    log.warn("Could not read .env file at {}: {}", candidate.getAbsolutePath(), e.getMessage());
                }
                break; // Stop after first matched .env file
            }
        }
    }
}

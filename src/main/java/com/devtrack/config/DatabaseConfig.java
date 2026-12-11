package com.devtrack.config;

import com.devtrack.exception.DatabaseException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Loads MySQL JDBC connection settings from external configuration or environment variables.
 * Never embeds database credentials in source code.
 */
public final class DatabaseConfig {

    private static final String SYS_PROP_CONFIG = "devtrack.db.config";
    private static final String ENV_URL = "DEVTRACK_DB_URL";
    private static final String ENV_USER = "DEVTRACK_DB_USER";
    private static final String ENV_PASSWORD = "DEVTRACK_DB_PASSWORD";
    private static final String CLASSPATH_CONFIG = "/config/db.properties";

    private final String url;
    private final String username;
    private final String password;

    public DatabaseConfig(String url, String username, String password) {
        this.url = url;
        this.username = username;
        this.password = password;
    }

    /**
     * Loads database settings from explicit config path, local config/db.properties,
     * classpath config/db.properties, or environment variables.
     */
    public static DatabaseConfig load() {
        Properties props = new Properties();
        boolean loadedFromFile = false;

        String explicitPath = System.getProperty(SYS_PROP_CONFIG);
        if (explicitPath != null && !explicitPath.isBlank()) {
            Path path = Paths.get(explicitPath);
            if (!Files.isRegularFile(path)) {
                throw new DatabaseException("Database config file not found at: " + explicitPath);
            }
            loadFromPath(path, props);
            loadedFromFile = true;
        }

        if (!loadedFromFile) {
            Path workingDirConfig = Paths.get("config", "db.properties");
            Path resourcesConfig = Paths.get("src", "main", "resources", "config", "db.properties");
            if (Files.isRegularFile(workingDirConfig)) {
                loadFromPath(workingDirConfig, props);
                loadedFromFile = true;
            } else if (Files.isRegularFile(resourcesConfig)) {
                loadFromPath(resourcesConfig, props);
                loadedFromFile = true;
            }
        }

        if (!loadedFromFile) {
            try (InputStream in = DatabaseConfig.class.getResourceAsStream(CLASSPATH_CONFIG)) {
                if (in != null) {
                    props.load(in);
                    loadedFromFile = true;
                }
            } catch (IOException ex) {
                throw new DatabaseException("Failed to read classpath database configuration.", ex);
            }
        }

        String url = overrideFromEnv(props.getProperty("db.url"), ENV_URL);
        String username = overrideFromEnv(props.getProperty("db.username"), ENV_USER);
        String password = overrideFromEnv(props.getProperty("db.password"), ENV_PASSWORD);

        if (isBlank(url) || isBlank(username) || password == null) {
            throw new DatabaseException(
                    "Database configuration is missing. Copy src/main/resources/config/db.properties.example "
                    + "to config/db.properties (or set DEVTRACK_DB_URL, DEVTRACK_DB_USER, DEVTRACK_DB_PASSWORD)."
            );
        }

        return new DatabaseConfig(url.trim(), username.trim(), password);
    }

    private static void loadFromPath(Path path, Properties props) {
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
        } catch (IOException ex) {
            throw new DatabaseException("Unable to read database config file: " + path, ex);
        }
    }

    private static String overrideFromEnv(String currentValue, String envKey) {
        String envValue = System.getenv(envKey);
        return (envValue != null && !envValue.isBlank()) ? envValue : currentValue;
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    public String getUrl() {
        return url;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }
}

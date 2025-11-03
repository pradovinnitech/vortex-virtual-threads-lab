package com.vortex.virtualthreads.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Configuration manager for the application.
 * Loads configuration from properties file and environment variables.
 * Environment variables take precedence for security-sensitive values.
 */
public class AppConfig {
    
    private static final String CONFIG_FILE = "application.properties";
    private final Properties properties;

    public AppConfig() {
        this.properties = new Properties();
        loadConfiguration();
    }

    private void loadConfiguration() {
        // Load from properties file
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (input != null) {
                properties.load(input);
            }
        } catch (IOException e) {
            System.err.println("Warning: Could not load configuration file: " + e.getMessage());
        }
    }

    /**
     * Get GitHub API base URL.
     * Ensures HTTPS is used for security.
     */
    public String getGitHubApiBaseUrl() {
        String url = getProperty("github.api.base.url", "https://api.github.com");
        if (!url.startsWith("https://")) {
            throw new IllegalStateException("GitHub API URL must use HTTPS for security");
        }
        return url;
    }

    /**
     * Get GitHub API token from environment variable.
     * This is optional but recommended for higher rate limits.
     * Security best practice: Never store tokens in properties files.
     */
    public String getGitHubApiToken() {
        return System.getenv("GITHUB_API_TOKEN");
    }

    /**
     * Get request timeout in milliseconds.
     */
    public int getRequestTimeoutMs() {
        return Integer.parseInt(getProperty("request.timeout.ms", "10000"));
    }

    /**
     * Get connection timeout in milliseconds.
     */
    public int getConnectionTimeoutMs() {
        return Integer.parseInt(getProperty("connection.timeout.ms", "5000"));
    }

    /**
     * Get maximum number of concurrent virtual threads.
     */
    public int getMaxConcurrentThreads() {
        return Integer.parseInt(getProperty("max.concurrent.threads", "10"));
    }

    /**
     * Get user agent string for API requests.
     */
    public String getUserAgent() {
        return getProperty("user.agent", "Vortex-Virtual-Threads-Lab/1.0");
    }

    /**
     * Get property value with fallback to default.
     */
    private String getProperty(String key, String defaultValue) {
        // Environment variables take precedence
        String envKey = key.toUpperCase().replace('.', '_');
        String envValue = System.getenv(envKey);
        if (envValue != null && !envValue.isEmpty()) {
            return envValue;
        }
        return properties.getProperty(key, defaultValue);
    }
}

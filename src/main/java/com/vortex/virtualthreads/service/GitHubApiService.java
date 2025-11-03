package com.vortex.virtualthreads.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.vortex.virtualthreads.config.AppConfig;
import com.vortex.virtualthreads.model.GitHubRepository;
import com.vortex.virtualthreads.model.GitHubUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for interacting with the GitHub API.
 * Implements security best practices:
 * - Uses HTTPS only
 * - Validates input to prevent injection attacks
 * - Uses environment variables for sensitive data
 * - Sets appropriate timeouts
 * - Implements proper error handling
 */
public class GitHubApiService {
    
    private static final Logger logger = LoggerFactory.getLogger(GitHubApiService.class);
    
    private final AppConfig config;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public GitHubApiService(AppConfig config) {
        this.config = config;
        this.httpClient = createSecureHttpClient();
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    /**
     * Create a secure HTTP client with proper configuration.
     */
    private HttpClient createSecureHttpClient() {
        return HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_2)
                .connectTimeout(Duration.ofMillis(config.getConnectionTimeoutMs()))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /**
     * Fetch user information from GitHub.
     * @param username GitHub username (validated for security)
     * @return GitHubUser object or null if not found
     */
    public GitHubUser fetchUser(String username) {
        validateUsername(username);
        
        String url = config.getGitHubApiBaseUrl() + "/users/" + encodePathSegment(username);
        logger.info("Fetching user: {}", username);
        
        try {
            HttpRequest request = buildSecureRequest(url);
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                GitHubUser user = objectMapper.readValue(response.body(), GitHubUser.class);
                logger.info("Successfully fetched user: {}", username);
                return user;
            } else if (response.statusCode() == 404) {
                logger.warn("User not found: {}", username);
                return null;
            } else if (response.statusCode() == 403) {
                logger.error("Rate limit exceeded or forbidden. Consider adding GITHUB_API_TOKEN environment variable.");
                throw new RuntimeException("GitHub API rate limit exceeded");
            } else {
                logger.error("Unexpected response code: {}", response.statusCode());
                throw new RuntimeException("GitHub API error: " + response.statusCode());
            }
        } catch (IOException | InterruptedException e) {
            logger.error("Error fetching user {}: {}", username, e.getMessage());
            Thread.currentThread().interrupt();
            throw new RuntimeException("Failed to fetch user", e);
        }
    }

    /**
     * Fetch repositories for a user.
     * @param username GitHub username (validated for security)
     * @return List of repositories
     */
    public List<GitHubRepository> fetchUserRepositories(String username) {
        validateUsername(username);
        
        String url = config.getGitHubApiBaseUrl() + "/users/" + encodePathSegment(username) + "/repos";
        logger.info("Fetching repositories for user: {}", username);
        
        try {
            HttpRequest request = buildSecureRequest(url);
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                List<GitHubRepository> repos = objectMapper.readValue(
                    response.body(),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, GitHubRepository.class)
                );
                logger.info("Successfully fetched {} repositories for user: {}", repos.size(), username);
                return repos;
            } else if (response.statusCode() == 404) {
                logger.warn("User not found: {}", username);
                return new ArrayList<>();
            } else if (response.statusCode() == 403) {
                logger.error("Rate limit exceeded. Consider adding GITHUB_API_TOKEN environment variable.");
                throw new RuntimeException("GitHub API rate limit exceeded");
            } else {
                logger.error("Unexpected response code: {}", response.statusCode());
                throw new RuntimeException("GitHub API error: " + response.statusCode());
            }
        } catch (IOException | InterruptedException e) {
            logger.error("Error fetching repositories for {}: {}", username, e.getMessage());
            Thread.currentThread().interrupt();
            throw new RuntimeException("Failed to fetch repositories", e);
        }
    }

    /**
     * Fetch a specific repository by owner and name.
     */
    public GitHubRepository fetchRepository(String owner, String repoName) {
        validateUsername(owner);
        validateRepositoryName(repoName);
        
        String url = config.getGitHubApiBaseUrl() + "/repos/" + 
                     encodePathSegment(owner) + "/" + encodePathSegment(repoName);
        logger.info("Fetching repository: {}/{}", owner, repoName);
        
        try {
            HttpRequest request = buildSecureRequest(url);
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                GitHubRepository repo = objectMapper.readValue(response.body(), GitHubRepository.class);
                logger.info("Successfully fetched repository: {}/{}", owner, repoName);
                return repo;
            } else if (response.statusCode() == 404) {
                logger.warn("Repository not found: {}/{}", owner, repoName);
                return null;
            } else if (response.statusCode() == 403) {
                logger.error("Rate limit exceeded. Consider adding GITHUB_API_TOKEN environment variable.");
                throw new RuntimeException("GitHub API rate limit exceeded");
            } else {
                logger.error("Unexpected response code: {}", response.statusCode());
                throw new RuntimeException("GitHub API error: " + response.statusCode());
            }
        } catch (IOException | InterruptedException e) {
            logger.error("Error fetching repository {}/{}: {}", owner, repoName, e.getMessage());
            Thread.currentThread().interrupt();
            throw new RuntimeException("Failed to fetch repository", e);
        }
    }

    /**
     * Build a secure HTTP request with proper headers.
     */
    private HttpRequest buildSecureRequest(String url) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofMillis(config.getRequestTimeoutMs()))
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", config.getUserAgent())
                .header("X-GitHub-Api-Version", "2022-11-28")
                .GET();
        
        // Add authentication token if available
        String token = config.getGitHubApiToken();
        if (token != null && !token.isEmpty()) {
            builder.header("Authorization", "Bearer " + token);
        }
        
        return builder.build();
    }

    /**
     * Validate username to prevent injection attacks.
     * GitHub usernames can only contain alphanumeric characters and hyphens.
     * Cannot start or end with a hyphen.
     */
    private void validateUsername(String username) {
        if (username == null || username.isEmpty()) {
            throw new IllegalArgumentException("Username cannot be null or empty");
        }
        if (username.length() > 39) {
            throw new IllegalArgumentException("Username too long");
        }
        // Simpler regex that avoids ReDoS
        // Must start and end with alphanumeric, middle can have hyphens
        if (!username.matches("^[a-zA-Z0-9]([a-zA-Z0-9-]{0,37}[a-zA-Z0-9])?$")) {
            throw new IllegalArgumentException("Invalid username format");
        }
    }

    /**
     * Validate repository name to prevent injection attacks.
     */
    private void validateRepositoryName(String repoName) {
        if (repoName == null || repoName.isEmpty()) {
            throw new IllegalArgumentException("Repository name cannot be null or empty");
        }
        if (repoName.length() > 100) {
            throw new IllegalArgumentException("Repository name too long");
        }
        // Allow alphanumeric, hyphens, underscores, and dots
        if (!repoName.matches("^[a-zA-Z0-9._-]+$")) {
            throw new IllegalArgumentException("Invalid repository name format");
        }
    }

    /**
     * URL encode path segments for security.
     */
    private String encodePathSegment(String segment) {
        return URLEncoder.encode(segment, StandardCharsets.UTF_8);
    }
}

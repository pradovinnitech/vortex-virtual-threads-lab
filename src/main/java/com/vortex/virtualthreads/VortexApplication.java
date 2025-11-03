package com.vortex.virtualthreads;

import com.vortex.virtualthreads.config.AppConfig;
import com.vortex.virtualthreads.model.GitHubRepository;
import com.vortex.virtualthreads.model.GitHubUser;
import com.vortex.virtualthreads.service.GitHubApiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Main application demonstrating Java 21 Virtual Threads with Executor
 * for concurrent GitHub API calls.
 * 
 * This application showcases:
 * - Virtual threads using Executor (not CompletableFuture)
 * - Concurrent API calls to GitHub public API
 * - Security best practices (HTTPS, input validation, environment variables)
 * - Proper resource management and error handling
 */
public class VortexApplication {
    
    private static final Logger logger = LoggerFactory.getLogger(VortexApplication.class);

    public static void main(String[] args) {
        logger.info("Starting Vortex Virtual Threads Lab Application");
        
        // Initialize configuration
        AppConfig config = new AppConfig();
        GitHubApiService gitHubService = new GitHubApiService(config);
        
        // Create virtual thread executor
        // This uses Java 21's virtual threads for lightweight concurrency
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        
        try {
            // Example 1: Fetch multiple users concurrently
            logger.info("=== Example 1: Fetching Multiple Users Concurrently ===");
            fetchMultipleUsersConcurrently(executor, gitHubService, 
                List.of("torvalds", "gvanrossum", "BrendanEich", "mojombo", "defunkt"));
            
            logger.info("\n");
            
            // Example 2: Fetch user and their repositories concurrently
            logger.info("=== Example 2: Fetching User and Repositories ===");
            fetchUserWithRepositories(executor, gitHubService, "torvalds");
            
            logger.info("\n");
            
            // Example 3: Fetch multiple repositories concurrently
            logger.info("=== Example 3: Fetching Multiple Repositories Concurrently ===");
            fetchMultipleRepositories(executor, gitHubService, List.of(
                new String[]{"torvalds", "linux"},
                new String[]{"microsoft", "vscode"},
                new String[]{"facebook", "react"}
            ));
            
        } catch (Exception e) {
            logger.error("Error during execution: {}", e.getMessage(), e);
        } finally {
            // Properly shutdown executor
            shutdownExecutor(executor);
        }
        
        logger.info("Application completed successfully");
    }

    /**
     * Fetch multiple users concurrently using virtual threads.
     */
    private static void fetchMultipleUsersConcurrently(
            ExecutorService executor, 
            GitHubApiService service, 
            List<String> usernames) {
        
        List<Future<GitHubUser>> futures = new ArrayList<>();
        
        // Submit tasks to virtual thread executor
        for (String username : usernames) {
            Future<GitHubUser> future = executor.submit(() -> {
                logger.info("Virtual thread {} fetching user: {}", 
                    Thread.currentThread(), username);
                return service.fetchUser(username);
            });
            futures.add(future);
        }
        
        // Collect results
        logger.info("Waiting for all user fetches to complete...");
        for (int i = 0; i < futures.size(); i++) {
            try {
                GitHubUser user = futures.get(i).get();
                if (user != null) {
                    logger.info("User {}: {} - Repos: {}, Followers: {}", 
                        i + 1, user.getLogin(), user.getPublicRepos(), user.getFollowers());
                }
            } catch (Exception e) {
                logger.error("Error fetching user {}: {}", usernames.get(i), e.getMessage());
            }
        }
    }

    /**
     * Fetch user information and their repositories concurrently.
     */
    private static void fetchUserWithRepositories(
            ExecutorService executor, 
            GitHubApiService service, 
            String username) {
        
        // Submit both tasks concurrently
        Future<GitHubUser> userFuture = executor.submit(() -> {
            logger.info("Fetching user info for: {}", username);
            return service.fetchUser(username);
        });
        
        Future<List<GitHubRepository>> reposFuture = executor.submit(() -> {
            logger.info("Fetching repositories for: {}", username);
            return service.fetchUserRepositories(username);
        });
        
        try {
            GitHubUser user = userFuture.get();
            List<GitHubRepository> repos = reposFuture.get();
            
            if (user != null) {
                logger.info("User: {} ({}) - {} public repos", 
                    user.getLogin(), user.getName(), user.getPublicRepos());
                logger.info("Location: {}, Followers: {}", 
                    user.getLocation(), user.getFollowers());
            }
            
            if (!repos.isEmpty()) {
                logger.info("Top 5 repositories:");
                repos.stream()
                    .limit(5)
                    .forEach(repo -> logger.info("  - {} (⭐ {})", 
                        repo.getName(), repo.getStargazersCount()));
            }
        } catch (Exception e) {
            logger.error("Error fetching user with repositories: {}", e.getMessage());
        }
    }

    /**
     * Fetch multiple repositories concurrently.
     */
    private static void fetchMultipleRepositories(
            ExecutorService executor, 
            GitHubApiService service, 
            List<String[]> repositories) {
        
        List<Future<GitHubRepository>> futures = new ArrayList<>();
        
        // Submit tasks
        for (String[] repo : repositories) {
            String owner = repo[0];
            String name = repo[1];
            
            Future<GitHubRepository> future = executor.submit(() -> {
                logger.info("Virtual thread {} fetching repository: {}/{}", 
                    Thread.currentThread(), owner, name);
                return service.fetchRepository(owner, name);
            });
            futures.add(future);
        }
        
        // Collect results
        logger.info("Waiting for all repository fetches to complete...");
        for (int i = 0; i < futures.size(); i++) {
            try {
                GitHubRepository repo = futures.get(i).get();
                if (repo != null) {
                    logger.info("Repository: {} - ⭐ {}, Forks: {}, Language: {}", 
                        repo.getFullName(), 
                        repo.getStargazersCount(), 
                        repo.getForksCount(), 
                        repo.getLanguage());
                }
            } catch (Exception e) {
                String[] repoInfo = repositories.get(i);
                logger.error("Error fetching repository {}/{}: {}", 
                    repoInfo[0], repoInfo[1], e.getMessage());
            }
        }
    }

    /**
     * Properly shutdown the executor service.
     */
    private static void shutdownExecutor(ExecutorService executor) {
        logger.info("Shutting down executor...");
        executor.shutdown();
        try {
            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                logger.warn("Executor did not terminate in time, forcing shutdown");
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            logger.error("Interrupted while waiting for executor to terminate");
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}

package com.vortex.virtualthreads.service;

import com.vortex.virtualthreads.config.AppConfig;
import com.vortex.virtualthreads.model.GitHubRepository;
import com.vortex.virtualthreads.model.GitHubUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for GitHubApiService.
 * These tests make real API calls to GitHub's public API.
 */
class GitHubApiServiceTest {

    private GitHubApiService service;

    @BeforeEach
    void setUp() {
        AppConfig config = new AppConfig();
        service = new GitHubApiService(config);
    }

    @Test
    void testFetchUser() {
        GitHubUser user = service.fetchUser("torvalds");
        
        assertNotNull(user);
        assertEquals("torvalds", user.getLogin());
        assertNotNull(user.getId());
    }

    @Test
    void testFetchUserNotFound() {
        GitHubUser user = service.fetchUser("thisuserdoesnotexist123456789");
        assertNull(user);
    }

    @Test
    void testFetchUserRepositories() {
        List<GitHubRepository> repos = service.fetchUserRepositories("torvalds");
        
        assertNotNull(repos);
        assertFalse(repos.isEmpty());
    }

    @Test
    void testFetchRepository() {
        GitHubRepository repo = service.fetchRepository("torvalds", "linux");
        
        assertNotNull(repo);
        assertEquals("linux", repo.getName());
        assertTrue(repo.getStargazersCount() > 0);
    }

    @Test
    void testFetchRepositoryNotFound() {
        GitHubRepository repo = service.fetchRepository("torvalds", "nonexistentrepo123456");
        assertNull(repo);
    }

    @Test
    void testValidateUsername_Invalid() {
        assertThrows(IllegalArgumentException.class, () -> {
            service.fetchUser("invalid@user");
        });
    }

    @Test
    void testValidateUsername_Empty() {
        assertThrows(IllegalArgumentException.class, () -> {
            service.fetchUser("");
        });
    }

    @Test
    void testValidateUsername_Null() {
        assertThrows(IllegalArgumentException.class, () -> {
            service.fetchUser(null);
        });
    }
}

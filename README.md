# Vortex Virtual Threads Lab

A Java 21 application demonstrating the use of **Virtual Threads** with **Executor** (not CompletableFuture) to interact with the GitHub public API. This project showcases modern Java concurrency features while following security best practices.

## Features

- ✅ **Java 21 Virtual Threads**: Uses `Executors.newVirtualThreadPerTaskExecutor()` for lightweight concurrency
- ✅ **Executor Pattern**: Uses Executor and Future (not CompletableFuture) as specified
- ✅ **GitHub API Integration**: Fetches users, repositories, and other data from GitHub's public API
- ✅ **Security Best Practices**:
  - HTTPS-only communication
  - Input validation to prevent injection attacks
  - Environment variables for sensitive data (API tokens)
  - Proper timeout configurations
  - Secure HTTP client setup

## Project Structure

```
vortex-virtual-threads-lab/
├── src/
│   ├── main/
│   │   ├── java/com/vortex/virtualthreads/
│   │   │   ├── VortexApplication.java        # Main application with virtual threads
│   │   │   ├── config/
│   │   │   │   └── AppConfig.java            # Configuration management
│   │   │   ├── model/
│   │   │   │   ├── GitHubUser.java           # User model
│   │   │   │   └── GitHubRepository.java     # Repository model
│   │   │   └── service/
│   │   │       └── GitHubApiService.java     # GitHub API client
│   │   └── resources/
│   │       ├── application.properties         # Application configuration
│   │       └── logback.xml                   # Logging configuration
│   └── test/
│       └── java/com/vortex/virtualthreads/
│           └── service/
│               └── GitHubApiServiceTest.java  # Integration tests
├── pom.xml                                    # Maven configuration
└── README.md
```

## Requirements

- **Java 21** or later (required for virtual threads)
- Maven 3.6+

## Building the Project

```bash
mvn clean compile
```

## Running Tests

**Note:** Tests make real API calls to GitHub and may fail due to rate limiting. To run tests successfully, set a GitHub personal access token:

```bash
export GITHUB_API_TOKEN=your_token_here
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
mvn test
```

Without a token, tests may fail with rate limit errors after a few API calls.

## Running the Application

### Option 1: Using Maven

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64  # Or your Java 21 installation path
mvn clean package -DskipTests
java -jar target/vortex-virtual-threads-lab-1.0.0-standalone.jar
```

### Option 2: Using Maven Exec Plugin

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
mvn exec:java -Dexec.mainClass="com.vortex.virtualthreads.VortexApplication"
```

### Rate Limiting

GitHub's public API has rate limits. Without authentication, you can make 60 requests per hour. To increase this limit to 5,000 requests per hour, set the `GITHUB_API_TOKEN` environment variable:

```bash
export GITHUB_API_TOKEN=your_github_personal_access_token
java -jar target/vortex-virtual-threads-lab-1.0.0-standalone.jar
```

## Configuration

### Environment Variables (Optional but Recommended)

To avoid GitHub API rate limits, you can set a personal access token:

```bash
export GITHUB_API_TOKEN=your_github_token_here
```

**Security Note**: Never commit API tokens to your repository!

### Application Properties

Configuration can be found in `src/main/resources/application.properties`:

- `github.api.base.url`: GitHub API base URL (default: https://api.github.com)
- `request.timeout.ms`: HTTP request timeout in milliseconds
- `connection.timeout.ms`: HTTP connection timeout in milliseconds
- `max.concurrent.threads`: Maximum concurrent virtual threads
- `user.agent`: User agent string for API requests

## Examples

The application demonstrates three examples of concurrent API calls using virtual threads:

### 1. Fetch Multiple Users Concurrently

Fetches information for multiple GitHub users in parallel using virtual threads.

### 2. Fetch User and Their Repositories

Fetches a user's profile and their repositories concurrently.

### 3. Fetch Multiple Repositories

Fetches multiple repositories from different owners in parallel.

## Virtual Threads Implementation

The application uses Java 21's virtual threads through the Executor framework:

```java
// Create a virtual thread executor
ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

// Submit tasks
Future<GitHubUser> future = executor.submit(() -> {
    return service.fetchUser(username);
});

// Get results
GitHubUser user = future.get();
```

## Security Features

1. **HTTPS Only**: All API calls use HTTPS for secure communication
2. **Input Validation**: Usernames and repository names are validated to prevent injection attacks
3. **Environment Variables**: Sensitive data (API tokens) are stored in environment variables, not in code
4. **Timeouts**: Proper timeout configurations to prevent hanging requests
5. **Safe HTTP Client**: Uses Java's modern HttpClient with security best practices
6. **No Secrets in Code**: Configuration files contain no sensitive information

## Dependencies

- **Jackson**: JSON processing
- **SLF4J + Logback**: Logging
- **JUnit 5**: Testing

All dependencies are managed through Maven and specified in `pom.xml`.

## License

This project is for educational purposes demonstrating Java 21 virtual threads.
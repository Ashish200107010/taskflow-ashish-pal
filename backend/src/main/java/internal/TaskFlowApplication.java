package internal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the TaskFlow REST API (Spring Boot).
 * <p>
 * Component scanning starts from this package ({@code internal}) and loads configuration,
 * web layer, security, persistence, and domain services. Runtime configuration lives in
 * {@code application.yml} (datasource, JWT secret, etc.).
 */
@SpringBootApplication
public class TaskFlowApplication {

    public static void main(String[] args) {
        SpringApplication.run(TaskFlowApplication.class, args);
    }
}

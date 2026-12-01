package fr.projetjee.philosopher;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/philosophers")
public class PhilosopherController {

    private final RestTemplate restTemplate;
    private final String supervisorUrl;
    private final DiscoveryClient discoveryClient;
    private final PhilosopherEventPublisher eventPublisher;

    public PhilosopherController(
            RestTemplate restTemplate,
            DiscoveryClient discoveryClient,
            PhilosopherEventPublisher eventPublisher,
            @Value("${supervisor.url:http://localhost:8081}") String supervisorUrl
    ) {
        this.restTemplate = restTemplate;
        this.discoveryClient = discoveryClient;
        this.eventPublisher = eventPublisher;
        this.supervisorUrl = supervisorUrl;
    }

    @TimeLimiter(name = "supervisor", fallbackMethod = "supervisorFallback")
    @Retry(name = "supervisor", fallbackMethod = "supervisorFallback")
    @CircuitBreaker(name = "supervisor", fallbackMethod = "supervisorFallback")
    @PostMapping("/{id}/eat")
    public CompletableFuture<ResponseEntity<String>> eat(
            @PathVariable("id") Long id,
            @RequestParam("firstFork") Integer firstFork,
            @RequestParam("secondFork") Integer secondFork
    ) {
        return CompletableFuture.supplyAsync(() -> {
            ReservationRequest request = new ReservationRequest(id, firstFork, secondFork);
            try {
                ResponseEntity<String> response = restTemplate.postForEntity(
                        resolveSupervisorUrl() + "/api/supervisor/reservations",
                        request,
                        String.class
                );
                if (response.getStatusCode().is2xxSuccessful()) {
                    eventPublisher.publish(id, "START_EATING", firstFork, secondFork);
                }
                return ResponseEntity.status(response.getStatusCode()).body(response.getBody());
            } catch (HttpStatusCodeException exception) {
                return ResponseEntity.status(exception.getStatusCode()).body(exception.getResponseBodyAsString());
            }
        });
    }

    @TimeLimiter(name = "supervisor", fallbackMethod = "supervisorFallback")
    @Retry(name = "supervisor", fallbackMethod = "supervisorFallback")
    @CircuitBreaker(name = "supervisor", fallbackMethod = "supervisorFallback")
    @PostMapping("/{id}/finish")
    public CompletableFuture<ResponseEntity<String>> finish(
            @PathVariable("id") Long id,
            @RequestParam("firstFork") Integer firstFork,
            @RequestParam("secondFork") Integer secondFork
    ) {
        return CompletableFuture.supplyAsync(() -> {
            ReservationRequest request = new ReservationRequest(id, firstFork, secondFork);
            try {
                ResponseEntity<String> response = restTemplate.exchange(
                        resolveSupervisorUrl() + "/api/supervisor/reservations",
                        HttpMethod.DELETE,
                        new HttpEntity<>(request),
                        String.class
                );
                if (response.getStatusCode().is2xxSuccessful()) {
                    eventPublisher.publish(id, "FINISH_EATING", firstFork, secondFork);
                }
                return ResponseEntity.status(response.getStatusCode()).body(response.getBody());
            } catch (HttpStatusCodeException exception) {
                return ResponseEntity.status(exception.getStatusCode()).body(exception.getResponseBodyAsString());
            }
        });
    }

    public CompletableFuture<ResponseEntity<String>> supervisorFallback(
            Long id,
            Integer firstFork,
            Integer secondFork,
            Throwable exception
    ) {
        return CompletableFuture.completedFuture(
                ResponseEntity.status(503)
                        .body("Le superviseur est temporairement indisponible ou trop lent. Réessayez plus tard.")
        );
    }

    private String resolveSupervisorUrl() {
        List<ServiceInstance> instances = discoveryClient.getInstances("supervisor-service");
        if (instances != null && !instances.isEmpty()) {
            return instances.get(0).getUri().toString();
        }
        return supervisorUrl;
    }

    private record ReservationRequest(
            Long philosopherId,
            Integer firstFork,
            Integer secondFork
    ) {
    }
}

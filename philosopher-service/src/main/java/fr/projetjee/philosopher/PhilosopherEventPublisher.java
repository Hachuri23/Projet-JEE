package fr.projetjee.philosopher;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class PhilosopherEventPublisher {

    private static final Logger logger = LoggerFactory.getLogger(PhilosopherEventPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public PhilosopherEventPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper,
            @Value("${app.kafka.topic:philosopher-events}") String topic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    public void publish(Long philosopherId, String eventType, Integer firstFork, Integer secondFork) {
        PhilosopherEvent event = new PhilosopherEvent(
                philosopherId,
                eventType,
                firstFork,
                secondFork,
                Instant.now().toString()
        );

        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(topic, philosopherId.toString(), payload)
                    .whenComplete((result, error) -> {
                        if (error != null) {
                            logger.warn("Impossible de publier l'événement Kafka du philosophe {}", philosopherId, error);
                        }
                    });
        } catch (JsonProcessingException exception) {
            logger.error("Impossible de sérialiser l'événement du philosophe {}", philosopherId, exception);
        }
    }

    public record PhilosopherEvent(
            Long philosopherId,
            String eventType,
            Integer firstFork,
            Integer secondFork,
            String timestamp
    ) {
    }
}

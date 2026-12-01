package fr.projetjee.monitor;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class PhilosopherMonitor {

    private static final Logger logger = LoggerFactory.getLogger(PhilosopherMonitor.class);

    private final ObjectMapper objectMapper;
    private final Map<Long, PhilosopherStatus> philosophers = new ConcurrentHashMap<>();
    private final AtomicLong eventCount = new AtomicLong();

    public PhilosopherMonitor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${app.kafka.topic:philosopher-events}", groupId = "philosopher-monitor")
    public void receive(String payload) {
        try {
            PhilosopherEvent event = objectMapper.readValue(payload, PhilosopherEvent.class);
            String state = "START_EATING".equals(event.eventType()) ? "EATING" : "THINKING";
            philosophers.put(event.philosopherId(), new PhilosopherStatus(
                    event.philosopherId(),
                    state,
                    event.firstFork(),
                    event.secondFork(),
                    event.timestamp()
            ));
            eventCount.incrementAndGet();
        } catch (Exception exception) {
            logger.error("Événement philosophe invalide : {}", payload, exception);
        }
    }

    public Map<Long, PhilosopherStatus> getPhilosophers() {
        return Map.copyOf(philosophers);
    }

    public long getEventCount() {
        return eventCount.get();
    }

    public record PhilosopherEvent(
            Long philosopherId,
            String eventType,
            Integer firstFork,
            Integer secondFork,
            String timestamp
    ) {
    }

    public record PhilosopherStatus(
            Long philosopherId,
            String state,
            Integer firstFork,
            Integer secondFork,
            String lastEventAt
    ) {
    }
}

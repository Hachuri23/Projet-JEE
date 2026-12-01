package fr.projetjee.monitor;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PhilosopherMonitorTest {

    private final PhilosopherMonitor monitor = new PhilosopherMonitor(new ObjectMapper());

    @Test
    void shouldUpdatePhilosopherStateWhenEventIsReceived() {
        monitor.receive("""
                {
                  "philosopherId": 7,
                  "eventType": "START_EATING",
                  "firstFork": 2,
                  "secondFork": 3,
                  "timestamp": "2026-12-01T10:00:00Z"
                }
                """);

        PhilosopherMonitor.PhilosopherStatus status = monitor.getPhilosophers().get(7L);

        assertEquals("EATING", status.state());
        assertEquals(2, status.firstFork());
        assertEquals(3, status.secondFork());
        assertEquals(1, monitor.getEventCount());
    }

    @Test
    void shouldMarkPhilosopherAsThinkingWhenEatingFinishes() {
        monitor.receive("""
                {
                  "philosopherId": 7,
                  "eventType": "FINISH_EATING",
                  "firstFork": 2,
                  "secondFork": 3,
                  "timestamp": "2026-12-01T10:01:00Z"
                }
                """);

        assertEquals("THINKING", monitor.getPhilosophers().get(7L).state());
        assertEquals(1, monitor.getEventCount());
    }
}

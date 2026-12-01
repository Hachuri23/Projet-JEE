package fr.projetjee.monitor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/monitor")
public class MonitorController {

    private final PhilosopherMonitor monitor;

    public MonitorController(PhilosopherMonitor monitor) {
        this.monitor = monitor;
    }

    @GetMapping("/philosophers")
    public Map<Long, PhilosopherMonitor.PhilosopherStatus> getPhilosophers() {
        return monitor.getPhilosophers();
    }

    @GetMapping("/events")
    public Map<String, Long> getEventCount() {
        return Map.of("receivedEvents", monitor.getEventCount());
    }
}

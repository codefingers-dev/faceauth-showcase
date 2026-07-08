package com.codefingers.FaceAuth.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/health")
@RequiredArgsConstructor
public class HealthController {

    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> status = new HashMap<>();
        status.put("status", "UP");
        status.put("service", "FaceAuth");
        status.put("timestamp", Instant.now().toString());
        status.put("version", "1.0.0");

        log.debug("Health check requested - Status: UP");
        return ResponseEntity.ok(status);
    }

    @GetMapping("/ready")
    public ResponseEntity<Map<String, Object>> readiness() {
        Map<String, Object> ready = new HashMap<>();
        ready.put("ready", true);
        ready.put("service", "FaceAuth");
        ready.put("timestamp", Instant.now().toString());

        return ResponseEntity.ok(ready);
    }

    @GetMapping("/live")
    public ResponseEntity<Map<String, Object>> liveness() {
        Map<String, Object> live = new HashMap<>();
        live.put("live", true);
        live.put("service", "FaceAuth");
        live.put("timestamp", Instant.now().toString());

        return ResponseEntity.ok(live);
    }

    @GetMapping("/metrics")
    public ResponseEntity<Map<String, Object>> metrics() {
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("uptime", System.currentTimeMillis());
        metrics.put("memory_used", Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory());
        metrics.put("memory_free", Runtime.getRuntime().freeMemory());
        metrics.put("memory_total", Runtime.getRuntime().totalMemory());
        metrics.put("memory_max", Runtime.getRuntime().maxMemory());

        return ResponseEntity.ok(metrics);
    }
}
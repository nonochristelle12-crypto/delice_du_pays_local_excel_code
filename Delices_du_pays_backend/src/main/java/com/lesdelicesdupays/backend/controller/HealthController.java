package com.lesdelicesdupays.backend.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Point de santé minimal exposé par l'API.
 * Utilisé par la stack Docker (smoke test nginx -> backend) et le healthcheck DDP-9.
 */
@RestController
public class HealthController {

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}

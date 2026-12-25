package com.assetmanagement.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class RootController {

    @GetMapping("/")
    public ResponseEntity<Map<String, Object>> root() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("service", "Military Asset Management System (AssetCommand) API");
        info.put("status", "UP");
        info.put("health", "/actuator/health");
        info.put("swaggerUi", "/swagger-ui.html");
        info.put("apiBase", "/api");
        return ResponseEntity.ok(info);
    }
}

package com.example.demo.controller;

import com.example.demo.security.JwtTokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/jwt")
@CrossOrigin(origins = "*")
public class JwtTokenController {

    @Autowired
    private JwtTokenService jwtTokenService;

    @Value("${jwt.expiration:3600}")
    private long jwtExpirationMs;

    /**
     * Génère un token JWT de test
     * @return Le token JWT généré
     */
    @PostMapping("/test")
    public ResponseEntity<Map<String, Object>> generateTestToken() {
        String token = jwtTokenService.generateTestToken();
        
        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        response.put("type", "Bearer");
        response.put("expires_in", jwtExpirationMs / 1000);
        response.put("user", "testuser");
        
        return ResponseEntity.ok(response);
    }

    /**
     * Génère un token JWT pour un utilisateur spécifique
     * @param username Le nom d'utilisateur
     * @return Le token JWT généré
     */
    @PostMapping("/user/{username}")
    public ResponseEntity<Map<String, Object>> generateUserToken(@PathVariable String username) {
        String token = jwtTokenService.generateTokenForUser(username);
        
        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        response.put("type", "Bearer");
        response.put("expires_in", jwtExpirationMs / 1000);
        response.put("user", username);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Génère un token JWT admin
     * @return Le token JWT admin généré
     */
    @PostMapping("/admin")
    public ResponseEntity<Map<String, Object>> generateAdminToken() {
        String token = jwtTokenService.generateAdminToken();
        
        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        response.put("type", "Bearer");
        response.put("expires_in", jwtExpirationMs / 1000);
        response.put("user", "admin");
        
        return ResponseEntity.ok(response);
    }
}
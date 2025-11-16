package com.example.demo.controller;

import com.example.demo.security.JwtTokenExtractor;
import com.example.demo.security.JwtTokenHasher;
import com.example.demo.security.JwtTokenService;
import com.example.demo.service.HomeService;
import com.example.demo.service.SpringSessionService;
import com.example.demo.entity.SessionContext;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "*")
@AllArgsConstructor
public class HomeController {

    private static final Logger logger = LoggerFactory.getLogger(HomeController.class);

    private final JwtTokenExtractor jwtTokenExtractor;

    private final HomeService homeService;

    /**
     * Récupère une session par son ID avec gestion améliorée des erreurs et performances
     */
    @GetMapping("/home")
    public ResponseEntity<String> getHome(HttpServletRequest request) {
        try {
            // Valider la requête entrante
            if (request == null) {
                logger.warn("Requête HTTP null reçue");
                return ResponseEntity.badRequest().body("Requête invalide");
            }

            // Extraire le token JWT de l'en-tête Authorization
            String token = this.jwtTokenExtractor.extractToken(request);
            String matriculeId = "User_".concat(String.valueOf(ThreadLocalRandom.current().nextInt(0, 100)));

            if (token != null && !token.trim().isEmpty()) {
                return this.homeService.processTokenRequest(token,matriculeId);
            }

            return ResponseEntity.ok("NULL");

        } catch (SecurityException e) {
            logger.warn("Erreur de sécurité lors du traitement de la requête home: {}", e.getMessage());
            return ResponseEntity.status(401).body("Non autorisé: token invalide");
        } catch (Exception e) {
            logger.error("Erreur lors du traitement de la requête home", e);
            return ResponseEntity.internalServerError().body("Erreur interne du serveur");
        }
    }
}

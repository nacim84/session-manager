package com.example.demo.service;

import com.example.demo.controller.SessionNotFoundException;
import com.example.demo.entity.SessionContext;
import com.example.demo.security.JwtTokenHasher;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;

@Service
public class HomeService {

    private static final Logger logger = LoggerFactory.getLogger(HomeService.class);

    private final SpringSessionService springSessionService;

    private final JwtTokenHasher jwtTokenHasher;

    public HomeService(SpringSessionService springSessionService, JwtTokenHasher jwtTokenHasher) {
        this.springSessionService = springSessionService;
        this.jwtTokenHasher = jwtTokenHasher;
    }

    /**
     * Traite une requête avec token JWT avec gestion améliorée des erreurs et performances
     */
    public ResponseEntity<String> processTokenRequest(String token, String matriculeId) {
        try {
            // Valider le token avant traitement
            if (token == null || token.trim().isEmpty()) {
                logger.warn("Token invalide: null ou vide");
                return ResponseEntity.badRequest().body("Token invalide");
            }

            // Générer le hash du token (opération coûteuse, donc en premier)
            String tokenHash;
            try {
                tokenHash = this.jwtTokenHasher.hashToken(token);
            } catch (Exception e) {
                logger.error("Erreur lors du hashage du token", e);
                return ResponseEntity.badRequest().body("Token JWT invalide pour le hashage");
            }

            // Tenter de mettre à jour la session existante
            try {

                this.springSessionService.updateLastAccessTime(tokenHash);

                // Récupérer le contexte de session pour afficher le nombre de connexions
                SessionContext sessionContext = this.springSessionService.getSessionContext(tokenHash);
                int connectionCount = (sessionContext != null) ? sessionContext.getNbrConnections() : 0;

                String successMessage = buildSuccessMessage(tokenHash, connectionCount);

                return ResponseEntity.ok(successMessage);



            } catch (SessionNotFoundException e) {
                logger.info("Session non trouvée, création d'une nouvelle session pour l'utilisateur: {}", matriculeId);
                return this.springSessionService.createNewSession(tokenHash, matriculeId);
            } catch (Exception e) {
                logger.error("Erreur lors de la mise à jour de la session pour l'utilisateur: {}", matriculeId, e);
                return ResponseEntity.internalServerError().body("Erreur lors de la mise à jour de la session");
            }
        } catch (Exception e) {
            logger.error("Erreur critique lors du traitement du token JWT", e);
            return ResponseEntity.internalServerError().body("Erreur interne du serveur");
        }
    }


    /**
     * Construit un message de succès formaté (optimisation de performance)
     */
    private String buildSuccessMessage(String tokenHash, int connectionCount) {
        // Utiliser StringBuilder pour de meilleures performances
        StringBuilder message = new StringBuilder();
        message.append(" Session JWT validée avec hash: ");
        message.append(tokenHash, 0, Math.min(16, tokenHash.length()));
        message.append("... Nombre de connexions: ");
        message.append(connectionCount);
        return message.toString();
    }

}

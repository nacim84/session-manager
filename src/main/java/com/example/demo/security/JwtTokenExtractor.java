package com.example.demo.security;

import org.springframework.stereotype.Component;
import jakarta.servlet.http.HttpServletRequest;

@Component
public class JwtTokenExtractor {
    
    /**
     * Extrait le token JWT de l'en-tête Authorization
     * @param request La requête HTTP
     * @return Le token JWT sans le préfixe "Bearer ", ou null si non trouvé
     */
    public String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7); // Supprime "Bearer "
        }
        return null;
    }
    
    /**
     * Vérifie si un token est présent dans l'en-tête Authorization
     * @param request La requête HTTP
     * @return true si un token est présent, false sinon
     */
//    public boolean hasToken(HttpServletRequest request) {
//        return extractToken(request) != null;
//    }
}
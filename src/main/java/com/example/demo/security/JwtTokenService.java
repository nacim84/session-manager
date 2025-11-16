package com.example.demo.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;

@Component
public class JwtTokenService {
    
    @Value("${jwt.secret:mySecretKey12345678901234567890123456789012345678901234567890}")
    private String jwtSecret;
    
    @Value("${jwt.expiration:3600}") // 1 heure par défaut
    private long jwtExpirationMs;
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes());
    }
    
    /**
     * Génère un token JWT pour un utilisateur
     * @param username Le nom d'utilisateur
     * @param roles Les rôles de l'utilisateur
     * @return Le token JWT généré
     */
    public String generateToken(String username, String... roles) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("roles", roles);
        claims.put("sub", username);
        claims.put("iat", Instant.now().getEpochSecond());
        
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(username)
                .setIssuedAt(Date.from(Instant.now()))
                .setExpiration(Date.from(Instant.now().plus(jwtExpirationMs, ChronoUnit.MILLIS)))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }
    
    /**
     * Génère un token JWT avec des claims personnalisés
     * @param username Le nom d'utilisateur
     * @param customClaims Claims personnalisés à ajouter
     * @return Le token JWT généré
     */
    public String generateTokenWithCustomClaims(String username, Map<String, Object> customClaims) {
        Map<String, Object> claims = new HashMap<>(customClaims);
        claims.put("sub", username);
        claims.put("iat", Instant.now().getEpochSecond());
        
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(username)
                .setIssuedAt(Date.from(Instant.now()))
                .setExpiration(Date.from(Instant.now().plus(jwtExpirationMs, ChronoUnit.MILLIS)))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }
    
    /**
     * Génère un token JWT avec un objet complexe comme claim
     * @param username Le nom d'utilisateur
     * @param claimName Le nom du claim pour l'objet
     * @param object L'objet à sérialiser et stocker dans le claim
     * @param <T> Le type de l'objet
     * @return Le token JWT généré
     */
    public <T> String generateTokenWithObject(String username, String claimName, T object) {
        try {
            Map<String, Object> claims = new HashMap<>();
            claims.put("sub", username);
            claims.put("iat", Instant.now().getEpochSecond());
            claims.put(claimName, objectMapper.writeValueAsString(object));
            
            return Jwts.builder()
                    .setClaims(claims)
                    .setSubject(username)
                    .setIssuedAt(Date.from(Instant.now()))
                    .setExpiration(Date.from(Instant.now().plus(jwtExpirationMs, ChronoUnit.MILLIS)))
                    .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                    .compact();
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la génération du token avec l'objet: " + claimName, e);
        }
    }
    
    /**
     * Génère un token JWT avec une liste d'objets comme claim
     * @param username Le nom d'utilisateur
     * @param claimName Le nom du claim pour la liste
     * @param objects La liste d'objets à sérialiser et stocker dans le claim
     * @param <T> Le type des objets
     * @return Le token JWT généré
     */
    public <T> String generateTokenWithList(String username, String claimName, List<T> objects) {
        try {
            Map<String, Object> claims = new HashMap<>();
            claims.put("sub", username);
            claims.put("iat", Instant.now().getEpochSecond());
            claims.put(claimName, objectMapper.writeValueAsString(objects));
            
            return Jwts.builder()
                    .setClaims(claims)
                    .setSubject(username)
                    .setIssuedAt(Date.from(Instant.now()))
                    .setExpiration(Date.from(Instant.now().plus(jwtExpirationMs, ChronoUnit.MILLIS)))
                    .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                    .compact();
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la génération du token avec la liste: " + claimName, e);
        }
    }
    
    /**
     * Génère un token JWT de test avec des valeurs par défaut
     * @return Le token JWT de test
     */
    public String generateTestToken() {
        return generateToken("testuser", "USER", "ADMIN");
    }
    
    /**
     * Génère un token JWT pour un utilisateur spécifique
     * @param username Le nom d'utilisateur
     * @return Le token JWT généré
     */
    public String generateTokenForUser(String username) {
        return generateToken(username, "USER");
    }
    
    /**
     * Génère un token JWT admin
     * @return Le token JWT admin
     */
    public String generateAdminToken() {
        return generateToken("admin", "ADMIN", "USER");
    }
    
    /**
     * Extrait le nom d'utilisateur d'un token JWT
     * @param token Le token JWT
     * @return Le nom d'utilisateur extrait
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }
    
    /**
     * Extrait la date d'expiration d'un token JWT
     * @param token Le token JWT
     * @return La date d'expiration
     */
    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }
    
    /**
     * Extrait un claim spécifique d'un token JWT
     * @param token Le token JWT
     * @param claimsResolver Le resolver pour extraire le claim
     * @return La valeur du claim
     */
    public <T> T extractClaim(String token, ClaimsResolver<T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.resolve(claims);
    }
    
    /**
     * Extrait tous les claims d'un token JWT
     * @param token Le token JWT
     * @return Les claims extraits
     */
    private Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
    
    /**
     * Vérifie si un token est expiré
     * @param token Le token JWT
     * @return true si le token est expiré, false sinon
     */
    private Boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }
    
    @FunctionalInterface
    public interface ClaimsResolver<T> {
        T resolve(Claims claims);
    }
    
    /**
     * Extrait un objet complexe depuis les claims du JWT
     * @param token Le token JWT
     * @param claimName Le nom du claim contenant l'objet
     * @param typeReference Le TypeReference pour désérialiser l'objet
     * @param <T> Le type de l'objet à désérialiser
     * @return L'objet désérialisé, ou null si le claim n'existe pas
     */
    public <T> T extractObject(String token, String claimName, TypeReference<T> typeReference) {
        try {
            Claims claims = extractAllClaims(token);
            String objectJson = claims.get(claimName, String.class);
            if (objectJson != null) {
                return objectMapper.readValue(objectJson, typeReference);
            }
            return null;
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de l'extraction de l'objet depuis le claim: " + claimName, e);
        }
    }
    
    /**
     * Extrait une liste d'objets depuis les claims du JWT
     * @param token Le token JWT
     * @param claimName Le nom du claim contenant la liste
     * @param elementTypeReference Le TypeReference pour désérialiser les éléments de la liste
     * @param <T> Le type des éléments de la liste
     * @return La liste désérialisée, ou une liste vide si le claim n'existe pas
     */
    public <T> List<T> extractList(String token, String claimName, TypeReference<List<T>> elementTypeReference) {
        try {
            Claims claims = extractAllClaims(token);
            String listJson = claims.get(claimName, String.class);
            if (listJson != null) {
                return objectMapper.readValue(listJson, elementTypeReference);
            }
            return new ArrayList<>();
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de l'extraction de la liste depuis le claim: " + claimName, e);
        }
    }
    
    /**
     * Extrait un objet depuis les claims du JWT en tant que JSON
     * @param token Le token JWT
     * @param claimName Le nom du claim contenant l'objet
     * @param targetClass La classe cible pour la désérialisation
     * @param <T> Le type de l'objet à désérialiser
     * @return L'objet désérialisé, ou null si le claim n'existe pas
     */
    public <T> T extractObject(String token, String claimName, Class<T> targetClass) {
        try {
            Claims claims = extractAllClaims(token);
            String objectJson = claims.get(claimName, String.class);
            if (objectJson != null) {
                return objectMapper.readValue(objectJson, targetClass);
            }
            return null;
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de l'extraction de l'objet depuis le claim: " + claimName, e);
        }
    }
    
    /**
     * Vérifie si un claim spécifique existe dans le token
     * @param token Le token JWT
     * @param claimName Le nom du claim à vérifier
     * @return true si le claim existe, false sinon
     */
    public boolean hasClaim(String token, String claimName) {
        try {
            Claims claims = extractAllClaims(token);
            return claims.get(claimName) != null;
        } catch (Exception e) {
            return false;
        }
    }
}
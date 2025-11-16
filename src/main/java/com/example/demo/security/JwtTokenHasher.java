package com.example.demo.security;

import org.springframework.stereotype.Component;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;

@Component
public class JwtTokenHasher {
    
    private static final String HASH_ALGORITHM = "SHA-256";
    
    /**
     * Génère un hash SHA-256 du token JWT
     * @param token Le token JWT original
     * @return Le hash du token en format hexadécimal
     */
    public String hashToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            throw new IllegalArgumentException("Le token ne peut pas être null ou vide");
        }
        
        try {
            MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);
            byte[] hashBytes = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            
            // Convertir le hash en format hexadécimal
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            
            // Tronquer le hash à 36 caractères pour correspondre à la contrainte de la base de données
            return hexString.substring(0, 36);
            
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Algorithme de hash non disponible: " + HASH_ALGORITHM, e);
        }
    }
    
    /**
     * Vérifie si un token correspond à un hash donné
     * @param token Le token JWT original
     * @param hash Le hash à comparer
     * @return true si le token correspond au hash, false sinon
     */
    public boolean verifyToken(String token, String hash) {
        if (token == null || hash == null) {
            return false;
        }
        String computedHash = hashToken(token);
        return computedHash.equals(hash);
    }
}
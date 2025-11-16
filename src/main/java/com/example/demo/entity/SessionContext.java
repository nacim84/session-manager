package com.example.demo.entity;

import lombok.Data;

/**
 * Représente le contexte d'une session avec le nombre de connexions
 */
@Data
public class SessionContext {
    
    /**
     * Nombre de connexions pour cette session
     */
    private int nbrConnections;
    
    /**
     * Constructeur par défaut
     */
    public SessionContext() {
        this.nbrConnections = 1; // Initialiser à 1 pour la première connexion
    }
    
    /**
     * Constructeur avec nombre de connexions spécifié
     * @param nbrConnections Nombre de connexions
     */
    public SessionContext(int nbrConnections) {
        this.nbrConnections = nbrConnections;
    }
    
    /**
     * Incrémente le compteur de connexions
     */
    public void incrementConnections() {
        this.nbrConnections++;
    }
    
    /**
     * Convertit l'objet en JSON pour le stockage
     * @return Représentation JSON de l'objet
     */
    public String toJson() {
        return String.format("{\"nbrConnections\":%d}", this.nbrConnections);
    }
    
    /**
     * Crée un SessionContext depuis une chaîne JSON
     * @param json Représentation JSON
     * @return SessionContext créé
     */
    public static SessionContext fromJson(String json) {
        if (json == null || json.trim().isEmpty()) {
            return new SessionContext();
        }
        
        try {
            // Simple parsing pour extraire nbrConnections
            if (json.contains("nbrConnections")) {
                String nbrConnectionsStr = json.substring(json.indexOf("nbrConnections") + 16);
                nbrConnectionsStr = nbrConnectionsStr.substring(0, nbrConnectionsStr.indexOf("}"));
                int nbrConnections = Integer.parseInt(nbrConnectionsStr.trim());
                return new SessionContext(nbrConnections);
            }
        } catch (Exception e) {
            // En cas d'erreur, retourner une nouvelle instance avec valeur par défaut
        }
        
        return new SessionContext();
    }
}
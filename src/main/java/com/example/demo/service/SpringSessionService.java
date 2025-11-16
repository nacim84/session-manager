package com.example.demo.service;

import com.example.demo.controller.SessionNotFoundException;
import com.example.demo.entity.SessionAttributesId;
import com.example.demo.entity.SpringSession;
import com.example.demo.entity.SessionAttributes;
import com.example.demo.entity.SessionContext;
import com.example.demo.repository.SpringSessionRepository;
import com.example.demo.repository.SessionAttributesRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@Transactional
public class SpringSessionService {

    private static final Logger logger = LoggerFactory.getLogger(SpringSessionService.class);

    @Autowired
    private SpringSessionRepository springSessionRepository;

    @Autowired
    private SessionAttributesRepository sessionAttributesRepository;

    /**
     * Crée une nouvelle session avec métadonnées JWT
     * avec validation et gestion améliorée des erreurs
     */
    public ResponseEntity<String> createNewSession(String tokenHash, String userName) {
        try {
            // Valider les paramètres d'entrée
            if (tokenHash == null || tokenHash.trim().isEmpty()) {
                logger.warn("Token hash invalide pour la création de session");
                return ResponseEntity.badRequest().body("Token hash invalide");
            }

            if (userName == null || userName.trim().isEmpty()) {
                logger.warn("Nom d'utilisateur invalide pour la création de session");
                return ResponseEntity.badRequest().body("Nom d'utilisateur invalide");
            }

            // Créer la session JWT
            try {
                this.createJwtSession(tokenHash, userName);
            } catch (Exception e) {
                logger.error("Erreur lors de la création de la session JWT pour l'utilisateur: {}", userName, e);
                return ResponseEntity.internalServerError().body("Erreur lors de la création de la session");
            }

            String successMessage = buildNewSessionSuccessMessage(userName, tokenHash);
            return ResponseEntity.ok(successMessage);
        } catch (Exception e) {
            logger.error("Erreur critique lors de la création d'une nouvelle session pour l'utilisateur: {}", userName, e);
            return ResponseEntity.internalServerError().body("Erreur interne du serveur");
        }
    }

    /**
     * Construit un message de succès pour la nouvelle session (optimisation de performance)
     */
    private String buildNewSessionSuccessMessage(String userName, String tokenHash) {
        StringBuilder message = new StringBuilder();
        message.append(" Nouvelle session JWT créée pour l'utilisateur: ");
        message.append(userName);
        message.append(" avec hash: ");
        message.append(tokenHash, 0, Math.min(16, tokenHash.length()));
        message.append("...");
        return message.toString();
    }
    
    /**
     * Met à jour le temps de dernière accès d'une session et incrémente le compteur de connexions
     */
    public void updateLastAccessTime(String sessionId) {

        Optional<SpringSession> sessionOpt = springSessionRepository.findBySessionId(sessionId);
        
        if (sessionOpt.isPresent()) {
            SpringSession session = sessionOpt.get();
            session.updateLastAccessTime();
            session.setExpiryFromMaxInactive();
            
            // Incrémenter le compteur de connexions dans session_context
            incrementConnectionCount(sessionId);
            
            this.springSessionRepository.save(session);
            return;
        }
        throw new SessionNotFoundException("Session non trouvée: " + sessionId);
    }
    
    /**
     * Crée une session JWT avec hash du token comme identifiant et initialise le session_context
     */
    public void createJwtSession(String tokenHash, String principalName) {
        // Vérifier si une session avec ce hash existe déjà
        Optional<SpringSession> existingSession = springSessionRepository.findBySessionId(tokenHash);
        if (existingSession.isPresent()) {
            // Mettre à jour la session existante
            SpringSession session = existingSession.get();
            session.setPrincipalName(principalName);
            session.updateLastAccessTime();

            // Initialiser ou mettre à jour le session_context
            initializeOrUpdateSessionContext(tokenHash);

            springSessionRepository.save(session);
            return;
        }
        
        // Créer une nouvelle session
        SpringSession session = new SpringSession();
        session.setSessionId(tokenHash); // Utiliser le hash du token comme sessionId
        session.setPrincipalName(principalName);
        session.setLastAccessTime(System.currentTimeMillis()); // Ensure lastAccessTime is set
        
        // Sauvegarder la session d'abord
        this.springSessionRepository.save(session);
        
        // Initialiser le session_context avec nbrConnections = 1
        initializeOrUpdateSessionContext(tokenHash);

    }
    
    /**
     * Initialise ou met à jour l'attribut session_context pour une session
     *
     * @param sessionId L'ID de la session
     */
    public void initializeOrUpdateSessionContext(String sessionId) {
        Optional<SpringSession> sessionOpt = springSessionRepository.findBySessionId(sessionId);
        if (sessionOpt.isEmpty()) {
            throw new SessionNotFoundException("Session non trouvée: " + sessionId);
        }
        
        SpringSession session = sessionOpt.get();
        String primaryId = session.getPrimaryId();
        
        // Créer un nouveau SessionContext avec nbrConnections = 1
        SessionContext sessionContext = new SessionContext();
        
        // Vérifier si l'attribut existe déjà
        Optional<SessionAttributes> existingAttr = sessionAttributesRepository
            .findByIdSessionPrimaryIdAndIdAttributeName(primaryId, "session_context");
        
        SessionAttributes sessionAttr;
        if (existingAttr.isPresent()) {
            // Mettre à l'attribut existant
            sessionAttr = existingAttr.get();
            sessionAttr.setAttributeBytes(sessionContext.toJson().getBytes());
        } else {
            // Créer un nouvel attribut
            sessionAttr = new SessionAttributes();
            SessionAttributesId attributeId = new SessionAttributesId();
            attributeId.setSessionPrimaryId(primaryId);
            attributeId.setAttributeName("session_context");
            sessionAttr.setId(attributeId);
            sessionAttr.setAttributeBytes(sessionContext.toJson().getBytes());
        }

        this.sessionAttributesRepository.save(sessionAttr);
    }
    
    /**
     * Incrémente le compteur de connexions pour une session
     *
     * @param sessionId L'ID de la session
     */
    public void incrementConnectionCount(String sessionId) {
        Optional<SpringSession> sessionOpt = springSessionRepository.findBySessionId(sessionId);
        if (sessionOpt.isEmpty()) {
            throw new SessionNotFoundException("Session non trouvée: " + sessionId);
        }
        
        SpringSession session = sessionOpt.get();
        String primaryId = session.getPrimaryId();
        
        // Récupérer l'attribut session_context existant
        Optional<SessionAttributes> sessionAttrOpt = sessionAttributesRepository
            .findByIdSessionPrimaryIdAndIdAttributeName(primaryId, "session_context");
        
        if (sessionAttrOpt.isEmpty()) {
            // Si l'attribut n'existe pas, l'initialiser
            initializeOrUpdateSessionContext(sessionId);
        }
        
        SessionAttributes sessionAttr = sessionAttrOpt.get();
        
        // Désérialiser le contexte existant
        SessionContext sessionContext = SessionContext.fromJson(new String(sessionAttr.getAttributeBytes()));
        
        // Incrémenter le compteur
        sessionContext.incrementConnections();
        
        // Mettre à jour l'attribut
        sessionAttr.setAttributeBytes(sessionContext.toJson().getBytes());

        this.sessionAttributesRepository.save(sessionAttr);
    }
    
    /**
     * Récupère le contexte d'une session
     * @param sessionId L'ID de la session
     * @return Le SessionContext, ou null si non trouvé
     */
    public SessionContext getSessionContext(String sessionId) {
        Optional<SpringSession> sessionOpt = springSessionRepository.findBySessionId(sessionId);
        if (sessionOpt.isEmpty()) {
            return null;
        }
        
        SpringSession session = sessionOpt.get();
        String primaryId = session.getPrimaryId();
        
        Optional<SessionAttributes> sessionAttrOpt = sessionAttributesRepository
            .findByIdSessionPrimaryIdAndIdAttributeName(primaryId, "session_context");
        
        if (sessionAttrOpt.isEmpty()) {
            return null;
        }
        
        SessionAttributes sessionAttr = sessionAttrOpt.get();
        return SessionContext.fromJson(new String(sessionAttr.getAttributeBytes()));
    }
}
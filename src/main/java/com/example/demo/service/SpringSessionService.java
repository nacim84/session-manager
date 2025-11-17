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
import java.util.Map;
import java.util.HashMap;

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
        return createNewSession(tokenHash, userName, null);
    }
    
    /**
     * Crée une nouvelle session avec métadonnées JWT et maxInactiveInterval personnalisé
     * avec validation et gestion améliorée des erreurs
     */
    public ResponseEntity<String> createNewSession(String tokenHash, String userName, Integer maxInactiveInterval) {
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

            // Valider maxInactiveInterval si fourni
            if (maxInactiveInterval != null && maxInactiveInterval <= 0) {
                logger.warn("maxInactiveInterval invalide: {}", maxInactiveInterval);
                return ResponseEntity.badRequest().body("maxInactiveInterval doit être un entier positif");
            }

            // Créer la session JWT
            try {
                this.createJwtSession(tokenHash, userName, maxInactiveInterval);
            } catch (Exception e) {
                logger.error("Erreur lors de la création de la session JWT pour l'utilisateur: {}", userName, e);
                return ResponseEntity.internalServerError().body("Erreur lors de la création de la session");
            }

            String successMessage = buildNewSessionSuccessMessage(userName, tokenHash, maxInactiveInterval);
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
        return buildNewSessionSuccessMessage(userName, tokenHash, null);
    }
    
    /**
     * Construit un message de succès pour la nouvelle session avec maxInactiveInterval (optimisation de performance)
     */
    private String buildNewSessionSuccessMessage(String userName, String tokenHash, Integer maxInactiveInterval) {
        StringBuilder message = new StringBuilder();
        message.append(" Nouvelle session JWT créée pour l'utilisateur: ");
        message.append(userName);
        message.append(" avec hash: ");
        message.append(tokenHash, 0, Math.min(16, tokenHash.length()));
        message.append("...");
        
        if (maxInactiveInterval != null) {
            message.append(" Timeout: ");
            message.append(maxInactiveInterval);
            message.append(" secondes");
        }
        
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
     * Met à jour le temps de dernière accès d'une session, incrémente le compteur de connexions
     * et met à jour le maxInactiveInterval si fourni
     */
    public void updateLastAccessTime(String sessionId, Integer maxInactiveInterval) {
        Optional<SpringSession> sessionOpt = springSessionRepository.findBySessionId(sessionId);
        
        if (sessionOpt.isPresent()) {
            SpringSession session = sessionOpt.get();
            
            // Mettre à jour le maxInactiveInterval si fourni
            if (maxInactiveInterval != null && maxInactiveInterval > 0) {
                session.setMaxInactiveInterval(maxInactiveInterval);
            }
            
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
        createJwtSession(tokenHash, principalName, null);
    }
    
    /**
     * Crée une session JWT avec hash du token comme identifiant et initialise le session_context
     * avec un maxInactiveInterval personnalisé
     */
    public void createJwtSession(String tokenHash, String principalName, Integer maxInactiveInterval) {
        // Vérifier si une session avec ce hash existe déjà
        Optional<SpringSession> existingSession = springSessionRepository.findBySessionId(tokenHash);
        if (existingSession.isPresent()) {
            // Mettre à jour la session existante
            SpringSession session = existingSession.get();
            session.setPrincipalName(principalName);
            
            // Appliquer le maxInactiveInterval si fourni
            if (maxInactiveInterval != null && maxInactiveInterval > 0) {
                session.setMaxInactiveInterval(maxInactiveInterval);
            }
            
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
        
        // Appliquer le maxInactiveInterval si fourni, sinon utiliser la valeur par défaut
        if (maxInactiveInterval != null && maxInactiveInterval > 0) {
            session.setMaxInactiveInterval(maxInactiveInterval);
        }
        
        session.setLastAccessTime(System.currentTimeMillis()); // Ensure lastAccessTime is set
        session.setExpiryFromMaxInactive(); // Calculer l'expiryTime basé sur maxInactiveInterval
        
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
    
    /**
     * Met à jour le maxInactiveInterval pour une session et recalcule l'expiryTime
     *
     * @param sessionId L'ID de la session
     * @param maxInactiveInterval Le nouvel intervalle d'inactivité en secondes
     * @return ResponseEntity avec le résultat de l'opération
     */
    public ResponseEntity<String> updateMaxInactiveInterval(String sessionId, Integer maxInactiveInterval) {
        try {
            if (maxInactiveInterval == null || maxInactiveInterval <= 0) {
                logger.warn("maxInactiveInterval invalide: {}", maxInactiveInterval);
                return ResponseEntity.badRequest().body("maxInactiveInterval doit être un entier positif");
            }

            Optional<SpringSession> sessionOpt = springSessionRepository.findBySessionId(sessionId);
            if (sessionOpt.isEmpty()) {
                logger.warn("Session non trouvée pour la mise à jour maxInactiveInterval: {}", sessionId);
                return ResponseEntity.badRequest().body("Session non trouvée");
            }

            SpringSession session = sessionOpt.get();
            session.setMaxInactiveInterval(maxInactiveInterval);
            session.updateLastAccessTime(); // Met à jour le lastAccessTime et recalcule expiryTime
            
            springSessionRepository.save(session);
            
            logger.info("maxInactiveInterval mis à jour pour la session {}: {} secondes", sessionId, maxInactiveInterval);
            return ResponseEntity.ok("maxInactiveInterval mis à jour avec succès: " + maxInactiveInterval + " secondes");
            
        } catch (Exception e) {
            logger.error("Erreur lors de la mise à jour de maxInactiveInterval pour la session: {}", sessionId, e);
            return ResponseEntity.internalServerError().body("Erreur lors de la mise à jour de maxInactiveInterval");
        }
    }
    
    /**
     * Met à jour manuellement l'expiryTime pour une session
     *
     * @param sessionId L'ID de la session
     * @param expiryTime Le nouvel expiryTime en millisecondes
     * @return ResponseEntity avec le résultat de l'opération
     */
    public ResponseEntity<String> updateExpiryTime(String sessionId, Long expiryTime) {
        try {
            if (expiryTime == null || expiryTime <= 0) {
                logger.warn("expiryTime invalide: {}", expiryTime);
                return ResponseEntity.badRequest().body("expiryTime doit être un entier positif");
            }

            Optional<SpringSession> sessionOpt = springSessionRepository.findBySessionId(sessionId);
            if (sessionOpt.isEmpty()) {
                logger.warn("Session non trouvée pour la mise à jour expiryTime: {}", sessionId);
                return ResponseEntity.badRequest().body("Session non trouvée");
            }

            SpringSession session = sessionOpt.get();
            session.setExpiryTime(expiryTime);
            
            springSessionRepository.save(session);
            
            logger.info("expiryTime mis à jour pour la session {}: {}", sessionId, expiryTime);
            return ResponseEntity.ok("expiryTime mis à jour avec succès: " + expiryTime);
            
        } catch (Exception e) {
            logger.error("Erreur lors de la mise à jour de expiryTime pour la session: {}", sessionId, e);
            return ResponseEntity.internalServerError().body("Erreur lors de la mise à jour de expiryTime");
        }
    }
    
    /**
     * Récupère les informations de timeout d'une session
     *
     * @param sessionId L'ID de la session
     * @return ResponseEntity avec les informations de timeout
     */
    public ResponseEntity<Map<String, Object>> getSessionTimeoutInfo(String sessionId) {
        try {
            Optional<SpringSession> sessionOpt = springSessionRepository.findBySessionId(sessionId);
            if (sessionOpt.isEmpty()) {
                logger.warn("Session non trouvée pour les informations de timeout: {}", sessionId);
                return ResponseEntity.badRequest().body(null);
            }

            SpringSession session = sessionOpt.get();
            Map<String, Object> timeoutInfo = new HashMap<>();
            timeoutInfo.put("sessionId", sessionId);
            timeoutInfo.put("maxInactiveInterval", session.getMaxInactiveInterval());
            timeoutInfo.put("expiryTime", session.getExpiryTime());
            timeoutInfo.put("lastAccessTime", session.getLastAccessTime());
            timeoutInfo.put("currentTime", System.currentTimeMillis());
            timeoutInfo.put("isExpired", session.getExpiryTime() < System.currentTimeMillis());
            
            return ResponseEntity.ok(timeoutInfo);
            
        } catch (Exception e) {
            logger.error("Erreur lors de la récupération des informations de timeout pour la session: {}", sessionId, e);
            return ResponseEntity.internalServerError().body(null);
        }
    }
}
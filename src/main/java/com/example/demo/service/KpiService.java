package com.example.demo.service;

import com.example.demo.entity.SessionContext;
import com.example.demo.entity.SpringSession;
import com.example.demo.repository.SpringSessionRepository;
import com.example.demo.repository.SessionAttributesRepository;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service pour le calcul des KPIs des sessions utilisateurs
 */
@Service
@AllArgsConstructor
public class KpiService {

    private static final Logger logger = LoggerFactory.getLogger(KpiService.class);

    private final SpringSessionRepository springSessionRepository;
    private final SessionAttributesRepository sessionAttributesRepository;

    /**
     * Récupère le nombre de sessions actives
     * Une session est considérée comme active si son expiry_time est dans le futur
     */
    public long getActiveSessionsCount() {
        try {
            long currentTime = System.currentTimeMillis();
            long count = springSessionRepository.countByExpiryTimeGreaterThan(currentTime);
            logger.debug("Nombre de sessions actives trouvées: {}", count);
            return count;
        } catch (Exception e) {
            logger.error("Erreur lors du calcul du nombre de sessions actives", e);
            throw new RuntimeException("Erreur lors du calcul du nombre de sessions actives", e);
        }
    }

    /**
     * Récupère le nombre de sessions créées entre deux dates
     */
    public long getSessionsCountByDateRange(Instant startDateTime, Instant endDateTime) {
        try {
            long count = springSessionRepository.countByCreationTimeBetween(
                startDateTime.toEpochMilli(), 
                endDateTime.toEpochMilli()
            );
            logger.debug("Nombre de sessions entre {} et {}: {}", startDateTime, endDateTime, count);
            return count;
        } catch (Exception e) {
            logger.error("Erreur lors du calcul du nombre de sessions entre {} et {}", startDateTime, endDateTime, e);
            throw new RuntimeException("Erreur lors du calcul du nombre de sessions", e);
        }
    }

    /**
     * Récupère des KPIs détaillées sur les sessions
     */
    public Map<String, Object> getDetailedSessionKpis(Instant startDateTime, Instant endDateTime) {
        try {
            Map<String, Object> kpis = new HashMap<>();
            
            // Nombre total de sessions dans la période
            long totalSessions = (startDateTime != null && endDateTime != null) 
                ? getSessionsCountByDateRange(startDateTime, endDateTime)
                : springSessionRepository.count();
            kpis.put("totalSessions", totalSessions);
            
            // Nombre de sessions actives
            long activeSessions = getActiveSessionsCount();
            kpis.put("activeSessions", activeSessions);
            
            // Taux d'activité
            double activityRate = totalSessions > 0 ? (double) activeSessions / totalSessions * 100 : 0;
            kpis.put("activityRate", String.format("%.2f%%", activityRate));
            
            // Statistiques sur les temps d'accès
            Map<String, Object> accessStats = getAccessTimeStats(startDateTime, endDateTime);
            kpis.put("accessTimeStats", accessStats);
            
            // Top utilisateurs par nombre de sessions
            List<Map<String, Object>> topUsers = getTopUsersBySessionCount(startDateTime, endDateTime);
            kpis.put("topUsers", topUsers);
            
            logger.debug("KPIs détaillées calculées: {}", kpis);
            return kpis;
        } catch (Exception e) {
            logger.error("Erreur lors du calcul des KPIs détaillées", e);
            throw new RuntimeException("Erreur lors du calcul des KPIs détaillées", e);
        }
    }

    /**
     * Récupère les statistiques d'utilisation par utilisateur
     */
    public Map<String, Object> getUserStats(Instant startDateTime, Instant endDateTime) {
        try {
            Map<String, Object> userStats = new HashMap<>();
            
            // Récupérer toutes les sessions avec les informations utilisateur
            List<SpringSession> sessions = (startDateTime != null && endDateTime != null)
                ? springSessionRepository.findByCreationTimeBetween(
                    startDateTime.toEpochMilli(), 
                    endDateTime.toEpochMilli())
                : springSessionRepository.findAll();
            
            // Grouper par utilisateur
            Map<String, List<SpringSession>> sessionsByUser = sessions.stream()
                .filter(session -> session.getPrincipalName() != null)
                .collect(Collectors.groupingBy(SpringSession::getPrincipalName));
            
            // Calculer les statistiques par utilisateur
            List<Map<String, Object>> userStatsList = new ArrayList<>();
            long totalConnections = 0;
            long uniqueUsers = sessionsByUser.size();
            
            for (Map.Entry<String, List<SpringSession>> entry : sessionsByUser.entrySet()) {
                String userName = entry.getKey();
                List<SpringSession> userSessions = entry.getValue();
                
                Map<String, Object> singleUserStats = new HashMap<>();
                singleUserStats.put("userName", userName);
                singleUserStats.put("sessionCount", userSessions.size());
                
                // Calculer le nombre total de connexions pour cet utilisateur
                long totalUserConnections = userSessions.stream()
                    .mapToLong(this::getUserConnectionCount)
                    .sum();
                singleUserStats.put("totalConnections", totalUserConnections);
                
                // Calculer la durée moyenne de session
                double avgSessionDuration = calculateAverageSessionDuration(userSessions);
                singleUserStats.put("averageSessionDurationMinutes", String.format("%.2f", avgSessionDuration));
                
                userStatsList.add(singleUserStats);
                totalConnections += totalUserConnections;
            }
            
            // Trier par nombre de sessions décroissant
            userStatsList.sort((a, b) -> ((Long) b.get("sessionCount")).compareTo((Long) a.get("sessionCount")));
            
            userStats.put("totalUsers", uniqueUsers);
            userStats.put("totalConnections", totalConnections);
            userStats.put("averageConnectionsPerUser", uniqueUsers > 0 ? (double) totalConnections / uniqueUsers : 0);
            userStats.put("userStats", userStatsList);
            
            logger.debug("Statistiques utilisateur calculées: {}", userStats);
            return userStats;
        } catch (Exception e) {
            logger.error("Erreur lors du calcul des statistiques utilisateur", e);
            throw new RuntimeException("Erreur lors du calcul des statistiques utilisateur", e);
        }
    }

    /**
     * Récupère les statistiques sur les temps d'accès
     */
    private Map<String, Object> getAccessTimeStats(Instant startDateTime, Instant endDateTime) {
        try {
            List<SpringSession> sessions = (startDateTime != null && endDateTime != null)
                ? springSessionRepository.findByCreationTimeBetween(
                    startDateTime.toEpochMilli(), 
                    endDateTime.toEpochMilli())
                : springSessionRepository.findAll();
            
            if (sessions.isEmpty()) {
                return Map.of("message", "Aucune session trouvée pour les statistiques d'accès");
            }
            
            // Calculer les statistiques
            long minCreationTime = sessions.stream().mapToLong(SpringSession::getCreationTime).min().orElse(0);
            long maxCreationTime = sessions.stream().mapToLong(SpringSession::getCreationTime).max().orElse(0);
            long minLastAccessTime = sessions.stream().mapToLong(SpringSession::getLastAccessTime).min().orElse(0);
            long maxLastAccessTime = sessions.stream().mapToLong(SpringSession::getLastAccessTime).max().orElse(0);
            
            Map<String, Object> stats = new HashMap<>();
            stats.put("oldestSession", new Date(minCreationTime));
            stats.put("newestSession", new Date(maxCreationTime));
            stats.put("lastAccessOldest", new Date(minLastAccessTime));
            stats.put("lastAccessNewest", new Date(maxLastAccessTime));
            
            return stats;
        } catch (Exception e) {
            logger.error("Erreur lors du calcul des statistiques d'accès", e);
            return Map.of("error", "Erreur lors du calcul des statistiques d'accès");
        }
    }

    /**
     * Récupère les top utilisateurs par nombre de sessions
     */
    private List<Map<String, Object>> getTopUsersBySessionCount(Instant startDateTime, Instant endDateTime) {
        try {
            List<SpringSession> sessions = (startDateTime != null && endDateTime != null)
                ? springSessionRepository.findByCreationTimeBetween(
                    startDateTime.toEpochMilli(), 
                    endDateTime.toEpochMilli())
                : springSessionRepository.findAll();
            
            return sessions.stream()
                .filter(session -> session.getPrincipalName() != null)
                .collect(Collectors.groupingBy(SpringSession::getPrincipalName))
                .entrySet().stream()
                .map(entry -> {
                    Map<String, Object> userStat = new HashMap<>();
                    userStat.put("userName", entry.getKey());
                    userStat.put("sessionCount", (long) entry.getValue().size());
                    return userStat;
                })
                .sorted((a, b) -> ((Long) b.get("sessionCount")).compareTo((Long) a.get("sessionCount")))
                .limit(10) // Top 10
                .collect(Collectors.toList());
        } catch (Exception e) {
            logger.error("Erreur lors de la récupération des top utilisateurs", e);
            return new ArrayList<>();
        }
    }

    /**
     * Récupère le nombre de connexions pour un utilisateur
     */
    private long getUserConnectionCount(SpringSession session) {
        try {
            SessionContext sessionContext = getSessionContext(session.getPrimaryId());
            return sessionContext != null ? sessionContext.getNbrConnections() : 1;
        } catch (Exception e) {
            logger.warn("Impossible de récupérer le contexte de la session {}: {}", session.getSessionId(), e.getMessage());
            return 1;
        }
    }

    /**
     * Calcule la durée moyenne de session en minutes
     */
    private double calculateAverageSessionDuration(List<SpringSession> sessions) {
        if (sessions.isEmpty()) return 0;
        
        long totalDuration = sessions.stream()
            .mapToLong(session -> {
                long duration = session.getLastAccessTime() - session.getCreationTime();
                return duration > 0 ? duration : 0;
            })
            .sum();
        
        return (double) totalDuration / sessions.size() / (1000 * 60); // Convertir en minutes
    }

    /**
     * Récupère le contexte d'une session
     */
    private SessionContext getSessionContext(String primaryId) {
        try {
            return sessionAttributesRepository
                .findByIdSessionPrimaryIdAndIdAttributeName(primaryId, "session_context")
                .map(attr -> SessionContext.fromJson(new String(attr.getAttributeBytes())))
                .orElse(null);
        } catch (Exception e) {
            logger.warn("Erreur lors de la récupération du contexte de la session {}", primaryId, e);
            return null;
        }
    }
}
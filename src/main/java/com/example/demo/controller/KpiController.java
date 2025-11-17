package com.example.demo.controller;

import com.example.demo.service.KpiService;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Controller pour les KPIs des sessions utilisateurs
 */
@RestController
@RequestMapping("/api/v1/kpi")
@CrossOrigin(origins = "*")
@AllArgsConstructor
public class KpiController {

    private static final Logger logger = LoggerFactory.getLogger(KpiController.class);
    
    private final KpiService kpiService;

    /**
     * Récupère le nombre de sessions actives
     */
    @GetMapping("/sessions/active")
    public ResponseEntity<Long> getActiveSessionsCount() {
        try {
            long count = kpiService.getActiveSessionsCount();
            logger.info("Récupération du nombre de sessions actives: {}", count);
            return ResponseEntity.ok(count);
        } catch (Exception e) {
            logger.error("Erreur lors de la récupération du nombre de sessions actives", e);
            return ResponseEntity.internalServerError().body(-1L);
        }
    }

    /**
     * Récupère le nombre de sessions créées entre deux dates
     */
    @GetMapping("/sessions/count")
    public ResponseEntity<Long> getSessionsCountByDateRange(
            @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        
        try {
            Instant startDateTime = Instant.from(startDate.atStartOfDay());
            Instant endDateTime = Instant.from(endDate.atTime(23, 59, 59));
            
            long count = kpiService.getSessionsCountByDateRange(startDateTime, endDateTime);
            logger.info("Nombre de sessions entre {} et {}: {}", startDate, endDate, count);
            return ResponseEntity.ok(count);
        } catch (Exception e) {
            logger.error("Erreur lors de la récupération du nombre de sessions entre {} et {}", startDate, endDate, e);
            return ResponseEntity.internalServerError().body(-1L);
        }
    }

    /**
     * Récupère des KPIs détaillées sur les sessions
     */
    @GetMapping("/sessions/detailed")
    public ResponseEntity<Map<String, Object>> getDetailedSessionKpis(
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        
        try {
            Instant startDateTime = (startDate != null) ? Instant.from(startDate.atStartOfDay()) : null;
            Instant endDateTime = (endDate != null) ? Instant.from(endDate.atTime(23, 59, 59)) : null;
            
            Map<String, Object> kpis = kpiService.getDetailedSessionKpis(startDateTime, endDateTime);
            logger.info("Récupération des KPIs détaillées des sessions");
            return ResponseEntity.ok(kpis);
        } catch (Exception e) {
            logger.error("Erreur lors de la récupération des KPIs détaillées des sessions", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Récupère les statistiques d'utilisation par utilisateur
     */
    @GetMapping("/users/stats")
    public ResponseEntity<Map<String, Object>> getUserStats(
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        
        try {
            Instant startDateTime = (startDate != null) ? Instant.from(startDate.atStartOfDay()) : null;
            Instant endDateTime = (endDate != null) ? Instant.from(endDate.atTime(23, 59, 59)) : null;
            
            Map<String, Object> userStats = kpiService.getUserStats(startDateTime, endDateTime);
            logger.info("Récupération des statistiques utilisateur");
            return ResponseEntity.ok(userStats);
        } catch (Exception e) {
            logger.error("Erreur lors de la récupération des statistiques utilisateur", e);
            return ResponseEntity.internalServerError().build();
        }
    }
}
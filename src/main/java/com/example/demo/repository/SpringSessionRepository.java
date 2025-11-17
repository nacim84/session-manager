package com.example.demo.repository;

import com.example.demo.entity.SpringSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SpringSessionRepository extends JpaRepository<SpringSession, String> {
    
    Optional<SpringSession> findBySessionId(String sessionId);

    /**
     * Compte les sessions actives (expiry_time > currentTime)
     */
    long countByExpiryTimeGreaterThan(Long currentTime);

    /**
     * Trouve les sessions créées entre deux timestamps
     */
    List<SpringSession> findByCreationTimeBetween(Long startTime, Long endTime);

    /**
     * Compte les sessions créées entre deux timestamps
     */
    long countByCreationTimeBetween(Long startTime, Long endTime);

    /**
     * Trouve les sessions expirées (expiry_time < currentTime)
     */
    List<SpringSession> findByExpiryTimeLessThan(Long currentTime);

    /**
     * Supprime une session par son sessionId
     */
    void deleteBySessionId(String sessionId);
}
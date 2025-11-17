package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "SPRING_SESSION")
public class SpringSession {

    // Getters et Setters
    @Id
    @Column(name = "PRIMARY_ID", length = 36, nullable = false)
    private String primaryId;
    
    @Column(name = "SESSION_ID", unique = true, nullable = false, length = 36)
    private String sessionId;
    
    @Column(name = "CREATION_TIME", nullable = false)
    private Long creationTime;
    
    @Column(name = "LAST_ACCESS_TIME", nullable = false)
    private Long lastAccessTime;
    
    @Column(name = "MAX_INACTIVE_INTERVAL", nullable = false)
    private Integer maxInactiveInterval = 1800; // Default 30 minutes
    
    @Column(name = "EXPIRY_TIME", nullable = false)
    private Long expiryTime = 0L;
    
    @Column(name = "PRINCIPAL_NAME", length = 100)
    private String principalName;

    @PrePersist
    @PreUpdate
    protected void onCreateOrUpdate() {
        if (primaryId == null) {
            primaryId = UUID.randomUUID().toString();
        }
        if (creationTime == null) {
            creationTime = System.currentTimeMillis();
        }
        // Always update last access time on any modification
        lastAccessTime = System.currentTimeMillis();
        
        // Valider maxInactiveInterval
        if (maxInactiveInterval == null || maxInactiveInterval <= 0) {
            maxInactiveInterval = 1800; // Valeur par défaut de 30 minutes
        }
        
        // S'assurer que expiryTime est valide
        if (expiryTime == null || expiryTime <= 0) {
            setExpiryFromMaxInactive();
        }
    }

    public void updateLastAccessTime() {
        this.lastAccessTime = System.currentTimeMillis();
        // Update expiry time when last access time changes
        this.expiryTime = this.lastAccessTime + (this.maxInactiveInterval * 1000L);
    }

    public void setExpiryFromMaxInactive() {
        if (this.lastAccessTime == null) {
            this.lastAccessTime = System.currentTimeMillis();
        }
        this.expiryTime = this.lastAccessTime + (this.maxInactiveInterval * 1000L);
    }
}
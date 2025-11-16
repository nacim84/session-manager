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
    
    @Column(name = "MAX_INACTIVE_INTERVAL", nullable = false, columnDefinition = "INT DEFAULT 0")
    private Integer maxInactiveInterval = 0;
    
    @Column(name = "EXPIRY_TIME", nullable = false, columnDefinition = "BIGINT DEFAULT 0")
    private Long expiryTime = 0L;
    
    @Column(name = "PRINCIPAL_NAME", length = 100)
    private String principalName;

    @PrePersist
    protected void onCreate() {
        if (primaryId == null) {
            primaryId = UUID.randomUUID().toString();
        }
        if (creationTime == null) {
            creationTime = System.currentTimeMillis();
        }
    }

    public void updateLastAccessTime() {
        this.lastAccessTime = System.currentTimeMillis();
    }

    public void setExpiryFromMaxInactive() {
        if (this.lastAccessTime == null) {
            this.lastAccessTime = System.currentTimeMillis();
        }
        this.expiryTime = this.lastAccessTime + (this.maxInactiveInterval * 1000L);
    }
}
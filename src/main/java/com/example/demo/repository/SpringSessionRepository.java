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

//    List<SpringSession> findByExpiryTimeLessThan(Long currentTime);
//
//    void deleteBySessionId(String sessionId);
}
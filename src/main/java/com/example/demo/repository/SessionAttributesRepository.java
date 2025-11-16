package com.example.demo.repository;

import com.example.demo.entity.SessionAttributes;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SessionAttributesRepository extends JpaRepository<SessionAttributes, String> {
    
    List<SessionAttributes> findByIdSessionPrimaryId(String sessionPrimaryId);
    
    Optional<SessionAttributes> findByIdSessionPrimaryIdAndIdAttributeName(String sessionPrimaryId, String attributeName);
    
    void deleteByIdSessionPrimaryId(String sessionPrimaryId);

    @Query("SELECT COUNT(a) > 0 FROM SessionAttributes a WHERE a.id.sessionPrimaryId = :sessionPrimaryId AND a.id.attributeName = :attributeName")
    boolean existsBySessionPrimaryIdAndAttributeName(@Param("sessionPrimaryId") String sessionPrimaryId, @Param("attributeName") String attributeName);
}
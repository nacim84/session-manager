package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "SPRING_SESSION_ATTRIBUTES")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SessionAttributes {

    @EmbeddedId
    private SessionAttributesId id;
    
    @Column(name = "ATTRIBUTE_BYTES", columnDefinition = "BYTEA", nullable = false)
    private byte[] attributeBytes;

}
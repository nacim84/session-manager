package com.example.demo.entity;

import jakarta.persistence.Embeddable;
import lombok.*;
import java.io.Serializable;

@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class SessionAttributesId implements Serializable {
    
    private String sessionPrimaryId;
    private String attributeName;
}
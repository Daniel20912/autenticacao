package com.danieloliveira.autenticacao.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    private String description;
    private String status;
    private String userId;

    @PrePersist
    public void prePersist() {
        LocalDateTime createdAt = LocalDateTime.now();
    }

    @PreUpdate
    public void preUpdate() {
        LocalDateTime updatedAt = LocalDateTime.now();
    }
}

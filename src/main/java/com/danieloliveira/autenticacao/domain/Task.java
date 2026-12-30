package com.danieloliveira.autenticacao.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Setter
@Getter
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    private String description;

    @Enumerated(EnumType.STRING)
    private TaskStatus status;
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

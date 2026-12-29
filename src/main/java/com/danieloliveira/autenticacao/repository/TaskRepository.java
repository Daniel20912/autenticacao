package com.danieloliveira.autenticacao.repository;

import com.danieloliveira.autenticacao.domain.Task;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    Page<Task>  findByUserId(String userId, Pageable pageable);

    Optional<Task> findByIdAndUserId(Long id, String userId);

    void deleteByIdAndUserId(Long id, String tokenSubject);
}

package com.danieloliveira.autenticacao.repository;

import com.danieloliveira.autenticacao.domain.Task;
import com.danieloliveira.autenticacao.domain.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    Page<Task> findByUserId(String userId, Pageable pageable);

    Optional<Task> findByIdAndUserId(Long id, String userId);

    int deleteByIdAndUserId(Long id, String tokenSubject);

    Page<Task> findByStatus(TaskStatus taskStatus, Pageable pageable);

    Page<Task> findByUserIdAndStatus(String userId, TaskStatus taskStatus, Pageable pageable);

    Page<Task> findByTitleContainingIgnoreCase(String title, Pageable pageable);

    Page<Task> findByUserIdAndTitleContainingIgnoreCase(String userId, String title, Pageable pageable);

    Page<Task> findByStatusAndTitleContainingIgnoreCase(TaskStatus taskStatus, String title, Pageable pageable);

    Page<Task> findByUserIdAndStatusAndTitleContainingIgnoreCase(
            String userId, TaskStatus taskStatus, String title, Pageable pageable);
}

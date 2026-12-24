package com.danieloliveira.autenticacao.controller;

import com.danieloliveira.autenticacao.dto.TaskDto;
import com.danieloliveira.autenticacao.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @PostMapping("/tasks")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'USER')")
    public ResponseEntity<TaskDto> createTask(@RequestBody TaskDto taskRequestDto, @AuthenticationPrincipal Jwt jwt) {
        String tokenSubject = jwt.getSubject(); // pega o subject do token JWT

        return ResponseEntity.ok(taskService.createTask(taskRequestDto, tokenSubject));
    }

    @GetMapping("/tasks")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'USER')")
    public ResponseEntity<List<TaskDto>> manager(@AuthenticationPrincipal Jwt jwt, Authentication authentication) {
        String tokenSubject = jwt.getSubject();

        String role = authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority().replaceFirst("^ROLE_", ""))
                .collect(Collectors.joining(","));

        List<TaskDto> tasks = taskService.getAllTasks(tokenSubject, role);
        return ResponseEntity.ok(tasks);
    }

    @GetMapping("/tasks/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MANAGER')")
    // só vai poder chamar se no token da requisição tiver essas duas roles
    public ResponseEntity<TaskDto> user(@AuthenticationPrincipal Jwt jwt, Authentication authentication, @PathVariable Long id) {
        String tokenSubject = jwt.getSubject();

        String role = authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority().replaceFirst("^ROLE_", ""))
                .collect(Collectors.joining(","));

        TaskDto taskDto = taskService.getTaskById(tokenSubject, role, id);
        return ResponseEntity.ok(taskDto);
    }

    @PutMapping("/tasks/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MANAGER')")
    public ResponseEntity<TaskDto> updateTask(@AuthenticationPrincipal Jwt jwt, Authentication authentication, @PathVariable Long id, @RequestBody TaskDto taskRequestDto) {
        String tokenSubject = jwt.getSubject();

        String role = authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority().replaceFirst("^ROLE_", ""))
                .collect(Collectors.joining(","));

        TaskDto taskDto = taskService.updateTask(tokenSubject, role, id, taskRequestDto);
        return ResponseEntity.ok(taskDto);
    }

    @DeleteMapping("/tasks/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER', 'MANAGER')")
    public ResponseEntity<TaskDto> deleteTask(@AuthenticationPrincipal Jwt jwt, Authentication authentication, @PathVariable Long id) {
        String tokenSubject = jwt.getSubject();

        String role = authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority().replaceFirst("^ROLE_", ""))
                .collect(Collectors.joining(","));

        TaskDto taskDto = taskService.deleteTask(tokenSubject, role, id);
        return ResponseEntity.ok(taskDto);
    }
}

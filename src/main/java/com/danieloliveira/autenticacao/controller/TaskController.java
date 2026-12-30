package com.danieloliveira.autenticacao.controller;

import com.danieloliveira.autenticacao.domain.TaskStatus;
import com.danieloliveira.autenticacao.dto.TaskDto;
import com.danieloliveira.autenticacao.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequiredArgsConstructor
public class TaskController {

    private static final List<String> ROLE_PRIORITY =
            List.of("ROLE_ADMIN", "ROLE_MANAGER", "ROLE_USER");

    private final TaskService taskService;

    @PostMapping("/tasks")
    public ResponseEntity<TaskDto> createTask(
            @Valid @RequestBody TaskDto taskRequestDto,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {
        String tokenSubject = jwt.getSubject(); // pega o subject do token JWT

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(taskService.createTask(taskRequestDto, tokenSubject, getRole(authentication)));
    }

    @GetMapping("/tasks")
    public ResponseEntity<Page<TaskDto>> getAllTasks(
            @AuthenticationPrincipal Jwt jwt, Authentication authentication,
            @PageableDefault(sort = "id") Pageable pageable,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) String title) {
        String tokenSubject = jwt.getSubject();
        String role = getRole(authentication);
        Page<TaskDto> tasks = taskService.getAllTasks(tokenSubject, role, pageable, status, title);
        return ResponseEntity.ok(tasks);
    }

    @GetMapping("/tasks/{id}")
    public ResponseEntity<TaskDto> getTaskById(@AuthenticationPrincipal Jwt jwt, Authentication authentication, @PathVariable Long id) {
        String tokenSubject = jwt.getSubject();
        String role = getRole(authentication);
        TaskDto taskDto = taskService.getTaskById(tokenSubject, role, id);
        return ResponseEntity.ok(taskDto);
    }

    @PutMapping("/tasks/{id}")
    public ResponseEntity<TaskDto> updateTask(@AuthenticationPrincipal Jwt jwt, Authentication authentication, @PathVariable Long id, @Valid @RequestBody TaskDto taskRequestDto) {
        String tokenSubject = jwt.getSubject();
        String role = getRole(authentication);
        TaskDto taskDto = taskService.updateTask(tokenSubject, role, id, taskRequestDto);
        return ResponseEntity.ok(taskDto);
    }

    @DeleteMapping("/tasks/{id}")
    public ResponseEntity<Void> deleteTask(@AuthenticationPrincipal Jwt jwt, Authentication authentication, @PathVariable Long id) {
        String tokenSubject = jwt.getSubject();
        String role = getRole(authentication);
        taskService.deleteTask(tokenSubject, role, id);
        return ResponseEntity.noContent().build();
    }

    private String getRole(Authentication authentication) {
        Set<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        return ROLE_PRIORITY.stream()
                .filter(authorities::contains)
                .findFirst()
                .orElse("");
    }
}

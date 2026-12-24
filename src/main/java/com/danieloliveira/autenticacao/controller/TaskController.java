package com.danieloliveira.autenticacao.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TaskController {

    @GetMapping("/hello")
    public ResponseEntity<String> hello() {
        return ResponseEntity.ok("Hello World");
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')") // só vai poder chamar se no token da requisição tiver essa role
    public ResponseEntity<String> admin() {
        return ResponseEntity.ok("Acesso concedido ao ADMIN");
    }

    @GetMapping("/manager")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<String> manager() {
        return ResponseEntity.ok("Acesso concedido ao MANAGER");
    }

    @GetMapping("/user")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')") // só vai poder chamar se no token da requisição tiver essas duas roles
    public ResponseEntity<String> user() {
        return ResponseEntity.ok("Acesso concedido ao USER");
    }
}

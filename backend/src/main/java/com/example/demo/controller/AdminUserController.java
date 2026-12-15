package com.example.demo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.MessageResponse;
import com.example.demo.dto.RegisterRequest;
import com.example.demo.dto.ReviewDecisionRequest;
import com.example.demo.dto.TechnicianResponse;
import com.example.demo.model.AccountStatus;
import com.example.demo.service.AuthService;
import com.example.demo.service.TechnicianService;

import jakarta.validation.Valid;

/**
 * Administración de usuarios. Todo /api/admin/** exige rol ADMIN (SecurityConfig).
 */
@RestController
@RequestMapping("/api/admin")
public class AdminUserController {

    private final AuthService authService;
    private final TechnicianService technicianService;

    public AdminUserController(AuthService authService, TechnicianService technicianService) {
        this.authService = authService;
        this.technicianService = technicianService;
    }

    @PostMapping("/users/admins")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse createAdmin(@Valid @RequestBody RegisterRequest request) {
        authService.createAdmin(request);
        return new MessageResponse("Administrador creado.");
    }

    @GetMapping("/technicians")
    public List<TechnicianResponse> technicians(@RequestParam(required = false) AccountStatus status) {
        return technicianService.list(status);
    }

    @GetMapping("/technicians/{id}")
    public TechnicianResponse technician(@PathVariable Long id) {
        return technicianService.detail(id);
    }

    @PatchMapping("/technicians/{id}/decision")
    public TechnicianResponse decide(@PathVariable Long id, @Valid @RequestBody ReviewDecisionRequest request,
            Authentication authentication) {
        return technicianService.decide(id, authentication.getName(), request);
    }
}
package com.example.demo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.LoginResponse;
import com.example.demo.dto.MeResponse;
import com.example.demo.dto.MessageResponse;
import com.example.demo.dto.RegisterRequest;
import com.example.demo.dto.TechnicianRegisterRequest;
import com.example.demo.service.AuthService;
import com.example.demo.service.TechnicianService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService service;
    private final TechnicianService technicianService;

    public AuthController(AuthService service, TechnicianService technicianService) {
        this.service = service;
        this.technicianService = technicianService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse register(@Valid @RequestBody RegisterRequest request) {
        service.register(request);
        return new MessageResponse("Cuenta creada.");
    }

    /**
     * Registro de técnico: multipart con la parte "data" (JSON) y una o más partes "documents".
     */
    @PostMapping(value = "/register/technician", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse registerTechnician(
            @RequestPart("data") @Valid TechnicianRegisterRequest data,
            @RequestPart("documents") List<MultipartFile> documents) {
        technicianService.register(data, documents);
        return new MessageResponse("Solicitud enviada. Tu cuenta quedará pendiente de revisión.");
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }

    @GetMapping("/me")
    public MeResponse me(Authentication authentication) {
        return service.me(authentication.getName());
    }
}
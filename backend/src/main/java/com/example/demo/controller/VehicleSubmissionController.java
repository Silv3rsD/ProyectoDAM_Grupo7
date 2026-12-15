package com.example.demo.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.VehicleCreateRequest;
import com.example.demo.dto.VehicleSubmissionResponse;
import com.example.demo.service.VehicleSubmissionService;

import jakarta.validation.Valid;

/**
 * Propuesta de vehículos nuevos por usuarios autenticados.
 */
@RestController
@RequestMapping("/api/vehicles")
public class VehicleSubmissionController {

    private final VehicleSubmissionService service;

    public VehicleSubmissionController(VehicleSubmissionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleSubmissionResponse submit(@Valid @RequestBody VehicleCreateRequest request,
            Authentication authentication) {
        return service.submit(authentication.getName(), request);
    }
}
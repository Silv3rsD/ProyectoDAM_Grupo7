package com.example.demo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.AdminVehicleResponse;
import com.example.demo.dto.ReviewDecisionRequest;
import com.example.demo.dto.VehicleUpdateRequest;
import com.example.demo.model.ReviewStatus;
import com.example.demo.service.AdminVehicleService;

import jakarta.validation.Valid;

/**
 * Gestión administrativa de vehículos. Todo /api/admin/** exige rol ADMIN.
 */
@RestController
@RequestMapping("/api/admin/vehicles")
public class AdminVehicleController {

    private final AdminVehicleService service;

    public AdminVehicleController(AdminVehicleService service) {
        this.service = service;
    }

    @GetMapping
    public List<AdminVehicleResponse> list(@RequestParam(required = false) ReviewStatus status,
            Authentication authentication) {
        return service.list(authentication.getName(), status);
    }

    @GetMapping("/{vin}")
    public AdminVehicleResponse detail(@PathVariable String vin, Authentication authentication) {
        return service.detail(authentication.getName(), vin);
    }

    @PatchMapping("/{vin}/decision")
    public AdminVehicleResponse decide(@PathVariable String vin, @Valid @RequestBody ReviewDecisionRequest request,
            Authentication authentication) {
        return service.decide(authentication.getName(), vin, request);
    }

    @PutMapping("/{vin}")
    public AdminVehicleResponse update(@PathVariable String vin, @Valid @RequestBody VehicleUpdateRequest request,
            Authentication authentication) {
        return service.update(authentication.getName(), vin, request);
    }

    @DeleteMapping("/{vin}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String vin, Authentication authentication) {
        service.delete(authentication.getName(), vin);
    }
}
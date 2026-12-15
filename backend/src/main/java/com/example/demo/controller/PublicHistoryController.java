package com.example.demo.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.PublicHistoryResponse;
import com.example.demo.service.PublicHistoryService;

/**
 * Historial público de un vehículo por matrícula (sin autenticación).
 */
@RestController
@RequestMapping("/api/public/vehicles/plate")
public class PublicHistoryController {

	private final PublicHistoryService service;

	public PublicHistoryController(PublicHistoryService service) {
		this.service = service;
	}

	@GetMapping("/{plate}/history")
	public PublicHistoryResponse history(@PathVariable String plate) {
		return service.byPlate(plate);
	}
}
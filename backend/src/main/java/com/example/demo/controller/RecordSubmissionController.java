package com.example.demo.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.FineRequest;
import com.example.demo.dto.ItvRequest;
import com.example.demo.dto.OtherRequest;
import com.example.demo.dto.RecordResponse;
import com.example.demo.dto.RepairRequest;
import com.example.demo.service.RecordSubmissionService;

import jakarta.validation.Valid;

/**
 * Aportaciones al historial de un vehículo por usuarios autenticados (quedan PENDING).
 */
@RestController
@RequestMapping("/api/vehicles/{vin}")
public class RecordSubmissionController {

	private final RecordSubmissionService service;

	public RecordSubmissionController(RecordSubmissionService service) {
		this.service = service;
	}

	@PostMapping("/itv")
	@ResponseStatus(HttpStatus.CREATED)
	public RecordResponse itv(@PathVariable String vin, @Valid @RequestBody ItvRequest request,
			Authentication authentication) {
		return service.submitItv(authentication.getName(), vin, request);
	}

	@PostMapping("/fines")
	@ResponseStatus(HttpStatus.CREATED)
	public RecordResponse fine(@PathVariable String vin, @Valid @RequestBody FineRequest request,
			Authentication authentication) {
		return service.submitFine(authentication.getName(), vin, request);
	}

	@PostMapping("/repairs")
	@ResponseStatus(HttpStatus.CREATED)
	public RecordResponse repair(@PathVariable String vin, @Valid @RequestBody RepairRequest request,
			Authentication authentication) {
		return service.submitRepair(authentication.getName(), vin, request);
	}

	@PostMapping("/records")
	@ResponseStatus(HttpStatus.CREATED)
	public RecordResponse other(@PathVariable String vin, @Valid @RequestBody OtherRequest request,
			Authentication authentication) {
		return service.submitOther(authentication.getName(), vin, request);
	}
}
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

import com.example.demo.dto.FineRequest;
import com.example.demo.dto.ItvRequest;
import com.example.demo.dto.OtherRequest;
import com.example.demo.dto.RecordResponse;
import com.example.demo.dto.RepairRequest;
import com.example.demo.dto.ReviewDecisionRequest;
import com.example.demo.model.RecordType;
import com.example.demo.model.ReviewStatus;
import com.example.demo.service.AdminRecordService;

import jakarta.validation.Valid;

/**
 * Gestión administrativa del historial. Todo /api/admin/** exige rol ADMIN.
 * {type} es itv, fine, repair u other.
 */
@RestController
@RequestMapping("/api/admin/records")
public class AdminRecordController {

	private final AdminRecordService service;

	public AdminRecordController(AdminRecordService service) {
		this.service = service;
	}

	@GetMapping
	public List<RecordResponse> list(@RequestParam(defaultValue = "PENDING") ReviewStatus status,
			@RequestParam(required = false) String type, Authentication authentication) {
		RecordType parsed = type == null ? null : RecordType.parse(type);
		return service.list(authentication.getName(), status, parsed);
	}

	@GetMapping("/{type}/{id}")
	public RecordResponse detail(@PathVariable String type, @PathVariable Integer id,
			Authentication authentication) {
		return service.detail(authentication.getName(), RecordType.parse(type), id);
	}

	@PatchMapping("/{type}/{id}/decision")
	public RecordResponse decide(@PathVariable String type, @PathVariable Integer id,
			@Valid @RequestBody ReviewDecisionRequest request, Authentication authentication) {
		return service.decide(authentication.getName(), RecordType.parse(type), id, request);
	}

	@PutMapping("/itv/{id}")
	public RecordResponse updateItv(@PathVariable Integer id, @Valid @RequestBody ItvRequest request,
			Authentication authentication) {
		return service.updateItv(authentication.getName(), id, request);
	}

	@PutMapping("/fine/{id}")
	public RecordResponse updateFine(@PathVariable Integer id, @Valid @RequestBody FineRequest request,
			Authentication authentication) {
		return service.updateFine(authentication.getName(), id, request);
	}

	@PutMapping("/repair/{id}")
	public RecordResponse updateRepair(@PathVariable Integer id, @Valid @RequestBody RepairRequest request,
			Authentication authentication) {
		return service.updateRepair(authentication.getName(), id, request);
	}

	@PutMapping("/other/{id}")
	public RecordResponse updateOther(@PathVariable Integer id, @Valid @RequestBody OtherRequest request,
			Authentication authentication) {
		return service.updateOther(authentication.getName(), id, request);
	}

	@DeleteMapping("/{type}/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable String type, @PathVariable Integer id, Authentication authentication) {
		service.delete(authentication.getName(), RecordType.parse(type), id);
	}
}
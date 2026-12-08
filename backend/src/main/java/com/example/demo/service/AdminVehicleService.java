package com.example.demo.service;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.AdminVehicleResponse;
import com.example.demo.dto.DocumentResponse;
import com.example.demo.dto.ReviewDecisionRequest;
import com.example.demo.dto.VehicleUpdateRequest;
import com.example.demo.model.ReviewStatus;
import com.example.demo.model.User;
import com.example.demo.model.Vehicle;
import com.example.demo.repository.DocumentRepository;
import com.example.demo.repository.UserRepository;
import com.example.demo.repository.VehicleRepository;

/**
 * Gestión administrativa de vehículos: cola de revisión, decisión, edición y borrado.
 * Todas las operaciones exigen un ADMIN activo (se comprueba aquí además de en SecurityConfig).
 */
@Service
public class AdminVehicleService {

	private final VehicleRepository vehicles;
	private final UserRepository users;
	private final DocumentRepository documents;
	private final AccountGuard guard;

	public AdminVehicleService(VehicleRepository vehicles, UserRepository users, DocumentRepository documents,
			AccountGuard guard) {
		this.vehicles = vehicles;
		this.users = users;
		this.documents = documents;
		this.guard = guard;
	}

	@Transactional(readOnly = true)
	public List<AdminVehicleResponse> list(String adminUsername, ReviewStatus status) {
		guard.requireAdmin(adminUsername);
		List<Vehicle> result = status == null ? vehicles.findAllByOrderByCreatedAtAsc()
				: vehicles.findByReviewStatusOrderByCreatedAtAsc(status);
		return result.stream().map(v -> toResponse(v, false)).toList();
	}

	@Transactional(readOnly = true)
	public AdminVehicleResponse detail(String adminUsername, String vin) {
		guard.requireAdmin(adminUsername);
		return toResponse(find(vin), true);
	}

	/** Aprueba o rechaza un vehículo PENDING. Guarda quién, cuándo y el motivo. */
	@Transactional
	public AdminVehicleResponse decide(String adminUsername, String vin, ReviewDecisionRequest req) {
		User admin = guard.requireAdmin(adminUsername);
		Vehicle vehicle = find(vin);

		if (vehicle.getReviewStatus() != ReviewStatus.PENDING) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El vehículo ya fue revisado");
		}
		String note = ReviewRules.checkedNote(req);
		vehicle.review(req.decision(), admin.getId(), note);

		return toResponse(vehicle, true);
	}

	/** El ADMIN edita los datos del vehículo (no el VIN ni el estado de revisión). */
	@Transactional
	public AdminVehicleResponse update(String adminUsername, String vin, VehicleUpdateRequest req) {
		guard.requireAdmin(adminUsername);
		Vehicle vehicle = find(vin);

		String plate = VehicleRules.normalizePlate(req.licensePlate());
		VehicleRules.checkYear(req.manufacturingYear());
		vehicles.findByLicensePlate(plate).filter(other -> !other.getVin().equals(vehicle.getVin()))
				.ifPresent(other -> {
					throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un vehículo con esa matrícula");
				});

		vehicle.update(plate, req.brand().trim(), req.model().trim(), req.manufacturingYear(),
				req.currentMileage());
		return toResponse(vehicle, true);
	}

	/**
	 * Borra el vehículo. Si tiene registros o documentos asociados, la BD lo impide
	 * (claves foráneas) y se responde 409.
	 */
	@Transactional
	public void delete(String adminUsername, String vin) {
		guard.requireAdmin(adminUsername);
		Vehicle vehicle = find(vin);
		try {
			vehicles.delete(vehicle);
			vehicles.flush();
		} catch (DataIntegrityViolationException e) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El vehículo tiene registros o documentos asociados");
		}
	}

	private Vehicle find(String rawVin) {
		return vehicles.findById(VehicleRules.normalizeVin(rawVin))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehículo no encontrado"));
	}

	private AdminVehicleResponse toResponse(Vehicle v, boolean withDocuments) {
		String createdBy = v.getCreatedBy() == null ? null
				: users.findById(v.getCreatedBy()).map(User::getUsername).orElse(null);
		List<DocumentResponse> docs = withDocuments
				? documents.findByVehicleVin(v.getVin()).stream().map(DocumentResponse::from).toList()
				: List.of();

		return new AdminVehicleResponse(v.getVin(), v.getLicensePlate(), v.getBrand(), v.getModel(),
				v.getManufacturingYear(), v.getCurrentMileage(), v.getReviewStatus().name(), v.getReviewNote(),
				createdBy, v.getCreatedAt(), v.getReviewedAt(), docs);
	}
}
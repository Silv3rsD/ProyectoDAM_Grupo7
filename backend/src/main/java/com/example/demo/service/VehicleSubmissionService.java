package com.example.demo.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.VehicleCreateRequest;
import com.example.demo.dto.VehicleSubmissionResponse;
import com.example.demo.model.ReviewStatus;
import com.example.demo.model.Role;
import com.example.demo.model.User;
import com.example.demo.model.Vehicle;
import com.example.demo.repository.VehicleRepository;

/**
 * Propuesta de vehículos nuevos. El autor sale del JWT, nunca del JSON.
 * Un usuario deja el vehículo PENDING; si lo crea un ADMIN queda APPROVED directamente.
 */
@Service
public class VehicleSubmissionService {

	private final VehicleRepository vehicles;
	private final AccountGuard guard;

	public VehicleSubmissionService(VehicleRepository vehicles, AccountGuard guard) {
		this.vehicles = vehicles;
		this.guard = guard;
	}

	@Transactional
	public VehicleSubmissionResponse submit(String username, VehicleCreateRequest req) {
		User user = guard.requireActive(username);

		String vin = VehicleRules.normalizeVin(req.vin());
		String plate = VehicleRules.normalizePlate(req.licensePlate());
		VehicleRules.checkYear(req.manufacturingYear());

		if (vehicles.existsById(vin)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un vehículo con ese VIN");
		}
		if (vehicles.existsByLicensePlate(plate)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un vehículo con esa matrícula");
		}

		Vehicle vehicle = new Vehicle(vin, plate, req.brand().trim(), req.model().trim(), req.manufacturingYear(),
				req.currentMileage(), user.getId());
		if (user.getRole() == Role.ADMIN) {
			vehicle.review(ReviewStatus.APPROVED, user.getId(), null);
		}

		try {
			vehicles.saveAndFlush(vehicle);
		} catch (DataIntegrityViolationException e) {
			// Última barrera: las restricciones UNIQUE/PK de la BD
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El vehículo ya existe");
		}
		return VehicleSubmissionResponse.from(vehicle);
	}
}
package com.example.demo.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.FineRequest;
import com.example.demo.dto.ItvRequest;
import com.example.demo.dto.OtherRequest;
import com.example.demo.dto.RecordResponse;
import com.example.demo.dto.RepairRequest;
import com.example.demo.model.FineRecord;
import com.example.demo.model.HistoryRecord;
import com.example.demo.model.ItvRecord;
import com.example.demo.model.OtherRecord;
import com.example.demo.model.RepairRecord;
import com.example.demo.model.ReviewStatus;
import com.example.demo.model.Role;
import com.example.demo.model.User;
import com.example.demo.model.Vehicle;
import com.example.demo.repository.FineRecordRepository;
import com.example.demo.repository.HistoryRecordRepository;
import com.example.demo.repository.ItvRecordRepository;
import com.example.demo.repository.OtherRecordRepository;
import com.example.demo.repository.RepairRecordRepository;
import com.example.demo.repository.VehicleRepository;

/**
 * Aportaciones al historial. El autor sale del JWT, nunca del JSON.
 * Un usuario deja el registro PENDING; si lo crea un ADMIN queda APPROVED directamente.
 * Un usuario solo puede aportar a vehículos APPROVED (para él, un vehículo pendiente no existe).
 */
@Service
public class RecordSubmissionService {

	private final VehicleRepository vehicles;
	private final ItvRecordRepository itvs;
	private final FineRecordRepository fines;
	private final RepairRecordRepository repairs;
	private final OtherRecordRepository others;
	private final AccountGuard guard;

	public RecordSubmissionService(VehicleRepository vehicles, ItvRecordRepository itvs,
			FineRecordRepository fines, RepairRecordRepository repairs, OtherRecordRepository others,
			AccountGuard guard) {
		this.vehicles = vehicles;
		this.itvs = itvs;
		this.fines = fines;
		this.repairs = repairs;
		this.others = others;
		this.guard = guard;
	}

	@Transactional
	public RecordResponse submitItv(String username, String rawVin, ItvRequest req) {
		User user = guard.requireActive(username);
		String vin = checkedVehicle(user, rawVin);
		RecordRules.checkItvDates(req.inspectionDate(), req.nextInspectionDate());
		return save(user, new ItvRecord(vin, user.getId(), req.inspectionDate(), req.completed(),
				req.nextInspectionDate(), req.result().trim(), req.recordedMileage()), itvs);
	}

	@Transactional
	public RecordResponse submitFine(String username, String rawVin, FineRequest req) {
		User user = guard.requireActive(username);
		String vin = checkedVehicle(user, rawVin);
		return save(user, new FineRecord(vin, user.getId(), req.fineNumber().trim(), clean(req.description()),
				req.completed(), req.fineDate(), req.amount()), fines);
	}

	@Transactional
	public RecordResponse submitRepair(String username, String rawVin, RepairRequest req) {
		User user = guard.requireActive(username);
		String vin = checkedVehicle(user, rawVin);
		return save(user, new RepairRecord(vin, user.getId(), req.repairType().trim(), req.completed(),
				clean(req.reason()), req.repairDate(), clean(req.workshop())), repairs);
	}

	@Transactional
	public RecordResponse submitOther(String username, String rawVin, OtherRequest req) {
		User user = guard.requireActive(username);
		String vin = checkedVehicle(user, rawVin);
		return save(user, new OtherRecord(vin, user.getId(), req.description().trim()), others);
	}

	private String checkedVehicle(User user, String rawVin) {
		Vehicle vehicle = vehicles.findById(VehicleRules.normalizeVin(rawVin))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehículo no encontrado"));
		if (user.getRole() != Role.ADMIN && vehicle.getReviewStatus() != ReviewStatus.APPROVED) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehículo no encontrado");
		}
		return vehicle.getVin();
	}

	private <T extends HistoryRecord> RecordResponse save(User user, T record, HistoryRecordRepository<T> repo) {
		if (user.getRole() == Role.ADMIN) {
			record.review(ReviewStatus.APPROVED, user.getId(), null);
		}
		repo.saveAndFlush(record);
		return RecordResponse.from(record, user.getUsername(), List.of());
	}

	private static String clean(String s) {
		return (s == null || s.isBlank()) ? null : s.trim();
	}
}
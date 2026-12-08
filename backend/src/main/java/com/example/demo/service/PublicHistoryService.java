package com.example.demo.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.PublicHistoryResponse;
import com.example.demo.model.HistoryRecord;
import com.example.demo.model.ReviewStatus;
import com.example.demo.model.Vehicle;
import com.example.demo.repository.FineRecordRepository;
import com.example.demo.repository.HistoryRecordRepository;
import com.example.demo.repository.ItvRecordRepository;
import com.example.demo.repository.OtherRecordRepository;
import com.example.demo.repository.RepairRecordRepository;
import com.example.demo.repository.VehicleRepository;

/**
 * Consulta pública del historial por matrícula. Solo vehículos y registros APPROVED.
 */
@Service
public class PublicHistoryService {

	private static final Pattern PLATE = Pattern.compile("^[A-Z0-9-]{4,15}$");

	private final VehicleRepository vehicles;
	private final ItvRecordRepository itvs;
	private final FineRecordRepository fines;
	private final RepairRecordRepository repairs;
	private final OtherRecordRepository others;

	public PublicHistoryService(VehicleRepository vehicles, ItvRecordRepository itvs, FineRecordRepository fines,
			RepairRecordRepository repairs, OtherRecordRepository others) {
		this.vehicles = vehicles;
		this.itvs = itvs;
		this.fines = fines;
		this.repairs = repairs;
		this.others = others;
	}

	@Transactional(readOnly = true)
	public PublicHistoryResponse byPlate(String rawPlate) {
		String plate = VehicleRules.normalizePlate(rawPlate);
		if (!PLATE.matcher(plate).matches()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Matrícula inválida");
		}
		Vehicle vehicle = vehicles.findByLicensePlateAndReviewStatus(plate, ReviewStatus.APPROVED)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehículo no encontrado"));

		String vin = vehicle.getVin();
		return new PublicHistoryResponse(vehicle.getLicensePlate(), vehicle.getBrand(), vehicle.getModel(),
				approved(itvs, vin), approved(fines, vin), approved(repairs, vin), approved(others, vin));
	}

	private <T extends HistoryRecord> List<Map<String, Object>> approved(HistoryRecordRepository<T> repo,
			String vin) {
		Comparator<HistoryRecord> byId = Comparator.comparing(HistoryRecord::getRecordId);
		return repo.findByVehicleVinAndReviewStatus(vin, ReviewStatus.APPROVED).stream().sorted(byId)
				.map(HistoryRecord::data).toList();
	}
}
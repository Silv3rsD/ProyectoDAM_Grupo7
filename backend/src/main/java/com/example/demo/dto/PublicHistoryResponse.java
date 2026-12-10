package com.example.demo.dto;

import java.util.List;
import java.util.Map;

/**
 * Historial público de un vehículo. Solo datos propios de cada registro:
 * nunca VIN, autor, estado de revisión, motivo ni documentos.
 */
public record PublicHistoryResponse(
		String licensePlate,
		String brand,
		String model,
		List<Map<String, Object>> itv,
		List<Map<String, Object>> fines,
		List<Map<String, Object>> repairs,
		List<Map<String, Object>> others) {
}
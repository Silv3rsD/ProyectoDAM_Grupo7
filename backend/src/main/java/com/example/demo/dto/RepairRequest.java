package com.example.demo.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public record RepairRequest(
		@NotBlank @Size(max = 100) String repairType,
		@NotNull Boolean completed,
		@Size(max = 2000) String reason,
		@NotNull @PastOrPresent LocalDate repairDate,
		@Size(max = 100) String workshop) {
}
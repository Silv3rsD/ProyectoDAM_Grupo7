package com.example.demo.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public record ItvRequest(
		@NotNull @PastOrPresent LocalDate inspectionDate,
		@NotNull Boolean completed,
		LocalDate nextInspectionDate,
		@NotBlank @Size(max = 30) String result,
		@NotNull @Min(0) Integer recordedMileage) {
}
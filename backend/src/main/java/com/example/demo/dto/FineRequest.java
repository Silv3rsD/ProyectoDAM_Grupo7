package com.example.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public record FineRequest(
		@NotBlank @Size(max = 50) String fineNumber,
		@Size(max = 100) String description,
		@NotNull Boolean completed,
		@NotNull @PastOrPresent LocalDate fineDate,
		@NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal amount) {
}
package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OtherRequest(@NotBlank @Size(max = 2000) String description) {
}
package com.raphaelkwek.jobscheduler.api.dto;

import jakarta.validation.constraints.NotBlank;

public record JobRequest(@NotBlank String type, @NotBlank String payload) {
}

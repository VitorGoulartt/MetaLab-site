package br.com.metalab.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record WebhookCriacaoRequest(
        @NotBlank @Size(max = 100) String nome,
        @NotBlank @Size(max = 500) String url,
        @NotEmpty @Size(max = 5) List<@NotBlank @Size(max = 50) String> eventos
) {
}

package br.com.metalab.controller;

import jakarta.validation.constraints.NotNull;

public record WebhookStatusRequest(@NotNull Boolean ativo) {
}

package br.com.metalab.controller;

import java.time.Instant;
import java.util.List;

public record WebhookCriadoResposta(
        Long id,
        String nome,
        String url,
        List<String> eventos,
        boolean ativo,
        Instant criadoEm,
        String segredo
) {
}

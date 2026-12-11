package br.com.metalab.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "metalab.webhooks.enabled", havingValue = "true", matchIfMissing = true)
public class WebhookFilaAgendador {

    private static final Logger log = LoggerFactory.getLogger(WebhookFilaAgendador.class);
    private final WebhookFilaService fila;

    public WebhookFilaAgendador(WebhookFilaService fila) {
        this.fila = fila;
    }

    @Scheduled(fixedDelayString = "${metalab.webhooks.intervalo-ms:10000}")
    public void enviarPendentes() {
        try {
            for (int i = 0; i < 20 && fila.processarProximo(); i++) {
                // Processa em lotes pequenos para não monopolizar o servidor.
            }
        } catch (Exception e) {
            log.error("Não foi possível processar a fila de webhooks.", e);
        }
    }
}

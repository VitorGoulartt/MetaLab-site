package br.com.metalab.service;

import br.com.metalab.model.Participacao;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Grava o evento na mesma transação do cadastro (outbox transacional). */
@Service
public class WebhookEventoService {

    private static final String EVENTO_PARTICIPACAO_CRIADA = "participacao.criada";

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final Clock clock;

    public WebhookEventoService(JdbcTemplate jdbc, ObjectMapper mapper, Clock clock) {
        this.jdbc = jdbc;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional
    public void publicarParticipacaoCriada(Participacao participacao) {
        List<Long> destinos = jdbc.query("""
                SELECT id FROM webhooks
                WHERE ativo = TRUE
                  AND (',' || replace(eventos, ' ', '') || ',') LIKE ?
                """, (rs, row) -> rs.getLong("id"), "%," + EVENTO_PARTICIPACAO_CRIADA + ",%");

        if (destinos.isEmpty()) return;

        Instant agora = Instant.now(clock);
        UUID eventId = UUID.randomUUID();
        Map<String, Object> payload = Map.of(
                "id", eventId.toString(),
                "evento", EVENTO_PARTICIPACAO_CRIADA,
                "ocorridoEm", agora.toString(),
                "dados", Map.of(
                        "participacaoId", participacao.getId(),
                        "campanhaId", participacao.getCampanha().getId(),
                        "campanhaSlug", participacao.getCampanha().getSlug(),
                        "campanhaNome", participacao.getCampanha().getNome()
                )
        );

        final String json;
        try {
            json = mapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Não foi possível serializar o evento de webhook.", e);
        }

        for (Long webhookId : destinos) {
            jdbc.update("""
                    INSERT INTO webhook_logs
                        (webhook_id, evento, event_id, payload, status, tentativas, proxima_tentativa, criado_em)
                    VALUES (?, ?, ?, CAST(? AS jsonb), 'PENDENTE', 0, ?, ?)
                    """,
                    webhookId,
                    EVENTO_PARTICIPACAO_CRIADA,
                    eventId,
                    json,
                    Timestamp.from(agora),
                    Timestamp.from(agora));
        }
    }
}

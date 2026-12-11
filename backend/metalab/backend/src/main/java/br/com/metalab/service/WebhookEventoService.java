package br.com.metalab.service;

import br.com.metalab.model.Ganhador;
import br.com.metalab.model.Participacao;
import br.com.metalab.model.Sorteio;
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

/** Grava eventos na mesma transação do cadastro/sorteio (outbox transacional). */
@Service
public class WebhookEventoService {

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
        Map<String, Object> dados = Map.of(
                "participacaoId", participacao.getId(),
                "campanhaId", participacao.getCampanha().getId(),
                "campanhaSlug", participacao.getCampanha().getSlug(),
                "campanhaNome", participacao.getCampanha().getNome()
        );
        publicar("participacao.criada", dados);
    }

    @Transactional
    public void publicarSorteioRealizado(Sorteio sorteio, List<Ganhador> ganhadores) {
        List<Map<String, Object>> resultado = ganhadores.stream()
                .map(ganhador -> Map.<String, Object>of(
                        "posicao", ganhador.getPosicao(),
                        "participacaoId", ganhador.getParticipacao().getId()
                ))
                .toList();

        Map<String, Object> dados = Map.of(
                "sorteioId", sorteio.getId(),
                "numero", sorteio.getNumero(),
                "premio", sorteio.getPremio(),
                "quantidadeGanhadores", sorteio.getQuantidadeGanhadores(),
                "campanhaId", sorteio.getCampanha().getId(),
                "campanhaSlug", sorteio.getCampanha().getSlug(),
                "campanhaNome", sorteio.getCampanha().getNome(),
                "ganhadores", resultado
        );
        publicar("sorteio.realizado", dados);
    }

    private void publicar(String evento, Map<String, Object> dados) {
        List<Long> destinos = jdbc.query("""
                SELECT id FROM webhooks
                WHERE ativo = TRUE
                  AND (',' || replace(eventos, ' ', '') || ',') LIKE ?
                """, (rs, row) -> rs.getLong("id"), "%," + evento + ",%");

        if (destinos.isEmpty()) return;

        Instant agora = Instant.now(clock);
        UUID eventId = UUID.randomUUID();
        Map<String, Object> payload = Map.of(
                "id", eventId.toString(),
                "evento", evento,
                "ocorridoEm", agora.toString(),
                "dados", dados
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
                    evento,
                    eventId,
                    json,
                    Timestamp.from(agora),
                    Timestamp.from(agora));
        }
    }
}

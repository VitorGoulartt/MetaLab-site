package br.com.metalab.service;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WebhookFilaService {

    private static final Logger log = LoggerFactory.getLogger(WebhookFilaService.class);
    private static final int MAX_TENTATIVAS = 5;
    private static final Duration[] INTERVALOS = {
            Duration.ofMinutes(1),
            Duration.ofMinutes(5),
            Duration.ofMinutes(15),
            Duration.ofHours(1)
    };

    private final JdbcTemplate jdbc;
    private final WebhookHttpClient http;
    private final WebhookCriptografiaService criptografia;
    private final Clock clock;

    public WebhookFilaService(
            JdbcTemplate jdbc,
            WebhookHttpClient http,
            WebhookCriptografiaService criptografia,
            Clock clock
    ) {
        this.jdbc = jdbc;
        this.http = http;
        this.criptografia = criptografia;
        this.clock = clock;
    }

    @Transactional
    public boolean processarProximo() {
        Instant agora = Instant.now(clock);
        List<Item> itens = jdbc.query("""
                SELECT l.id, l.evento, l.event_id, CAST(l.payload AS text) AS payload,
                       l.tentativas, w.url, w.segredo_cifrado
                FROM webhook_logs l
                JOIN webhooks w ON w.id = l.webhook_id
                WHERE l.status = 'PENDENTE'
                  AND l.proxima_tentativa <= ?
                  AND w.ativo = TRUE
                ORDER BY l.proxima_tentativa, l.criado_em
                LIMIT 1
                FOR UPDATE OF l SKIP LOCKED
                """,
                (rs, row) -> new Item(
                        rs.getLong("id"),
                        rs.getString("evento"),
                        rs.getObject("event_id", UUID.class),
                        rs.getString("payload"),
                        rs.getInt("tentativas"),
                        rs.getString("url"),
                        rs.getString("segredo_cifrado")
                ),
                Timestamp.from(agora));

        if (itens.isEmpty()) return false;

        Item item = itens.get(0);
        int tentativa = item.tentativas() + 1;
        try {
            String segredo = criptografia.decifrar(item.segredoCifrado());
            int statusHttp = http.enviar(
                    item.url(), item.eventId(), item.evento(), item.payload(), segredo);

            if (statusHttp >= 200 && statusHttp < 300) {
                jdbc.update("""
                        UPDATE webhook_logs
                        SET status = 'ENVIADO', tentativas = ?, http_status = ?,
                            erro = NULL, enviado_em = ?, proxima_tentativa = ?
                        WHERE id = ?
                        """,
                        tentativa, statusHttp, Timestamp.from(agora), Timestamp.from(agora), item.id());
                log.info("Webhook entregue. logId={}, evento={}, status={}",
                        item.id(), item.evento(), statusHttp);
            } else {
                registrarFalha(item, tentativa, statusHttp,
                        "O destino respondeu com HTTP " + statusHttp + ".", agora);
            }
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            registrarFalha(item, tentativa, null, mensagemSegura(e), agora);
        }
        return true;
    }

    private void registrarFalha(Item item, int tentativa, Integer statusHttp, String erro, Instant agora) {
        boolean finalizado = tentativa >= MAX_TENTATIVAS;
        Instant proxima = finalizado
                ? agora
                : agora.plus(INTERVALOS[Math.min(tentativa - 1, INTERVALOS.length - 1)]);
        jdbc.update("""
                UPDATE webhook_logs
                SET status = ?, tentativas = ?, http_status = ?, erro = ?,
                    proxima_tentativa = ?, enviado_em = NULL
                WHERE id = ?
                """,
                finalizado ? "FALHA" : "PENDENTE",
                tentativa,
                statusHttp,
                erro,
                Timestamp.from(proxima),
                item.id());

        log.warn("Falha ao entregar webhook. logId={}, tentativa={}, finalizado={}",
                item.id(), tentativa, finalizado);
    }

    private String mensagemSegura(Exception e) {
        String mensagem = e.getMessage();
        if (mensagem == null || mensagem.isBlank()) return e.getClass().getSimpleName();
        return mensagem.length() > 900 ? mensagem.substring(0, 900) : mensagem;
    }

    private record Item(
            Long id,
            String evento,
            UUID eventId,
            String payload,
            int tentativas,
            String url,
            String segredoCifrado
    ) {
    }
}

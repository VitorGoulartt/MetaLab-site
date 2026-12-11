package br.com.metalab.service;

import br.com.metalab.controller.WebhookCriacaoRequest;
import br.com.metalab.controller.WebhookCriadoResposta;
import br.com.metalab.controller.WebhookResposta;
import java.net.URI;
import java.security.SecureRandom;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WebhookAdminService {

    private static final Set<String> EVENTOS_SUPORTADOS = Set.of("participacao.criada", "sorteio.realizado");
    private final JdbcTemplate jdbc;
    private final WebhookCriptografiaService criptografia;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public WebhookAdminService(
            JdbcTemplate jdbc,
            WebhookCriptografiaService criptografia,
            Clock clock
    ) {
        this.jdbc = jdbc;
        this.criptografia = criptografia;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<WebhookResposta> listar() {
        return jdbc.query("""
                SELECT id, nome, url, eventos, ativo, criado_em
                FROM webhooks
                ORDER BY criado_em DESC
                """, (rs, row) -> converter(rs));
    }

    @Transactional
    public WebhookCriadoResposta criar(WebhookCriacaoRequest req) {
        String nome = req.nome().trim();
        String url = validarUrl(req.url());
        List<String> eventos = validarEventos(req.eventos());
        String segredo = gerarSegredo();
        String segredoCifrado = criptografia.cifrar(segredo);
        Instant agora = Instant.now(clock);

        Long id = jdbc.queryForObject("""
                INSERT INTO webhooks (nome, url, segredo_cifrado, eventos, ativo, criado_em)
                VALUES (?, ?, ?, ?, TRUE, ?)
                RETURNING id
                """, Long.class, nome, url, segredoCifrado, String.join(",", eventos), Timestamp.from(agora));

        return new WebhookCriadoResposta(id, nome, url, eventos, true, agora, segredo);
    }

    @Transactional
    public WebhookResposta alterarStatus(Long id, boolean ativo) {
        int alterados = jdbc.update(
                "UPDATE webhooks SET ativo = ? WHERE id = ?", ativo, id);
        if (alterados == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Webhook não encontrado.");
        }
        return jdbc.queryForObject("""
                SELECT id, nome, url, eventos, ativo, criado_em
                FROM webhooks WHERE id = ?
                """, (rs, row) -> converter(rs), id);
    }

    private WebhookResposta converter(ResultSet rs) throws SQLException {
        Timestamp criadoEm = rs.getTimestamp("criado_em");
        String eventos = rs.getString("eventos");
        List<String> lista = new ArrayList<>();
        if (eventos != null && !eventos.isBlank()) {
            for (String evento : eventos.split(",")) {
                if (!evento.isBlank()) lista.add(evento.trim());
            }
        }
        return new WebhookResposta(
                rs.getLong("id"),
                rs.getString("nome"),
                rs.getString("url"),
                List.copyOf(lista),
                rs.getBoolean("ativo"),
                criadoEm == null ? null : criadoEm.toInstant()
        );
    }

    private String validarUrl(String valor) {
        String url = valor.trim();
        try {
            URI uri = URI.create(url);
            String esquema = uri.getScheme();
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(esquema) || host == null
                    || uri.getUserInfo() != null || uri.getFragment() != null) {
                throw new IllegalArgumentException();
            }
            String hostNormalizado = host.toLowerCase(Locale.ROOT);
            if (hostNormalizado.equals("localhost")
                    || hostNormalizado.endsWith(".localhost")
                    || hostNormalizado.endsWith(".local")
                    || hostNormalizado.endsWith(".internal")) {
                throw new IllegalArgumentException();
            }
            return uri.toASCIIString();
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Informe uma URL HTTPS válida para o webhook.");
        }
    }

    private List<String> validarEventos(List<String> informados) {
        List<String> eventos = informados.stream()
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .distinct()
                .toList();
        if (eventos.isEmpty() || eventos.stream().anyMatch(e -> !EVENTOS_SUPORTADOS.contains(e))) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Evento não suportado. Eventos disponíveis: participacao.criada e sorteio.realizado.");
        }
        return eventos;
    }

    private String gerarSegredo() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}

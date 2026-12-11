package br.com.metalab.security;

import br.com.metalab.service.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Contadores compartilhados no PostgreSQL. A chave armazenada é um SHA-256,
 * nunca o e-mail ou endereço IP original.
 */
@Component
public class LimiteTentativas {

    private static final int MAXIMO_LOGIN = 5;
    private static final Duration JANELA_LOGIN = Duration.ofMinutes(15);
    private static final int MAXIMO_CADASTROS = 120;
    private static final Duration JANELA_CADASTROS = Duration.ofMinutes(10);

    private final JdbcTemplate jdbc;
    private final Clock clock;

    public LimiteTentativas(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    public void verificar(String chave) {
        verificarLimite(chave, MAXIMO_LOGIN, JANELA_LOGIN,
                "Muitas tentativas. Aguarde alguns minutos e tente de novo.");
    }

    public void registrarFalha(String chave) {
        incrementar(chave, JANELA_LOGIN);
    }

    public void limpar(String chave) {
        jdbc.update("DELETE FROM rate_limit_tentativas WHERE chave_hash = ?", hashChave(chave));
    }

    /** Protege a rota pública de inscrição contra rajadas vindas do mesmo IP. */
    public void verificarCadastro(String ip) {
        String chave = "cadastro-publico|" + ip;
        verificarLimite(chave, MAXIMO_CADASTROS, JANELA_CADASTROS,
                "Muitas tentativas de inscrição deste endereço. Aguarde alguns minutos.");
    }

    /** Conta inclusive tentativas que falharam no CAPTCHA, antes de consultar o banco. */
    public void registrarCadastro(String ip) {
        incrementar("cadastro-publico|" + ip, JANELA_CADASTROS);
    }

    private void verificarLimite(String chave, int maximo, Duration janela, String mensagem) {
        String hash = hashChave(chave);
        Instant agora = Instant.now(clock);
        List<Registro> registros = jdbc.query("""
                SELECT falhas, inicio_em
                FROM rate_limit_tentativas
                WHERE chave_hash = ?
                """,
                (rs, row) -> new Registro(rs.getInt("falhas"), rs.getTimestamp("inicio_em").toInstant()),
                hash);

        if (!registros.isEmpty()) {
            Registro registro = registros.get(0);
            if (registro.falhas() >= maximo && agora.isBefore(registro.inicio().plus(janela))) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, mensagem);
            }
        }
    }

    /** Upsert atômico: requisições simultâneas não perdem incrementos. */
    private void incrementar(String chave, Duration janela) {
        Instant agora = Instant.now(clock);
        Timestamp agoraSql = Timestamp.from(agora);
        Timestamp limiteJanela = Timestamp.from(agora.minus(janela));

        jdbc.update("""
                INSERT INTO rate_limit_tentativas (chave_hash, falhas, inicio_em)
                VALUES (?, 1, ?)
                ON CONFLICT (chave_hash) DO UPDATE
                SET falhas = CASE
                    WHEN rate_limit_tentativas.inicio_em <= ? THEN 1
                    ELSE rate_limit_tentativas.falhas + 1
                END,
                inicio_em = CASE
                    WHEN rate_limit_tentativas.inicio_em <= ? THEN EXCLUDED.inicio_em
                    ELSE rate_limit_tentativas.inicio_em
                END
                """,
                hashChave(chave), agoraSql, limiteJanela, limiteJanela);
    }

    @Scheduled(fixedDelayString = "${metalab.rate-limit.limpeza-ms:3600000}")
    public void limparExpirados() {
        Instant limite = Instant.now(clock).minus(Duration.ofDays(1));
        jdbc.update("DELETE FROM rate_limit_tentativas WHERE inicio_em < ?", Timestamp.from(limite));
    }

    private String hashChave(String chave) {
        try {
            byte[] bytes = ("metalab-rate-limit-v1|" + chave).getBytes(StandardCharsets.UTF_8);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 não está disponível.", e);
        }
    }

    private record Registro(int falhas, Instant inicio) {
    }
}

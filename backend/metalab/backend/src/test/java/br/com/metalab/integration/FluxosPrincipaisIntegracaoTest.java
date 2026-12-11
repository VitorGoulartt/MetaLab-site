package br.com.metalab.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.metalab.controller.CampanhaRequest;
import br.com.metalab.controller.WebhookCriacaoRequest;
import br.com.metalab.model.CampanhaStatus;
import br.com.metalab.service.CampanhaService;
import br.com.metalab.service.CaptchaService;
import br.com.metalab.security.LimiteTentativas;
import br.com.metalab.service.ApiException;
import br.com.metalab.service.WebhookAdminService;
import br.com.metalab.service.WebhookFilaService;
import br.com.metalab.service.WebhookHttpClient;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.mock.web.MockHttpSession;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
class FluxosPrincipaisIntegracaoTest {

    private static final String ADMIN_EMAIL = "admin@integration.metalab";
    private static final String ADMIN_SENHA = "SenhaIntegracao#2026";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("metalab")
            .withUsername("metalab")
            .withPassword("metalab-test");

    @DynamicPropertySource
    static void propriedades(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", POSTGRES::getDriverClassName);
        registry.add("metalab.cpf.pepper", () -> "0123456789abcdef0123456789abcdef");
        registry.add("metalab.cpf.chave", () -> "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=");
        registry.add("metalab.captcha.secret", () -> "captcha-integration-test");
        registry.add("metalab.cors.origens", () -> "http://localhost:5173");
        registry.add("metalab.admin.email", () -> ADMIN_EMAIL);
        registry.add("metalab.admin.senha", () -> ADMIN_SENHA);
        registry.add("metalab.admin.nome", () -> "Administrador de Integração");
        registry.add("metalab.webhooks.enabled", () -> "false");
    }

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired CampanhaService campanhas;
    @Autowired WebhookAdminService webhooks;
    @Autowired WebhookFilaService fila;
    @Autowired br.com.metalab.service.SorteioService sorteios;
    @Autowired LimiteTentativas limite;
    @Autowired br.com.metalab.service.WebhookCriptografiaService webhookCriptografia;

    @MockitoBean CaptchaService captcha;
    @MockitoBean WebhookHttpClient webhookHttp;

    @BeforeEach
    void limparDadosDeTeste() {
        jdbc.update("DELETE FROM webhook_logs");
        jdbc.update("DELETE FROM webhooks");
        jdbc.update("DELETE FROM rate_limit_tentativas");
        jdbc.update("DELETE FROM ganhadores");
        jdbc.update("DELETE FROM sorteios");
        jdbc.update("DELETE FROM participacoes");
        jdbc.update("DELETE FROM clientes");
        jdbc.update("DELETE FROM campanhas");
        when(captcha.verificar(anyString(), anyString())).thenReturn(true);
    }

    @Test
    void loginCriaSessaoEPermiteConsultarUsuarioAtual() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .header("X-Requested-With", "metalab")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","senha":"%s"}
                                """.formatted(ADMIN_EMAIL, ADMIN_SENHA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(ADMIN_EMAIL))
                .andReturn();

        MockHttpSession sessao = (MockHttpSession) login.getRequest().getSession(false);
        assertNotNull(sessao);

        mockMvc.perform(get("/api/auth/me").session(sessao)
                        .header("X-Requested-With", "metalab"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("ADMIN"));
    }

    @Test
    void loginBloqueiaDepoisDeCincoSenhasErradas() throws Exception {
        RequestPostProcessor mesmoIp = request -> {
            request.setRemoteAddr("192.0.2.41");
            return request;
        };
        String corpo = """
                {"email":"tentativa@integration.metalab","senha":"senha-incorreta"}
                """;

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .with(mesmoIp)
                            .header("X-Requested-With", "metalab")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(corpo))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/login")
                        .with(mesmoIp)
                        .header("X-Requested-With", "metalab")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void cadastroPublicoGravaEventoNaOutboxSemExporDadosPessoais() throws Exception {
        Instant agora = Instant.now();
        String slug = "campanha-integracao";
        campanhas.criar(new CampanhaRequest(
                "Campanha de Integração",
                slug,
                agora.minusSeconds(60),
                agora.plusSeconds(3600),
                CampanhaStatus.ATIVA,
                null
        ));
        var webhookCriado = webhooks.criar(new WebhookCriacaoRequest(
                "Destino de teste",
                "https://hooks.example.com/metalab",
                List.of("participacao.criada")
        ));
        String segredoSalvo = jdbc.queryForObject(
                "SELECT segredo_cifrado FROM webhooks WHERE id = ?", String.class, webhookCriado.id());
        assertNotNull(segredoSalvo);
        assertFalse(segredoSalvo.equals(webhookCriado.segredo()));
        assertEquals(webhookCriado.segredo(), webhookCriptografia.decifrar(segredoSalvo));

        mockMvc.perform(post("/api/campanhas/{slug}/participacoes", slug)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome":"Maria da Silva",
                                  "email":"maria@example.com",
                                  "telefone":"61999999999",
                                  "cpf":"52998224725",
                                  "faixaEtaria":"ADULTO",
                                  "responsavelNome":null,
                                  "aceite":true,
                                  "captchaToken":"captcha-ok"
                                }
                                """))
                .andExpect(status().isCreated());

        Integer quantidade = jdbc.queryForObject(
                "SELECT COUNT(*) FROM webhook_logs WHERE evento = 'participacao.criada'",
                Integer.class);
        assertEquals(1, quantidade);

        String payload = jdbc.queryForObject(
                "SELECT CAST(payload AS text) FROM webhook_logs LIMIT 1",
                String.class);
        assertNotNull(payload);
        assertFalse(payload.contains("maria@example.com"));
        assertFalse(payload.contains("52998224725"));
    }

    @Test
    void entregaWebhookComSucessoEAtualizaEstadoDaFila() throws Exception {
        Instant agora = Instant.now();
        String slug = "campanha-webhook";
        campanhas.criar(new CampanhaRequest(
                "Campanha Webhook",
                slug,
                agora.minusSeconds(30),
                agora.plusSeconds(3600),
                CampanhaStatus.ATIVA,
                null
        ));
        webhooks.criar(new WebhookCriacaoRequest(
                "Destino de entrega",
                "https://hooks.example.com/metalab",
                List.of("participacao.criada")
        ));

        // Insere um evento de teste no mesmo formato criado pelo serviço de participação.
        jdbc.update("""
                INSERT INTO webhook_logs
                    (webhook_id, evento, event_id, payload, status, tentativas, proxima_tentativa, criado_em)
                SELECT id, 'participacao.criada', ?, CAST(? AS jsonb),
                       'PENDENTE', 0, now(), now()
                FROM webhooks
                """,
                UUID.randomUUID(),
                "{\"evento\":\"participacao.criada\",\"dados\":{\"campanhaSlug\":\"campanha-webhook\"}}");

        when(webhookHttp.enviar(anyString(), any(UUID.class), anyString(), anyString(), anyString()))
                .thenReturn(204);

        boolean processou = fila.processarProximo();

        assertTrue(processou);
        String estado = jdbc.queryForObject(
                "SELECT status FROM webhook_logs LIMIT 1",
                String.class);
        assertEquals("ENVIADO", estado);
        Integer tentativas = jdbc.queryForObject(
                "SELECT tentativas FROM webhook_logs LIMIT 1",
                Integer.class);
        assertEquals(1, tentativas);
    }

    @Test
    void cadastroPublicoBloqueiaExcessoPorIpMesmoQuandoCaptchaFalha() throws Exception {
        RequestPostProcessor mesmoIp = request -> {
            request.setRemoteAddr("198.51.100.42");
            return request;
        };
        when(captcha.verificar(anyString(), anyString())).thenReturn(false);

        String corpo = """
                {
                  "nome":"Maria da Silva",
                  "email":"maria@example.com",
                  "telefone":"61999999999",
                  "cpf":"52998224725",
                  "faixaEtaria":"ADULTO",
                  "responsavelNome":null,
                  "aceite":true,
                  "captchaToken":"captcha-invalido"
                }
                """;

        for (int i = 0; i < 120; i++) {
            mockMvc.perform(post("/api/campanhas/campanha-rate-limit/participacoes")
                            .with(mesmoIp)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(corpo))
                    .andExpect(status().isBadRequest());
        }

        mockMvc.perform(post("/api/campanhas/campanha-rate-limit/participacoes")
                        .with(mesmoIp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isTooManyRequests());

        Integer falhas = jdbc.queryForObject(
                "SELECT falhas FROM rate_limit_tentativas LIMIT 1",
                Integer.class);
        assertEquals(120, falhas);
    }

    @Test
    void erroNoDestinoReagendaWebhookComBackoff() throws Exception {
        webhooks.criar(new WebhookCriacaoRequest(
                "Destino indisponível",
                "https://hooks.example.com/falha",
                List.of("participacao.criada")
        ));
        jdbc.update("""
                INSERT INTO webhook_logs
                    (webhook_id, evento, event_id, payload, status, tentativas, proxima_tentativa, criado_em)
                SELECT id, 'participacao.criada', ?, CAST(? AS jsonb),
                       'PENDENTE', 0, now(), now()
                FROM webhooks
                """,
                UUID.randomUUID(),
                "{\"evento\":\"participacao.criada\"}");

        when(webhookHttp.enviar(anyString(), any(UUID.class), anyString(), anyString(), anyString()))
                .thenReturn(503);

        assertTrue(fila.processarProximo());
        String estado = jdbc.queryForObject("SELECT status FROM webhook_logs LIMIT 1", String.class);
        Integer tentativas = jdbc.queryForObject("SELECT tentativas FROM webhook_logs LIMIT 1", Integer.class);
        assertEquals("PENDENTE", estado);
        assertEquals(1, tentativas);
        assertFalse(fila.processarProximo());
    }

    @Test
    void sorteioConcluidoGeraEventoSemDadosPessoaisDosGanhadores() throws Exception {
        Instant agora = Instant.now();
        String slug = "campanha-sorteio-webhook";
        campanhas.criar(new CampanhaRequest(
                "Campanha Sorteio",
                slug,
                agora.minusSeconds(60),
                agora.plusSeconds(3600),
                CampanhaStatus.ATIVA,
                null
        ));
        webhooks.criar(new WebhookCriacaoRequest(
                "Destino de sorteios",
                "https://hooks.example.com/sorteios",
                List.of("sorteio.realizado")
        ));

        mockMvc.perform(post("/api/campanhas/{slug}/participacoes", slug)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome":"João de Souza",
                                  "email":"joao@example.com",
                                  "telefone":"61988887777",
                                  "cpf":"52998224725",
                                  "faixaEtaria":"ADULTO",
                                  "responsavelNome":null,
                                  "aceite":true,
                                  "captchaToken":"captcha-ok"
                                }
                                """))
                .andExpect(status().isCreated());

        Long campanhaId = jdbc.queryForObject(
                "SELECT id FROM campanhas WHERE slug = ?", Long.class, slug);
        sorteios.executar(campanhaId, "Vale-presente", 1, ADMIN_EMAIL);

        Integer quantidade = jdbc.queryForObject(
                "SELECT COUNT(*) FROM webhook_logs WHERE evento = 'sorteio.realizado'",
                Integer.class);
        assertEquals(1, quantidade);

        String payload = jdbc.queryForObject(
                "SELECT CAST(payload AS text) FROM webhook_logs WHERE evento = 'sorteio.realizado'",
                String.class);
        assertFalse(payload.contains("joao@example.com"));
        assertFalse(payload.contains("52998224725"));
        assertTrue(payload.contains("Vale-presente"));
    }

}

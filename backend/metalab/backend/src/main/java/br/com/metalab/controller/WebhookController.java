package br.com.metalab.controller;

import br.com.metalab.service.WebhookAdminService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/webhooks")
public class WebhookController {

    private final WebhookAdminService service;

    public WebhookController(WebhookAdminService service) {
        this.service = service;
    }

    @GetMapping
    public List<WebhookResposta> listar() {
        return service.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WebhookCriadoResposta criar(@Valid @RequestBody WebhookCriacaoRequest req) {
        return service.criar(req);
    }

    @PatchMapping("/{id}/status")
    public WebhookResposta alterarStatus(
            @PathVariable Long id,
            @Valid @RequestBody WebhookStatusRequest req
    ) {
        return service.alterarStatus(id, req.ativo());
    }
}

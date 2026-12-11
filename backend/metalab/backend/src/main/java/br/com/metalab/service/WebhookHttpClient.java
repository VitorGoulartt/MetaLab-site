package br.com.metalab.service;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

@Component
public class WebhookHttpClient {

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    public int enviar(String url, UUID eventId, String evento, String payload, String segredo)
            throws IOException, InterruptedException {
        URI uri = URI.create(url);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
            throw new IllegalArgumentException("Destino de webhook inválido.");
        }
        validarDestinoPublico(uri.getHost());

        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("User-Agent", "MetaLab-Webhooks/1.0")
                .header("X-MetaLab-Event", evento)
                .header("X-MetaLab-Event-Id", eventId.toString())
                .header("X-MetaLab-Signature", "sha256=" + assinatura(payload, segredo))
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();

        HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
        return response.statusCode();
    }

    private void validarDestinoPublico(String host) throws IOException {
        InetAddress[] enderecos = InetAddress.getAllByName(host);
        if (enderecos.length == 0) {
            throw new UnknownHostException("O domínio do webhook não foi resolvido.");
        }
        for (InetAddress endereco : enderecos) {
            if (!enderecoPublico(endereco)) {
                throw new IOException("Destino de webhook aponta para endereço de rede privada ou reservada.");
            }
        }
    }

    private boolean enderecoPublico(InetAddress endereco) {
        if (endereco.isAnyLocalAddress() || endereco.isLoopbackAddress()
                || endereco.isLinkLocalAddress() || endereco.isSiteLocalAddress()
                || endereco.isMulticastAddress()) {
            return false;
        }

        byte[] bytes = endereco.getAddress();
        if (endereco instanceof Inet4Address) {
            int a = bytes[0] & 0xff;
            int b = bytes[1] & 0xff;
            int c = bytes[2] & 0xff;
            return !(a == 0 || a == 10 || a == 127 || a >= 224
                    || (a == 100 && b >= 64 && b <= 127)
                    || (a == 169 && b == 254)
                    || (a == 172 && b >= 16 && b <= 31)
                    || (a == 192 && (b == 0 || b == 168))
                    || (a == 198 && (b == 18 || b == 19 || b == 51))
                    || (a == 203 && b == 0 && c == 113));
        }
        if (endereco instanceof Inet6Address) {
            return (bytes[0] & 0xfe) != 0xfc;
        }
        return false;
    }

    private String assinatura(String payload, String segredo) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(segredo.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Não foi possível assinar o webhook.", e);
        }
    }
}

package br.com.metalab.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Cifra segredos de destinos de webhook sem armazená-los em texto puro. */
@Service
public class WebhookCriptografiaService {

    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private final SecureRandom random = new SecureRandom();
    private final SecretKeySpec chave;

    public WebhookCriptografiaService(@Value("${metalab.webhook.chave}") String chaveBase64) {
        try {
            byte[] chaveBase = Base64.getDecoder().decode(chaveBase64.trim());
            byte[] contexto = "metalab:webhook-secret:v1".getBytes(StandardCharsets.UTF_8);
            byte[] material = new byte[chaveBase.length + contexto.length];
            System.arraycopy(chaveBase, 0, material, 0, chaveBase.length);
            System.arraycopy(contexto, 0, material, chaveBase.length, contexto.length);
            this.chave = new SecretKeySpec(
                    MessageDigest.getInstance("SHA-256").digest(material), "AES");
            Arrays.fill(material, (byte) 0);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Não foi possível preparar a chave de webhooks.", e);
        }
    }

    public String cifrar(String texto) {
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, chave, new GCMParameterSpec(TAG_BITS, iv));
            byte[] cifrado = cipher.doFinal(texto.getBytes(StandardCharsets.UTF_8));
            byte[] saida = new byte[iv.length + cifrado.length];
            System.arraycopy(iv, 0, saida, 0, iv.length);
            System.arraycopy(cifrado, 0, saida, iv.length, cifrado.length);
            return Base64.getEncoder().encodeToString(saida);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao cifrar segredo do webhook.", e);
        }
    }

    public String decifrar(String textoCifrado) {
        try {
            byte[] entrada = Base64.getDecoder().decode(textoCifrado);
            if (entrada.length <= IV_BYTES) {
                throw new IllegalArgumentException("Texto cifrado inválido.");
            }
            byte[] iv = Arrays.copyOfRange(entrada, 0, IV_BYTES);
            byte[] dados = Arrays.copyOfRange(entrada, IV_BYTES, entrada.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, chave, new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(dados), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Falha ao decifrar segredo do webhook.", e);
        }
    }
}

package org.example.util;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

/**
 * Criptografia das cópias temporárias usadas durante a leitura de planilhas.
 *
 * <p>Usa AES-256-GCM com uma chave aleatória gerada a cada execução e mantida
 * apenas em memória. Não há senha nem chave persistida em disco: a cópia só
 * pode ser decifrada pelo próprio processo que a criou. Se o programa for
 * encerrado abruptamente, o arquivo criptografado restante é removido pela
 * limpeza de temporários.</p>
 */
public final class CriptografiaTemporarios {

    private static final String TRANSFORMACAO = "AES/GCM/NoPadding";
    private static final int TAMANHO_CHAVE = 256;
    private static final int TAMANHO_IV = 12;
    private static final int TAMANHO_TAG_BITS = 128;
    private static final int TAMANHO_TAG_BYTES = TAMANHO_TAG_BITS / 8;
    private static final byte[] MARCA = "CDT1".getBytes(StandardCharsets.US_ASCII);

    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final SecretKey CHAVE = gerarChave();

    private CriptografiaTemporarios() {
    }

    private static SecretKey gerarChave() {
        try {
            KeyGenerator gerador = KeyGenerator.getInstance("AES");
            gerador.init(TAMANHO_CHAVE, ALEATORIO);
            return gerador.generateKey();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Não foi possível gerar a chave de criptografia.", e);
        }
    }

    /** Criptografa os bytes no formato {@code CDT1 + IV + texto cifrado + tag GCM}. */
    public static byte[] criptografar(byte[] dados) {
        try {
            byte[] iv = new byte[TAMANHO_IV];
            ALEATORIO.nextBytes(iv);

            Cipher cifra = Cipher.getInstance(TRANSFORMACAO);
            cifra.init(Cipher.ENCRYPT_MODE, CHAVE, new GCMParameterSpec(TAMANHO_TAG_BITS, iv));
            byte[] cifrados = cifra.doFinal(dados);

            byte[] saida = new byte[MARCA.length + iv.length + cifrados.length];
            System.arraycopy(MARCA, 0, saida, 0, MARCA.length);
            System.arraycopy(iv, 0, saida, MARCA.length, iv.length);
            System.arraycopy(cifrados, 0, saida, MARCA.length + iv.length, cifrados.length);
            return saida;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Não foi possível criptografar o arquivo temporário.", e);
        }
    }

    /** Decifra e valida um arquivo temporário gerado por este processo. */
    public static byte[] decifrar(byte[] dados) throws IOException {
        int minimo = MARCA.length + TAMANHO_IV + TAMANHO_TAG_BYTES;
        if (dados == null || dados.length < minimo
                || !Arrays.equals(Arrays.copyOf(dados, MARCA.length), MARCA)) {
            throw new IOException("Arquivo temporário criptografado inválido.");
        }
        try {
            byte[] iv = Arrays.copyOfRange(dados, MARCA.length, MARCA.length + TAMANHO_IV);
            byte[] cifrados = Arrays.copyOfRange(dados, MARCA.length + TAMANHO_IV, dados.length);

            Cipher cifra = Cipher.getInstance(TRANSFORMACAO);
            cifra.init(Cipher.DECRYPT_MODE, CHAVE, new GCMParameterSpec(TAMANHO_TAG_BITS, iv));
            return cifra.doFinal(cifrados);
        } catch (GeneralSecurityException e) {
            throw new IOException("Não foi possível decifrar o arquivo temporário.", e);
        }
    }

    /** Criptografa o conteúdo de {@code origem} em {@code destino}. */
    public static void criptografar(Path origem, Path destino) throws IOException {
        Files.write(destino, criptografar(Files.readAllBytes(origem)));
    }

    /** Lê e decifra um arquivo temporário. */
    public static byte[] decifrar(Path origem) throws IOException {
        return decifrar(Files.readAllBytes(origem));
    }
}

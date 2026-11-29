package autenticacao;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hash de senha com PBKDF2-HMAC-SHA256 e sal aleatório (corrige A-08).
 *
 * <p>Formato armazenado: {@code pbkdf2$<iteracoes>$<sal-base64>$<hash-base64>}.
 * A senha em texto puro nunca é gravada no banco nem enviada na consulta SQL.
 */
public final class HashSenha {

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final String PREFIXO = "pbkdf2";
    private static final int ITERACOES = 120_000;
    private static final int TAMANHO_SAL = 16;
    private static final int TAMANHO_HASH_BITS = 256;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private HashSenha() {
    }

    /**
     * Gera o hash para armazenar no banco.
     *
     * @param senha senha em texto puro (o array não é alterado)
     * @return texto no formato descrito na classe
     */
    public static String gerar(char[] senha) {
        byte[] sal = new byte[TAMANHO_SAL];
        ALEATORIO.nextBytes(sal);
        byte[] hash = derivar(senha, sal, ITERACOES);
        Base64.Encoder b64 = Base64.getEncoder();
        return PREFIXO + "$" + ITERACOES + "$" + b64.encodeToString(sal) + "$" + b64.encodeToString(hash);
    }

    /**
     * Confere a senha contra um hash armazenado, em tempo constante.
     *
     * @return {@code false} se a senha não confere ou se o hash armazenado estiver mal formado
     */
    public static boolean verificar(char[] senha, String armazenado) {
        if (armazenado == null) {
            return false;
        }
        String[] partes = armazenado.split("\\$");
        if (partes.length != 4 || !PREFIXO.equals(partes[0])) {
            return false;
        }
        try {
            int iteracoes = Integer.parseInt(partes[1]);
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            byte[] calculado = derivar(senha, sal, iteracoes);
            return MessageDigest.isEqual(esperado, calculado);
        } catch (IllegalArgumentException formatoInvalido) {
            // Hash corrompido no banco: tratado como credencial que não confere, nunca como sucesso.
            return false;
        }
    }

    private static byte[] derivar(char[] senha, byte[] sal, int iteracoes) {
        PBEKeySpec spec = new PBEKeySpec(senha, sal, iteracoes, TAMANHO_HASH_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            // Algoritmo obrigatório em toda JVM desde o Java 8: se faltar, é erro de ambiente.
            throw new IllegalStateException("PBKDF2 indisponível nesta JVM", e);
        } finally {
            spec.clearPassword();
        }
    }

    /** Apaga uma cópia de senha da memória após o uso (mitigação parcial de A-17). */
    static void apagar(char[] senha) {
        if (senha != null) {
            Arrays.fill(senha, '\0');
        }
    }
}

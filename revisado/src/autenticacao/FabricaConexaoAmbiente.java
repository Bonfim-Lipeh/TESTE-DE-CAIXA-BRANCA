package autenticacao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import java.util.Objects;

/**
 * Versão revisada de {@code AutenticacaoLegada.abrirConexao()}.
 *
 * <ul>
 *   <li>A-02: URL, usuário e senha vêm de variáveis de ambiente, não do código-fonte.</li>
 *   <li>A-03: o usuário do banco é configurável; o README orienta usar uma conta só com SELECT.</li>
 *   <li>A-04/A-09: falhas viram {@link SQLException} propagada; o método nunca devolve {@code null}.</li>
 *   <li>A-19: tempo máximo de espera pela conexão.</li>
 * </ul>
 */
public final class FabricaConexaoAmbiente implements FabricaConexao {

    public static final String VAR_URL = "AUTH_DB_URL";
    public static final String VAR_USUARIO = "AUTH_DB_USER";
    public static final String VAR_SENHA = "AUTH_DB_PASSWORD";

    /** Segundos de espera ao abrir a conexão (A-19). */
    static final int TIMEOUT_CONEXAO_SEGUNDOS = 5;

    private final String url;
    private final String usuario;
    private final String senha;

    /** Lê a configuração das variáveis de ambiente do processo. */
    public FabricaConexaoAmbiente() {
        this(System.getenv());
    }

    /**
     * Lê a configuração de um mapa (permite testar sem alterar o ambiente real).
     *
     * @param ambiente pares nome/valor no formato das variáveis de ambiente
     * @throws ConfiguracaoInvalidaException se alguma variável obrigatória faltar
     */
    public FabricaConexaoAmbiente(Map<String, String> ambiente) {
        Objects.requireNonNull(ambiente, "ambiente");
        this.url = obrigatoria(ambiente, VAR_URL);
        this.usuario = obrigatoria(ambiente, VAR_USUARIO);
        // A senha pode ser vazia em bancos locais de teste, mas a variável precisa existir.
        String s = ambiente.get(VAR_SENHA);
        if (s == null) {
            throw new ConfiguracaoInvalidaException("Variável de ambiente ausente: " + VAR_SENHA);
        }
        this.senha = s;
    }

    private static String obrigatoria(Map<String, String> ambiente, String nome) {
        String valor = ambiente.get(nome);
        if (valor == null || valor.trim().isEmpty()) {
            // A mensagem cita só o NOME da variável, nunca o valor.
            throw new ConfiguracaoInvalidaException("Variável de ambiente ausente ou vazia: " + nome);
        }
        return valor;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Diferente do original, não há {@code catch} aqui: quem chama decide como tratar a
     * falha e ela nunca é escondida.
     */
    @Override
    public Connection abrirConexao() throws SQLException {
        DriverManager.setLoginTimeout(TIMEOUT_CONEXAO_SEGUNDOS);
        return DriverManager.getConnection(url, usuario, senha);
    }
}

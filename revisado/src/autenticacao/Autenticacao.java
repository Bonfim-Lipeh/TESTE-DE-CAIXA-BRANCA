package autenticacao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Versão revisada de {@code AutenticacaoLegada.autenticar(...)} (ver {@code original/original.java}).
 *
 * <p>Resumo das correções (IDs da planilha PLANO_DE_TESTE.xlsx):
 * <ul>
 *   <li>A-01: consulta parametrizada ({@link PreparedStatement}); a entrada não altera o SQL.</li>
 *   <li>A-05/A-09: falha técnica vira {@link AutenticacaoException} registrada em log, nunca "senha errada".</li>
 *   <li>A-06/A-11/A-12: sem atributos mutáveis; cada chamada devolve um {@link ResultadoAutenticacao}.</li>
 *   <li>A-07: Connection, PreparedStatement e ResultSet fechados por try-with-resources.</li>
 *   <li>A-08: a senha é conferida contra hash PBKDF2 na aplicação, não comparada no SQL.</li>
 *   <li>A-10: entrada validada antes de abrir conexão (null, vazio/branco, mais de 100 caracteres).</li>
 *   <li>A-13: conexão obtida de uma {@link FabricaConexao} injetada.</li>
 *   <li>A-16/A-21: SQL em constante; nomes que dizem o que guardam.</li>
 *   <li>A-19: timeout de consulta.</li>
 *   <li>A-20: nome ausente não vira "null" na tela; unicidade garantida pelo esquema (UNIQUE).</li>
 * </ul>
 *
 * <p>A classe não guarda estado entre chamadas e pode ser compartilhada entre threads.
 */
public final class Autenticacao {

    private static final Logger LOG = Logger.getLogger(Autenticacao.class.getName());

    /** Tamanho máximo aceito para usuário e senha (A-10). */
    static final int TAMANHO_MAXIMO = 100;

    /** Segundos de espera pela consulta (A-19). */
    static final int TIMEOUT_CONSULTA_SEGUNDOS = 5;

    private static final String SQL_BUSCA_USUARIO =
            "SELECT nome, senha_hash FROM usuarios WHERE usuario = ?";

    /**
     * Hash de uma senha qualquer, conferido quando o usuário não existe, para que a resposta
     * leve o mesmo tempo nos dois casos e não revele quais logins existem.
     */
    private static final String HASH_FICTICIO = HashSenha.gerar("senha-ficticia".toCharArray());

    private final FabricaConexao fabrica;

    /**
     * @param fabrica origem das conexões; em produção, {@link FabricaConexaoAmbiente}
     */
    public Autenticacao(FabricaConexao fabrica) {
        this.fabrica = Objects.requireNonNull(fabrica, "fabrica");
    }

    /**
     * Tenta autenticar um usuário.
     *
     * @param usuario login digitado
     * @param senha   senha digitada
     * @return resultado desta tentativa; nunca {@code null}
     * @throws AutenticacaoException se o banco estiver indisponível ou a consulta falhar;
     *                               a interface deve informar indisponibilidade, não senha incorreta
     */
    public ResultadoAutenticacao autenticar(String usuario, String senha) throws AutenticacaoException {
        // A-10: entrada inválida é recusada antes de qualquer acesso ao banco.
        if (!entradaValida(usuario) || !entradaValida(senha)) {
            return ResultadoAutenticacao.entradaInvalida();
        }

        char[] senhaDigitada = senha.toCharArray();
        try (Connection conexao = Objects.requireNonNull(fabrica.abrirConexao(), "FabricaConexao devolveu null");
             PreparedStatement consulta = conexao.prepareStatement(SQL_BUSCA_USUARIO)) {

            consulta.setQueryTimeout(TIMEOUT_CONSULTA_SEGUNDOS);
            consulta.setString(1, usuario); // A-01: valor enviado como parâmetro, nunca concatenado

            try (ResultSet resultado = consulta.executeQuery()) {
                if (!resultado.next()) {
                    HashSenha.verificar(senhaDigitada, HASH_FICTICIO); // mesmo custo do caso "senha errada"
                    return ResultadoAutenticacao.credenciaisInvalidas();
                }
                String hashArmazenado = resultado.getString("senha_hash");
                String nome = resultado.getString("nome");

                if (!HashSenha.verificar(senhaDigitada, hashArmazenado)) {
                    return ResultadoAutenticacao.credenciaisInvalidas();
                }
                // A-20: sem nome cadastrado, exibe o próprio login em vez de "null".
                String nomeExibicao = (nome == null || nome.trim().isEmpty()) ? usuario : nome;
                return ResultadoAutenticacao.autenticado(nomeExibicao);
            }
        } catch (SQLException e) {
            // A-05: o erro é registrado (sem usuário nem senha) e propagado, nunca ignorado.
            LOG.log(Level.WARNING, "Falha técnica na autenticação (SQLState={0}): {1}",
                    new Object[] {e.getSQLState(), e.getMessage()});
            throw new AutenticacaoException("Serviço de autenticação indisponível. Tente novamente mais tarde.", e);
        } finally {
            HashSenha.apagar(senhaDigitada); // A-17: apaga a cópia em char[]
        }
    }

    /** @return {@code true} se o texto não é nulo, não é só espaços e cabe no limite */
    static boolean entradaValida(String texto) {
        return texto != null && !texto.trim().isEmpty() && texto.length() <= TAMANHO_MAXIMO;
    }
}

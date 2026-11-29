package autenticacao;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Origem das conexões usadas pela autenticação.
 *
 * <p>Corrige A-13 (responsabilidades misturadas): a regra de autenticação deixa de
 * conhecer URL, usuário e senha do banco. Em produção usa-se {@link FabricaConexaoAmbiente};
 * nos testes, qualquer implementação (inclusive um dublê) pode ser injetada.
 */
public interface FabricaConexao {

    /**
     * Abre uma nova conexão. O chamador é responsável por fechá-la (try-with-resources).
     *
     * @return conexão aberta, nunca {@code null}
     * @throws SQLException se o banco estiver indisponível ou recusar a conexão
     */
    Connection abrirConexao() throws SQLException;
}

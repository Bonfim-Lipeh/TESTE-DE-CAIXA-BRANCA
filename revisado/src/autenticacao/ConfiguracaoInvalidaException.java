package autenticacao;

/** Configuração de acesso ao banco ausente ou inválida (ex.: variável de ambiente faltando). */
public class ConfiguracaoInvalidaException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    public ConfiguracaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}

package autenticacao;

/**
 * Falha técnica durante a autenticação (banco indisponível, erro de SQL, timeout).
 *
 * <p>Corrige A-05: no original, esses erros eram engolidos e viravam "senha incorreta".
 * Com uma exceção própria, a interface pode mostrar "serviço indisponível, tente mais tarde".
 */
public class AutenticacaoException extends Exception {

    private static final long serialVersionUID = 1L;

    public AutenticacaoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}

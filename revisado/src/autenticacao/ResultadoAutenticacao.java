package autenticacao;

import java.util.Objects;

/**
 * Resultado imutável de UMA tentativa de autenticação.
 *
 * <p>Corrige A-06, A-11 e A-12: o original guardava {@code autenticado} e
 * {@code ultimoUsuario} em atributos que nunca eram reiniciados e podiam ser vistos por
 * outra chamada. Aqui cada tentativa devolve seu próprio objeto, sem estado compartilhado.
 *
 * <p>Também separa os motivos de recusa, para que a interface mostre a mensagem certa:
 * {@link Situacao#ENTRADA_INVALIDA} ("preencha usuário e senha") é diferente de
 * {@link Situacao#CREDENCIAIS_INVALIDAS} ("usuário ou senha incorretos").
 */
public final class ResultadoAutenticacao {

    /** Motivo do resultado. */
    public enum Situacao {
        AUTENTICADO,
        CREDENCIAIS_INVALIDAS,
        ENTRADA_INVALIDA
    }

    private final Situacao situacao;
    private final String nomeExibicao;

    private ResultadoAutenticacao(Situacao situacao, String nomeExibicao) {
        this.situacao = situacao;
        this.nomeExibicao = nomeExibicao;
    }

    static ResultadoAutenticacao autenticado(String nomeExibicao) {
        return new ResultadoAutenticacao(Situacao.AUTENTICADO, Objects.requireNonNull(nomeExibicao));
    }

    static ResultadoAutenticacao credenciaisInvalidas() {
        return new ResultadoAutenticacao(Situacao.CREDENCIAIS_INVALIDAS, "");
    }

    static ResultadoAutenticacao entradaInvalida() {
        return new ResultadoAutenticacao(Situacao.ENTRADA_INVALIDA, "");
    }

    /** @return {@code true} somente se esta tentativa autenticou */
    public boolean isAutenticado() {
        return situacao == Situacao.AUTENTICADO;
    }

    /** @return motivo do resultado */
    public Situacao getSituacao() {
        return situacao;
    }

    /**
     * Nome para exibir na interface (coluna {@code nome}); vazio quando não autenticado.
     * Substitui {@code getUltimoUsuario()} (A-21: o nome antigo sugeria o login).
     */
    public String getNomeExibicao() {
        return nomeExibicao;
    }

    @Override
    public String toString() {
        return situacao + (nomeExibicao.isEmpty() ? "" : " (" + nomeExibicao + ")");
    }
}

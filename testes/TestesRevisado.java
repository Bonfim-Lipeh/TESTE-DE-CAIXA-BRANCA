import autenticacao.Autenticacao;
import autenticacao.AutenticacaoException;
import autenticacao.ConfiguracaoInvalidaException;
import autenticacao.FabricaConexao;
import autenticacao.FabricaConexaoAmbiente;
import autenticacao.ResultadoAutenticacao;
import autenticacao.ResultadoAutenticacao.Situacao;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.LogManager;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.text.MessageFormat;
import suporte.BancoTeste;
import suporte.DriverDuble;
import suporte.Relatorio;
import suporte.Relatorio.Obs;

/**
 * Executa a mesma matriz de testes contra a versão REVISADA (revisado/src).
 *
 * <p>A fábrica de conexões usa a mesma URL jdbc:mysql do original, atendida pelo DriverDuble,
 * para que as duas versões rodem exatamente no mesmo banco de teste. Os logs da classe
 * revisada são capturados e mostrados no resultado observado, comprovando que os erros
 * não são mais engolidos.
 */
public final class TestesRevisado {

    /** Configuração de teste (valores fictícios; o dublê ignora usuário e senha). */
    private static final Map<String, String> AMBIENTE = new HashMap<>();

    static {
        AMBIENTE.put(FabricaConexaoAmbiente.VAR_URL, "jdbc:mysql://localhost:3306/loja");
        AMBIENTE.put(FabricaConexaoAmbiente.VAR_USUARIO, "auth_app");
        AMBIENTE.put(FabricaConexaoAmbiente.VAR_SENHA, "senha-de-teste-local");
    }

    private static volatile String ultimoLog;

    /** Referência forte: sem ela o logger (e o handler de captura) pode ser coletado pelo GC. */
    private static final Logger LOG_AUTENTICACAO = Logger.getLogger("autenticacao");

    private TestesRevisado() {
    }

    public static void main(String[] args) throws Exception {
        capturarLogs();
        DriverDuble.registrar();
        Relatorio r = new Relatorio("revisado", "TESTES DO REVISADO — autenticacao.Autenticacao (revisado/src)");

        r.caso("CT-01", () -> {
            BancoTeste.prepararRevisado();
            try (Connection c = fabrica().abrirConexao()) {
                return Obs.se(c != null, c == null ? "retornou null" : "Connection não nula (fechada pelo try-with-resources)");
            }
        });

        r.caso("CT-02", () -> {
            BancoTeste.prepararRevisado();
            DriverDuble.simularIndisponivel(true);
            try (Connection c = fabrica().abrirConexao()) {
                return Obs.se(false, "retornou " + c + " sem exceção");
            } catch (SQLException e) {
                return Obs.se(true, "lançou SQLException [SQLState " + e.getSQLState() + "]: " + e.getMessage());
            }
        });

        r.caso("CT-03", () -> esperar("ana", "Ana@2024", Situacao.AUTENTICADO, "Ana Souza"));
        r.caso("CT-04", () -> esperar("ana", "errada", Situacao.CREDENCIAIS_INVALIDAS, ""));
        r.caso("CT-05", () -> esperar("zeca", "qualquer", Situacao.CREDENCIAIS_INVALIDAS, ""));
        r.caso("CT-06", () -> esperar("", "", Situacao.ENTRADA_INVALIDA, ""));
        r.caso("CT-07", () -> esperar("ana' -- ", "x", Situacao.CREDENCIAIS_INVALIDAS, ""));
        r.caso("CT-08", () -> esperar("x' OR '1'='1' -- ", "x", Situacao.CREDENCIAIS_INVALIDAS, ""));
        r.caso("CT-09", () -> esperar("carla", "d'Avila#1", Situacao.AUTENTICADO, "Carla Dias"));

        r.caso("CT-10", () -> {
            BancoTeste.prepararRevisado();
            DriverDuble.simularIndisponivel(true);
            return esperarExcecao(new Autenticacao(fabrica()), "ana", "Ana@2024", "");
        });

        r.caso("CT-11", () -> {
            BancoTeste.prepararRevisado();
            Autenticacao a = new Autenticacao(fabrica());
            ResultadoAutenticacao primeira = a.autenticar("ana", "Ana@2024");
            ResultadoAutenticacao segunda = a.autenticar("bruno", "errada");
            boolean ok = primeira.isAutenticado() && segunda.getSituacao() == Situacao.CREDENCIAIS_INVALIDAS
                    && segunda.getNomeExibicao().isEmpty();
            return Obs.se(ok, "1ª=" + primeira + "; 2ª=" + segunda + "; nome da 2ª=\"" + segunda.getNomeExibicao() + "\"");
        });

        r.caso("CT-12", () -> {
            BancoTeste.prepararRevisado();
            Autenticacao a = new Autenticacao(fabrica());
            ResultadoAutenticacao primeira = a.autenticar("ana", "Ana@2024");
            DriverDuble.simularIndisponivel(true);
            return esperarExcecao(a, "bruno", "x", "1ª=" + primeira + "; ");
        });

        r.caso("CT-13", () -> {
            BancoTeste.prepararRevisado();
            Autenticacao a = new Autenticacao(fabrica());
            int sucessos = 0;
            for (int i = 0; i < 5; i++) {
                if (a.autenticar("ana", "Ana@2024").isAutenticado()) {
                    sucessos++;
                }
            }
            int abertas = DriverDuble.conexoesAbertas();
            return Obs.se(sucessos == 5 && abertas == 0, "logins bem-sucedidos=" + sucessos + "; conexões criadas="
                    + DriverDuble.conexoesCriadas() + "; ainda abertas=" + abertas);
        });

        r.caso("CT-14", () -> esperar(null, "x", Situacao.ENTRADA_INVALIDA, ""));

        r.caso("CT-15", () -> {
            BancoTeste.prepararRevisado();
            ResultadoAutenticacao res = new Autenticacao(fabrica()).autenticar("ana", "Ana@2024");
            String gravado = BancoTeste.valor("senha_hash", "ana");
            boolean semTextoPuro = gravado != null && gravado.startsWith("pbkdf2$") && !gravado.contains("Ana@2024");
            return Obs.se(res.isAutenticado() && semTextoPuro, res + "; valor gravado no banco: "
                    + gravado.substring(0, Math.min(30, gravado.length())) + "... (" + gravado.length() + " caracteres)");
        });

        r.caso("CT-16", () -> {
            Map<String, String> incompleto = new HashMap<>(AMBIENTE);
            incompleto.remove(FabricaConexaoAmbiente.VAR_URL);
            try {
                new FabricaConexaoAmbiente(incompleto);
                return Obs.se(false, "nenhuma exceção com AUTH_DB_URL ausente");
            } catch (ConfiguracaoInvalidaException e) {
                return Obs.se(e.getMessage().contains("AUTH_DB_URL"), "ConfiguracaoInvalidaException: " + e.getMessage());
            }
        });

        r.caso("CT-17", () -> esperar(TestesOriginal.repetir('u', 101), "x", Situacao.ENTRADA_INVALIDA, ""));
        r.caso("CT-18", () -> esperar("   ", "x", Situacao.ENTRADA_INVALIDA, ""));
        r.caso("CT-19", () -> esperar(TestesOriginal.repetir('u', 100), "x", Situacao.CREDENCIAIS_INVALIDAS, ""));

        int falhas = r.finalizar();
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static FabricaConexao fabrica() {
        return new FabricaConexaoAmbiente(AMBIENTE);
    }

    /**
     * Executa uma tentativa e confere situação, nome, consultas ao banco e conexões abertas.
     * ENTRADA_INVALIDA exige 0 consultas; os demais exigem exatamente 1.
     */
    private static Obs esperar(String usuario, String senha, Situacao situacao, String nome) throws Exception {
        BancoTeste.prepararRevisado();
        ResultadoAutenticacao res = new Autenticacao(fabrica()).autenticar(usuario, senha);
        int consultas = DriverDuble.consultasExecutadas();
        int consultasEsperadas = situacao == Situacao.ENTRADA_INVALIDA ? 0 : 1;
        boolean ok = res.getSituacao() == situacao && res.getNomeExibicao().equals(nome)
                && consultas == consultasEsperadas && DriverDuble.conexoesAbertas() == 0;
        String sql = DriverDuble.ultimaConsulta();
        return Obs.se(ok, res + "; consultas ao banco=" + consultas
                + (sql == null ? "" : "; SQL enviado: " + sql) + "; conexões abertas=" + DriverDuble.conexoesAbertas());
    }

    private static Obs esperarExcecao(Autenticacao a, String usuario, String senha, String prefixo) {
        ultimoLog = null;
        try {
            ResultadoAutenticacao res = a.autenticar(usuario, senha);
            return Obs.se(false, prefixo + "retornou " + res + " sem exceção");
        } catch (AutenticacaoException e) {
            return Obs.se(ultimoLog != null, prefixo + "AutenticacaoException: \"" + e.getMessage()
                    + "\" | causa: " + e.getCause().getClass().getSimpleName() + " | log: " + ultimoLog);
        }
    }

    /** Substitui a saída padrão do java.util.logging por uma captura em memória. */
    private static void capturarLogs() {
        LogManager.getLogManager().reset();
        LOG_AUTENTICACAO.addHandler(new Handler() {
            @Override
            public void publish(LogRecord rec) {
                ultimoLog = rec.getLevel() + " " + MessageFormat.format(rec.getMessage(), rec.getParameters());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
    }
}

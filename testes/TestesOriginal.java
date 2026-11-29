import java.sql.Connection;
import java.sql.SQLException;
import suporte.BancoTeste;
import suporte.DriverDuble;
import suporte.Relatorio;
import suporte.Relatorio.Obs;

/**
 * Executa a matriz de testes contra o código ORIGINAL, sem alterá-lo.
 *
 * <p>O script compila uma cópia temporária de original/original.java com o nome
 * AutenticacaoLegada.java (A-18: o arquivo original não compila com o nome atual).
 * Os casos marcados como FALHOU demonstram defeitos do legado: o esperado é o
 * comportamento correto, e o observado é o que o original realmente faz.
 */
public final class TestesOriginal {

    private TestesOriginal() {
    }

    public static void main(String[] args) throws Exception {
        DriverDuble.registrar();
        Relatorio r = new Relatorio("original",
                "TESTES DO ORIGINAL — AutenticacaoLegada (original/original.java, sem alterações)");

        r.caso("CT-01", () -> {
            BancoTeste.prepararOriginal();
            Connection c = new AutenticacaoLegada().abrirConexao();
            return Obs.se(c != null, c == null ? "retornou null" : "Connection não nula, aberta no banco de teste");
        });

        r.caso("CT-02", () -> {
            BancoTeste.prepararOriginal();
            DriverDuble.simularIndisponivel(true);
            try {
                Connection c = new AutenticacaoLegada().abrirConexao();
                return Obs.se(false, "retornou " + c + " sem exceção nem log; o driver lançou \"Communications link failure\", que foi engolido no catch (L16-18)");
            } catch (Exception e) {
                return Obs.se(true, "exceção: " + e);
            }
        });

        r.caso("CT-03", () -> {
            BancoTeste.prepararOriginal();
            AutenticacaoLegada a = new AutenticacaoLegada();
            boolean ok = a.autenticar("ana", "Ana@2024");
            return Obs.se(ok && "Ana Souza".equals(a.getUltimoUsuario()), "retornou " + ok + "; nome=\"" + a.getUltimoUsuario() + "\"");
        });

        r.caso("CT-04", () -> negado("ana", "errada", true));
        r.caso("CT-05", () -> negado("zeca", "qualquer", false));
        r.caso("CT-06", () -> negado("", "", false));

        r.caso("CT-07", () -> negado("ana' -- ", "x", false));
        r.caso("CT-08", () -> negado("x' OR '1'='1' -- ", "x", false));

        r.caso("CT-09", () -> {
            BancoTeste.prepararOriginal();
            AutenticacaoLegada a = new AutenticacaoLegada();
            boolean ok = a.autenticar("carla", "d'Avila#1");
            SQLException erro = DriverDuble.ultimoErro();
            return Obs.se(ok, "retornou " + ok + "; SQL enviado: " + DriverDuble.ultimaConsulta()
                    + (erro == null ? "" : " | erro engolido pelo catch (L33-35): " + resumo(erro)));
        });

        r.caso("CT-10", () -> {
            BancoTeste.prepararOriginal();
            DriverDuble.simularIndisponivel(true);
            try {
                boolean ok = new AutenticacaoLegada().autenticar("ana", "Ana@2024");
                return Obs.se(false, "retornou " + ok + " sem exceção: a interface mostraria \"senha incorreta\" com o banco fora do ar (NPE na L27 engolida)");
            } catch (Exception e) {
                return Obs.se(true, "exceção: " + e);
            }
        });

        r.caso("CT-11", () -> {
            BancoTeste.prepararOriginal();
            AutenticacaoLegada a = new AutenticacaoLegada();
            boolean primeira = a.autenticar("ana", "Ana@2024");
            boolean segunda = a.autenticar("bruno", "errada");
            return Obs.se(!segunda && a.getUltimoUsuario().isEmpty(),
                    "1ª=" + primeira + "; 2ª=" + segunda + "; nome após a 2ª=\"" + a.getUltimoUsuario() + "\"");
        });

        r.caso("CT-12", () -> {
            BancoTeste.prepararOriginal();
            AutenticacaoLegada a = new AutenticacaoLegada();
            boolean primeira = a.autenticar("ana", "Ana@2024");
            DriverDuble.simularIndisponivel(true);
            try {
                boolean segunda = a.autenticar("bruno", "x");
                return Obs.se(false, "1ª=" + primeira + "; 2ª=" + segunda + " sem exceção, com o banco fora do ar");
            } catch (Exception e) {
                return Obs.se(true, "1ª=" + primeira + "; 2ª lançou " + e);
            }
        });

        r.caso("CT-13", () -> {
            BancoTeste.prepararOriginal();
            AutenticacaoLegada a = new AutenticacaoLegada();
            for (int i = 0; i < 5; i++) {
                a.autenticar("ana", "Ana@2024");
            }
            int abertas = DriverDuble.conexoesAbertas();
            return Obs.se(abertas == 0, "conexões criadas=" + DriverDuble.conexoesCriadas() + "; ainda abertas=" + abertas);
        });

        r.caso("CT-14", () -> rejeitadoAntesDoBanco(null, "x"));

        r.caso("CT-15", () -> Obs.naoSeAplica("o original compara a senha em texto puro no SQL (L25); não há suporte a hash"));
        r.caso("CT-16", () -> Obs.naoSeAplica("a credencial é fixa no código (L14); não há configuração externa para faltar"));

        r.caso("CT-17", () -> rejeitadoAntesDoBanco(repetir('u', 101), "x"));
        r.caso("CT-18", () -> negado("   ", "x", false));

        r.caso("CT-19", () -> {
            BancoTeste.prepararOriginal();
            boolean ok = new AutenticacaoLegada().autenticar(repetir('u', 100), "x");
            int consultas = DriverDuble.consultasExecutadas();
            return Obs.se(!ok && consultas == 1, "retornou " + ok + "; consultas ao banco=" + consultas);
        });

        r.finalizar(); // falhas aqui são esperadas: demonstram os defeitos do legado
    }

    /** Caso que deve negar acesso; opcionalmente confere que o nome ficou vazio. */
    private static Obs negado(String usuario, String senha, boolean conferirNome) throws SQLException {
        BancoTeste.prepararOriginal();
        AutenticacaoLegada a = new AutenticacaoLegada();
        boolean ok = a.autenticar(usuario, senha);
        boolean passou = !ok && (!conferirNome || a.getUltimoUsuario().isEmpty());
        return Obs.se(passou, "retornou " + ok + "; nome=\"" + a.getUltimoUsuario() + "\"; SQL enviado: " + DriverDuble.ultimaConsulta());
    }

    /** Entrada inválida deve ser recusada sem nenhuma consulta ao banco. */
    private static Obs rejeitadoAntesDoBanco(String usuario, String senha) throws SQLException {
        BancoTeste.prepararOriginal();
        boolean ok = new AutenticacaoLegada().autenticar(usuario, senha);
        int consultas = DriverDuble.consultasExecutadas();
        String sql = DriverDuble.ultimaConsulta();
        if (sql != null && sql.length() > 90) {
            sql = sql.substring(0, 60) + "...(" + sql.length() + " caracteres)";
        }
        return Obs.se(!ok && consultas == 0, "retornou " + ok + "; consultas ao banco=" + consultas + "; SQL enviado: " + sql);
    }

    static String repetir(char c, int n) {
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) {
            sb.append(c);
        }
        return sb.toString();
    }

    static String resumo(SQLException e) {
        String msg = e.getMessage() == null ? "" : e.getMessage().split("\\R")[0];
        return e.getClass().getSimpleName() + " [SQLState " + e.getSQLState() + "] " + (msg.length() > 80 ? msg.substring(0, 80) + "..." : msg);
    }
}

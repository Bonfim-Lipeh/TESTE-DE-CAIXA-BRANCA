package suporte;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Programa de testes mínimo e repetível: executa cada caso da matriz (README §7), imprime
 * entrada, pré-condição, esperado, observado e situação, e grava a evidência em
 * {@code evidencias/etapa3/}.
 */
public final class Relatorio {

    /** Metadados da matriz: id -> {método, caminho, tipo, pré-condição, entrada, esperado}. */
    private static final Map<String, String[]> MATRIZ = new LinkedHashMap<>();

    static {
        m("CT-01", "abrirConexao", "CB-A1", "Normal", "Banco de teste disponível", "—", "Connection válida (não nula)");
        m("CT-02", "abrirConexao", "CB-A2", "Erro externo", "Banco indisponível", "—", "Falha sinalizada por exceção com a causa");
        m("CT-03", "autenticar", "CB-A1 + CB-B2", "Normal", "Instância nova", "ana / Ana@2024", "Autenticado; nome \"Ana Souza\"");
        m("CT-04", "autenticar", "CB-B1", "Erro", "Instância nova", "ana / errada", "Acesso negado; nome vazio");
        m("CT-05", "autenticar", "CB-B1", "Erro", "Instância nova", "zeca / qualquer", "Acesso negado");
        m("CT-06", "autenticar", "CB-B1", "Limite", "Instância nova", "\"\" / \"\"", "Acesso negado");
        m("CT-07", "autenticar", "CB-B2", "Inválida (ataque)", "Instância nova", "ana' --  / x", "Acesso negado");
        m("CT-08", "autenticar", "CB-B2", "Inválida (ataque)", "Instância nova", "x' OR '1'='1' --  / x", "Acesso negado");
        m("CT-09", "autenticar", "CB-B4", "Limite", "Instância nova", "carla / d'Avila#1", "Autenticado (senha legítima com apóstrofo)");
        m("CT-10", "autenticar", "CB-A2 + CB-B3", "Erro externo", "Banco indisponível; instância nova", "ana / Ana@2024", "Erro técnico distinguível de senha errada (exceção)");
        m("CT-11", "autenticar", "CB-B2 -> CB-B1", "Sequência (estado)", "Mesma instância", "1) ana / Ana@2024  2) bruno / errada", "2ª chamada: acesso negado; nome vazio");
        m("CT-12", "autenticar", "CB-B2 -> CB-B3", "Sequência + erro externo", "Mesma instância; banco cai após a 1ª chamada", "1) ana / Ana@2024  2) bruno / x", "2ª chamada: erro técnico (exceção)");
        m("CT-13", "autenticar", "CB-B2 (5x)", "Recursos", "Contador de conexões zerado", "5 logins válidos", "0 conexões abertas ao final");
        m("CT-14", "autenticar", "CB-B1", "Inválida", "Contador de consultas zerado", "null / x", "Rejeitado antes de consultar o banco (0 consultas)");
        m("CT-15", "autenticar", "—", "Normal", "Senha armazenada como hash PBKDF2", "ana / Ana@2024", "Autenticado; banco sem senha em texto puro");
        m("CT-16", "abrirConexao", "—", "Erro de configuração", "Variáveis AUTH_DB_* ausentes", "—", "Exceção de configuração que cita a variável");
        m("CT-17", "autenticar", "CB-B1", "Limite (acima)", "Contador de consultas zerado", "usuário com 101 caracteres / x", "Rejeitado antes do banco (0 consultas)");
        m("CT-18", "autenticar", "CB-B1", "Inválida", "Instância nova", "\"   \" / x", "Acesso negado");
        m("CT-19", "autenticar", "CB-B1", "Limite (exato)", "Instância nova", "usuário com 100 caracteres (inexistente) / x", "Aceito pela validação (1 consulta); acesso negado");
    }

    private static void m(String id, String... dados) {
        MATRIZ.put(id, dados);
    }

    /** Resultado observado de um caso. */
    public static final class Obs {
        final String situacao;
        final String texto;

        private Obs(String situacao, String texto) {
            this.situacao = situacao;
            this.texto = texto;
        }

        public static Obs se(boolean passou, String texto) {
            return new Obs(passou ? "PASSOU" : "FALHOU", texto);
        }

        public static Obs naoSeAplica(String motivo) {
            return new Obs("N/A", motivo);
        }
    }

    /** Corpo de um caso de teste. */
    public interface Corpo {
        Obs executar() throws Exception;
    }

    private final String versao;
    private final String titulo;
    private final StringBuilder saida = new StringBuilder();
    private final List<String[]> linhas = new ArrayList<>();
    private int passou;
    private int falhou;
    private int na;

    public Relatorio(String versao, String titulo) {
        this.versao = versao;
        this.titulo = titulo;
        String agora = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        escrever("==================================================================================");
        escrever(titulo);
        escrever("Executado em " + agora + " | Java " + System.getProperty("java.version")
                + " | banco: H2 em memória (modo MySQL) via DriverDuble");
        escrever("==================================================================================");
    }

    public void caso(String id, Corpo corpo) {
        String[] d = MATRIZ.get(id);
        Obs o;
        try {
            o = corpo.executar();
        } catch (Throwable t) {
            o = Obs.se(false, "exceção inesperada no próprio teste: " + t);
        }
        switch (o.situacao) {
            case "PASSOU": passou++; break;
            case "FALHOU": falhou++; break;
            default: na++;
        }
        escrever("");
        escrever(id + " | " + d[0] + " | caminho " + d[1] + " | " + d[2]);
        escrever("  Pré-condição : " + d[3]);
        escrever("  Entrada      : " + d[4]);
        escrever("  Esperado     : " + d[5]);
        escrever("  Observado    : " + o.texto);
        escrever("  Situação     : " + o.situacao);
        linhas.add(new String[] {id, d[0], d[1], d[4], d[5], o.texto, o.situacao});
    }

    /** Imprime o resumo e grava resultado-&lt;versao&gt;.txt e .md. @return número de falhas */
    public int finalizar() throws IOException {
        escrever("");
        escrever("----------------------------------------------------------------------------------");
        escrever(String.format("RESUMO %s: %d passou | %d falhou | %d não se aplica | total %d",
                versao.toUpperCase(), passou, falhou, na, passou + falhou + na));
        escrever("----------------------------------------------------------------------------------");

        Path dir = Paths.get("evidencias", "etapa3");
        Files.createDirectories(dir);
        Files.write(dir.resolve("resultado-" + versao + ".txt"), saida.toString().getBytes(StandardCharsets.UTF_8));

        StringBuilder md = new StringBuilder();
        md.append("# ").append(titulo).append("\n\nGerado por `testes/executar-testes`. Saída completa em `resultado-")
          .append(versao).append(".txt`.\n\n")
          .append("| ID | Método | Caminho | Entrada | Esperado | Observado | Situação |\n|---|---|---|---|---|---|---|\n");
        for (String[] l : linhas) {
            md.append("| ");
            for (int i = 0; i < l.length; i++) {
                String c = l[i].replace("|", "\\|");
                md.append(i == 6 ? "**" + c + "**" : c).append(" | ");
            }
            md.setLength(md.length() - 1);
            md.append('\n');
        }
        md.append(String.format("%nTotal: %d passou, %d falhou, %d não se aplica.%n", passou, falhou, na));
        Files.write(dir.resolve("resultado-" + versao + ".md"), md.toString().getBytes(StandardCharsets.UTF_8));
        return falhou;
    }

    private void escrever(String linha) {
        System.out.println(linha);
        saida.append(linha).append(System.lineSeparator());
    }
}

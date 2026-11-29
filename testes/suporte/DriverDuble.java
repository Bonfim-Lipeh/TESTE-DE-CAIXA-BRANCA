package suporte;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.sql.Statement;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

/**
 * Dublê de teste (fake + spy) do driver JDBC do MySQL.
 *
 * <p>Atende URLs {@code jdbc:mysql:...} — inclusive a URL fixa do código original — e:
 * <ul>
 *   <li>redireciona para um banco H2 em memória no modo MySQL (nenhum servidor externo);</li>
 *   <li>simula banco indisponível sob comando ({@link #simularIndisponivel(boolean)});</li>
 *   <li>conta conexões abertas/fechadas e consultas executadas, guarda o último SQL enviado
 *       e o último erro de SQL, mesmo que o código testado o engula.</li>
 * </ul>
 * As credenciais da URL ({@code root/123}) são ignoradas: o H2 de teste usa a conta local {@code sa}.
 */
public final class DriverDuble implements Driver {

    public static final String URL_H2 = "jdbc:h2:mem:loja;MODE=MySQL;DB_CLOSE_DELAY=-1";

    private static final DriverDuble INSTANCIA = new DriverDuble();
    private static boolean registrado;
    private static volatile boolean indisponivel;
    private static final AtomicInteger ABERTAS = new AtomicInteger();
    private static final AtomicInteger FECHADAS = new AtomicInteger();
    private static final AtomicInteger CONSULTAS = new AtomicInteger();
    private static volatile String ultimaConsulta;
    private static volatile SQLException ultimoErro;

    private DriverDuble() {
    }

    public static synchronized void registrar() throws SQLException {
        if (!registrado) {
            DriverManager.registerDriver(INSTANCIA);
            registrado = true;
        }
    }

    public static void simularIndisponivel(boolean valor) {
        indisponivel = valor;
    }

    /** Volta ao estado inicial: banco disponível e contadores zerados. */
    public static void zerar() {
        indisponivel = false;
        ABERTAS.set(0);
        FECHADAS.set(0);
        CONSULTAS.set(0);
        ultimaConsulta = null;
        ultimoErro = null;
    }

    public static int conexoesAbertas() {
        return ABERTAS.get() - FECHADAS.get();
    }

    public static int conexoesCriadas() {
        return ABERTAS.get();
    }

    public static int consultasExecutadas() {
        return CONSULTAS.get();
    }

    public static String ultimaConsulta() {
        return ultimaConsulta;
    }

    public static SQLException ultimoErro() {
        return ultimoErro;
    }

    @Override
    public Connection connect(String url, Properties info) throws SQLException {
        if (!acceptsURL(url)) {
            return null;
        }
        if (indisponivel) {
            throw new SQLException("Communications link failure (simulado pelo dublê: banco indisponível)", "08S01");
        }
        Properties p = new Properties();
        p.setProperty("user", "sa");
        p.setProperty("password", "");
        Connection real = new org.h2.Driver().connect(URL_H2, p);
        ABERTAS.incrementAndGet();
        return (Connection) Proxy.newProxyInstance(DriverDuble.class.getClassLoader(),
                new Class<?>[] {Connection.class}, new ConexaoEspia(real));
    }

    @Override
    public boolean acceptsURL(String url) {
        return url != null && url.startsWith("jdbc:mysql:");
    }

    @Override
    public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) {
        return new DriverPropertyInfo[0];
    }

    @Override
    public int getMajorVersion() {
        return 1;
    }

    @Override
    public int getMinorVersion() {
        return 0;
    }

    @Override
    public boolean jdbcCompliant() {
        return false;
    }

    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        throw new SQLFeatureNotSupportedException();
    }

    private static Object chamar(Object alvo, Method m, Object[] args) throws Throwable {
        try {
            return m.invoke(alvo, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    /** Observa a conexão: conta fechamentos e envolve os comandos criados. */
    private static final class ConexaoEspia implements InvocationHandler {
        private final Connection real;
        private boolean fechada;

        ConexaoEspia(Connection real) {
            this.real = real;
        }

        @Override
        public Object invoke(Object proxy, Method m, Object[] args) throws Throwable {
            String nome = m.getName();
            if ("close".equals(nome) && !fechada) {
                fechada = true;
                FECHADAS.incrementAndGet();
            }
            Object r = chamar(real, m, args);
            if (r instanceof Statement && ("createStatement".equals(nome) || "prepareStatement".equals(nome))) {
                String sqlPreparado = "prepareStatement".equals(nome) ? (String) args[0] : null;
                return Proxy.newProxyInstance(DriverDuble.class.getClassLoader(),
                        new Class<?>[] {m.getReturnType()}, new ComandoEspiao(r, sqlPreparado));
            }
            return r;
        }
    }

    /** Observa o comando: conta consultas e guarda o SQL e o erro. */
    private static final class ComandoEspiao implements InvocationHandler {
        private final Object real;
        private final String sqlPreparado;

        ComandoEspiao(Object real, String sqlPreparado) {
            this.real = real;
            this.sqlPreparado = sqlPreparado;
        }

        @Override
        public Object invoke(Object proxy, Method m, Object[] args) throws Throwable {
            if ("executeQuery".equals(m.getName())) {
                CONSULTAS.incrementAndGet();
                ultimaConsulta = (args != null && args.length > 0) ? (String) args[0] : sqlPreparado;
            }
            try {
                return chamar(real, m, args);
            } catch (SQLException e) {
                ultimoErro = e;
                throw e;
            }
        }
    }
}

package suporte;

import autenticacao.HashSenha;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/** Prepara o banco H2 em memória com os dados fictícios da matriz de testes (README §7). */
public final class BancoTeste {

    /** usuario, senha (fictícia), nome. */
    private static final String[][] USUARIOS = {
        {"ana", "Ana@2024", "Ana Souza"},
        {"bruno", "Br#9xY", "Bruno Lima"},
        {"carla", "d'Avila#1", "Carla Dias"},
    };

    private static final Map<String, String> HASHES = new HashMap<>();

    private BancoTeste() {
    }

    private static Connection admin() throws SQLException {
        return DriverManager.getConnection(DriverDuble.URL_H2, "sa", "");
    }

    /** Esquema do LEGADO: senha em texto puro, sem UNIQUE (como o original pressupõe). */
    public static void prepararOriginal() throws SQLException {
        try (Connection c = admin(); Statement s = c.createStatement()) {
            s.execute("DROP TABLE IF EXISTS usuarios");
            s.execute("CREATE TABLE usuarios (id INT AUTO_INCREMENT PRIMARY KEY, usuario VARCHAR(100),"
                    + " senha VARCHAR(100), nome VARCHAR(120))");
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO usuarios (usuario, senha, nome) VALUES (?, ?, ?)")) {
                for (String[] u : USUARIOS) {
                    ps.setString(1, u[0]);
                    ps.setString(2, u[1]);
                    ps.setString(3, u[2]);
                    ps.executeUpdate();
                }
            }
        }
        DriverDuble.zerar();
    }

    /** Esquema REVISADO: lido de revisado/sql/esquema.sql, senhas gravadas como hash PBKDF2. */
    public static void prepararRevisado() throws SQLException, IOException {
        String script = new String(Files.readAllBytes(Paths.get("revisado", "sql", "esquema.sql")), StandardCharsets.UTF_8);
        StringBuilder semComentarios = new StringBuilder();
        for (String linha : script.split("\\R")) {
            if (!linha.trim().startsWith("--")) {
                semComentarios.append(linha).append('\n');
            }
        }
        try (Connection c = admin(); Statement s = c.createStatement()) {
            s.execute("DROP TABLE IF EXISTS usuarios");
            for (String comando : semComentarios.toString().split(";")) {
                if (!comando.trim().isEmpty()) {
                    s.execute(comando);
                }
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO usuarios (usuario, senha_hash, nome) VALUES (?, ?, ?)")) {
                for (String[] u : USUARIOS) {
                    ps.setString(1, u[0]);
                    ps.setString(2, HASHES.computeIfAbsent(u[0], k -> HashSenha.gerar(u[1].toCharArray())));
                    ps.setString(3, u[2]);
                    ps.executeUpdate();
                }
            }
        }
        DriverDuble.zerar();
    }

    /** Lê uma coluna do cadastro diretamente no H2 (para conferir o que está gravado). */
    public static String valor(String coluna, String usuario) throws SQLException {
        try (Connection c = admin();
             PreparedStatement ps = c.prepareStatement("SELECT " + coluna + " FROM usuarios WHERE usuario = ?")) {
            ps.setString(1, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }
}

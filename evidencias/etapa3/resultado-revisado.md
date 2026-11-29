# TESTES DO REVISADO — autenticacao.Autenticacao (revisado/src)

Gerado por `testes/executar-testes`. Saída completa em `resultado-revisado.txt`.

| ID | Método | Caminho | Entrada | Esperado | Observado | Situação |
|---|---|---|---|---|---|---|
| CT-01 | abrirConexao | CB-A1 | — | Connection válida (não nula) | Connection não nula (fechada pelo try-with-resources) | **PASSOU** |
| CT-02 | abrirConexao | CB-A2 | — | Falha sinalizada por exceção com a causa | lançou SQLException [SQLState 08S01]: Communications link failure (simulado pelo dublê: banco indisponível) | **PASSOU** |
| CT-03 | autenticar | CB-A1 + CB-B2 | ana / Ana@2024 | Autenticado; nome "Ana Souza" | AUTENTICADO (Ana Souza); consultas ao banco=1; SQL enviado: SELECT nome, senha_hash FROM usuarios WHERE usuario = ?; conexões abertas=0 | **PASSOU** |
| CT-04 | autenticar | CB-B1 | ana / errada | Acesso negado; nome vazio | CREDENCIAIS_INVALIDAS; consultas ao banco=1; SQL enviado: SELECT nome, senha_hash FROM usuarios WHERE usuario = ?; conexões abertas=0 | **PASSOU** |
| CT-05 | autenticar | CB-B1 | zeca / qualquer | Acesso negado | CREDENCIAIS_INVALIDAS; consultas ao banco=1; SQL enviado: SELECT nome, senha_hash FROM usuarios WHERE usuario = ?; conexões abertas=0 | **PASSOU** |
| CT-06 | autenticar | CB-B1 | "" / "" | Acesso negado | ENTRADA_INVALIDA; consultas ao banco=0; conexões abertas=0 | **PASSOU** |
| CT-07 | autenticar | CB-B2 | ana' --  / x | Acesso negado | CREDENCIAIS_INVALIDAS; consultas ao banco=1; SQL enviado: SELECT nome, senha_hash FROM usuarios WHERE usuario = ?; conexões abertas=0 | **PASSOU** |
| CT-08 | autenticar | CB-B2 | x' OR '1'='1' --  / x | Acesso negado | CREDENCIAIS_INVALIDAS; consultas ao banco=1; SQL enviado: SELECT nome, senha_hash FROM usuarios WHERE usuario = ?; conexões abertas=0 | **PASSOU** |
| CT-09 | autenticar | CB-B4 | carla / d'Avila#1 | Autenticado (senha legítima com apóstrofo) | AUTENTICADO (Carla Dias); consultas ao banco=1; SQL enviado: SELECT nome, senha_hash FROM usuarios WHERE usuario = ?; conexões abertas=0 | **PASSOU** |
| CT-10 | autenticar | CB-A2 + CB-B3 | ana / Ana@2024 | Erro técnico distinguível de senha errada (exceção) | AutenticacaoException: "Serviço de autenticação indisponível. Tente novamente mais tarde." \| causa: SQLException \| log: WARNING Falha técnica na autenticação (SQLState=08S01): Communications link failure (simulado pelo dublê: banco indisponível) | **PASSOU** |
| CT-11 | autenticar | CB-B2 -> CB-B1 | 1) ana / Ana@2024  2) bruno / errada | 2ª chamada: acesso negado; nome vazio | 1ª=AUTENTICADO (Ana Souza); 2ª=CREDENCIAIS_INVALIDAS; nome da 2ª="" | **PASSOU** |
| CT-12 | autenticar | CB-B2 -> CB-B3 | 1) ana / Ana@2024  2) bruno / x | 2ª chamada: erro técnico (exceção) | 1ª=AUTENTICADO (Ana Souza); AutenticacaoException: "Serviço de autenticação indisponível. Tente novamente mais tarde." \| causa: SQLException \| log: WARNING Falha técnica na autenticação (SQLState=08S01): Communications link failure (simulado pelo dublê: banco indisponível) | **PASSOU** |
| CT-13 | autenticar | CB-B2 (5x) | 5 logins válidos | 0 conexões abertas ao final | logins bem-sucedidos=5; conexões criadas=5; ainda abertas=0 | **PASSOU** |
| CT-14 | autenticar | CB-B1 | null / x | Rejeitado antes de consultar o banco (0 consultas) | ENTRADA_INVALIDA; consultas ao banco=0; conexões abertas=0 | **PASSOU** |
| CT-15 | autenticar | — | ana / Ana@2024 | Autenticado; banco sem senha em texto puro | AUTENTICADO (Ana Souza); valor gravado no banco: pbkdf2$120000$CRVeADXPBmFoa4Ij... (83 caracteres) | **PASSOU** |
| CT-16 | abrirConexao | — | — | Exceção de configuração que cita a variável | ConfiguracaoInvalidaException: Variável de ambiente ausente ou vazia: AUTH_DB_URL | **PASSOU** |
| CT-17 | autenticar | CB-B1 | usuário com 101 caracteres / x | Rejeitado antes do banco (0 consultas) | ENTRADA_INVALIDA; consultas ao banco=0; conexões abertas=0 | **PASSOU** |
| CT-18 | autenticar | CB-B1 | "   " / x | Acesso negado | ENTRADA_INVALIDA; consultas ao banco=0; conexões abertas=0 | **PASSOU** |
| CT-19 | autenticar | CB-B1 | usuário com 100 caracteres (inexistente) / x | Aceito pela validação (1 consulta); acesso negado | CREDENCIAIS_INVALIDAS; consultas ao banco=1; SQL enviado: SELECT nome, senha_hash FROM usuarios WHERE usuario = ?; conexões abertas=0 | **PASSOU** |

Total: 19 passou, 0 falhou, 0 não se aplica.

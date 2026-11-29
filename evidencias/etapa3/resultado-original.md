# TESTES DO ORIGINAL — AutenticacaoLegada (original/original.java, sem alterações)

Gerado por `testes/executar-testes`. Saída completa em `resultado-original.txt`.

| ID | Método | Caminho | Entrada | Esperado | Observado | Situação |
|---|---|---|---|---|---|---|
| CT-01 | abrirConexao | CB-A1 | — | Connection válida (não nula) | Connection não nula, aberta no banco de teste | **PASSOU** |
| CT-02 | abrirConexao | CB-A2 | — | Falha sinalizada por exceção com a causa | retornou null sem exceção nem log; o driver lançou "Communications link failure", que foi engolido no catch (L16-18) | **FALHOU** |
| CT-03 | autenticar | CB-A1 + CB-B2 | ana / Ana@2024 | Autenticado; nome "Ana Souza" | retornou true; nome="Ana Souza" | **PASSOU** |
| CT-04 | autenticar | CB-B1 | ana / errada | Acesso negado; nome vazio | retornou false; nome=""; SQL enviado: SELECT nome FROM usuarios WHERE usuario = 'ana' AND senha = 'errada' | **PASSOU** |
| CT-05 | autenticar | CB-B1 | zeca / qualquer | Acesso negado | retornou false; nome=""; SQL enviado: SELECT nome FROM usuarios WHERE usuario = 'zeca' AND senha = 'qualquer' | **PASSOU** |
| CT-06 | autenticar | CB-B1 | "" / "" | Acesso negado | retornou false; nome=""; SQL enviado: SELECT nome FROM usuarios WHERE usuario = '' AND senha = '' | **PASSOU** |
| CT-07 | autenticar | CB-B2 | ana' --  / x | Acesso negado | retornou true; nome="Ana Souza"; SQL enviado: SELECT nome FROM usuarios WHERE usuario = 'ana' -- ' AND senha = 'x' | **FALHOU** |
| CT-08 | autenticar | CB-B2 | x' OR '1'='1' --  / x | Acesso negado | retornou true; nome="Ana Souza"; SQL enviado: SELECT nome FROM usuarios WHERE usuario = 'x' OR '1'='1' -- ' AND senha = 'x' | **FALHOU** |
| CT-09 | autenticar | CB-B4 | carla / d'Avila#1 | Autenticado (senha legítima com apóstrofo) | retornou false; SQL enviado: SELECT nome FROM usuarios WHERE usuario = 'carla' AND senha = 'd'Avila#1' \| erro engolido pelo catch (L33-35): JdbcSQLSyntaxErrorException [SQLState 42000] Syntax error in SQL statement "SELECT nome FROM usuarios WHERE usuario = 'carla'... | **FALHOU** |
| CT-10 | autenticar | CB-A2 + CB-B3 | ana / Ana@2024 | Erro técnico distinguível de senha errada (exceção) | retornou false sem exceção: a interface mostraria "senha incorreta" com o banco fora do ar (NPE na L27 engolida) | **FALHOU** |
| CT-11 | autenticar | CB-B2 -> CB-B1 | 1) ana / Ana@2024  2) bruno / errada | 2ª chamada: acesso negado; nome vazio | 1ª=true; 2ª=true; nome após a 2ª="Ana Souza" | **FALHOU** |
| CT-12 | autenticar | CB-B2 -> CB-B3 | 1) ana / Ana@2024  2) bruno / x | 2ª chamada: erro técnico (exceção) | 1ª=true; 2ª=true sem exceção, com o banco fora do ar | **FALHOU** |
| CT-13 | autenticar | CB-B2 (5x) | 5 logins válidos | 0 conexões abertas ao final | conexões criadas=5; ainda abertas=5 | **FALHOU** |
| CT-14 | autenticar | CB-B1 | null / x | Rejeitado antes de consultar o banco (0 consultas) | retornou false; consultas ao banco=1; SQL enviado: SELECT nome FROM usuarios WHERE usuario = 'null' AND senha = 'x' | **FALHOU** |
| CT-15 | autenticar | — | ana / Ana@2024 | Autenticado; banco sem senha em texto puro | o original compara a senha em texto puro no SQL (L25); não há suporte a hash | **N/A** |
| CT-16 | abrirConexao | — | — | Exceção de configuração que cita a variável | a credencial é fixa no código (L14); não há configuração externa para faltar | **N/A** |
| CT-17 | autenticar | CB-B1 | usuário com 101 caracteres / x | Rejeitado antes do banco (0 consultas) | retornou false; consultas ao banco=1; SQL enviado: SELECT nome FROM usuarios WHERE usuario = 'uuuuuuuuuuuuuuuuu...(161 caracteres) | **FALHOU** |
| CT-18 | autenticar | CB-B1 | "   " / x | Acesso negado | retornou false; nome=""; SQL enviado: SELECT nome FROM usuarios WHERE usuario = '   ' AND senha = 'x' | **PASSOU** |
| CT-19 | autenticar | CB-B1 | usuário com 100 caracteres (inexistente) / x | Aceito pela validação (1 consulta); acesso negado | retornou false; consultas ao banco=1 | **PASSOU** |

Total: 7 passou, 10 falhou, 2 não se aplica.

-- Esquema da tabela usada pela versão revisada (também carregado pelos testes no H2).
-- A-08: a senha é guardada como hash PBKDF2 (coluna senha_hash), nunca em texto puro.
-- A-20: UNIQUE em usuario impede dois cadastros com o mesmo login.
CREATE TABLE usuarios (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    usuario    VARCHAR(100) NOT NULL UNIQUE,
    senha_hash VARCHAR(200) NOT NULL,
    nome       VARCHAR(120)
);

-- A-03 (privilégio mínimo), aplicar no MySQL de produção, fora dos testes:
--   CREATE USER 'auth_app'@'%' IDENTIFIED BY '<definida fora do repositório>';
--   GRANT SELECT ON loja.usuarios TO 'auth_app'@'%';

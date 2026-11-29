# Atividade — Teste de Caixa Branca (Cenário 1: autenticação com JDBC)

> **Situação do relatório:** Etapas 1 a 4 concluídas.

## 1. Introdução e cenário

O código-base é a classe `AutenticacaoLegada` ([original/original.java](original/original.java)), que autentica usuários consultando um banco MySQL via JDBC. Ela é intencionalmente problemática. O trabalho aplica teste de **caixa branca**: as decisões de teste vêm da estrutura interna do código (fluxo de controle, desvios, exceções e estado), e não só da especificação.

Métodos principais analisados (enunciado, item 3.2):

| Método | Linhas | Papel |
|---|---|---|
| `abrirConexao()` | L11–20 | Abre a conexão JDBC com URL e credenciais fixas |
| `autenticar(usuario, senha)` | L22–37 | Chama `abrirConexao()`, consulta a tabela `usuarios` e atualiza o estado do objeto |

`getUltimoUsuario()` é um método `get` e não recebe grafo, mas aparece nos testes porque expõe o estado deixado por `autenticar`.

**Relação com UI/UX:** cada retorno de `autenticar` vira uma mensagem na tela de login. Por isso a análise destaca quando o código impede a interface de dar o retorno certo, por exemplo ao tratar "banco fora do ar" igual a "senha incorreta".

**Integridade do original:** o arquivo não foi alterado. SHA-256 `b3a74f091568a6a0fae9d61bae37e96f45760e18585c3f6d312e75f55526863f` (ver [evidencias/etapa1/saida-inspecao.txt](evidencias/etapa1/saida-inspecao.txt)).

### Estrutura do repositório

```text
atividade-caixa-branca/
├── original/
│   └── original.java              # código-base sem alterações
├── revisado/
│   ├── src/autenticacao/          # versão revisada e comentada (7 classes)
│   └── sql/esquema.sql            # tabela com hash de senha e UNIQUE
├── testes/
│   ├── executar-testes.ps1        # procedimento reproduzível (Windows)
│   ├── executar-testes.sh         # procedimento reproduzível (Linux/macOS/Git Bash)
│   ├── TestesOriginal.java        # 19 casos contra o original
│   ├── TestesRevisado.java        # 19 casos contra o revisado
│   └── suporte/                   # dublê do driver JDBC, banco de teste e relatório
├── diagramas/
│   ├── gerar-grafos.js            # fonte única dos grafos (gera SVG, draw.io e contagens)
│   ├── grafo-*.drawio             # arquivos-fonte editáveis
│   └── grafo-*.png / grafo-*.svg  # imagens usadas neste README
├── evidencias/
│   ├── etapa1/                    # inspeção, compilação e hash do original
│   ├── etapa2/                    # saída do cálculo de V(G) e capturas
│   └── etapa3/                    # resultados dos testes (.txt/.md) e capturas
├── PLANO_DE_TESTE.xlsx            # somente a aba CAIXA BRANCO (ESTÁTICO)
└── README.md                      # este relatório técnico
```

`build/` e `testes/lib/` são gerados pelo script de testes e ficam fora do repositório (`.gitignore`).

## 2. Instruções de execução

Pré-requisitos: JDK 21 (`javac`) e Node.js (somente para regenerar os diagramas).

```bash
# Regerar os grafos (SVG + fonte draw.io) e conferir N, E e V(G)
node diagramas/gerar-grafos.js

# Comprovar que o original não compila com o nome atual do arquivo (ocorrência A-18)
javac -Xlint:all -d <pasta-temporaria> original/original.java
```

Os PNGs foram exportados com o Edge em modo headless a partir dos SVGs. Os arquivos `.drawio` abrem no diagrams.net ou na extensão Draw.io do VS Code.

### Testes (original e revisado)

```powershell
# Windows (PowerShell), na raiz do repositório
powershell -ExecutionPolicy Bypass -File testes\executar-testes.ps1
```

```bash
# Linux, macOS ou Git Bash
bash testes/executar-testes.sh
```

O script faz quatro coisas:

1. Obtém o H2 2.2.224 do cache do Maven ou do Maven Central, conferindo o SHA-1.
2. Copia `original/original.java` para `build/original-src/AutenticacaoLegada.java`, pois o original não compila com o nome atual (A-18).
3. Compila a cópia, o `revisado/` e os testes.
4. Executa `TestesOriginal` e `TestesRevisado`.

As evidências são regravadas em `evidencias/etapa3/` a cada execução. O código de saída é 0 quando o revisado passa em todos os casos. As falhas do original são esperadas e não alteram o código de saída.

**O que foi realmente executado:** nenhum servidor MySQL foi usado. Um dublê do driver JDBC atende a URL `jdbc:mysql://localhost:3306/loja` do original e a redireciona para um H2 em memória no modo MySQL. As duas versões rodam no mesmo banco de teste. As credenciais `root/123` da URL são ignoradas pelo dublê.

## 3. Análise estática

O registro oficial está na aba **CAIXA BRANCO (ESTÁTICO)** de [PLANO_DE_TESTE.xlsx](PLANO_DE_TESTE.xlsx). Há uma cópia legível em [evidencias/etapa1/analise-estatica.md](evidencias/etapa1/analise-estatica.md).

| Crítica | Alta | Média | Baixa | Total |
|---:|---:|---:|---:|---:|
| 3 | 6 | 8 | 4 | 21 |

Ocorrências críticas:

- **A-01, SQL Injection (L24–25):** o SQL é montado por concatenação. O usuário `x' OR '1'='1' -- ` autentica sem senha.
- **A-02, credencial no código (L14):** `user=root&password=123` fica no código-fonte.
- **A-06, estado nunca reiniciado (L9, L31, L36):** depois de um login válido, qualquer tentativa seguinte na mesma instância retorna `true`.

Impactos diretos na experiência de uso:

- **A-04, A-05 e A-09:** falha de infraestrutura vira "senha incorreta", e a pessoa tenta de novo sem solução.
- **A-06, A-11 e A-12:** a interface pode exibir a identidade de outra pessoa.
- **A-05:** uma senha legítima com apóstrofo quebra o SQL e nunca é aceita (CT-09).
- **A-19:** sem timeout, a tela pode ficar aguardando sem resposta.

## 4. Grafos de fluxo de controle e convenções

Os grafos foram desenhados sobre o **código original**, antes de qualquer correção. A fonte única é [diagramas/gerar-grafos.js](diagramas/gerar-grafos.js). Dela saem a imagem (`.svg`/`.png`), o arquivo editável (`.drawio`) e as contagens, então o número de nós e arestas é sempre o do desenho.

### 4.1 `abrirConexao()`

![GFC abrirConexao](diagramas/grafo-abrirConexao.png)

| Nó | Linhas | Conteúdo |
|---|---|---|
| 1 | L11–12 | Entrada; `Connection conexao = null` |
| 2 | L13–14 | Início do `try`; `String url = "jdbc:mysql://..."` |
| 3 | L15 | `DriverManager.getConnection(url)` (**predicado**: sucesso ou exceção) |
| 4 | L16–17 | `catch (Exception e)` vazio |
| 5 | L19 | `return conexao` (objeto ou `null`) |
| 6 | — | Saída |

Arestas: e1 1→2, e2 2→3, e3 3→5 (sucesso), **e4 3→4 (exceção)**, e5 4→5, e6 5→6.

### 4.2 `autenticar(usuario, senha)`

![GFC autenticar](diagramas/grafo-autenticar.png)

| Nó | Linhas | Conteúdo |
|---|---|---|
| 1 | L22–23 | Entrada; `conexao = abrirConexao()` (**interação** com o grafo 4.1) |
| 2 | L24–25 | `sql` = concatenação de `usuario` e `senha` |
| 3 | L26–27 | Início do `try`; `conexao.createStatement()` (**predicado**: ok ou exceção) |
| 4 | L28 | `comando.executeQuery(sql)` (**predicado**: ok ou exceção) |
| 5 | L29 | `if (resultado.next())` (**predicado**: true ou false) |
| 6 | L30–31 | `ultimoUsuario = getString("nome")`; `autenticado = true` |
| 7 | L33–34 | `catch (Exception e)` vazio |
| 8 | L36 | `return autenticado` (valor do **atributo**, não de variável local) |
| 9 | — | Saída |

Arestas: e1 1→2, e2 2→3, e3 3→4, **e4 3→7 (exceção)**, e5 4→5, **e6 4→7 (exceção)**, e7 5→6 (true), e8 5→8 (false), e9 6→8, e10 7→8, e11 8→9.

### 4.3 Convenções aplicadas

1. **Entrada e saída explícitas.** O nó de entrada inclui a primeira instrução do método. A saída é um nó próprio, alcançado pelo único `return` de cada método.
2. **Comandos sequenciais.** Cada instrução relevante virou um nó, para manter a rastreabilidade com as linhas. `try {`, chaves e comentários não geram nó, pois não executam nada.
3. **Decisões.** O único `if` explícito é o nó 5 de `autenticar`. **Não há** `while`, `for`, `switch`, `break` nem `return` intermediário no código. Para `switch`, a convenção seria contar *k − 1* decisões para *k* saídas distintas, mas ela não foi necessária.
4. **Exceções modeladas.** Cada instrução que pode desviar para um `catch` relevante foi tratada como decisão binária (segue ou desvia). São três arestas excepcionais, tracejadas em vermelho:

   | Aresta | Origem | Exceção | Quando ocorre |
   |---|---|---|---|
   | `abrirConexao` e4 | L15 `getConnection` | `SQLException` | Banco fora do ar, credencial recusada ou driver ausente ("No suitable driver") |
   | `autenticar` e4 | L27 `createStatement` | `NullPointerException` | `conexao == null`, consequência do caminho CB-A2 de `abrirConexao` |
   | `autenticar` e4 | L27 `createStatement` | `SQLException` | Conexão já fechada (raro) |
   | `autenticar` e6 | L28 `executeQuery` | `SQLException` | SQL quebrado por aspa na entrada, tabela inexistente ou timeout |

5. **Exceções não modeladas.**
   - `resultado.next()` (L29) e `getString` (L30) também podem lançar `SQLException`, mas só com falha do driver no meio da leitura. O desvio iria para o mesmo nó 7. Modelá-las acrescentaria as arestas 5→7 e 6→7 e levaria V(G) a 6, sem gerar comportamento novo.
   - As linhas L12, L14 e L24–25 (atribuições e concatenação) não lançam exceções verificáveis.
   - `Error` (como `OutOfMemoryError`) não é capturado por `catch (Exception)` e ficou fora do escopo.
6. **Interação entre os métodos.** A chamada a `abrirConexao()` aparece como um nó (nó 1 de `autenticar`), sem expandir o outro grafo. Quando `abrirConexao` segue o caminho CB-A2 e devolve `null`, `autenticar` é forçado ao caminho CB-B3 (NPE no nó 3). É por esse acoplamento que a falha do banco fica invisível.

## 5. Complexidade ciclomática V(G)

Fórmula: V(G) = E − N + 2P, com P = 1, pois cada método é um único componente conectado.

| Método | N | E | P | E − N + 2P | Predicados + 1 | Regiões | V(G) |
|---|---:|---:|---:|---|---|---:|---:|
| `abrirConexao()` | 6 | 6 | 1 | 6 − 6 + 2 = **2** | nó 3 → 1 + 1 = **2** | 2 | **2** |
| `autenticar(...)` | 9 | 11 | 1 | 11 − 9 + 2 = **4** | nós 3, 4, 5 → 3 + 1 = **4** | 4 | **4** |

As três formas de cálculo concordam:

- **Regiões de `abrirConexao`:** R1, delimitada por 3→4→5 e 3→5; R2, a região externa.
- **Regiões de `autenticar`:** R1 (3→4→7 e 3→7), R2 (4→5→8 e 4→7→8), R3 (5→6→8 e 5→8) e R4, a região externa.
- **Predicados:** dois dos três predicados de `autenticar` são excepcionais. Sem modelar exceções, `autenticar` teria V(G) = 2 e `abrirConexao` teria V(G) = 1. Isso esconderia exatamente os caminhos em que estão as falhas A-04, A-05 e A-09.

Saída do script que confere as contagens: [evidencias/etapa2/saida-gerar-grafos.txt](evidencias/etapa2/saida-gerar-grafos.txt).

## 6. Caminhos básicos independentes

### `abrirConexao()` (V(G) = 2)

| Caminho | Nós | Arestas | Condição de execução | Resultado |
|---|---|---|---|---|
| **CB-A1** | 1-2-3-5-6 | e1 e2 e3 e6 | Driver presente e banco aceita a conexão | Retorna `Connection` |
| **CB-A2** | 1-2-3-4-5-6 | e1 e2 e4 e5 e6 | `getConnection` lança exceção (banco fora, sem driver, senha recusada) | Retorna `null`, sem log nem exceção |

### `autenticar(usuario, senha)` (V(G) = 4)

| Caminho | Nós | Arestas | Condição de execução | Resultado |
|---|---|---|---|---|
| **CB-B1** | 1-2-3-4-5-8-9 | e1 e2 e3 e5 e8 e11 | Conexão ok, consulta ok, nenhuma linha | Retorna o valor **atual** do atributo: `false` em instância nova, `true` se já houve sucesso (A-06) |
| **CB-B2** | 1-2-3-4-5-6-8-9 | e1 e2 e3 e5 e7 e9 e11 | Conexão ok e a consulta encontra uma linha (credencial válida **ou injeção**) | `autenticado = true`; `ultimoUsuario` recebe o nome |
| **CB-B3** | 1-2-3-7-8-9 | e1 e2 e4 e10 e11 | `conexao == null` (após CB-A2), o que gera NPE no nó 3 | Erro engolido; retorna o atributo |
| **CB-B4** | 1-2-3-4-7-8-9 | e1 e2 e3 e6 e10 e11 | `executeQuery` lança, por exemplo por aspa na senha | Erro engolido; retorna o atributo |

**Independência:** cada caminho acrescenta ao menos uma aresta nova. CB-B2 acrescenta e7 e e9, CB-B3 acrescenta e4 e e10, e CB-B4 acrescenta e6. Os quatro vetores de arestas têm posto 4, igual a V(G). Não há laços, então o conjunto básico coincide com todos os caminhos acíclicos possíveis.

**Combinações entre os métodos:**

- CB-A1 pode ser seguido de CB-B1, CB-B2 ou CB-B4.
- CB-A2 sempre leva a CB-B3.

**Limitação importante:** o retorno vem de um **atributo** (nó 8), então o mesmo caminho CB-B1 pode retornar `false` ou `true` conforme o histórico do objeto. Executar cada caminho uma única vez não revela a falha A-06. Por isso a matriz inclui **sequências de chamadas** na mesma instância (CT-11 e CT-12).

## 7. Matriz de casos de teste

**Dados de teste (fictícios), tabela `usuarios`:**

| usuario | senha | nome |
|---|---|---|
| `ana` | `Ana@2024` | Ana Souza |
| `bruno` | `Br#9xY` | Bruno Lima |
| `carla` | `d'Avila#1` | Carla Dias |

Definições das colunas:

- **Resultado esperado:** o comportamento correto, ou seja, a especificação, igual para as duas versões.
- **Observado:** o que cada versão realmente fez ao executar `testes/executar-testes.ps1`.
- **Falhou no original:** o teste demonstra o defeito do legado (enunciado, item 3.7). A explicação técnica está no próprio texto observado.

**Evidência reproduzível de todos os casos:** a saída completa, com pré-condição, entrada, esperado, observado e situação de cada CT, está em [evidencias/etapa3/resultado-original.txt](evidencias/etapa3/resultado-original.txt) e [evidencias/etapa3/resultado-revisado.txt](evidencias/etapa3/resultado-revisado.txt). Versões em tabela: [resultado-original.md](evidencias/etapa3/resultado-original.md) e [resultado-revisado.md](evidencias/etapa3/resultado-revisado.md).

| ID | Método | Caminho(s) | Tipo | Pré-condição | Entrada | Resultado esperado | Observado no original | Situação | Observado no revisado | Situação |
|---|---|---|---|---|---|---|---|---|---|---|
| CT-01 | abrirConexao | CB-A1 | Normal | Banco de teste disponível | — | `Connection` válida | `Connection` não nula | Passou | `Connection` não nula | Passou |
| CT-02 | abrirConexao | CB-A2 | Erro externo | Banco indisponível | — | Exceção com a causa | Retornou `null`, sem exceção nem log | **Falhou** | `SQLException` [08S01] propagada | Passou |
| CT-03 | autenticar | CB-A1 + CB-B2 | Normal | Instância nova | `ana` / `Ana@2024` | Autenticado; "Ana Souza" | `true`; "Ana Souza" | Passou | `AUTENTICADO (Ana Souza)` | Passou |
| CT-04 | autenticar | CB-B1 | Erro | Instância nova | `ana` / `errada` | Negado; nome vazio | `false`; nome vazio | Passou | `CREDENCIAIS_INVALIDAS` | Passou |
| CT-05 | autenticar | CB-B1 | Erro | Instância nova | `zeca` / `qualquer` | Negado | `false` | Passou | `CREDENCIAIS_INVALIDAS` | Passou |
| CT-06 | autenticar | CB-B1 | Limite | Instância nova | `""` / `""` | Negado | `false` (consulta enviada) | Passou | `ENTRADA_INVALIDA`, 0 consultas | Passou |
| CT-07 | autenticar | CB-B2 | Inválida (ataque) | Instância nova | `ana' -- ` / `x` | Negado | `true`; "Ana Souza". SQL enviado: `... usuario = 'ana' -- ' AND senha = 'x'` | **Falhou** | `CREDENCIAIS_INVALIDAS`; SQL com `?` | Passou |
| CT-08 | autenticar | CB-B2 | Inválida (ataque) | Instância nova | `x' OR '1'='1' -- ` / `x` | Negado | `true`; "Ana Souza" | **Falhou** | `CREDENCIAIS_INVALIDAS` | Passou |
| CT-09 | autenticar | CB-B4 | Limite | Instância nova | `carla` / `d'Avila#1` | Autenticado | `false`; erro de sintaxe [42000] engolido no `catch` | **Falhou** | `AUTENTICADO (Carla Dias)` | Passou |
| CT-10 | autenticar | CB-A2 + CB-B3 | Erro externo | Banco indisponível | `ana` / `Ana@2024` | Erro técnico distinguível | `false`, igual a senha errada | **Falhou** | `AutenticacaoException` + log WARNING | Passou |
| CT-11 | autenticar | CB-B2 → CB-B1 | Sequência (estado) | Mesma instância | 1) `ana` / `Ana@2024` 2) `bruno` / `errada` | 2ª negada; nome vazio | 2ª = `true`; nome "Ana Souza" | **Falhou** | 2ª = `CREDENCIAIS_INVALIDAS`; nome vazio | Passou |
| CT-12 | autenticar | CB-B2 → CB-B3 | Sequência + erro externo | Banco cai após a 1ª | 1) `ana` / `Ana@2024` 2) `bruno` / `x` | 2ª: erro técnico | 2ª = `true` com o banco fora do ar | **Falhou** | 2ª lançou `AutenticacaoException` | Passou |
| CT-13 | autenticar | CB-B2 (5×) | Recursos | Contador zerado | 5 logins válidos | 0 conexões abertas | 5 de 5 abertas | **Falhou** | 0 de 5 abertas | Passou |
| CT-14 | autenticar | CB-B1 | Inválida | Contador zerado | `null` / `x` | Rejeitado sem consultar | 1 consulta com `usuario = 'null'` | **Falhou** | `ENTRADA_INVALIDA`, 0 consultas | Passou |
| CT-15 | autenticar | — | Normal | Senha guardada como hash | `ana` / `Ana@2024` | Autenticado; sem texto puro | Não suporta hash | N/A | Autenticado; banco guarda `pbkdf2$120000$...` | Passou |
| CT-16 | abrirConexao | — | Erro de configuração | `AUTH_DB_URL` ausente | — | Exceção citando a variável | Credencial fixa no código | N/A | `ConfiguracaoInvalidaException: ... AUTH_DB_URL` | Passou |
| CT-17 | autenticar | CB-B1 | Limite (acima) | Contador zerado | usuário com 101 caracteres / `x` | Rejeitado sem consultar | 1 consulta enviada | **Falhou** | `ENTRADA_INVALIDA`, 0 consultas | Passou |
| CT-18 | autenticar | CB-B1 | Inválida | Instância nova | `"   "` / `x` | Negado | `false` (consulta enviada) | Passou | `ENTRADA_INVALIDA`, 0 consultas | Passou |
| CT-19 | autenticar | CB-B1 | Limite (exato) | Instância nova | usuário com 100 caracteres / `x` | Aceito pela validação; negado | `false`, 1 consulta | Passou | `CREDENCIAIS_INVALIDAS`, 1 consulta | Passou |

| Versão | Passou | Falhou | Não se aplica |
|---|---:|---:|---:|
| Original | 7 | 10 | 2 |
| Revisado | 19 | 0 | 0 |

Todas as previsões feitas na Etapa 2 se confirmaram na execução.

### 7.2 Capturas de tela

As saídas em texto acima são a evidência reproduzível. As capturas mostram as mesmas execuções no ambiente do autor.

| Etapa | Captura | O que comprova |
|---|---|---|
| 1 | [01-codigo-sql-concatenado](evidencias/etapa1/01-codigo-sql-concatenado.png) | SQL concatenado, `catch` vazios e estado em atributos (A-01, A-04, A-05, A-06) |
| 1 | [02-erro-compilacao](evidencias/etapa1/02-erro-compilacao.png) | O original não compila com o nome do arquivo (A-18) |
| 1 | [03-hash-original](evidencias/etapa1/03-hash-original.png) | Hash SHA-256 do original, igual ao registrado |
| 2 | [01-grafo-abrirConexao](evidencias/etapa2/01-grafo-abrirConexao.png) e [02-grafo-autenticar](evidencias/etapa2/02-grafo-autenticar.png) | Grafos abertos a partir dos arquivos-fonte |
| 2 | [03-codigo-original-referencia](evidencias/etapa2/03-codigo-original-referencia.png) | Linhas usadas na numeração dos nós |
| 2 | [04-calculo-vg-terminal](evidencias/etapa2/04-calculo-vg-terminal.png) | N, E e V(G) calculados pelo script |
| 2 | [05-readme-dubles-planejados](evidencias/etapa2/05-readme-dubles-planejados.png) | Estratégia de dublês planejada antes da execução |
| 2 | [06-planilha-novas-ocorrencias](evidencias/etapa2/06-planilha-novas-ocorrencias.png) | Ocorrências A-18 a A-21 acrescentadas à planilha |
| 3 | [01-execucao-script](evidencias/etapa3/01-execucao-script.png) | Execução do procedimento de testes |
| 3 | [02-resumo-revisado-19-passaram](evidencias/etapa3/02-resumo-revisado-19-passaram.png) | Revisado: 19 casos passaram |
| 3 | [03-sql-injection-original](evidencias/etapa3/03-sql-injection-original.png) | CT-07 e CT-08: injeção autentica como "Ana Souza" no original |
| 3 | [04-estado-e-conexoes-original](evidencias/etapa3/04-estado-e-conexoes-original.png) | CT-11 a CT-13: estado herdado e conexões abertas no original |
| 3 | [05-revisado-ct07-a-ct10](evidencias/etapa3/05-revisado-ct07-a-ct10.png) | Os mesmos ataques e falhas tratados no revisado |
| 3 | [06-codigo-revisado-validacao](evidencias/etapa3/06-codigo-revisado-validacao.png) e [07-codigo-revisado-catch](evidencias/etapa3/07-codigo-revisado-catch.png) | Validação, `PreparedStatement`, `try-with-resources` e `catch` com log |

**Cobertura dos caminhos básicos:**

| Caminho | Casos de teste |
|---|---|
| CB-A1 | CT-01, CT-03 |
| CB-A2 | CT-02, CT-10 |
| CB-B1 | CT-04, CT-05, CT-06, CT-14, CT-17, CT-18, CT-19 |
| CB-B2 | CT-03, CT-07, CT-08, CT-13 |
| CB-B3 | CT-10, CT-12 |
| CB-B4 | CT-09 |

Todas as arestas dos dois grafos são exercitadas.

### 7.1 Caminhos que dependem de condições externas e dublês de teste

| Condição | Caminhos | Dificuldade | Estratégia |
|---|---|---|---|
| Banco indisponível ou driver ausente | CB-A2, CB-B3 (CT-02, CT-10, CT-12) | Derrubar um servidor real durante o teste é lento e não é repetível | **Usado:** [DriverDuble](testes/suporte/DriverDuble.java), um dublê de `java.sql.Driver` registrado no `DriverManager`. Ele aceita `jdbc:mysql:` e lança `SQLException` [08S01] quando o teste manda. A versão revisada usa o mesmo dublê, via `FabricaConexaoAmbiente` |
| Banco de dados real | CB-A1, CB-B1, CB-B2 | O enunciado não exige servidor MySQL | **Usado:** o mesmo dublê redireciona a URL para um H2 em memória (modo MySQL), preparado por [BancoTeste](testes/suporte/BancoTeste.java). O original rodou **sem alteração** no código |
| `executeQuery` falhando | CB-B4 (CT-09) | Fácil de induzir | **Usado:** senha com apóstrofo quebra o SQL concatenado. O dublê registra o erro que o original engole, como evidência |
| `createStatement` falhando com conexão válida | CB-B3, variante com `SQLException` | Exige falha interna do driver | **Não implementado.** O mesmo caminho e a mesma aresta e4 já são cobertos via NPE (CT-10) |
| Conexões não fechadas | CT-13 | Não há como ver o vazamento pela interface | **Usado:** proxy (espião) de `Connection` que conta aberturas e chamadas a `close()` |
| Concorrência (A-12) e timeout (A-19) | — | Não determinísticos | Avaliados por inspeção; ficam como limitação documentada |

O original não compila com o nome atual (A-18). Por isso o programa de testes compila uma **cópia temporária** chamada `AutenticacaoLegada.java`, gerada pelo próprio script em `build/`, sem tocar em `original/`.

## 8. Correções implementadas e comparação antes/depois

### 8.1 Estrutura da versão revisada

| Arquivo em [revisado/src/autenticacao/](revisado/src/autenticacao/) | Substitui | Responsabilidade |
|---|---|---|
| `Autenticacao.java` | `autenticar(...)` | Valida a entrada, consulta com `PreparedStatement`, confere o hash e devolve o resultado |
| `FabricaConexao.java` / `FabricaConexaoAmbiente.java` | `abrirConexao()` | Abre a conexão com configuração externa e timeout; nunca devolve `null` |
| `ResultadoAutenticacao.java` | atributos `autenticado` / `ultimoUsuario` | Resultado imutável de cada tentativa: `AUTENTICADO`, `CREDENCIAIS_INVALIDAS` ou `ENTRADA_INVALIDA` |
| `HashSenha.java` | comparação `senha = '...'` no SQL | PBKDF2-HMAC-SHA256 com sal e comparação em tempo constante |
| `AutenticacaoException.java` / `ConfiguracaoInvalidaException.java` | `catch` vazios | Erros técnicos e de configuração com mensagem própria |
| [revisado/sql/esquema.sql](revisado/sql/esquema.sql) | — | Tabela com `senha_hash` e `UNIQUE` em `usuario`, mais a orientação de privilégio mínimo |

### 8.2 Correções e testes que as comprovam

A situação de cada ocorrência também está na coluna **Situação na versão revisada** da planilha.

| Ocorrência | Correção | Comprovação |
|---|---|---|
| A-01 SQL Injection | `PreparedStatement` com `?` | CT-07 e CT-08 falharam no original e passaram no revisado |
| A-02 Credencial no código | Variáveis `AUTH_DB_URL`, `AUTH_DB_USER`, `AUTH_DB_PASSWORD` | CT-16 e inspeção |
| A-03 Conta `root` | Usuário configurável; `GRANT SELECT` documentado | Inspeção (não testável no H2) |
| A-04 / A-09 `null` e erro ignorado na conexão | `SQLException` propagada; `requireNonNull` | CT-02 e CT-10 |
| A-05 `catch` vazio em `autenticar` | Captura só `SQLException`, registra log e lança `AutenticacaoException` | CT-09, CT-10 e CT-12 (log WARNING capturado) |
| A-06 / A-11 / A-12 Estado que vaza entre chamadas | Sem atributos mutáveis; resultado por chamada | CT-11 e CT-12; concorrência por inspeção |
| A-07 Recursos não fechados | `try-with-resources` | CT-13: 5 de 5 conexões abertas antes, 0 depois |
| A-08 Senha em texto puro | Hash PBKDF2 | CT-15 |
| A-10 Entrada sem validação | Recusa `null`, branco e mais de 100 caracteres antes de abrir conexão | CT-06, CT-14, CT-17, CT-18 e CT-19 (limite exato) |
| A-13 Responsabilidades misturadas | `FabricaConexao` injetável e `HashSenha` separado | Inspeção; foi o que permitiu testar o revisado sem alterar código |
| A-15 / A-16 / A-21 Documentação, ordem e nomes | Javadoc, constante `SQL_BUSCA_USUARIO`, `nomeExibicao`, `package` | Inspeção |
| A-18 Arquivo não compila | Arquivos com o nome das classes | O script compila `revisado/` sem cópias |
| A-19 Sem timeout | `setLoginTimeout(5)` e `setQueryTimeout(5)` | Inspeção (não testado) |
| A-20 Duplicidade e nome nulo | `UNIQUE` no esquema; nome ausente exibe o login | Inspeção |
| A-14 / A-17 | Parcial; ver §9 | — |

Nenhuma correção usa `catch` vazio. O único `catch` que não relança está em `HashSenha.verificar`: um hash corrompido no banco devolve `false`, ou seja, acesso negado, nunca sucesso. O motivo está comentado no código.

### 8.3 Comparação

| Critério | Original | Revisado |
|---|---|---|
| Segurança | SQL Injection explorável (CT-07, CT-08); credencial `root/123` no código; senha em texto puro | Consulta parametrizada, configuração externa, hash PBKDF2 e resposta com o mesmo custo para usuário inexistente |
| Confiabilidade | Estado herdado entre chamadas (CT-11, CT-12); 1 conexão aberta para sempre a cada login (CT-13) | Sem estado entre chamadas; todos os recursos fechados |
| Tratamento de erros | 2 `catch (Exception)` vazios; banco fora do ar vira `false` | Exceções específicas, log sem senha nem usuário, e falha técnica separada de credencial inválida |
| Legibilidade | Uma classe com 4 responsabilidades; sem Javadoc; nomes ambíguos | Classes pequenas e documentadas; cada comentário aponta o ID da ocorrência corrigida |
| Experiência de uso (UI/UX) | A interface só recebe `true`/`false` e não consegue orientar a pessoa | A interface pode mostrar três mensagens diferentes (ver a tabela abaixo) |

O ganho para a interface de login fica assim:

| Situação real | Original devolve | Revisado devolve | Mensagem possível na interface |
|---|---|---|---|
| Campo vazio ou longo demais | `false` | `ENTRADA_INVALIDA` | "Preencha usuário e senha." |
| Senha incorreta | `false` | `CREDENCIAIS_INVALIDAS` | "Usuário ou senha incorretos." |
| Banco fora do ar | `false` (ou `true`, se já houve um login) | `AutenticacaoException` | "Serviço indisponível. Tente novamente em instantes." |
| Senha com apóstrofo | `false` | `AUTENTICADO` | Acesso normal |

### 8.4 Complexidade ciclomática antes e depois

Os grafos do revisado seguem as mesmas convenções da §4.3. Cada `if` e o ternário contam como um predicado, e cada bloco que pode desviar para o `catch` conta como um predicado excepcional. Os desvios implícitos de `try-with-resources` e `finally` não foram modelados.

**`FabricaConexaoAmbiente.abrirConexao()`:**

- Nós: 1 entrada + `setLoginTimeout`; 2 `getConnection` (predicado: retorna ou lança para quem chamou); 3 `return`; 4 saída.
- Arestas: 1→2, 2→3, 2→4 (exceção propagada), 3→4.
- Cálculo: N = 4, E = 4, então **V(G) = 4 − 4 + 2 = 2**.

**`Autenticacao.autenticar(...)`:**

- Nós:
  - 1 `if` entrada inválida
  - 2 `return ENTRADA_INVALIDA`
  - 3 abrir conexão + `prepareStatement` (exceção possível)
  - 4 `setString` + `executeQuery` (exceção possível)
  - 5 `if (!next())`
  - 6 hash fictício + `return CREDENCIAIS_INVALIDAS`
  - 7 `getString` + `if (!verificar)`
  - 8 `return CREDENCIAIS_INVALIDAS`
  - 9 ternário do nome
  - 10 nome = login
  - 11 nome = coluna
  - 12 `return AUTENTICADO`
  - 13 `catch (SQLException)`: log + `throw`
  - 14 saída
- Arestas: 1→2, 1→3, 2→14, 3→4, 3→13, 4→5, 4→13, 5→6, 5→7, 6→14, 7→8, 7→9, 8→14, 9→10, 9→11, 10→12, 11→12, 12→14, 13→14.
- Cálculo: N = 14, E = 19, então **V(G) = 19 − 14 + 2 = 7**. Conferência por predicados: nós 1, 3, 4, 5, 7 e 9, ou seja, 6 + 1 = 7.

| Método | V(G) original | V(G) revisado |
|---|---:|---:|
| abrir conexão | 2 | 2 |
| autenticar | 4 | 7 |

A complexidade de `autenticar` **aumentou**. Os novos caminhos são exatamente os comportamentos que faltavam: recusar entrada inválida, distinguir usuário inexistente de senha errada, conferir o hash e tratar nome ausente. Cada um tem teste próprio. Se `&&` e `||` forem contados como decisões separadas, o valor sobe para 9.

`abrirConexao` manteve V(G) = 2, mas a aresta excepcional mudou de destino. Antes ela ia para um `catch` vazio, que devolvia `null`. Agora ela sai do método e avisa quem chamou. Este é o exemplo de melhoria sem redução de V(G) citado no enunciado.

## 9. Limitações

- **Banco simulado.** Os testes usaram H2 em modo MySQL, não um MySQL real. O MySQL também aceita `\` como escape dentro de strings, o que abre outras variantes de injeção no original. Essas variantes não foram testadas, porque o H2 não se comporta assim. O `PreparedStatement` do revisado protege nos dois casos.
- **Credenciais ignoradas pelo dublê.** O dublê ignora as credenciais da URL. Por isso A-02 e A-03 foram verificadas por inspeção. Só a ausência de configuração foi testada (CT-16).
- **Não testados de forma automatizada:** concorrência (A-12), timeout (A-19) e falha de `createStatement` com conexão válida.
- **A-14 não implementado:** não há limite de tentativas nem bloqueio temporário. Exigiria armazenamento de tentativas, fora do escopo da classe.
- **A-17 parcial:** a assinatura ainda recebe a senha como `String`, para manter o uso simples pela interface. O revisado apenas apaga a cópia em `char[]` após o uso.
- **Programa de testes próprio.** Os testes são um programa próprio e repetível, sem JUnit, para não depender de mais bibliotecas. Cada caso imprime pré-condição, entrada, esperado, observado e situação.
- **Senha fictícia no original.** O arquivo `original/original.java` contém `root/123`, porque precisa ficar intacto. É uma credencial fictícia do material da disciplina, não um segredo real.

## 10. Conclusão e referências

### Conclusão

A análise de caixa branca encontrou **21 ocorrências** em um código de 42 linhas, sendo 3 críticas. Os testes guiados pelos caminhos básicos **confirmaram 10 defeitos em execução**. Três resultados se destacam:

1. **Os caminhos excepcionais são onde estão os defeitos.** Sem modelar as arestas para os `catch`, V(G) de `autenticar` seria 2 em vez de 4. Os caminhos CB-B3 e CB-B4, que escondem banco fora do ar e senhas com apóstrofo, nem existiriam no plano de testes.
2. **Cobrir caminhos não basta quando há estado.** Como `autenticar` retorna um atributo, o mesmo caminho CB-B1 deu `false` em uma instância nova e `true` depois de um login (CT-11). O bypass só apareceu com testes em sequência, planejados a partir da leitura do nó 8.
3. **Qualidade interna afeta a experiência de uso.** Os `catch` vazios fazem a tela de login dizer "senha incorreta" quando o problema é o servidor. Também impedem a entrada de quem tem um apóstrofo na senha. Na versão revisada, a interface pode distinguir entrada inválida, credencial incorreta e indisponibilidade.

A versão revisada corrige as ocorrências de maior risco sem esconder erros e passa nos 19 casos. Ela tem V(G) **maior** em `autenticar` (de 4 para 7), porque ganhou os comportamentos que faltavam. Melhorar o código não significou reduzir a complexidade.

### Referências

- McCABE, T. J. A Complexity Measure. *IEEE Transactions on Software Engineering*, v. SE-2, n. 4, p. 308–320, 1976.
- PRESSMAN, R. S.; MAXIM, B. R. *Engenharia de Software: uma abordagem profissional*. 8. ed. Porto Alegre: AMGH, 2016. Capítulos sobre teste de caminho básico e complexidade ciclomática.
- OWASP. *SQL Injection Prevention Cheat Sheet*. Disponível em: https://cheatsheetseries.owasp.org/cheatsheets/SQL_Injection_Prevention_Cheat_Sheet.html
- OWASP. *Password Storage Cheat Sheet*. Disponível em: https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html
- MITRE. CWE-89 (SQL Injection), CWE-798 (credenciais fixas no código) e CWE-256 (senha em texto puro). Disponível em: https://cwe.mitre.org/
- ORACLE. *The try-with-resources Statement* (The Java Tutorials). Disponível em: https://docs.oracle.com/javase/tutorial/essential/exceptions/tryResourceClose.html
- H2 DATABASE ENGINE. *Compatibility: MySQL Compatibility Mode*. Disponível em: https://h2database.com/html/features.html#compatibility

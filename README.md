# Atividade de Caixa Branca: Cenário 3 (Processamento de Pedidos)

## 1. Introdução e identificação do cenário

- **Aluno:** Nicolas Augusto Barbosa Dos Santos (RA 251218)
- **Disciplina:** UI UX
- **Professor:** Daniel Ohata
- **Cenário atribuído:** 3, processamento de pedidos (classe `ProcessadorPedidos`)
- **Métodos analisados:** `calcularAcrescimo(String, double, int)` e `processar(double[], String, boolean, int)`. O método `getUltimoTotal()` não recebeu grafo, conforme o enunciado.
- **Objetivo:** analisar o código legado, modelar o fluxo de controle, calcular V(G), definir caminhos básicos, testar e comparar com uma versão revisada.

Resumo do comportamento do código original: `processar` soma os preços não negativos, aplica 10% de desconto se o cliente é VIP e o subtotal passa de 100, soma o acréscimo de `calcularAcrescimo` (PIX 0%, crédito 8% se parcelas > 1 ou 3% caso contrário, demais 0%) e guarda `ultimoTotal` e `aprovado` como atributos da instância.

## 2. Estrutura do repositório e instruções de execução

```
atividade-caixa-branca/
├── original/        # ProcessadorPedidos.java sem alterações (package original)
├── revisado/        # versão corrigida e comentada (package revisado)
├── testes/          # Verificacao.java, TestesOriginal.java, TestesRevisado.java, executar.sh
├── diagramas/       # .puml (fonte) e .png (imagens)
├── evidencias/      # saida_original.txt, saida_revisado.txt e prints da execução (.png)
├── PLANO_DE_TESTE.xlsx
└── README.md
```

Em `original/`, a lógica do código-base foi mantida sem alterações; apenas a declaração de pacote da linha 1 foi definida como `package original;`, para permitir compilar o original e o revisado no mesmo projeto.

**Requisito:** JDK 11 ou superior. Os testes são um programa Java repetível, sem dependências externas (não usa JUnit nem Maven).

**Executar tudo** (na raiz do repositório):

```bash
bash testes/executar.sh
```

**Ou manualmente** (Linux/macOS, ou PowerShell no Windows):

```bash
mkdir out
javac -encoding UTF-8 -d out original/*.java revisado/*.java testes/*.java
java -Dfile.encoding=UTF-8 -cp out TestesOriginal   # falhas esperadas (defeitos do legado)
java -Dfile.encoding=UTF-8 -cp out TestesRevisado   # todos devem passar
```

Código de saída: `TestesOriginal` retorna 1 (há falhas, por desenho); `TestesRevisado` retorna 0.

**Imagens dos grafos:** os `.png` já estão em `diagramas/`. Para regenerá-los a partir dos `.puml` (PlantUML + Graphviz):

```bash
plantuml -tpng diagramas/*.puml
```

## 3. Análise estática

A tabela completa (localização, descrição, categoria, severidade com justificativa, risco e recomendação) está na aba **CAIXA BRANCA (ESTÁTICO)** de `PLANO_DE_TESTE.xlsx`. A planilha segue o checklist do modelo (itens 1 a 8, STATUS SIM = conforme, NÃO = não conforme) e acrescenta os itens 9 a 18, além das colunas F a J (descrição, categoria, severidade, justificativa e risco) exigidas no enunciado. Cada linha indica a referência (#) à tabela abaixo. Resumo das 14 ocorrências:

| # | Local | Ocorrência | Sev. |
|---|---|---|---|
| 1 | `processar`, l.3-4, 38-39, 44 | `aprovado` é atributo e nunca volta a `false`; o método retorna o estado acumulado, não o resultado da chamada atual. Após um pedido aprovado, chamadas seguintes retornam `true` mesmo se falharem. | Crítica |
| 2 | l.41-43 | `catch (RuntimeException)` vazio engole qualquer erro e, com o item 1, devolve `true` com `ultimoTotal` desatualizado. | Alta |
| 3 | l.8, 28 | `precos` ou `pagamento` nulos geram NPE (`precos.length`, `switch` em String nula), sem validação. | Alta |
| 4 | l.29 | Preço negativo é ignorado silenciosamente e o pedido segue com total errado. | Média |
| 5 | l.26-37 | Array vazio gera total 0 e o pedido é aprovado. | Média |
| 6 | l.37 | `total >= 0` é sempre verdadeiro (subtotal e acréscimo nunca negativos); a aresta "falso" é infactível. | Média |
| 7 | l.9, 12 | Comparação de `pagamento` é *case-sensitive*: `"credito"` cai no `default` e fica sem acréscimo. | Média |
| 8 | l.13-17 | `parcelas <= 0` é tratado como pagamento à vista com 3%, sem validação. | Média |
| 9 | l.6, 25, 36 | `double` para valores monetários (erro de arredondamento). | Média |
| 10 | l.14, 16, 33, 34 | Números mágicos (0.08, 0.03, 100, 0.90). | Baixa |
| 11 | l.10, 20 | `acrescimo = 0` redundante (já inicializado na l.7). | Baixa |
| 12 | classe | Sem Javadoc; `processar` acumula soma, desconto, acréscimo e mudança de estado. | Baixa |
| 13 | l.3-4 | Estado mutável compartilhado sem sincronização. | Baixa |
| 14 | l.33 | Limite do desconto VIP (`> 100`, estrito) não documentado. | Baixa |

**Segurança:** não aplicável a este cenário (não há SQL, arquivos, credenciais ou entrada de rede).

## 4. Grafos de fluxo de controle

Fontes em `diagramas/*.puml`; imagens geradas em `diagramas/*.png`.

### 4.1 `calcularAcrescimo`

![Grafo calcularAcrescimo](diagramas/grafo_calcularAcrescimo.png)

### 4.2 `processar`

![Grafo processar](diagramas/grafo_processar.png)

### Interação entre os dois métodos

`processar` chama `calcularAcrescimo` uma única vez, no nó 9 (l.36), passando o `subtotal` já com o desconto VIP aplicado. Consequências para o fluxo e para os testes:

- **Ordem das regras:** o acréscimo é calculado sobre o subtotal **depois** do desconto VIP (nós 7-8 antes do nó 9). Os testes que combinam as duas regras passam por `processar` e por um caminho de `calcularAcrescimo`: CT13 (`CREDITO` com 3 parcelas, caminho C2) e CT07/CT10/CT11/CT12 (`PIX`, caminho C1).
- **Propagação de exceção:** o `NullPointerException` do `switch` em `calcularAcrescimo` (C-nulo) não é tratado ali; ele sobe até o `catch` de `processar`, que o engole (aresta 9→12, caminho P8). CT06 mostra o comportamento do método isolado e CT16 mostra o efeito no método que o chama.
- **Estado:** `calcularAcrescimo` não altera estado; quem grava `ultimoTotal` e `aprovado` é só `processar` (nó 11), por isso os defeitos de estado (CT15, CT17) estão apenas em `processar`.

### Convenções adotadas

- Cada nó é um bloco de comandos sequenciais ou um predicado; `break` e `return` foram contados na topologia.
- **`switch`:** cada `case` é um desvio a partir do nó 1, com `default` incluído. Um `switch` com 3 saídas conta como **2 decisões** (k − 1).
- **Condição composta** `vip && subtotal > 100` (l.33): dividida em dois nós (6 e 7) pelo curto-circuito do `&&`.
- **Laço `for`:** o nó 2 é o teste, o nó 5 é o incremento e a aresta 5→2 fecha o laço. A aresta 2→6 representa o término do laço.
- **Exceções modeladas** (try/catch de `processar`, `RuntimeException`):
  - 2→12: `precos == null` (NPE em `precos.length`);
  - 9→12: `pagamento == null` (NPE no `switch` dentro de `calcularAcrescimo`, propagado ao `catch`);
  - 12→13: saída do `catch`.
- **Exceções não modeladas:** não há `ArrayIndexOutOfBoundsException`, pois o `for` respeita `precos.length`. Em `calcularAcrescimo`, o NPE de `pagamento == null` não foi modelado, porque é tratado no grafo de `processar` (aresta 9→12); se fosse incluído, entrariam 1 nó e 1 aresta e V(G) permaneceria 4.
- A aresta 10→13 (`total < 0`) está desenhada, mas é **infactível** (ver seção 6).

## 5. Cálculo de V(G)

Fórmula: V(G) = E − N + 2P, com P = 1 em cada grafo.

| Método | N | E | P | V(G) = E − N + 2P | Verificação por decisões | Regiões |
|---|---|---|---|---|---|---|
| `calcularAcrescimo` | 8 | 10 | 1 | 10 − 8 + 2 = **4** | switch (2) + if (1) + 1 = 4 | 4 |
| `processar` | 13 | 19 | 1 | 19 − 13 + 2 = **8** | predicados 2, 3, 6, 7, 10 (5) + saídas excepcionais dos nós 2 e 9 (2) + 1 = 8 | 8 |

Observações:
- Sem as arestas excepcionais, V(G) de `processar` seria 6 (N = 12, E = 16).
- Se `vip && subtotal > 100` fosse tratado como um único predicado (sem curto-circuito), V(G) cairia em 1 unidade.

**Arestas de `calcularAcrescimo` (10):** 1→2, 1→3, 1→7, 2→8, 3→4, 3→5, 4→6, 5→6, 6→8, 7→8.

**Arestas de `processar` (19):** 1→2, 2→3, 2→6, 3→4, 3→5, 4→5, 5→2, 6→7, 6→9, 7→8, 7→9, 8→9, 9→10, 10→11, 10→13, 11→13 (normais, 16) e 2→12, 9→12, 12→13 (excepcionais, 3).

## 6. Caminhos básicos independentes

### `calcularAcrescimo` (V(G) = 4)

| Caminho | Nós | Condição de execução |
|---|---|---|
| C1 | 1-2-8 | `pagamento = "PIX"` |
| C2 | 1-3-4-6-8 | `"CREDITO"` e `parcelas > 1` |
| C3 | 1-3-5-6-8 | `"CREDITO"` e `parcelas <= 1` |
| C4 | 1-7-8 | qualquer outro valor (default) |

### `processar` (V(G) = 8)

| Caminho | Nós | Condição de execução |
|---|---|---|
| P1 (base) | 1-2-6-9-10-11-13 | `precos` vazio, `vip = false` |
| P2 | 1-2-3-4-5-2-6-9-10-11-13 | um preço válido, não VIP |
| P3 | 1-2-3-5-2-6-9-10-11-13 | um preço negativo |
| P4 | 1-2-6-7-9-10-11-13 | VIP e subtotal ≤ 100 |
| P5 | 1-2-3-4-5-2-6-7-8-9-10-11-13 | VIP e subtotal > 100 |
| P6 | 1-2-6-9-10-13 | `total < 0`; **infactível** |
| P7 | 1-2-12-13 | `precos == null` |
| P8 | 1-2-6-9-12-13 | `pagamento == null` |

**Caminhos de difícil indução (item 2.6 do enunciado):**
- **P6** não pode ser induzido pela API pública: `subtotal` só soma valores ≥ 0, o desconto só reduz, e o acréscimo é ≥ 0. A conclusão é que a condição `total >= 0` é redundante, não que falte um test double.
- **P7 e P8** não precisam de test doubles; basta passar `null`.
- Se `calcularAcrescimo` fosse substituído por outra dependência que pudesse lançar exceção, seria adequado usar um *stub*/*spy* (por exemplo, Mockito) para forçar o desvio ao `catch`. No código atual não há dependência externa.

## 7. Matriz de casos de teste e resultados

Os testes do original afirmam o comportamento **correto** esperado; por isso, as falhas observadas comprovam os defeitos do legado. Saídas completas em `evidencias/saida_original.txt` e `evidencias/saida_revisado.txt` (comandos na seção 2).

**Evidência da execução do original** (9 de 18 testes falham, código de saída 1):

![Execução dos testes no original](evidencias/execucao_original.png)

**Evidência da execução do revisado** (19 de 19 testes passam, código de saída 0):

![Execução dos testes no revisado](evidencias/execucao_revisado.png)

| ID | Método / caminho | Entrada | Pré-condição | Esperado | Observado (original) | Situação (original) | Observado (revisado) | Situação (revisado) | Evidência |
|---|---|---|---|---|---|---|---|---|---|
| CT01 | acréscimo / C1 | `"PIX", 100, 1` | n/a | 0 | 0.0 | Passou | 0.00 | Passou | linha CT01 de `saida_*.txt` |
| CT02 | acréscimo / C2 | `"CREDITO", 100, 3` | n/a | 8 | 8.0 | Passou | 8.00 | Passou | linha CT02 de `saida_*.txt` |
| CT03 | acréscimo / C3 | `"CREDITO", 100, 1` | n/a | 3 | 3.0 | Passou | 3.00 | Passou | linha CT03 de `saida_*.txt` |
| CT04 | acréscimo / C4 | `"BOLETO", 100, 1` | n/a | 0 | 0.0 | Passou | 0.00 | Passou | linha CT04 de `saida_*.txt` |
| CT05 | acréscimo / C4 | `"credito", 100, 3` | n/a | 8 | 0.0 | **Falhou** | 8.00 | Passou | linha CT05 de `saida_*.txt` |
| CT06 | acréscimo / exceção | `null, 100, 1` | n/a | `IllegalArgumentException` | `NullPointerException` | **Falhou** | `IllegalArgumentException` | Passou | linha CT06 de `saida_*.txt` |
| CT07 | processar / P2 | `{50,30}, "PIX", false, 1` | instância nova | `true`, total 80 | `true`, 80.0 | Passou | `true`, 80.00 | Passou | linha CT07 de `saida_*.txt` |
| CT08 | processar / P1 | `{}, "PIX", false, 1` | instância nova | `false` | `true` | **Falhou** | `false` | Passou | linha CT08 de `saida_*.txt` |
| CT09 | processar / P3 | `{-10,20}, "PIX", false, 1` | instância nova | `false` | `true` | **Falhou** | `false` | Passou | linha CT09 de `saida_*.txt` |
| CT10 | processar / P4 | `{100}, "PIX", true, 1` | instância nova | `true`, total 100 (limite) | `true`, 100.0 | Passou | `true`, 100.00 | Passou | linha CT10 de `saida_*.txt` |
| CT11 | processar / P5 | `{150}, "PIX", true, 1` | instância nova | total 135 | 135.0 | Passou | 135.00 | Passou | linha CT11 de `saida_*.txt` |
| CT12 | processar / P5 | `{100.01}, "PIX", true, 1` | instância nova | 90.009 (original) / 90.01 (revisado, 2 casas) | 90.009 | Passou | 90.01 | Passou | linha CT12 de `saida_*.txt` |
| CT13 | processar + acréscimo | `{100}, "CREDITO", false, 3` | instância nova | total 108 | 108.0 | Passou | 108.00 | Passou | linha CT13 de `saida_*.txt` |
| CT14 | processar / P7 | `null, "PIX", false, 1` | instância nova | `IllegalArgumentException` | retorno `false` (NPE engolido) | **Falhou** | `IllegalArgumentException` | Passou | linha CT14 de `saida_*.txt` |
| CT15 | processar / P7 | CT07 e depois `null, "PIX", false, 1` | **mesma instância** | exceção e `ultimoTotal` = 80 | retorno `true` por estado antigo | **Falhou** | exceção; `ultimoTotal` = 80.00 | Passou | linha CT15 de `saida_*.txt` |
| CT16 | processar + acréscimo / P8 | `{10}, null, false, 1` | instância nova | `IllegalArgumentException` | retorno `false` (NPE engolido) | **Falhou** | `IllegalArgumentException` | Passou | linha CT16 de `saida_*.txt` |
| CT17 | processar / P3 | CT07 e depois `{-1}, "PIX", false, 1` | mesma instância | `false`, `ultimoTotal` = 80 | retorno `true` | **Falhou** | `false`; `ultimoTotal` = 80.00 | Passou | linha CT17 de `saida_*.txt` |
| CT18 | acréscimo / validação | `"CREDITO", 100, 0` | n/a | `IllegalArgumentException` | retorno 3.0 | **Falhou** | `IllegalArgumentException` | Passou | linha CT18 de `saida_*.txt` |
| CT19 | processar / validação | `{10, null}, "PIX", false, 1` | instância nova | `IllegalArgumentException` | não executado (teste só no revisado) | n/a | `IllegalArgumentException` | Passou | linha CT19 de `saida_*.txt` |

**Resumo das execuções reais:** original, 18 testes, 9 passaram e 9 falharam (CT05, CT06, CT08, CT09, CT14, CT15, CT16, CT17, CT18); revisado, 19 testes, 19 passaram.

**Cobertura dos caminhos básicos:** C1 (CT01), C2 (CT02), C3 (CT03), C4 (CT04, CT05); P1 (CT08), P2 (CT07, com duas iterações do laço), P3 (CT09, CT17), P4 (CT10), P5 (CT11, CT12), P7 (CT14, CT15), P8 (CT16). P6 é infactível e não tem teste.

## 8. Correções implementadas e comparação antes/depois

Código em `revisado/ProcessadorPedidos.java`. Convenção de erros adotada: argumento inválido (nulo, `parcelas < 1`) lança `IllegalArgumentException`; pedido recusado por regra de negócio (sem itens, preço negativo) retorna `false`; em ambos os casos o estado não muda.

| Problema (seção 3) | Correção | Teste que comprova |
|---|---|---|
| #1 estado `aprovado` persistente | atributo `aprovado` removido; o retorno vale só para a chamada atual e `ultimoTotal` só muda em pedido aceito | CT15, CT17 |
| #2 `catch` vazio | `try/catch` removido; erros são lançados de forma explícita | CT14, CT15, CT16 |
| #3 entradas nulas | validação no início com mensagem clara (`exigir`) | CT06, CT14, CT16, CT19 |
| #4 preço negativo ignorado | pedido recusado (`false`) | CT09, CT17 |
| #5 lista vazia aprovada | pedido recusado (`false`) | CT08 |
| #6 `total >= 0` redundante | condição removida | n/a (era infactível) |
| #7 *case-sensitive* | `trim().toUpperCase(Locale.ROOT)` | CT05 |
| #8 parcelas inválidas | `parcelas >= 1` obrigatório | CT18 |
| #9 `double` monetário | `BigDecimal`, 2 casas, `RoundingMode.HALF_UP` | CT12 |
| #10, #11 números mágicos e redundância | constantes nomeadas; `acrescimo = 0` redundante eliminado | revisão de código |
| #12, #14 documentação | Javadoc na classe e nos métodos, incluindo o limite do desconto VIP | revisão de código |

### Comparação

| Aspecto | Original | Revisado |
|---|---|---|
| Segurança | n/a (sem SQL, arquivos ou credenciais) | n/a |
| Confiabilidade | resultado de `processar` pode refletir pedido anterior; NPE vira `true`/`false` silencioso | resultado só da chamada atual; estado preservado em recusa ou erro |
| Tratamento de erros | `catch (RuntimeException)` vazio | exceções explícitas com mensagem |
| Precisão monetária | `double` (ex.: 90.009 sem arredondamento) | `BigDecimal` com 2 casas |
| Legibilidade | números mágicos, sem Javadoc | constantes nomeadas, Javadoc, validações separadas |
| Testes | 9 de 18 falham | 19 de 19 passam |

### Complexidade ciclomática

| Método | Original | Revisado |
|---|---|---|
| `calcularAcrescimo` | N=8, E=10, V(G)=**4** | N=8, E=10, V(G)=**4** (switch com 2 decisões + operador ternário) |
| `processar` | N=13, E=19, V(G)=**8** (6 sem exceções) | N=14, E=18, V(G)=**6** |

No revisado, `processar` tem decisões em: `precos.length == 0`, condição do `for`, `preco.signum() < 0`, `vip` e `subtotal > 100`, ou seja, 5 predicados e V(G) = 5 + 1 = 6 (nós 1-13 mais um nó de saída 14, já que há vários `return`). A verificação por arestas dá 18 − 14 + 2 = 6.

Convenção no revisado: as chamadas a `exigir(...)` são tratadas como comandos sequenciais; as exceções lançadas saem do método sem `catch` e **não** foram modeladas como arestas (o método auxiliar `exigir` tem V(G) = 2 e não entra na conta). Por esse mesmo critério (sem exceções), o original também tinha V(G) = 6 em `processar`: o valor de decisão do fluxo principal não mudou. O ganho do revisado está na validação e no estado, não na redução de V(G).

## 9. Limitações

- O desconto VIP em exatamente 100 não é aplicado (`> 100`), conforme o código legado; a regra de negócio original não está documentada.
- Formas de pagamento desconhecidas continuam sem acréscimo (regra herdada); um erro de digitação como `"CREDTO"` ainda não gera erro.
- A análise de exceções do original considera apenas `RuntimeException` alcançáveis (NPE).
- A classe revisada continua com estado mutável (`ultimoTotal`) e não é *thread-safe*; concorrência foi apenas apontada, não testada.
- O grafo do código revisado não foi desenhado; N, E e V(G) foram contados a partir do código.
- Os testes usam um programa Java simples, não JUnit; não há *test doubles*, porque o código não tem dependências externas.

## 10. Conclusão e referências

Neste trabalho analisei o código legado do cenário 3 (`ProcessadorPedidos`), modelei o fluxo dos dois métodos principais e comparei o original com uma versão revisada.

Na análise estática encontrei 14 ocorrências. As mais graves foram duas que se combinam: o atributo `aprovado`, que nunca volta a `false`, e o `catch (RuntimeException)` vazio. Juntas, elas fazem o `processar` devolver `true` mesmo quando a chamada atual falha. Também apareceram problemas de validação (nulos, lista vazia, preço negativo, parcelas inválidas), comparação de pagamento sensível a maiúsculas e minúsculas, uso de `double` para dinheiro e uma condição (`total >= 0`) que nunca é falsa.

Os grafos resultaram em V(G) = 4 para `calcularAcrescimo` e V(G) = 8 para `processar`, já contando as arestas excepcionais (6 se elas forem ignoradas). O caminho P6 é infactível, o que confirmou que a condição `total >= 0` é redundante. Os testes rodaram nas duas versões: no original, 9 de 18 falharam, e cada falha corresponde a um defeito da análise estática. No revisado, os 19 testes passaram.

A complexidade ciclomática do fluxo principal praticamente não mudou (V(G) de `processar` ficou em 6 no mesmo critério sem exceções). Isso mostra que a melhoria veio de confiabilidade, tratamento de erros e precisão, e não de reduzir o número de decisões. Como limitação, o revisado ainda mantém estado mutável (não é *thread-safe*) e continua aceitando formas de pagamento desconhecidas sem acréscimo, conforme a regra do legado.

Referências (se utilizadas): McCabe, T. J. (1976). *A Complexity Measure*. IEEE Transactions on Software Engineering; material da disciplina.

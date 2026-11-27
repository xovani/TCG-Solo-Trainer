# Contrato externo de efeitos — Etapa 1 da 0.20.0

## Fluxo implementado nas Etapas 4 e 5

`EffectPromptGenerator` gera lotes somente dos componentes pendentes de `DeckEffectReport`, com texto exato, metadados, digests e catálogo/esquema reais. `EffectAssistanceStore` persiste lotes retomáveis em `effect_requests`, usando linhas reservadas de metadados, sem migrar Room 3 ou alterar evidências antigas. Limite de 12.000–200.000 caracteres por lote, com teto adicional configurável de componentes; texto não é truncado. Não são incluídos dados privados de partidas.

`EffectResponseImporter` remove no máximo uma cerca Markdown externa completa, usa o parser/registro/validador existentes e exige todos os componentes da solicitação/lote corretos. A prévia exibe referência, resumo, programa e diagnósticos. Aprovação explícita usa `KnowledgeSemanticApproval` com hash e digests exatos, cache independente atual e revalidação transacional de gerações. JSON tecnicamente válido não é aprovação humana ou prova oficial. Partidas em andamento mantêm snapshots e conhecimento fixados.

`KnowledgeTransferService` exporta/importa `.stknowledge` com revisões ativas aprovadas e proveniência, sem decks, prompts, notas pessoais, histórico ou partidas. Integridade autocontida não substitui a evidência independente no destino. Duplicatas, conflitos, versões e desativação local são preservados. Formato separado em [FORMATO_STKNOWLEDGE.md](FORMATO_STKNOWLEDGE.md); fluxo manual em [GUIA_CENTRAL_EFEITOS.md](GUIA_CENTRAL_EFEITOS.md). Exemplos sintéticos pareados de prompt/resposta e arquivos válidos/inválidos em `examples/effects-020/assisted-stage45/`; não são cartas oficiais prontas para ativação no catálogo real.

## Complemento implementado na Etapa 2

API interna `KnowledgeRepository`: `rememberRequest(requestId, batchId, references)` armazena evidência independente; `preview(bytes, requestKey)` devolve validação e conflitos; `commit(preview, KnowledgeSemanticApproval(packageId, definitionDigests, note), activate)` exige revisão exata e revalida em transação. Não usar referências copiadas do próprio JSON recebido como evidência. Os métodos não constituem interface pronta para o usuário.

`current()` e o fluxo `active` retornam somente revisões aprovadas cuja integridade foi novamente verificada. `activate`, `deactivate`, `revert` e `revertImport` registram histórico com controle de geração. Importação repetida não duplica nem reativa definições deliberadamente desativadas. Revisões antigas não são apagadas; conflitos não são resolvidos silenciosamente.

O resolvedor mantém nativo revisado e compilador local antes de complementos adicionais. Exige cobertura de toda a carta e correspondência com a referência mecânica inglesa disponível no catálogo, variante e índice do componente. Aceitação estrutural de uma referência PT no contrato não garante materialização no executor inglês. Novas partidas autônomas congelam definições/revisões em snapshot interno, nunca importável pelo pacote externo; antigas mantêm a semântica legada. Mais detalhes de schema, testes e limites na [seção 13 da auditoria](CENTRAL_EFEITOS_020.md).

Este documento especifica **Solo Trainer Effect Package 1 / effectSchemaVersion 1**, sobre a IR interna `EffectProgram` versão 1. Não é formato de partida, backup Room ou `.stknowledge`. As Etapas 2 e 3 acrescentaram persistência/revisão/execução por sessão e análise de cobertura. Nas Etapas 4 e 5, há prompt persistente, importação/revisão e transferência, com acesso mínimo em **Meus Decks → Central de Efeitos**. ChatGPT é opcional e externo, por cópia/colagem; não há API ou credencial. Build técnico 0.20.0-stage45/code 29/Room 3; APKs anteriores preservados. Contrato externo e capacidades permanecem na versão 1.

## 1. Autoridade e resultado

`EffectPackageValidator.validate(bytes, evidence)` recebe bytes UTF-8 e uma `EffectValidationEvidence` obtida **independentemente** do pacote: referências públicas esperadas, solicitação e lote. O chamador não pode construir a evidência copiando cegamente a própria entrada para autorizar execução. O fluxo das Etapas 4 e 5 persiste evidência derivada do analisador/cache e a confere novamente antes da aprovação. A checagem autocontida do codec portátil serve apenas para consistência, nunca aprovação.

O retorno contém diagnósticos e candidatos `EffectProgram`. `technicallyCompatible=true` significa apenas que formato, evidência e capacidades passaram. `semanticReviewRequired=true` continua obrigatório. Isso **não valida uma carta inteira**, não ativa efeito, não escreve banco, não enumera ação pronta e não altera catálogo ou sessão. Não existe flag externa de aprovação aceita.

Quando o texto inglês também é reconhecido pelo compilador local, o programa precisa ser idêntico ao produzido por ele. Divergência bloqueia para revisão. Quando a gramática não reconhece o texto, um programa representável pode ser candidato, mas sua interpretação exige revisão semântica. Português também exige essa revisão; não existe compilador genérico PT nesta etapa.

Qualquer erro bloqueante deixa a lista de candidatos **inteiramente vazia**, mesmo que outros registros do pacote sejam válidos. Não há ativação parcial. Persistência e revisão foram acrescentadas na Etapa 2, conforme o complemento abaixo; o validador continua sem efeitos colaterais.

## 2. Arquivos normativos e exemplos

Em `docs/examples/effects-020/`:

- `effect-package-v1.schema.json`: esquema estrutural gerado pela mesma tabela usada no parser estrito.
- `capabilities-v1.json`: catálogo contextual gerado pelo registro executável.
- `valid-draw.json`: compra de duas cartas, referência sintética de teste.
- `valid-unrecognized-wording.json`: mesma operação, com redação sintética fora da gramática atual; compatibilidade técnica demonstrada sem handler específico.
- `invalid-opcode.json`: rejeitado com `UNKNOWN_OPCODE`; não executa nada.

São exemplos de contrato, **não definições oficiais de cartas**, nem pacotes prontos para instalar no app. Seus identificadores/fontes/digests mecânicos são dados isolados de teste. Mesmo o exemplo válido exige evidência independente correspondente.

O JSON Schema cobre estrutura/tipos, campos permitidos e limites estruturais básicos. **O contrato completo inclui também o catálogo contextual, a validação Kotlin, os limites prévios e as regras deste documento**. Um validador JSON Schema externo sozinho não prova compatibilidade ou semântica de carta.

O teste `EffectContractArtifactsTest` gera esses arquivos em `app/build/reports/effect-contract`; os snapshots publicados são comparados aos valores gerados para detectar divergência.

## 3. Envelope

| Campo | Tipo / regra |
|---|---|
| `packageFormatVersion` | Inteiro, exatamente 1. |
| `effectSchemaVersion` | Inteiro, exatamente 1. |
| `requiredCapabilities` | Lista de IDs existentes no registro; sem duplicatas, até 128. Deve incluir todas as capacidades efetivamente usadas. Capacidade conhecida adicional não habilita nada por si só. |
| `definitions` | De 1 a 200 definições. |
| `provenance` | `origin`: texto não vazio, até 120 caracteres; `createdAt`: instante ISO-8601 aceito por `Instant.parse`, até 40 caracteres. Origem/data não autenticam o autor. |
| `requestId`, `batchId` | Opcionais/nulos, ASCII `[A-Za-z0-9._-]`, 1–80 caracteres; lote exige solicitação. Ambos precisam coincidir com a evidência local, inclusive ausência. |

Todos os objetos rejeitam campos desconhecidos. Ausência de campos opcionais usa os padrões da tabela do codec; campos obrigatórios constam de `required` no esquema. Nulos só são aceitos onde o esquema os permite. A serialização de saída inclui padrões e nulos explicitamente.

## 4. Definição, identidade e referência

Cada definição tem `reference`, `referenceDigest`, `definitionVersion`, `program` e `diagnostics` opcional (padrão lista vazia).

`definitionVersion`: inteiro de 1 a 1.000.000. `program=null` permite relatar incompatibilidade, mas é bloqueante. Não se aceitam duas definições do mesmo componente: repetição idêntica é duplicata; conteúdo/revisão divergente é conflito. Nesta etapa não há comparação com biblioteca persistida ou escolha de mesclagem.

`reference.card`:

| Campo | Regra |
|---|---|
| `setCode` | `[A-Z0-9-]`, 1–20 caracteres. |
| `number` | String `[A-Za-z0-9/-]`, 1–20; zeros são preservados. Para detectar duplicatas de componente usa-se a normalização numérica existente. |
| `provider` | `[A-Z0-9_-]`, 1–40; deve corresponder à evidência. |
| `providerId` | `[A-Za-z0-9._-]`, 1–80; deve corresponder à evidência. |
| `variant` | Obrigatório, `[A-Za-z0-9._-]`, 1–40. `default` só pode ser usado quando a evidência confirma essa identidade. Não inferir variante ausente. |

`reference.effect`: `kind` é `TRAINER`, `ABILITY` ou `ATTACK`; `key` estável tem 1–80 caracteres `[A-Za-z0-9:._-]`; `name` não vazio tem até 200. Os três precisam corresponder à evidência; nome traduzido ou índice sozinho não estabelece identidade. Identidade do componente é separada da identidade da impressão.

Demais campos da referência:

- `language`: `en` ou `pt`.
- `text`: texto integral não vazio, até 6.000 caracteres Kotlin/UTF-16.
- `source`: URI HTTPS com host e sem credenciais, até 400 caracteres. É referência pública; **o validador não acessa a URI**.
- `mechanicsDigest`: `sha256:` seguido de 64 hexadecimais minúsculos, correspondente ao snapshot mecânico independente. O pacote não pode alterar PV, custos impressos, estágio, valores de Prêmios etc. Não existe DTO de substituição desses fatos.

Não basta conferir o hash autocontido. Toda a referência deve ser igual à evidência esperada. Evidência ausente, divergente ou duplicada bloqueia. Isso evita troca de fonte/idioma/componente e não certifica correção da fonte nem resolve toda variante existente no TCG.

## 5. Digest canônico versionado

`referenceDigest = "sha256-json-v1:" + SHA256(canonical(reference).UTF8)`.

Canonicalização v1: serializar a referência com o codec da Etapa 1; ordenar recursivamente chaves de objetos por ordem lexicográfica de strings; preservar a ordem dos arrays; usar representação JSON compacta do kotlinx.serialization, sem espaço de formatação. Preservar texto/Unicode exatos: não remover espaços, não traduzir, não aplicar NFKC nem normalizar pontuação no digest. Todas as propriedades da referência participam, inclusive idioma, origem e digest mecânico.

Não é declaração de conformidade com RFC 8785/JCS. Como a referência usa strings/objetos, não há ambiguidade numérica nessa versão. Alterar a regra de canonicalização exige nova versão de digest. Vetores de exemplo estão nos arquivos publicados e testes de ordenação/troca de texto/variante.

O `source` da IR executável é derivado do texto por `AutomaticRules.normalized`, conforme o executor atual. Essa normalização interna é diferente do digest externo exato. O SHA-256 detecta divergência; não é assinatura, autenticação de autor ou prova de interpretação oficial.

## 6. Programa externo e capacidades

| Campo | Regra |
|---|---|
| `irVersion` | 1. |
| `trigger` | `PLAY_TRAINER`, `ACTIVATE_ABILITY` ou `ATTACK`, exatamente correspondente a `reference.effect.kind`. |
| `instructions` | Lista ordenada de 1–12 instruções; ataques externos admitem **somente uma**. |
| `cost` | Padrão `{"kind":"HAND_DISCARD","amount":0}`; descarte de outras cartas da mão de 0–3, somente Treinador para custo positivo. |
| `requirements` | Padrão vazio; somente Treinador: `RECENT_OWN_KNOCKOUT` e/ou `BEHIND_IN_PRIZES`, sem repetição. |
| `oncePerTurn` | Padrão falso; deve ser verdadeiro para habilidade e falso nos demais contextos. Habilidade usa limite existente por Pokémon/turno. |
| `modifiers` | Padrão vazio; qualquer entrada é incompatível. Não há modificador/duração genéricos externos. |

Cada instrução exige `opcode` e aceita `amount` (padrão 1), `selector` (padrão `ANY`, sem tipo/PV), `destination` (padrão `HAND`), `optional` (falso), `targetType` (nulo) e `sameTarget` (falso).

| Opcode | Contextos | Quantidade e restrições |
|---|---|---|
| `DRAW` | Treinador, habilidade, ataque | 1–10; seletor padrão, destino HAND, sem opcionalidade/alvo. |
| `DRAW_TO` | Treinador | 1–10; demais parâmetros padrão. |
| `SEARCH` | Treinador | 1–3; seletor não ANY; HAND ou BENCH (somente BASIC_POKEMON); opcionalidade permitida. |
| `RECOVER` | Treinador | 1–3; POKEMON/BASIC_ENERGY/POKEMON_OR_ENERGY; HAND/DECK; opcionalidade permitida. |
| `SWITCH`, `GUST` | Treinador | Quantidade 1; demais parâmetros padrão. |
| `HEAL` | Treinador | 10–500, múltiplo de 10; demais parâmetros padrão. |
| `ATTACH_DISCARD` | Treinador | 1–3; BASIC_ENERGY, FIELD, targetType válido obrigatório, sameTarget=true; opcionalidade permitida. |
| `RETURN_ENERGY_BONUS` | Ataque | 10–500, múltiplo de 10; optional=true; demais parâmetros padrão. |
| `SELF_DAMAGE` | Ataque | 10–500, múltiplo de 10; demais parâmetros padrão. |

Seletores: ANY, POKEMON, BASIC_POKEMON, BASIC_ENERGY, POKEMON_OR_ENERGY, ITEM, TOOL, SUPPORTER, STADIUM, sujeitos às restrições do opcode. Tipo só é permitido para BASIC_POKEMON/BASIC_ENERGY. `maxHp` só para BASIC_POKEMON, 10–500. **Tipo e PV juntos são rejeitados**. Tipos são os valores reais de `EnergyType` publicados no catálogo; nenhum tipo novo é criado por JSON.

Custo positivo só combina com DRAW/DRAW_TO/SEARCH e é pago antes dos benefícios. Requisitos são conferidos no estado real pelo executor; um programa tecnicamente válido não garante que exista ação legal naquele turno ou recurso disponível.

IDs requeridos: `EffectProgram.v1`, `<CONTEXT>.<OPCODE>` de cada instrução, `cost.HAND_DISCARD` quando houver custo positivo, `limit.ONCE_PER_POKEMON_TURN` quando aplicável e `requirement.<NOME>` para cada requisito. Lista e catálogo são derivados de `EffectCapabilities`, ligado aos validadores nativos. Os símbolos de handlers como `rocket-erasure`, `phantom` ou `candy` **não são capacidades declarativas importáveis**.

## 7. Diagnósticos e incompatibilidades

Diagnóstico Kotlin: categoria, código, caminho, mensagem pt-BR, flag bloqueante e identificador de capacidade ausente quando aplicável.

- **FORMAT:** JSON inválido/truncado, UTF-8 inválido, tamanho/complexidade, chave duplicada, campo desconhecido e tipo inválido.
- **TECHNICAL:** versão/opcode/contexto/parâmetro/combinação/sequência/seletor/custo/condição/modificador/gatilho incompatíveis; identidade/referência/texto/digest; capacidade ausente; duplicata/conflito; solicitação divergente; cláusula não resolvida.
- **SEMANTIC_REVIEW:** divergência do compilador local (bloqueante) ou revisão da interpretação obrigatória após compatibilidade técnica (não bloqueante para construir candidato isolado).

`diagnostics` recebido externamente é uma lista de `{kind,text}` de cláusulas **não resolvidas**. Qualquer entrada bloqueia: COST, CONDITION, MODIFIER, TRIGGER e TEXT recebem códigos específicos; outros recebem UNRESOLVED_CLAUSE. Ausência da lista não prova completude semântica. `modifiers` usa a mesma forma apenas para relatar necessidade, nunca para execução.

Exemplos de bloqueio: `DRAW` em quantidade 11 → INVALID_PARAMETER; `HEAL` em ataque → CONTEXT_NOT_ALLOWED; `EXECUTE_SCRIPT` → UNKNOWN_OPCODE; tipo+PV → INCOMPATIBLE_SELECTOR; duas instruções em ataque → SEQUENCING_UNPROVEN. Nenhum desses casos altera o executor nativo.

## 8. Segurança e limites

- Entrada bytes UTF-8: máximo **2.097.152 bytes (2 MiB)**; codificação inválida é rejeitada.
- Passagem lexical anterior à árvore: profundidade máxima **16** (raiz em 0), até **50.000 valores**, até **2.400 entradas por array**, até **64 chaves por objeto**.
- Token textual: até **30.000 caracteres na representação lexical**, com limite mais estreito de 6.000 para referência. Sequências de escape contam para o teto lexical. Números: até 32 caracteres lexicais, inteiros JSON dentro de Int quando o campo exige inteiro. `2.0`, `2e0` e `"2"` não são aceitos como inteiro de contrato.
- Rejeitar chaves duplicadas mesmo por escapes Unicode, controles em strings, Unicode com surrogate isolado, comentários, vírgulas finais, valores não JSON, coerção de tipos e campos desconhecidos em qualquer nível.
- Não remover cercas Markdown ou reparar entrada nesta etapa. A futura UI poderá oferecer remoção controlada apenas de cerca externa completa antes de chamar o parser.
- Sem reflexão de métodos selecionados pelo JSON, avaliação de expressões, bytecode, scripts, ações prontas, snapshots ou acesso de rede. Texto de referência é dado inerte, não instrução de sistema.

Esses limites se aplicam antes da validação dos domínios mais estreitos (200 definições, 12 instruções etc.). Arrays/objetos grandes não são instanciados sem passar pela proteção lexical. O processamento deve ser despachado fora da UI quando integrado; este validador puro não escolhe dispatcher nem faz I/O.

## 9. Provas e limites da entrega

Testes de execução constroem candidatos via JSON e os instalam **somente em memória de teste**, usando os caminhos existentes de `auto-program`, `auto-ability` e programas de ataques. Não há instalador de definições externas no código de produção.

São comparados: opções e IDs legais, estados intermediários/pendências, descarte antes de benefício, destinos, deck/Prêmios/mão virtuais, embaralhamento, dano/cura, limites de habilidade, persistência JSON interna, todas as zonas, conservação de 60 dos dois lados e desfazer. Proveniência/definições são retiradas apenas da comparação de gameplay entre handler nativo e programa; continuam presentes no teste de serialização.

Cobertura: oito opcodes de Treinadores; compra por habilidade; compra, dano próprio e bônus por devolver Energias em ataque; handlers nativos switch/ultra/stretcher; requisitos públicos e rejeição quando deixam de valer. Há redação sintética não reconhecida que executa compra por programa, sem handler específico de carta.

Continuam fora desta etapa: ativação no app, Room/migração, biblioteca adicional, análise de deck por UI, prompt/ChatGPT, transferência `.stknowledge`, substituição nativa e fixação de revisões por partida. Os riscos da auditoria permanecem bloqueados externamente, sem correção silenciosa do motor. Não iniciar Etapa 2 sem autorização.

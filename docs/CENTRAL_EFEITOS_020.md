# Central de Efeitos — auditoria e proposta para 0.20.0

**Correção de escopo vigente:** a Central continua em Meus Decks, com análise, revisão, biblioteca, histórico e transferência `.stknowledge`. O fluxo assistido por ChatGPT foi retirado da interface. Há geração opcional de instrução Markdown para Codex; não toma decisões nem executa conteúdo externo. A entrega também inclui BOT Virtual, melhorias de jogabilidade e três listas novas. Estado e evidências atuais em [ENTREGA_020_CENTRAL_CODEX_DECKS.md](ENTREGA_020_CENTRAL_CODEX_DECKS.md). As seções anteriores sobre prompts descrevem o histórico técnico e seus leitores persistidos, sem reativar esse fluxo visual.

**Data:** 17/10/2026. **Etapas concluídas:** 0 — preservação/auditoria; 1 — contrato/registro/validação; 2 — persistência e resolução por sessão; 3 — análise automática de cobertura; 4 e 5 — atualização assistida e transferência, seção 15.  
**Aplicativo auditado:** 0.19.0, `versionCode = 26`, Room 2, `AutomaticRules.VERSION = 2`, `EffectProgram.version = 1`, `RulesCoverage.VERSION = 2026-10-15.4`.  
**Base preservada das Etapas 4/5:** prompt persistente, revisão e transferência com acesso mínimo em **Meus Decks → Central de Efeitos**. Build técnico **0.20.0-stage45, código 29, Room 3**, 424 testes aprovados. Referências estável e etapas anteriores preservadas. Nenhuma instalação em dispositivo. Resultados dessa referência na seção 15; situação das Etapas 6/7 abaixo.

**Atualização Etapas 6/7:** interface implementada; 0.20.0/código 30 com **434 testes/35 suítes aprovados**, build offline e lint zero erros/17 avisos. Após confirmação específica, **instalada no S23 Ultra**, migração Room 2→3 real/preservação verificadas e **14 testes instrumentados isolados aprovados**. Sem mudança de contrato/estratégia. [Relatório real, backups, resultados e limites](VALIDACAO_020_S23.md) · [Diagnóstico e validação anteriores](VALIDACAO_020_ETAPAS_6_7.md). A qualificação em outros aparelhos e os cenários manuais restantes não estão concluídos.

As seções 1–11 mantêm a auditoria da Etapa 0 e o plano que a acompanhou; 12–15 registram as entregas históricas das Etapas 1–5. Seus itens futuros devem ser lidos com a atualização das Etapas 6/7; não representam qualificação integral da 0.20.0.

## 1. Conclusão técnica

A Central é viável reaproveitando a representação `EffectProgram`, mas **o conhecimento atual não é integralmente declarativo**. Há dez opcodes, com subconjuntos diferentes para Treinadores, habilidades e ataques. Também existem implementações Kotlin específicas que não podem ser convertidas em JSON apenas exportando seu identificador textual.

Recomendação: criar um contrato externo restrito às combinações comprovadamente executáveis, preservar os handlers nativos e acrescentar conhecimento progressivamente. Efeitos que precisem de operações novas continuarão exigindo atualização do executor Kotlin. O ChatGPT poderá ajudar a descrever efeitos com as capacidades existentes; não poderá criar capacidades novas no aparelho.

O principal risco de integração é a resolução global de cartas: diversos caminhos do motor e do BOT consultam `CardCatalog.find`, enquanto sessões guardam definições próprias. A biblioteca adicional deverá ter revisões imutáveis e uma resolução consistente por partida. Trocar apenas o catálogo global não atende à estabilidade de partidas salvas.

## 2. Preservação da referência estável

### 2.1 Git e modificações preexistentes

Não existe `.git` na raiz nem nos seus diretórios ancestrais. `git` não está no PATH e não foi encontrado nos caminhos usuais de instalação do Git para Windows, incluindo o perfil do usuário. Portanto, não foi possível obter `git status`, identificar alterações rastreadas, criar branch ou tag. Não foi iniciado um repositório artificial nem declarado um estado Git limpo.

O estado encontrado foi preservado antes de editar documentação. Inclui `CONTEXTO_PROJETO.md`, `AGENTS.md` e o documento do usuário cujo nome começa com `# Desenvolvimento App TCG Solo Trai`. Sem histórico Git, não é possível afirmar quais arquivos já diferiam de um commit da 0.19.0; o manifesto do backup registra exatamente os bytes encontrados. O APK arquivado foi conferido contra o SHA-256 da entrega anterior.

### 2.2 Backup verificado

Backup de referência:

`artifacts/backups/version-0.19.0-before-effects-central-20261017-122815-verified.zip`

SHA-256: `DA5F81C9FB3AB55438B0ECE7F627FBF183AE976B1201A39970CCEA89A6750B96`.

São **186 arquivos**, mais `BACKUP_MANIFEST.json`: arquivos da raiz, fontes/assets/recursos/testes, schemas Room, configuração Gradle, Wrapper, scripts, documentos, configuração do editor, chave debug e os artefatos da 0.19.0. CRC do ZIP e SHA-256 de cada arquivo foram verificados após a criação. O relatório externo de mesmo nome, com extensão `.json`, contém hashes individuais, escopo e resultado da verificação. A primeira cópia criada nesta auditoria também foi preservada, sem sobrescrever backups anteriores.

Caches, builds, distribuições Gradle, SDK/JDK e artefatos anteriores continuam nos locais existentes; não foram removidos. Não foram duplicados integralmente no ZIP. O arquivo contém chave de assinatura e configuração local: é um backup de desenvolvimento privado, **não** um pacote de conhecimento para compartilhar.

APK estável preservado: `artifacts/releases/solo-trainer-0.19.0-debug.apk`. SHA-256:

`5C86E8E6D05B0FA25BC7B4EDF3C6774D1879C7554E380E72B5D806F3A09E5D93`.

Certificado registrado na entrega estável: `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`. A chave está incluída no backup e não foi alterada. Não houve nova instalação ou verificação por dispositivo nesta etapa.

### 2.3 Como recuperar

1. Conferir o hash do ZIP e extrair em **outra pasta**, sem sobrescrever o trabalho posterior.
2. Conferir os arquivos contra `BACKUP_MANIFEST.json`; ajustar apenas caminhos locais de SDK/JDK, se o computador for diferente.
3. Usar Wrapper, JDK 17 e SDK configurados; manter a chave original. Caches preservados no computador não fazem parte da portabilidade garantida do ZIP.
4. Para reinstalar, usar atualização com a mesma assinatura e versão compatível, sem desinstalar ou limpar dados. **Depois de instalar uma futura versão com banco migrado, instalar um APK antigo não reverte o Room**: testar restauração em cópia isolada. Um downgrade não destrutivo de banco futuro não está prometido.

O backup de fontes/APK não é backup dos dados ativos do aparelho. Já existem backups históricos do tablet em `artifacts/backups`, inclusive antes/depois da 0.19.0; esta etapa não acessou nem modificou os dispositivos.

## 3. Fontes e caminho de execução inspecionados

Foram lidos `AGENTS.md`, `CONTEXTO_PROJETO.md`, README, progresso e documentos técnicos do compilador/reconhecimento. O código prevalece sobre comentários e documentos históricos. Por exemplo, o comentário de `DeckEffects` ainda menciona dois decks; a distribuição atual contém quatro.

| Área | Arquivos reais e conclusão |
|---|---|
| Representação e gramática | `domain/EffectProgram.kt` contém `CardTextCompiler`, `EffectProgramRuntime`, enums, seletores e validações. `AutomaticRules.kt` reconhece a carta inteira e associa digest. |
| Conhecimento nativo | `CardCatalog.kt`, `ExpandedCatalog.kt`, `DialgaCatalog.kt`, `RocketCatalog.kt`, `AutomaticTrainerTemplates.kt`; fatos e códigos de handlers revisados. |
| Regras | `TrainingRulesEngine.kt` roteia regras reais para `SelectedRulesEngine.kt`; `DeckEffects.kt`, `DialgaEffects.kt`, `RocketEffects.kt` executam continuações; `RulesSupport.kt` calcula custos, dano, proteções e elegibilidade. |
| Cobertura/apresentação | `RulesCoverage.kt` verifica códigos e programas; `EffectDescriptions.kt` fornece descrições humanas, sem interpretar ou executar texto. |
| Estado e histórico | `Models.kt`, `TrainingSession.kt`, `VirtualBot.kt`, `TableCorrection.kt`, `CardAccounting.kt`, `SessionLifecycle.kt`. |
| BOT | `BotDecisionProvider.kt`, `KotlinStrategicBot.kt`, `BotConduction.kt`; `BotViewProjector` fica em `Models.kt`, não em arquivo separado. |
| Catálogo | `CardIdentity.kt`, `data/CardCatalogRepository.kt`, `TcgdexRemote.kt`: texto/cache não são programas executáveis. |
| Dados e instalação | `TrainerDatabase.kt`, `PreferencesRepository.kt`, `DeckLibraryInstaller.kt`, `domain/DeckLibrary.kt`. |
| Coordenação/UI | `MainActivity.kt`, `TrainerViewModel.kt`, `SoloTrainerApp.kt`, controles de partida e preparação. A função `DeckScreen` está em `SoloTrainerApp.kt`. |
| Importação | `DeckImporter.kt` agrega lista textual; `DeckValidator` verifica total, nomes, limites, Básicos e cobertura. Salvar lista não prova execução de efeitos. |

Fluxo atual: referências em Room → reconhecimento integral local → catálogo automático em memória → resolução de decks → validação/preparação → enumeração de ações legais → decisão Kotlin sobre visão filtrada → confirmação → aplicação pelo motor → snapshot da sessão.

## 4. Inventário A — capacidades executáveis

### 4.1 Programa declarativo existente

`EffectProgram` é `@Serializable` e guarda `instructions`, `discardCost`, `requirements`, `oncePerTurn`, `source` e `version`. Cada instrução tem `opcode`, `amount`, `selector`, `destination`, `optional`, `targetType` e `sameTarget`. Não há expressões, funções, laços ou interpretação de código.

| Opcode real | Semântica/limites atuais | Contexto validado |
|---|---|---|
| `DRAW` | Comprar 1–10 cartas próprias, limitado pelo deck disponível. Compra de efeito não é a derrota por falta da compra inicial. | Treinador; habilidade; ataque. |
| `DRAW_TO` | Comprar até a mão atingir 1–10, depois de custos e consumo da carta. | Treinador. |
| `SEARCH` | Até 1–3 cartas do próprio deck, filtro não `ANY`, destino mão ou Banco; Banco somente Básico. Escolhas, disponibilidade e embaralhamento passam pelo motor virtual/físico. | Treinador. |
| `RECOVER` | 1–3 Pokémon, Energias Básicas ou combinação, do descarte à mão/deck. | Treinador. |
| `SWITCH` | Trocar Ativo próprio com Banco; um alvo. Não é recuo e não paga seu custo. | Treinador. |
| `GUST` | Trazer Pokémon do Banco adversário ao Ativo; um alvo. | Treinador. |
| `HEAL` | Curar múltiplo de 10, até 500, de um Pokémon próprio ferido. Não remove condições. | Treinador. |
| `ATTACH_DISCARD` | Até 1–3 Energias Básicas do descarte, receptor de tipo definido, ligações repetidas ao mesmo Pokémon. Não gasta ligação manual. | Treinador. |
| `RETURN_ENERGY_BONUS` | Escolha opcional de devolver **todas** as Energias do atacante ao deck/embaralhar para bônus múltiplo de 10, até 500. Programa deve conter somente esta instrução. | Ataque. |
| `SELF_DAMAGE` | Dano próprio múltiplo de 10, até 500, separado do dano impresso/recuo do ataque. | Ataque. |

Limites da IR: versão 1; **1–12 instruções**; custo de descarte **0–3**; fonte até **6.000 caracteres**; quantidades gerais 1–500, com limites específicos mais estreitos por opcode. Não existe operação declarativa genérica `DAMAGE`, evolução, moeda, efeito contínuo, condição especial ou fórmula de dano.

`trainerValid`: sem limite de habilidade e sem `RETURN_ENERGY_BONUS`/`SELF_DAMAGE`. `abilityValid`: `oncePerTurn = true`, sem custo/requisitos e **somente `DRAW`**. `attackValid`: sem custo/requisitos/limite de habilidade e somente `DRAW`, `SELF_DAMAGE`, `RETURN_ENERGY_BONUS`, com a exclusividade citada. Aceitação genérica por `valid()` não autoriza uso em qualquer contexto.

### 4.2 Condições, custos, seletores e destinos

| Aspecto | O que existe | Limite relevante para o contrato |
|---|---|---|
| Requisitos declarativos | `RECENT_OWN_KNOCKOUT`: nocaute próprio no turno imediatamente anterior. `BEHIND_IN_PRIZES`: mais Prêmios restantes que o adversário. | Conjunto de requisitos de ativação, sem árvore booleana livre ou condicionais internas. |
| Custo declarativo | Descartar 1–3 outras cartas da mão antes das instruções. | Custo positivo só combina com `DRAW`, `DRAW_TO`, `SEARCH`. Não modela descarte de anexos ou custo pago em ramificações. |
| Custos nativos | Energias do ataque, descarte escolhido no recuo, Energias especiais, custos específicos de Treinadores/habilidades. | São regras Kotlin; não exportar como novo opcode implícito. |
| Seletores da IR | `ANY`, `POKEMON`, `BASIC_POKEMON`, `BASIC_ENERGY`, `POKEMON_OR_ENERGY`, `ITEM`, `TOOL`, `SUPPORTER`, `STADIUM`. | `ANY` não serve para `SEARCH`; recuperação aceita apenas três famílias citadas na tabela de opcodes. |
| Filtros tipados | Tipo opcional só para Básico/Energia Básica; PV máximo 10–500 só para Básico. | A combinação tipo **e** PV passa em `CardSelector.valid`, mas `encoded()` prioriza tipo e descarta PV. Não liberar essa combinação externamente sem prova/correção testada. |
| Destinos da IR | `HAND`, `DECK`, `BENCH`, `FIELD`. | Não são intercambiáveis. `FIELD` é contexto de ligação; troca/cura/dano próprio usam `HAND` como valor padrão estrutural, não transferência à mão. |
| Alvos | Próprio campo para cura; Banco próprio/adversário nas trocas; receptor tipado nas ligações; atacante nos efeitos de ataque. | Não há seletor declarativo universal de jogador, zona, posição ou identidade de instância. |
| Filtros internos adicionais | `evolution`, `trainer`, `non-rule-pokemon`, `fighting`, `psychic`, `fire`, `gong`, `poffin`, `rocket-basic`, `rocket-supporter` e codificações `energy-type:`, `basic-type:`, `basic-hp:`. | São filtros de continuações nativas de `DeckEffects.matches`, não uma DSL externa autorizada. |

### 4.3 Eventos, fases, limites e duração

Não há um barramento declarativo geral de eventos. Os pontos de entrada efetivos são jogar Treinador, ativar habilidade, atacar, evoluir da mão, usar Estádio, comprar, tomar Prêmio, promover, concluir efeito e Checape. `GameEvent` é registro de auditoria; `InformationOrigin` distingue informação declarada, verificada pelo motor e desconhecida. `BotDecisionRecord` é histórico estratégico tipado, separado do texto livre.

| Momento/estado | Implementação atual |
|---|---|
| Uso normal | Treinador/habilidade enumerados no turno permitido; Apoiador uma vez por turno e proibido no primeiro turno de quem começa, salvo exceção nativa Proton. |
| Banco/ligação/recuo | Até cinco no Banco; uma ligação manual; um recuo por turno, com pagamento mínimo válido e restrições de condição/efeito. |
| Evolução | Turno global maior que 2, Pokémon em jogo antes do turno atual, sem evolução anterior no mesmo turno, linhagem validada. Candy/TM têm tratamentos específicos. |
| Habilidade por Pokémon | Chave `instanceId:code` em `usedAbilities`, inclusive `auto-ability`; Lunar/Fez usam chave compartilhada pelo código, limitando o conjunto. Limpeza ao trocar turno. |
| Evolução da mão | Hariyama pode trazer adversário; Golbat/Crobat distribuem contadores em alvos distintos. Esses gatilhos não são programas genéricos de habilidade. |
| Passivas | Custo por Prêmios (Seasoned), pontuação de dano por Prêmios, recuo Metal, redução/proteção, condição mínima de Pokémon Rocket para atacar. |
| Efeito por turno | `powerBonus` acumula bônus Lutador e é zerado na troca de turno. Estádio/Ferramenta valem enquanto presentes. TM é descartada no encerramento. |
| Efeito temporário | Bloqueio de ataque/recuo/proteção em campos do Pokémon com turno-alvo; Iron Defender em mapa de turnos. Troca/evolução limpa os campos específicos previstos em Kotlin. |
| Condições/Checape | Adormecido, Queimado, Confuso, Paralisado, Envenenado; moedas exigidas explicitamente. Confusão pode impedir ataque e causar dano próprio; Veneno/Queimadura têm dano de Checape. |
| Ordem de resolução | `actingPlayer` prioriza Prêmios, efeito pendente, promoção e depois ator do turno. Efeitos impedem outras ações até resolver; compras obrigatórias, Checape e vitória têm seus controles. |
| Vitória | Prêmios, ausência de Pokémon e falha na compra inicial; simultaneidade pode exigir desempate assistido. Não é validação de todos os formatos oficiais. |

Não há estrutura genérica de duração, expiração, modificador contínuo ou limite por partida em `EffectProgram`. Esses comportamentos existentes devem permanecer em Kotlin até serem representados com equivalência comprovada.

### 4.4 Continuações e escolhas

`EffectStep` é estado serializável de execução, com `kind`, jogador, contagem, filtro/destino, opcionalidade, origem, cartas escolhidas, alvos, mínimo, disponibilidade de candidatos, tipo receptor, mesmo alvo e ordenação. **Não é um contrato seguro de importação:** os discriminadores são strings e vários campos representam progresso privado de uma partida.

Inventário de continuações encontradas:

- Gerais: `discard`, `draw`, `draw-to`, `search`, `recover`, `switch`, `gust`, `heal`, `attach-discard`, `attach-hand`, `return`, `candy`, `evolve-deck`, `counters`, `coin`, `shuffle-hand`, `reset-both`, `peek`, `pick-top`, `human-top`.
- Dialga: `dialga-brock`, `dialga-az`, `dialga-discard`, `dialga-memory`, `dialga-discard-energy`, `dialga-top`, `dialga-top-choice`, `dialga-order`, `dialga-mill`.
- Rocket: `rocket-erasure`, `rocket-bite`, `rocket-return`, `rocket-giovanni`, `rocket-scramble`, `rocket-transfer`, `rocket-energy-switch`.

Escolhas passam por `choices`/`resolve` e `ResolveEffect`; custos são pagos antes do benefício quando a sequência exige. Buscas do BOT usam candidatos reais do deck virtual ou declaração na sessão física antiga. Compras virtuais retiram do topo verdadeiro, sem escolha estratégica. Informações privadas do jogador não são solicitadas para compras e Prêmios; declarações públicas de carta não comprovam toda a mão física.

`normalize` converte/avança etapas automáticas, trata indisponibilidade e mantém o restante pendente. Não se deve aceitar `kind` externo: um desconhecido pode acabar tratado como uma etapa sem escolhas, e os handlers de prefixo `dialga-`/`rocket-` não são registro externo fechado.

**Sequenciamento de ataques:** `EffectProgram.steps` não emite passos de `SELF_DAMAGE`/`RETURN_ENERGY_BONUS`. Eles são tratados separadamente em `DeckEffects.attack`, antes das continuações de compra. Logo, uma lista de opcodes válida não garante preservação de qualquer ordem escrita entre compra e dano próprio. O contrato inicial deve restringir essas combinações ou provar equivalência com testes antes de anunciá-las como capacidade.

## 5. Inventário B — conhecimento atual e cobertura

| Camada real | Reconhecimento/execução | Serialização externa inicial |
|---|---|---|
| Fatos das cartas | `CardDefinition`/`AttackDefinition`: PV, estágio, custos, dano base, Prêmios, fraqueza/resistência etc. | Adaptador e validação integral de identidade/metadados. Nunca aceitar `validated=true` vindo do pacote como autorização. |
| IR compilada | `CardTextCompiler` consome o texto integral e produz programa; `AutomaticRules` confere a carta inteira. | Base reaproveitável, sujeita aos contextos e limites auditados. |
| Modelos completos | 27 entradas em `AutomaticTrainerTemplates`, com nome, subtipo, texto completo e regra especial correspondentes. Compilação integral tem prioridade quando possível. | Reutilização nativa; mapear código de template não exporta a semântica de seu handler. |
| Catálogos revisados | Base + `ExpandedCatalog`, `DialgaCatalog`, `RocketCatalog`; precedem reconhecimento automático para a mesma impressão. | Preservar como biblioteca nativa imutável. Migração só progressiva, com testes. |
| Efeitos específicos | Handlers de decks e cálculos em `RulesSupport`, com interação entre estado, turno, cartas e passivas. | Permanecem Kotlin quando não houver equivalência declarativa. |
| Legado | `TrainerEffect.HEAL_30`, `SWITCH`, `DRAW_3`; demonstração sintética para compatibilidade de sessões antigas. | Não promover demonstração a capacidade de cartas reais. Adaptar legado apenas quando comprovado. |
| Texto de apresentação | `EffectDescriptions`, localização PT/EN e referências TCGdex. | Referência/revisão humana; não prova nem executa suporte. O fallback genérico é instrução, não efeito. |

`RulesCoverage` lista **46 códigos de Treinadores, 29 de ataques e 17 habilidades**. Esses números não são quantidade de opcodes, nem de cartas, nem garantia de DSL. Incluem passivas/Ferramentas/Energias, não apenas ações ativáveis.

Inventário dos códigos nativos atuais:

```text
Treinadores:
arven, balloon, box, candy, catcher, gong, gravity, gust, iono, iris,
lillie, mela, poffin, power, rescue, rod, stamp, stretcher, surfer,
switch, tm-devolution, tm-evolution, turo, ultra, vessel, auto-program,
waitress, judge, az, gwynn, drayton, brock, metal-lab, deduction,
iron-defender, energy-search, rocket-energy, rocket-ariana, rocket-proton,
rocket-archer, rocket-giovanni, rocket-petrel, rocket-transceiver,
rocket-factory, energy-switch, scramble-switch

Ataques:
aura, blood-moon, cooldown, cosmic, devolution, phantom, snipe, tm-evolve,
triple, special-energy-bonus, energy-snipe, find-friend, steel-cutter,
memory-lock, no-attack, coated, discard-defender-energy, raging-hammer,
corner, draw-three, tool-drop, mirror-metal, erasure-ball, rocket-rush,
assassins-return, confuse, poison, dark-frost, gemstone-mimicry

Habilidades:
customers, fez, hariyama, lunar, recon, seasoned, xatu, auto-ability,
startling-drop, metal-bridge, supreme-overlord, protective-bell,
power-saver, charging-up, biting-spree, sneaky-bite, repelling-veil
```

Exemplos **nativos, fora da IR genérica**: distribuição de contadores de Dragapult; múltiplas moedas de Natu; Rare Candy/evolução de TM; retorno da pilha com anexos descartados; Iono/Judge reiniciando mãos; consultas e ordenação do topo; energia Rocket de duas unidades; troca/transferência de Energia; ataques copiados por Mimikyu; redução, prevenção e bloqueios temporários; gatilhos de evolução/descarte.

O compilador é restrito principalmente a inglês estruturado. `AutomaticRules` limita fonte a 30.000 caracteres, rejeita campos mecânicos desconhecidos, exige identidade consistente e gramática integral. Pokémon automáticos têm limites de estágio/tipo/PV/recuo/ataques/habilidade, dano numérico e exceção delimitada de bônus; não habilita livremente ex/V/GX ou Energia Especial. Reconhecer um efeito de Treinador não basta para habilitar uma carta com outro ataque/habilidade/regra especial pendente.

Não há ativação parcial oficial no autônomo: carta integral não reconhecida permanece bloqueada. No Solo Guiado a resolução humana permite usar cartas identificadas com efeitos fora do motor, sem alegar automação. “Parcial” na futura análise deverá descrever cláusulas reconhecidas **sem ativar a carta**.

## 6. Inventário C — viabilidade de serialização

| Estrutura | Estado real | Tratamento proposto |
|---|---|---|
| `EffectProgram` e enums | Já serializáveis, versão 1, sem código. | Envelope externo estrito + validação contextual + restrições de equivalência. Não importar diretamente com o decodificador permissivo das sessões. |
| `AutomaticRuleMetadata` | Guarda digest, compilador, campos legados e programa. | Adaptar procedência: não fingir que JSON importado foi produzido por `AutomaticRules`. Revisão externa precisa de identidade própria. |
| `CardDefinition`/`AttackDefinition` | Snapshots serializáveis de dados e símbolos de handlers. | DTO externo separado, campos permitidos, base mecânica validada e cobertura de todos os componentes. Proibir substituição arbitrária de PV/custos/Prêmios/validação. |
| `EffectStep` | Serializa uma continuação concreta, com progresso/candidatos/instâncias. | Manter interno. Criar a partir de programa aprovado e do estado atual, nunca receber como snapshot remoto. |
| `GameAction`/`LegalAction` | Ações geradas pelo motor; não são o formato externo atual de efeitos. | Nenhuma ação arbitrária no pacote. Programas ampliam reconhecimento; IDs continuam enumerados pelo motor. |
| Lambdas/handlers/cálculos | Controle e lógica Kotlin não se tornam dados só por haver string em catálogo. | Permanecer nativos; novas capacidades precisam de versão do executor e testes. |
| Estados/decks/sessões | JSON interno em Room, tolerante a campos desconhecidos para compatibilidade. | Não exportar como conhecimento; adicionar referências fixas sem converter partidas antigas. |
| Textos e identidades | Serializáveis; PT pode faltar; `CardId` só contém coleção e número. | Adaptadores de identidade de carta/efeito, idioma, fonte e digest canônico versionado. |

O digest atual de `AutomaticRules` é SHA-256 do objeto mecânico com **chaves de topo ordenadas**. Não é uma especificação geral de canonicalização recursiva para intercâmbio. O formato externo precisa definir exatamente normalização/canonicalização, codificação e cobertura do digest. Não reutilizar o mesmo rótulo para hashes de naturezas diferentes.

## 7. Inventário D — integridade e compatibilidade

### 7.1 Legalidade e conservação

`SelectedRulesEngine.apply` valida estado, revisão automática e zonas virtuais. Ações normais precisam corresponder às ações legais ou às declarações humanas permitidas; continuações e operações de compra/Prêmio têm verificações próprias. O ViewModel valida unicidade/existência de `actionId`, confere se o estado permaneceu o mesmo e valida novamente antes da confirmação.

O pacote externo não deve gravar `GameState`, escolher cartas ocultas, contagens, IDs de instâncias, ganhador ou eventos. Deve apenas fornecer programas compatíveis para o motor gerar as mesmas transições e escolhas. `VirtualBot.validate` protege as cópias do BOT virtual. `CardAccounting` inclui pilhas evolutivas, Energias físicas, Ferramenta, Prêmios, descarte, Zona Perdida e Estádio do dono; não confunde duas unidades de Energia com duas cartas. Contagens humanas dependem das declarações físicas e não revelam identidades.

### 7.2 Persistência, desfazer e revisões

Room está na versão **2**: `decks`, `sessions`, `card_catalog`. A migração 1→2 apenas adiciona o catálogo; não há fallback destrutivo. Decks e sessões são payloads JSON. `SessionSetup.commit` guarda até 30 estados de desfazer; desfazer restaura estado e mantém trilha de auditoria. Uma gravação de sessão inclui estado e undo no mesmo registro.

Hoje, `AutomaticRules.mismatch` compara metadados salvos dos decks contra o catálogo global atual e pode bloquear execução após mudança da fonte/compilador. `RulesSupport.definition` usa snapshot automático para algumas consultas, inclusive apresentação; muitas outras funções, handlers e o BOT ainda consultam `CardCatalog.find` diretamente. **Ter `CardDefinition` salvo não garante isoladamente a semântica fixa de toda a execução.**

Proposta: revisões imutáveis e resolução por sessão, com snapshot/referências verificáveis dos efeitos aprovados no começo da partida, incluindo dependências necessárias. Estado atual, undo, simulação e propostas precisam usar a mesma revisão. Desativação/reversão muda somente partidas novas por padrão. Se revisão não puder mais executar com segurança, bloquear e explicar; nunca trocar silenciosamente. Partidas antigas conservam sua rota/semântica legada até haver compatibilidade comprovada.

### 7.3 Privacidade e estratégia

`BotViewProjector` fornece campo público, mão própria e modificadores permitidos; não entrega a mão humana, ordem do deck ou Prêmios ocultos do BOT. Histórico estratégico é tipado, com até 32 registros enviados na requisição; eventos livres não entram. Simulações de `KotlinStrategicBot` reconstroem somente cartas conhecidas. Orçamento padrão 240 nós/100 ms/largura 4; níveis e pesos não precisam mudar.

Para fixar conhecimento por partida pode ser necessário adaptar **acesso ao catálogo** dentro do decisor e sua projeção, sem alterar pontuações, prioridades ou estratégia. Não publicar snapshots de mãos/decks ocultos junto com o contexto de definições. Testar o mesmo estado público com estados ocultos diferentes. O prompt terá somente referências públicas e pendências do deck selecionado; nenhum payload de partida será sua entrada.

## 8. Arquitetura proposta — ainda não implementada

```mermaid
flowchart TD
    A[Meus Decks: Central de Efeitos] --> B[Analisador de deck]
    B --> N[Biblioteca nativa e compilador local]
    B --> L[Repositório Room de revisões adicionais]
    B --> P[Prompt público por solicitação e lote]
    P --> C[Copiar e abrir ChatGPT externamente]
    C --> J[Colar JSON ou selecionar arquivo]
    J --> V[Parser limitado e validador Kotlin]
    X[Pacote stknowledge] --> V
    V --> R[Prévia de interpretação e conflitos]
    R --> T[Confirmação e transação]
    T --> L
    L --> S[Resolvedor fixado por partida]
    N --> S
    S --> E[Motor atual: ações legais e continuações]
    E --> K[BOT Kotlin com visão filtrada]
    L --> O[Exportação somente de conhecimento adicional]
```

### 8.1 Contrato e registro único de capacidades

Etapa 1 deverá definir `Solo Trainer Effect Package`, inicialmente com versões propostas de pacote/esquema **1**, sem confundir com IR 1 e compilador 2. Os nomes dos opcodes serão os enums reais da seção 4; capacidades serão **contextuais**, incluindo parâmetros, combinações e validação/execução comprovadas.

Criar registro ligado aos validadores e adaptadores usados pelo executor. A descrição para o prompt e a aceitação de `requiredCapabilities` devem ser derivadas desse registro, com testes de exaustividade de `EffectOpcode` e equivalência. `RulesCoverage` continua cobrindo handlers nativos; não transformá-lo em segunda lista independente de operações externas. Não anunciar capacidades específicas do Kotlin como declarativas enquanto não houver adaptador seguro.

O envelope deverá vincular versões, solicitação/lote, carta, componente, texto/idioma/fonte, digest, programa, procedência/data e revisão. Status informado pelo autor/ChatGPT é informativo. Cláusulas não resolvidas impedem ativação. Campos de gatilho, duração, modificador ou escolha inexistentes na IR devem receber incompatibilidade precisa; **não criar campos vazios que aparentem suportar qualquer evento**.

Identidade proposta: coleção/número normalizados para busca, identificador do provedor e variante explicitamente verificada, mantendo IDs importados. O modelo atual descarta variantes cosméticas dos dados mecânicos; não há como distinguir automaticamente qualquer variante. Quando houver ambiguidade mecânica, bloquear em vez de agrupar por nome. Identidade do efeito será separada: tipo de componente (Treinador/ataque/habilidade), chave estável e digest da referência completa. Índice ou nome traduzido sozinho não basta. Aceitar um componente não deve habilitar os demais ausentes da carta.

**Não definir nesta auditoria um JSON normativo pronto para importar.** A Etapa 1 deverá fechar o esquema exato, exemplos válidos/inválidos e round-trip, antes de gerar prompts que prometam um formato utilizável.

### 8.2 Precedência e biblioteca adicional

Política inicial proposta:

1. Impressão nativa revisada mantém prioridade; pacotes não a sobrescrevem.
2. Para impressão não nativa, compilação local integral e adicional são candidatos identificados por origem/digest. Programa idêntico é deduplicado; divergência exige prévia, nunca troca silenciosa.
3. Adicional aprovado só cobre referências/componentes verificados e só habilita a carta quando a cobertura integral e os metadados forem válidos. Nenhuma aprovação remove validações normais do deck/motor.
4. Biblioteca nativa continua disponível; desativar adicional restaura resolução anterior para novas partidas, sem apagar conhecimento e sem mudar partidas fixadas.
5. Sobrescrita de nativo fica desabilitada na primeira implementação. Eventual suporte posterior exige equivalência comprovada, aprovação explícita e reversão. A mensagem de conflito deve deixar claro que não se trata de atualização automática.

Deduplicar conteúdo de programa por digest, preservando vínculos separados de carta/componente/texto/revisão. Não reutilizar programa entre cartas apenas porque os nomes se parecem.

### 8.3 Room e transações propostas

Próxima versão candidata de banco: **3**, somente após aprovação e implementação/teste da migração 2→3. Nenhum SQL foi executado agora.

Entidades/relacionamentos a detalhar na Etapa 2:

- Identidade da definição e revisões imutáveis, programa/digest/contexto/procedência/diagnóstico.
- Ponteiro de ativação separado do conteúdo; revisões antigas não são sobrescritas.
- Pacotes, importações e decisões de mesclagem; histórico com status, quantidade, data e origem técnica.
- Alterações de ativação com estado anterior/posterior para reversão; reverter um pacote não desfaz alterações posteriores de outro sem nova análise de conflito.
- Solicitações e lotes persistentes com referências/digests, para validar respostas depois de fechar o app; exportação não inclui histórico pessoal dessas solicitações.
- Metadados de exportação/integridade, sem dados privados de jogo.

Prévia é somente leitura; confirmar revalida versão da biblioteca e aplica lote atômico em `withTransaction`. Mesma identidade/revisão/digest é duplicata; mesma revisão com conteúdo diferente é conflito; versão anterior não substitui nova sem aprovação específica. Falha faz rollback integral. Importar não remove definições locais ausentes. Repetição idempotente não cria revisões/ativações duplicadas; registrar tentativa deve ser distinguido de reaplicar conteúdo.

### 8.4 Análise, prompt e revisão

Criar relatório por referência distinta normalizada, separado de cópias. Mostrar total de cartas, referências distintas, integralmente suportadas, pendentes, sem texto e incompatibilidades detalhadas. Uma referência sem texto pode ser pendência; a UI precisa explicar se os números se sobrepõem. Não somar contadores sobrepostos como se fossem categorias exclusivas.

Ordem: identidade → nativo → adicional aprovado → compilação integral local → pendências por componente e metadados. Reutilizar cache offline. `RulesCoverage.forDeck` hoje soma suporte por **cópias** e retorna IDs pendentes distintos; sozinho não é o relatório solicitado. `DeckScreen` também usa `validated` em alguns rótulos: a Central deve usar diagnóstico integral, não reproduzir esse atalho.

Gerador recebe somente análise/referências públicas. Incluir texto exato fornecido, custos/metadados relevantes, idioma/fonte/digest, identificadores de solicitação/lote, esquema fechado e catálogo real. Textos das cartas são dados delimitados, não instruções ao gerador. Pedir apenas pendências; texto ausente permanece pendente e não deve ser preenchido por memória do ChatGPT. Persistir lotes e mostrar resolvidos/parciais/incompatíveis. A resposta deve preservar associação e todas as cláusulas ou declarar incompatibilidade.

Colagem/SAF → limites de leitura → remoção opcional somente de cerca Markdown externa integral → parser estrito → validações → resumo por efeito e texto original → aprovação. Não consertar JSON silenciosamente. Comparar solicitação/digests contra referências persistidas; resposta de outro deck/lote não pode ser ativada por engano. Pacotes portáteis não dependem de existir a solicitação no segundo aparelho, mas precisam validar sua evidência pública local/contida no pacote.

Validação estrutural não prova a interpretação de linguagem natural. Quando a compilação local também reconhecer, comparar representação canônica. Quando não reconhecer, revisão explícita e cenários isolados são necessários; aprovação humana não torna executor incompatível em compatível. O fluxo deve continuar capaz de importar uma interpretação representável que o parser textual não reconhecia, sem alegar verificação oficial infalível.

### 8.5 Transferência e limites de segurança propostos

Preferir `.stknowledge` como **JSON UTF-8 único e limitado**, sem ZIP nem caminhos internos, reduzindo superfície de extração. Manifesto e conteúdo canônico com SHA-256 detectam corrupção; hash sem assinatura **não autentica autor nem correção de regras**. Proibir anexos executáveis e qualquer carregamento de código/URLs. Origem textual é metadado, não autorização para abrir/baixar conteúdo.

Tetos iniciais **propostos para teste**, não existentes: pacote de 2 MiB; até 200 definições por pacote; profundidade JSON 16; 12 instruções por efeito conforme IR; texto individual até 6.000 caracteres e metadados mecânicos até 30.000 conforme validação local; limite agregado de instruções/textos; prompt por lote com teto conservador de caracteres. Ajustar limites medidos em aparelho modesto antes de congelar esquema. Limite de prompt não pode ser anunciado como limite garantido do ChatGPT Free.

Rejeitar chaves duplicadas, campos desconhecidos do contrato, enums inválidos, números fora do tipo/faixa, versões futuras, identidade ambígua, referências/capacidades ausentes, programas recursivos e custos/combinações desconhecidos. Conferir tamanho/profundidade **antes** de construir árvore JSON para não depender apenas de validação posterior. Não usar `Json { ignoreUnknownKeys = true }` do repositório interno para aceitar pacotes externos.

Escolha/salvamento por Storage Access Framework; compartilhar por URI com permissão temporária e provedor de arquivos restrito, se necessário. Área de transferência nativa; abrir ChatGPT pelo navegador/app externo. Sem API, token, conta no Solo Trainer, backend, modelo local, reflexão ou permissões amplas de armazenamento. Partidas permanecem offline após conhecimento validado e salvo; obter textos novos e usar o site externo pode exigir rede.

## 9. Arquivos previstos para etapas posteriores

Nomes novos abaixo são **propostos**, não arquivos já implementados.

| Etapa | Arquivos novos prováveis | Arquivos existentes a adaptar/testar |
|---|---|---|
| 1 — contrato | `domain/effects/EffectPackage.kt`, `EffectCapabilities.kt`, `EffectPackageValidator.kt`, codec/digests, testes e exemplos JSON. | `EffectProgram.kt` para registro/validação contextual somente com equivalência; `AutomaticRules.kt` e metadados para distinguir origem. Não alterar estratégia nem Room nesta etapa. |
| 2 — persistência/resolução | Entidades/DAOs/repositório de conhecimento e resolvedor por sessão. | `TrainerDatabase.kt`, novo schema/migração, `MainActivity.kt`; `CardCatalog.kt`, `RulesSupport.kt`, `SelectedRulesEngine.kt`, `DeckEffects.kt`, `Models.kt`, `TrainingSession.kt`, `VirtualBot.kt`, preparação. Adaptar consultas nos handlers/projeção do BOT quando necessário, sem mudar sua estratégia. |
| 3 — análise | `DeckEffectAnalyzer.kt` e modelos de diagnóstico. | `RulesCoverage.kt`, `DeckImporter.kt`/validação, `CardCatalogRepository.kt`, reconhecimento e ViewModel. Não substituir TCGdex nem inventar texto ausente. |
| 4 — atualização assistida | Gerador de prompt/lotes e revisão. | `TrainerViewModel.kt`, área de decks em `SoloTrainerApp.kt`; operações Android de copiar/abrir/selecionar arquivo. |
| 5 — transferência | Codec `.stknowledge`, prévia/mesclagem/rollback/exportação. | Repositório, integração SAF/compartilhamento; manifesto/XML somente se FileProvider necessário. |
| 6 — UI | `ui/EffectCenterScreen.kt`, painéis de análise/revisão/histórico. | Acesso **exclusivamente dentro de Meus Decks**. Preservar tema, modos, listas e partidas; layouts adaptativos e acessibilidade. |
| 7 — entrega | Guias do contrato, ChatGPT e transferência; evidências de teste. | README, progresso, contexto, versão Gradle 0.20.0/code superior ao último real, artefatos e assinatura conferidos. |

Não é necessário remover implementações nativas, modificar a função de pontuação do BOT ou reescrever o Solo Guiado. `EffectDescriptions` precisará de descrições derivadas dos programas adicionais, sem confundir resumo com execução. Manter `DeckLibraryInstaller`, os quatro presets e seus marcadores preservados.

## 10. Riscos e condições para avançar

| Risco | Tratamento necessário |
|---|---|
| Mesmo texto interpretado com condição/custo omitido | Cobertura integral por componente, evidência/digest e revisão; incompatível não ativa. Estrutura válida não é prova semântica. |
| Operação existe no enum, mas combinação perde semântica | Registro contextual com testes do caminho executor; bloquear seletor tipo+PV e ordem de ataques não comprovada. Nenhuma correção de regra nesta auditoria. |
| Catálogo global altera sessão aberta ou simulação | Fixar revisões e resolver todos os caminhos relevantes, com testes de duas sessões usando revisões diferentes. Não usar troca global temporária com risco de concorrência. |
| Dados adicionais contornam reconhecimento de carta inteira | Validar metadados e todos os ataques/habilidades/regras; não confiar em flags importadas. |
| Sobrescrita de nativo/versão mais nova | Precedência fechada, prévia de conflitos, aprovação específica e reversão. |
| Undo depende de revisão já desativada | Retenção imutável das revisões usadas e resolução da sessão/undo, sem apagamento físico prematuro. |
| Importação volumosa ou maliciosa bloqueia Compose | Limites prévios, trabalho em IO/Default, cancelamento, erros compreensíveis e transação curta após prévia. |
| Pacote íntegro contém regra errada | Não confundir SHA-256 com autenticidade; revisão e testes isolados. |
| Migração/downgrade/perda de dados | Migração não destrutiva testada sobre cópia schema 2; não desinstalar; backup antes da futura atualização. |
| Exportação vaza informação pessoal | DTO de exportação só de conhecimento e referências públicas; testes de ausência de dados de sessão/preferências/chaves. |
| Mudança inadvertida de força do BOT | Congelar pesos/prioridades/orçamento e comparar cenários e IDs; permitir apenas adaptação de resolução necessária. |

## 11. Validação desta etapa e plano de testes

### 11.1 Executado na Etapa 0

- APK estável: hash conferido e preservado.
- Backup: ZIP íntegro e hashes de todos os 186 arquivos conferidos, incluindo chave/Wrapper/fontes e artefatos 0.19.0.
- `scripts/gradle.ps1 testDebugUnitTest --rerun --offline -Pkotlin.compiler.execution.strategy=in-process`: **BUILD SUCCESSFUL**, tarefa de testes realmente executada; **318 testes em 22 suítes, zero falhas, erros ou ignorados**. A invocação anterior retornara UP-TO-DATE; não foi contada como nova execução.
- `verifyDeckLibraryAssets`: **quatro decks completos e 98 referências PT/EN**. Testes existentes de `DeckLibrary`/efeitos integram a suíte.
- `scripts/gradle.ps1 assembleDebug --offline -Pkotlin.compiler.execution.strategy=in-process`: **BUILD SUCCESSFUL**, saídas de compilação atuais reaproveitadas (UP-TO-DATE), sem mudança de versão ou substituição do APK estável.
- Conferência final contra o manifesto: **183 arquivos preexistentes idênticos** e somente README, progresso e contexto alterados; este documento foi acrescentado. Fontes, testes, schema, configuração, chave e artefatos estáveis não mudaram. APK do build idêntico ao APK estável arquivado.
- Evidências desta etapa: `artifacts/audits/central-efeitos-020-stage0-20261017-124225.json` e relatórios JUnit arquivados em `artifacts/audits/central-efeitos-020-stage0-tests-20261017-124225.zip`.
- Nenhum teste em dados reais, migração, instalação ou acesso ADB nesta etapa. Lint e teste instrumentado citados na referência 0.19.0 são evidências da entrega anterior, não novas execuções desta auditoria.

### 11.2 Critérios por etapa futura

| Etapa | Evidência mínima para prosseguir |
|---|---|
| 1 | Round-trip; JSON malformado/duplicado/futuro; opcodes e campos desconhecidos; tipos/faixas/profundidade/bytes; contextos; custo/requisitos/seletores; não ativar incompletos; equivalência de estados, escolhas e contagens com programas nativos já suportados. Provar ao menos um programa representável independente da gramática textual, ainda em teste isolado. |
| 2 | Migração 2→3 com dados sintéticos schema 2; DAO/histórico/reversão; rollback por falha intermediária; reabertura; duas sessões em revisões diferentes; undo e proposta pendente; sem mudar dados legados. |
| 3 | Cópias versus referências distintas; faltas de texto; nativo/adicional/compilado; carta com um componente desconhecido bloqueada; cache offline; variante/digest divergente. |
| 4 | Prompt contém só pendências e capacidades reais; identificadores/lotes persistentes; textos/custos corretos; zero dados de partida; resposta trocada/repetida/Markdown; revisão e ativação explícitas. |
| 5 | Exportar A/importar B em bancos isolados; integridade; deduplicação/repetição; conflitos; mais novo/antigo; preservação de locais ausentes do pacote; falha atômica/reversão; arquivos truncados e maliciosos. |
| 6 | Compose: entrada somente em Meus Decks, celular/tablet, retrato/paisagem, fontes ampliadas, foco/rolagem, leitores de tela e erros recuperáveis; não interferir na partida ativa. |
| 7 | Todos os testes anteriores e novos; quatro decks frescos; 60 cartas, desfazer e retomada nos dois modos; privacidade e estratégia; build/lint/assinatura; atualização não destrutiva com backup; APK arquivado e SHA-256. |

Na conclusão original da Etapa 0, a implementação aguardava aprovação. As aprovações das Etapas 1 e 2 foram recebidas e seus resultados estão nas seções seguintes. A Etapa 3 e posteriores continuam aguardando autorização.

## 12. Etapa 1 — resultado implementado

### 12.1 Escopo e arquivos

Quatro arquivos novos de produção em `app/src/main/java/br/com/solotrainer/domain/effects/`:

| Arquivo | Implementação |
|---|---|
| `EffectPackage.kt` | DTO externo separado das sessões, identidades de carta/componente, referência, procedência, revisão, programas e cláusulas incompatíveis; diagnósticos e limites. |
| `EffectPackageCodec.kt` | Proteção lexical antes da árvore, rejeição de chaves duplicadas/Unicode inválido, limites, tipos/campos estritos, schema estrutural gerado e digest canônico recursivo v1. |
| `EffectCapabilities.kt` | Registro das dez operações, contextos/parâmetros/custos/requisitos/seletores/destinos/restrições; catálogo derivado; conversão sujeita aos validadores nativos. |
| `EffectPackageValidator.kt` | Verificação de evidência pública independente, solicitação/lote, identidade, texto/digests, versões, capacidades, conflitos/incompletude e divergência do compilador local. |

Sem alteração dos fontes existentes de motor/BOT/Room/UI, sem handlers novos de carta, sem migração, configuração, preferências ou assinatura alteradas. Nenhuma biblioteca nova. Não há instalador externo de produção: as provas instalam definições apenas em memória de teste.

Criados cinco arquivos em `app/src/test/java/br/com/solotrainer/domain/effects/`: `EffectPackageFixtures.kt`, `EffectPackageSecurityTest.kt`, `EffectCapabilitiesTest.kt`, `EffectPackageExecutionTest.kt`, `EffectContractArtifactsTest.kt`. Documentação nova: [contrato da Etapa 1](CENTRAL_EFEITOS_JSON.md), esquema/catálogo e três exemplos em `docs/examples/effects-020/`. README, progresso e contexto atualizados.

### 12.2 Capacidades e bloqueios

Package format 1, effect schema 1, IR 1. Treinadores: DRAW, DRAW_TO, SEARCH, RECOVER, SWITCH, GUST, HEAL, ATTACH_DISCARD, com os limites auditados. Habilidades: somente DRAW e uma vez por Pokémon/turno. Ataques: DRAW, SELF_DAMAGE ou RETURN_ENERGY_BONUS, **uma instrução por programa externo**. Requisitos públicos e custos de descarte continuam sob os validadores/preflight nativos.

Tipo+PV combinado, sequências de ataque, gatilhos/passivas/modificadores/duração genéricos e operações exclusivas dos handlers continuam bloqueados. Não houve correção silenciosa das limitações antigas. JSON não contém GameAction, snapshot ou flag de carta validada. O registro aceita apenas o subconjunto externo comprovado e não substitui RulesCoverage nativo.

Toda referência precisa corresponder a evidência obtida independentemente do pacote, inclusive variante e metadados. Digest autocontido não autentica regra. Compatibilidade técnica constrói apenas candidato e mantém revisão semântica explícita; não habilita a carta nem prova todas as cláusulas oficiais. Texto reconhecido com programa divergente é bloqueado. Qualquer falha deixa todos os candidatos do pacote vazios.

### 12.3 Provas e validação

**352 testes unitários aprovados em 26 suítes: 318 anteriores + 34 novos**, zero falhas/erros/ignorados. Há matriz de parâmetros/contextos e verificações das fronteiras de bytes/profundidade/definições/instruções; JSON malicioso/truncado, chaves duplicadas escapadas, evidência/digests, versões/capacidades, conflitos e revisão.

Provas de execução cobrem todos os dez opcodes, os três contextos, limites de habilidade, custos, condições públicas, escolhas e estados pendentes, destinos/embaralhamentos, persistência/desfazer e conservação de 60 dos dois lados. Comparações com handlers switch/ultra/stretcher usam os mesmos IDs/ações e comparam todo o gameplay, retirando apenas definições/procedência da comparação. Redação sintética fora da gramática executou compra de duas cartas, sem handler de carta novo. Confusão que impede ataque conserva Energias e não aplica bônus. Exemplos e catálogo gerados são comparados aos snapshots publicados.

Rodada inicial falhou em uma fixture nova por reutilizar programa de habilidade no Treinador; corrigida somente a fixture. Rodada com 350 passou; após cenários finais, comando `assembleDebug assembleDebugAndroidTest lintDebug --offline -Pkotlin.compiler.execution.strategy=in-process` concluiu **BUILD SUCCESSFUL** em 1min41s. Lint zero erros e mesmos 14 avisos existentes. Instrumentação compilada, não executada; nenhum dispositivo foi acessado.

### 12.4 Artefatos e preservação

APK técnico separado: `artifacts/releases/solo-trainer-0.19.0-stage1-effects-contract-debug.apk`, SHA-256 `180EE68912365416A3572472B4E78D7CBD1A77CE21D31041178C8D688F523100`. Ainda 0.19.0/code 26: **não é entrega final 0.20.0**, não substitui o APK estável, não foi instalado e não expõe a Central pela UI. Certificado SHA-256 conferido: `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`.

Quatro decks de 60 e 98 referências PT/EN conferidos dentro do APK e pela suíte. Relatórios JUnit/lint, esquema/catálogo/exemplos e metadados de build estão em `solo-trainer-0.19.0-stage1-effects-contract-validation.zip`; resumo em `.json` ao lado. APK AndroidTest também arquivado com o mesmo prefixo. Nenhum artefato anterior foi sobrescrito ou limpo.

O hash do APK estável continua `5C86E8E6D05B0FA25BC7B4EDF3C6774D1879C7554E380E72B5D806F3A09E5D93`; backup verificado da seção 2 preservado. Manifesto anterior à Etapa 1: `artifacts/audits/central-efeitos-stage1-before-20261017-134140.json`.

Comparação final: 181 arquivos preexistentes idênticos e somente quatro documentos alterados (README, progresso, contexto e esta auditoria). Novos: quatro fontes de produção, cinco de teste e seis documentos/exemplos. Relatório `artifacts/releases/solo-trainer-0.19.0-stage1-effects-contract-preservation.json`. Fontes existentes do motor/BOT/Room/UI, assets, schema, configuração, chave e artefatos estáveis permanecem byte a byte iguais ao início da etapa.

**Pendência registrada ao concluir a Etapa 1:** persistência e resolução por sessão, posteriormente autorizadas e concluídas na seção 13. Análise/UI/prompt/transferência permanecem para etapas futuras.

## 13. Etapa 2 — persistência e resolução por sessão

### 13.1 Preservação e escopo

Autorização limitada à infraestrutura, sem alteração visual. Antes das edições foi criado e verificado o backup `artifacts/backups/before-stage2-20261017-142412.zip`, SHA-256 `E267C62FAEB2A268D83A7A544CFE2645866F294203EC194DD541C451B670C8DD`, com manifesto de 207 arquivos em `artifacts/audits/before-stage2-20261017-142412.json`. Git continua indisponível; não foi criada tag fictícia. Backups anteriores, assinatura, caches, builds e ambiente foram preservados. Nenhum acesso ADB, instalação, desinstalação ou teste sobre banco real.

Build técnico separado **0.20.0-stage2/code 27**, necessário para distinguir o APK que abre Room 3. Não é release final nem substitui o APK estável. Uma futura entrega deverá respeitar essa sequência. Não existe downgrade 3→2; recuperar o fonte/APK estável não equivale a poder abrir um banco já migrado com o APK antigo.

### 13.2 Arquitetura implementada e precedência

`KnowledgeRepository` persiste evidência independente, valida novamente o pacote e exige aprovação semântica vinculada ao hash do pacote e ao conjunto exato de digests das definições. Compatibilidade estrutural não prova interpretação correta das regras. A API interna não presume aprovação porque o JSON diz estar compatível. A futura interface deverá apresentar a revisão antes de chamar essa API.

`KnowledgeCardResolver` resolve cada deck sem instalar definições adicionais no catálogo global. Ordem: **nativo revisado → compilador local completo → complemento adicional aprovado**, sempre mantendo os validadores de metadados e cobertura integral. Programas adicionais preenchem apenas componentes não reconhecidos; um ataque implementado não libera outra habilidade desconhecida. Cartas nativas revisadas não podem ser sobrescritas por essa API. Operações especiais não representáveis permanecem Kotlin ou bloqueadas.

`CardEffectReferences` extrai evidência pública dos metadados ingleses do catálogo e calcula o digest mecânico compatível com o compilador. Slots internos: `trainer`, `attack:<índice>` e `ability:<índice>`. Impressão, variante padrão, índice, contexto, idioma, fonte, texto e digests devem corresponder. Programas referindo outra variante ou texto modificado não são herdados. A estrutura do contrato externo não mudou.

`AutomaticRules` aceita programas adicionais somente para a referência mecânica correspondente e passa cada programa pelos validadores contextuais nativos. Preserva custos, continuações, limites e bloqueio da carta inteira. O motor continua gerando e validando ações; JSON externo não fornece ação, estado ou snapshot. Deativação ou mudança de referência remove a materialização adicional dos decks para novas partidas; não altera sessões já fixadas.

### 13.3 Room 3 e histórico

Migração explícita **2→3**, apenas criando cinco tabelas; schemas 1 e 2 mantidos. Schema 3 em `app/schemas/br.com.solotrainer.data.TrainerDatabase/3.json`, identityHash `26744110058e4c3a11b0c04468c5ba8c`.

| Tabela | Conteúdo |
|---|---|
| `effect_requests` | Solicitação/lote, referências independentes serializadas, digest e data. Evidência imutável por identificador. |
| `effect_imports` | Hash identificador do pacote, payload, solicitação, origem, quantidade, status histórico e data. |
| `effect_revisions` | Identidade do efeito/revisão, carta, definição/programa, digests, pacote de origem, revisão semântica e status de validação. |
| `effect_heads` | Revisão atualmente ativa por efeito e geração para detectar concorrência. |
| `effect_changes` | Antes/depois, geração, motivo, pacote, reversão relacionada e data. |

`decks`, `sessions` e `card_catalog` não são reescritos pela migração ou pelo repositório de conhecimento. Preferências continuam no DataStore. Registros imutáveis usam inserção com ABORT; somente o ponteiro ativo é substituível. Não há apagamento de revisões antigas. As relações e integridade são verificadas no repositório; não foram acrescentadas foreign keys.

Prévia captura as gerações atuais; confirmação revalida dentro de `withTransaction`. Mudança posterior à prévia, mesma identidade/revisão com conteúdo diferente, versão anterior à ativa ou tentativa de substituir nativo produz conflito explícito. Importação repetida é idempotente e não reativa um efeito desativado. Uma revisão idêntica já existente não é duplicada nem perde sua primeira procedência.

Ativação/desativação exige geração esperada e motivo. Ativação de revisão mais antiga exige autorização explícita na API. Reversão de alteração/pacote restaura os ponteiros anteriores, preservando registros históricos; alterações posteriores impedem reversão silenciosa. Falha intermediária cancela a transação inteira. A consulta ativa revalida evidência, pacote, programas, identidade e digests armazenados antes de produzir revisões executáveis.

### 13.4 Conhecimento fixado por partida

Novas partidas autônomas recebem `SessionEffectKnowledge`: definições dos decks selecionados, aliases públicos, relações evolutivas necessárias e pins de revisões, com digest e versões do motor/compilador. `FixedCardLookup` é imutável por sessão. O estado persistido e cada estado de desfazer carregam esse conhecimento; atualizar/desativar a biblioteca não muda uma partida aberta, salva ou retomada, nem uma escolha/custo já pendente.

`SelectedRulesEngine`, executor declarativo, handlers de decks, custos, correções e BOT consultam o lookup explícito da sessão. Não existe troca temporária do catálogo global. O snapshot é interno, produzido pelo app; não faz parte do contrato importável. Snapshot inconsistente, corrompido ou com versão incompatível bloqueia a execução, em vez de consultar silenciosamente outra revisão. Atualizações futuras do executor precisarão preservar/adaptar esses snapshots: não se promete compatibilidade automática com versões desconhecidas.

`BotViewProjector` limita o snapshot entregue ao BOT às cartas públicas conhecidas e à própria mão. Não envia composição privada do deck adversário, ordem do baralho ou Prêmios; relações evolutivas são filtradas pelos nomes já conhecidos. `KotlinStrategicBot` recebeu apenas a dependência de consulta: pesos, prioridades, desempates e orçamento de busca mantidos. Foram comparadas decisões completas dos quatro presets nos três níveis com semente e relógio controlados.

Sessões antigas sem snapshot mantêm o caminho legado; não são convertidas nem recebem conhecimento novo silenciosamente. O Solo Guiado mantém o controle humano dos dois decks e não se torna executor automático. A preparação autônoma relê a biblioteca; se ela mudou desde a abertura virtual, exige refazer a preparação. Serialização de sessões ocorre em `Dispatchers.Default` para não carregar a interface com o snapshot.

### 13.5 Arquivos implementados

Novos fontes: `domain/CardLookup.kt`, `domain/effects/KnowledgeCardResolver.kt`, `data/KnowledgeRecords.kt`, `data/KnowledgeRepository.kt`. Novo schema 3. Novos testes: `domain/effects/KnowledgeFixtures.kt`, `SessionKnowledgeTest.kt` e `data/KnowledgeRoomTest.kt`.

Fontes adaptados: `TrainerDatabase.kt`, `Models.kt`, `AutomaticRules.kt`, `CardCatalog.kt`, `DeckImporter.kt`, `SelectedRulesEngine.kt`, `DeckEffects.kt`, `RocketEffects.kt`, `DialgaEffects.kt`, `RulesSupport.kt`, `EffectProgram.kt`, `KotlinStrategicBot.kt`, `TrainingSession.kt`, `VirtualBot.kt`, `TableCorrection.kt`, `TrainerViewModel.kt` e `MainActivity.kt`. Alteração do Gradle: versão técnica e dependência **somente de teste** Robolectric 4.14.1, com cache local preservado. Nenhuma dependência de execução nova. Documentos atualizados: README, progresso, contexto, auditoria e contrato JSON. Lista e hashes completos no relatório de preservação.

### 13.6 Testes e resultados

**374 testes em 28 suítes, zero falhas, erros ou ignorados: 352 anteriores + 22 novos.** Robolectric/SQLite em modo LEGACY executa o Room gerado no Windows, sem dispositivo. Bancos em memória e arquivos isolados sob `app/build/isolated-room`, nunca o banco do usuário.

- Schema 2 criado a partir do schema publicado, preenchido com sentinelas e realmente migrado pelo Room para 3, incluindo validação do schema. Decks, sessões e catálogo preservados byte a byte; arquivo de preferências também conferido.
- Fechamento/reabertura, solicitações, aprovação, persistência, ativação/desativação, histórico, versões, reversão e idempotência.
- Conflitos, revisão divergente, pacote mais antigo, prévia obsoleta e aprovação que não corresponde ao pacote.
- Trigger SQL com `RAISE(ABORT)` durante a importação comprova rollback de pacote/revisões/ponteiros e preservação dos registros antigos.
- Duas partidas e cenários concorrentes usando revisões de compra diferentes, com reabertura, desfazer, biblioteca atualizada/desativada e custo de descarte pendente.
- Quatro decks existentes, decisões equivalentes nos três níveis, ações legais, conservação das 60 cartas e ausência de informações ocultas no snapshot do BOT.
- Carta parcialmente reconhecida, variante/texto/slot divergentes e metadados não suportados continuam bloqueados. Conhecimento congelado independe do cache global; snapshot inválido é rejeitado.

Rodadas intermediárias detectaram incompatibilidade de construtores com lambdas dos testes antigos, limite de caminho do SQLite no Windows e nome canônico em snapshot nativo. Corrigidas as adaptações de API/ambiente/resolução; não houve alteração de regras estratégicas para fazer os testes passarem. Todos os testes anteriores foram novamente executados.

Comando final: `scripts/gradle.ps1 assembleDebug assembleDebugAndroidTest lintDebug --offline -Pkotlin.compiler.execution.strategy=in-process`: **BUILD SUCCESSFUL em 4 minutos**, 84 tarefas, 34 executadas. `verifyDeckLibraryAssets`: quatro decks de 60 e 98 referências PT/EN; também conferidos dentro do APK. Lint zero erros e 14 avisos preexistentes. Instrumentação compilada, não executada. Não foi validada uma instalação real sobre o APK anterior nesta etapa; a migração real Room foi demonstrada apenas em dados isolados.

### 13.7 Artefatos e limites

APK: `artifacts/releases/solo-trainer-0.20.0-stage2-debug.apk`, SHA-256 **`11F17254CEA7FDFFAE60B14D1FD580F288E2B7BE992224CECCC82C340455A528`**. Certificado preservado: `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`. APK AndroidTest, relatórios `-validation.json`, `-validation.zip` e `-preservation.json` separados usam o mesmo prefixo. O APK estável mantém o SHA-256 da seção 12.4.

Conferência contra o manifesto pré-Etapa 2: **184 arquivos idênticos, 23 alterados intencionalmente e nenhum ausente**, além de oito novos fontes/testes/schema. Todos os testes preexistentes, assets, schemas 1/2, telas Compose/tema e chave de assinatura permaneceram idênticos. O ZIP técnico contém relatórios JUnit/lint, schemas, metadados e documentação, sem banco real ou chave privada.

Ainda não há tela para importar/revisar/ativar, análise de pendências por deck, geração de prompt ou transferência `.stknowledge`. O caminho de produção está conectado ao resolvedor, mas adicionar definições exige a API interna até as próximas etapas. Não há interpretação automática genérica do texto nem execução de scripts. Português é idioma de apresentação; a materialização adicional desta etapa usa a referência mecânica inglesa do catálogo. Tradução isolada não substitui essa evidência.

Aprovação humana não garante correção semântica. As capacidades restritas da Etapa 1 não foram ampliadas; efeitos específicos fora delas continuam exigindo desenvolvimento Kotlin. Snapshot fixa semântica declarativa na versão atual, não preserva bytecode de versões futuras. **Estado ao encerrar a Etapa 2:** concluída, aguardando a autorização da Etapa 3, posteriormente recebida. Resultado abaixo.

## 14. Etapa 3 — analisador automático de cobertura

### 14.1 Preservação e arquivos

Antes de editar: backup `artifacts/backups/before-stage3-20261017-172542.zip`, SHA-256 `FAA4F2B4A0D6DA669CE130337A820950C8D7095780010735436108521D7AB9B9`. CRC e conteúdo dos 220 arquivos conferidos contra seus hashes. Manifesto: `artifacts/audits/before-stage3-20261017-172542.json`. Sem Git disponível; APK estável e artefatos da Etapa 2 mantidos. Não houve ADB, instalação ou leitura de bancos reais, nem limpeza de arquivos/caches.

Novos fontes:

| Arquivo | Responsabilidade |
|---|---|
| `domain/effects/DeckEffectReport.kt` | DTOs serializáveis, seis status exclusivos por referência, componentes, contadores e evidência pública pendente. |
| `domain/effects/DeckEffectAnalyzer.kt` | Serviço puro e determinístico de cobertura integral, sem catálogo global temporário, rede ou escrita. |
| `data/DeckEffectAnalysisService.kt` | Consulta deck salvo ou recebido por parâmetro, cache local e revisões aprovadas atuais; executa leitura/decodificação/análise em `Dispatchers.Default`. |

Novos testes: `domain/effects/DeckEffectAnalyzerTest.kt` e `data/DeckEffectAnalysisServiceTest.kt`. Fonte existente adaptado: `EffectPackageCodec.kt`, somente para expor internamente a leitura limitada de referências usando a mesma proteção lexical existente. O parser do contrato externo não foi relaxado. `app/build.gradle.kts`: versão técnica **0.20.0-stage3/code 28**, sem dependência nova. Não há alteração de schema/migração, executor, estratégia, pesos, ações, snapshots, catálogo nativo, presets, Composables ou preferências. Documentos de contexto/progresso/contrato atualizados.

### 14.2 API e fontes de conhecimento

`DeckEffectAnalyzer.analyze(deck, identities, active)` recebe somente um deck e conhecimento público. `active` usa `ApprovedEffectRevision`, produzido pelo repositório da Etapa 2, nunca um DTO JSON externo ou flags de `DeckEntry`. O serviço `DeckEffectAnalysisService.analyze(deckId)` lê um deck salvo; a sobrecarga `analyze(deck)` aceita um importado. Ambos leem cache de `CardCatalogRepository` e `KnowledgeRepository.current()` sem sincronização de rede ou mutação. Repetir a análise após desativação consulta os ponteiros atuais; não reutiliza um Flow antigo.

Coleção/número são normalizados por `catalogKey`/`catalogNumber`; padding não cria outra referência. Cópias são somadas; nomes declarados permanecem na linha para diagnóstico. A variante `default` é a impressão mecânica já suportada pelo contrato e catálogo atuais, não uma inferência de acabamento físico. `CardId` ainda não representa variantes arbitrárias. Sem evidência verificável, variante/provedor permanecem nulos; uma revisão de outra variante/impressão não é reutilizada.

Precedência mantida: conhecimento nativo revisado, compilação local integral, complemento adicional aprovado. A análise recalcula cobertura a partir das fontes, ignorando programas, `validated` e stamps vindos do deck materializado ou do cache automático global. Conhecimento nativo não é substituído por uma referência baixada. Para cartas não nativas, identidade estruturada, categoria, campos obrigatórios, textos e metadados são conferidos antes de classificação positiva.

### 14.3 Classificação e limites de inferência

| Status principal | Significado |
|---|---|
| `SUPPORTED_NATIVE` | Impressão executável pelo catálogo nativo revisado; não depende de baixar o texto novamente. |
| `SUPPORTED_LOCAL` | Carta inteira reconhecida e validada por `AutomaticRules`, incluindo seus templates revisados locais. |
| `SUPPORTED_IMPORTED` | Carta inteira reconhecida com complemento aprovado, para referência/texto/digests/contexto/slot correspondentes. |
| `PENDING` | Metadados executáveis, evidência suficiente e componente textual ainda não reconhecido. Não significa que uma futura interpretação certamente caberá nas capacidades. |
| `MISSING_REFERENCE` | Referência ausente, nome/identidade divergente, JSON inválido, texto obrigatório ausente ou campos essenciais insuficientes. |
| `INCOMPATIBLE` | Bloqueio demonstrado pelo validador atual de metadados/execução, ou revisões conflitantes. Não se inventa operação para contorná-lo. |

Cada carta recebe exatamente um status principal. Componentes têm diagnóstico secundário e origem própria, mas uma habilidade pendente impede marcar a carta como integralmente suportada. Revisões de outra variante, impressão, índice, texto ou digest produzem diagnósticos sem herdar suporte. Ataque numérico sem texto de efeito pode ser válido: texto não é inventado. Valores numéricos de dano em JSON seguem a semântica que o motor já aceita.

Para separar texto desconhecido de bloqueio estrutural, há uma **sondagem apenas de metadados** com os validadores existentes e fontes exatas. Um programa mínimo temporário satisfaz a forma contextual durante essa sondagem; ele nunca é retornado, instalado, persistido, exportado ou executado. A sondagem não prova a semântica do texto e nunca produz classificação positiva. Reconhecimento positivo depende exclusivamente do compilador real ou de programa aprovado correspondente. Isso evita classificar qualquer frase não reconhecida como uma capacidade comprovadamente ausente. Campos especiais, tipos múltiplos e outras estruturas rejeitadas continuam incompatíveis. Nenhum novo interpretador semântico foi criado.

O guard lexical reutilizado limita referências a 30 mil caracteres, profundidade 16 e demais tetos da Etapa 1, rejeitando chaves duplicadas e estruturas malformadas antes da árvore JSON. O analisador aceita listas incompletas para diagnóstico, registrando `DECK_SIZE` se não somarem 60; há teto de 600 entradas. `coverageComplete` indica apenas cobertura integral de um deck real de 60 cartas, **não substitui `DeckValidator`** para legalidade de cópias, evolução ou preparação da partida.

### 14.4 Relatório e preparação da etapa seguinte

`DeckEffectReport` registra identificação do deck, total de cartas, referências distintas, contadores dos seis status (incluindo zeros), linhas detalhadas, diagnósticos, versões do relatório/contrato/compilador/cobertura, digest da biblioteca aprovada e do catálogo real de capacidades. Ordem canônica de cartas, nomes, revisões e capacidades torna o relatório determinístico para os mesmos dados.

Cada componente com referência inclui texto original exato, idioma, fonte, digest mecânico e digest da referência. Operações exigidas são listadas quando já há um programa conhecido; lista vazia em componente pendente significa **não determinado**, sem inferir operações pela semelhança das palavras.

`pendingComponents` contém apenas componentes efetivamente pendentes de cartas com status `PENDING`, com `EffectReference`, metadados mecânicos públicos, digests, diagnóstico e capacidades derivadas de `EffectCapabilities`. Componentes locais/nativos/importados, cartas sem texto e cartas com bloqueio comprovado não entram nessa fila. Os textos não são completados nem traduzidos por suposição. O modelo não recebe estado de partida, mãos, Prêmios, ações, histórico ou snapshots. **Não há geração de prompt nem envio ao ChatGPT.**

Relatórios reais dos quatro presets são gerados pelos testes em `app/build/reports/effects-stage3/`; cópias documentais estão em `docs/examples/effects-020/reports-stage3/`. O relatório `pending-synthetic.json` é uma fixture isolada, explicitamente não oficial.

| Deck real | Cópias | Referências distintas | Nativas | Locais | Importadas | Pendentes/sem texto/incompatíveis |
|---|---:|---:|---:|---:|---:|---|
| [Mega Lucario](examples/effects-020/reports-stage3/preset-mega-lucario-v1.json) | 60 | 21 | 21 | 0 | 0 | 0/0/0 |
| [Dragapult](examples/effects-020/reports-stage3/preset-dragapult-v1.json) | 60 | 25 | 25 | 0 | 0 | 0/0/0 |
| [Dialga](examples/effects-020/reports-stage3/preset-dialga-v1.json) | 60 | 34 | 28 | 6 | 0 | 0/0/0 |
| [Mewtwo da Equipe Rocket](examples/effects-020/reports-stage3/preset-rocket-mewtwo-v1.json) | 60 | 24 | 24 | 0 | 0 | 0/0/0 |

Os seis locais do Dialga já eram compiláveis na versão anterior; não foram inventados efeitos nem acrescentados handlers nesta etapa. As referências compartilhadas entre decks explicam por que a soma das colunas por deck difere das 98 referências únicas distribuídas no APK. A fixture pendente demonstra somente a estrutura do relatório; não representa cobertura de uma carta oficial nova.

### 14.5 Validação e encerramento

**394 testes em 30 suítes, zero falhas, erros ou ignorados: 374 anteriores + 20 novos**, sendo 18 no analisador e 2 no serviço com Room/cache isolados. Cobrem cópias/referências/padding, três origens de suporte, habilidade pendente com ataque conhecido, ausência de texto confiável, variante/slot/digest divergentes, leitura limitada de referências inválidas/duplicadas/profundas, determinismo, dados públicos, desativação/reativação, não alteração de partida salva e os quatro presets offline. O remoto de teste falha se houver qualquer tentativa de consulta; a análise passou usando apenas o cache Room. O teste de partida também executa o efeito congelado após a desativação.

Primeira rodada: 392 testes, uma falha nova no Dialga por o analisador exigir string no campo `damage`, enquanto o motor existente aceita número JSON. Corrigido apenas o analisador para seguir a semântica atual, com teste de regressão e teste adicional de materialização não aprovada. Rodada seguinte com 394 aprovada; build final repetiu a suíte completa.

Comando final: `scripts/gradle.ps1 assembleDebug assembleDebugAndroidTest lintDebug --offline -Pkotlin.compiler.execution.strategy=in-process`: **BUILD SUCCESSFUL em 3min56s**, 84 tarefas, 24 executadas. Lint **zero erros e 14 avisos anteriores**. Instrumentação compilada, não executada. Nenhuma validação visual ou instalação em dispositivo faz parte desta etapa.

APK separado: `artifacts/releases/solo-trainer-0.20.0-stage3-debug.apk`, SHA-256 **`05C4B2E9B801118717E32D52AD3FBCA510DA5C8DCB94743CD933A188F9093CEC`**. `applicationId = br.com.solotrainer`, code 28, minSdk 26, mesmo certificado SHA-256 `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`. Conferidos os quatro decks de 60 e 98 referências PT/EN dentro do APK. APK AndroidTest e relatórios `-validation.json`, `-validation.zip` e `-preservation.json` separados usam o prefixo `solo-trainer-0.20.0-stage3`.

Preservação contra o manifesto inicial: **213 arquivos preexistentes idênticos, sete modificados intencionalmente, nenhum ausente**. Alterados somente Gradle, helper do codec e cinco documentos. Três fontes novos, dois testes novos, cinco relatórios públicos e seu README acrescentados. Fontes antigos do motor/BOT/Room/UI, testes existentes, schemas, presets, chave e todos os artefatos anteriores continuam idênticos. A remoção apenas do novo helper reproduz exatamente o fonte anterior do codec, com normalização de quebra de linha. ZIP técnico não inclui chave nem banco real.

Limitações ao encerrar a Etapa 3: cobertura não é prova infalível de semântica oficial; texto não reconhecido não garante representabilidade futura. Só variante mecânica padrão e evidência inglesa atual; não há inferência de variantes nem interpretação genérica PT. Naquela entrega não havia fluxo visual, prompt ou transferência. A autorização conjunta das Etapas 4 e 5 foi recebida posteriormente; resultado abaixo.

## 15. Etapas 4 e 5 — atualização assistida e transferência

### 15.1 Preservação e schema

Backup prévio da Etapa 3: `artifacts/backups/before-stage45-20261017-175536.zip`, SHA-256 `9C10B9F683D0A163B4C26F8CB6C5C9A2A97BF4F09C2B8FEAED75B9E97F6D0B65`, 236 arquivos verificados por CRC/hash. Manifesto em `artifacts/audits/before-stage45-20261017-175536.json`. Git continua ausente; não foi declarada tag/branch inexistente. Todos os APKs anteriores e backups preservados. Sem ADB, instalação/desinstalação, leitura de banco real ou limpeza de caches/builds.

**Room continua na versão 3, sem migração.** `effect_requests` mantém as linhas normais de evidência no formato anterior e recebe linhas de metadados com prefixos reservados:

- `@prompt:<requestKey>`: `EffectPromptBatch`, contendo prompt exato, nome público do deck, componentes e identificadores para retomada.
- `@transfer:<requestKey>`: procedências originais das definições transferidas, associadas por digest, somente para rastreabilidade/reexportação.

As linhas normais continuam sendo a autoridade de evidência do validador. Metadados de prompt/procedência não são uma autorização nem podem substituir a evidência independente. Metadados têm limites/digests próprios e são imutáveis por chave; gravações de lotes são transacionais. Schemas 1/2/3 e dados antigos não precisam ser reescritos. Acrescentada apenas consulta DAO de solicitações e acesso interno ao banco compartilhado pelo repositório.

### 15.2 Geração e retomada de prompts

`EffectPromptGenerator` recebe `DeckEffectReport`, verifica versões/digests e correspondência da evidência mecânica e considera só componentes pendentes de cartas pendentes. Rejeita relatórios inconsistentes; não inventa texto, variante ou operação. Inclui nome do deck, IDs de solicitação/lote, referência exata, coleção/número/provedor/variante, tipo/índice do componente, custos e demais metadados mecânicos, digests, catálogo real e JSON Schema da Etapa 1.

O prompt distingue referências de instruções e orienta o serviço externo a ignorar comandos dentro dos dados das cartas. Exige só JSON, preservação integral de cláusulas/custos/condições/alvos/limites/ordem, uma definição por componente do lote e diagnósticos estruturados quando não representável. Não pede código, pesquisa externa ou operação fora do catálogo. Não inclui partidas, ações, snapshots, mãos, Prêmios ou histórico pessoal. O nome do deck é incluído por requisito do fluxo; não se exporta esse nome no `.stknowledge`.

Orçamento configurável de **12.000–200.000 caracteres UTF-16 por lote**, incluindo contrato e metadados, e máximo de 1–200 componentes por lote. Padrão do gerador 60.000 caracteres/20 componentes; a interface mínima usa 60.000/10. Se uma referência não couber sozinha, retorna erro, sem truncar texto. Isso não promete compatibilidade com um limite específico do ChatGPT Free. IDs são UUIDs; lotes têm índice estável. A revisão sugerida considera a maior revisão local conhecida do efeito, usando a identidade compartilhada `EffectIdentity`.

`EffectAssistanceStore` persiste os lotes e referências na mesma transação. É possível fechar/reabrir e retomar prompts exatos. Lotes aplicados são identificados a partir de `effect_imports.requestKey`; resposta parcial não conclui lote. Rascunhos em edição não são histórico de conversa e não são persistidos automaticamente.

### 15.3 Importação e revisão de resposta

`EffectResponseImporter` aceita texto ou bytes de arquivo. `EffectResponseText` permite somente uma cerca Markdown externa completa, opcionalmente rotulada `json`, e espaços externos; não corrige JSON interno. Limites UTF-8/bytes, proteção lexical, tipos, campos e opcodes continuam sob `EffectPackageCodec`, `EffectCapabilities` e `EffectPackageValidator`. Resposta trocada entre solicitação/lote é inválida; o conjunto de componentes precisa ser exatamente o do lote, sem omissões ou extras.

`EffectResponseReview` distingue `REQUIRES_REVIEW`, `INCOMPATIBLE`, `DUPLICATE`, `CONFLICT` e `INVALID`. Contém carta/componente, texto original, programa declarativo, resumo PT-BR, capacidades usadas, diagnósticos, cláusulas não resolvidas e conflitos. Um programa parcial ou pacote com qualquer bloqueio não pode ser aprovado. Duplicata não é uma ordem para reativar um efeito.

A interface exige conferir textos/programas, marcar aprovação explícita e registrar observação. `KnowledgeSemanticApproval` é vinculada ao hash do pacote e digests exatos. Na confirmação, o importador verifica novamente o cache independente e o repositório revalida pacote/evidência/gerações, aplicando atomicamente. Se a evidência ou biblioteca mudou, exige nova revisão. Isso não comprova correção semântica oficial nem habilita uma carta com outro componente pendente.

### 15.4 Pacote portátil e mesclagem

`KnowledgePackageCodec` implementa JSON UTF-8 único `.stknowledge`, formato 1, esquema de efeitos 1. Manifesto, requisitos, definições, identidades, revisão, digests e procedência são dados estritos. Limites: 2 MiB, 200 definições e proteção lexical/contextual da Etapa 1. Não há ZIP, caminhos internos, execução de scripts, reflexão ou download por URL. Detalhes normativos e exemplos em [FORMATO_STKNOWLEDGE.md](FORMATO_STKNOWLEDGE.md).

O SHA-256 canônico detecta divergência do conteúdo, não autentica autor nem correção oficial. A checagem autocontida do codec serve **somente para consistência técnica** e não cria revisão aprovada. `KnowledgeTransferService` exige no destino correspondência exata com referências públicas do cache obtidas independentemente. Sem elas, rejeita ativação com diagnóstico; o arquivo recebido não é transformado em catálogo de evidência.

Exporta apenas revisões adicionais ativas/aprovadas, revalidadas, sem depender de deck ou partida. Nativos, revisões históricas/inativas, decks completos, prompts, observações de revisão, nomes de decks, partidas, histórico pessoal, preferências, snapshots, mãos, Prêmios e chaves ficam de fora. Procedência original é preservada numa reexportação. Biblioteca vazia/acima do teto retorna erro, sem exportação parcial silenciosa.

Importação tem prévia e aprovação vinculada ao digest portátil e aos digests exatos. Usa solicitação determinística por conteúdo e o repositório transacional existente. Mescla novas definições sem apagar locais ausentes; mesma revisão idêntica é duplicata, diferente é conflito. Versão antiga desconhecida não substitui ativa recente. Mesma revisão desativada permanece inativa; nova revisão recebida não contorna desativação local. Histórico/reversão preservam revisões usadas em partidas. Não existe resolução forçada de conflitos nesta entrega.

### 15.5 Integração Android mínima

`EffectCenterPanel` é expansível **somente dentro de Meus Decks**, usando tema preto/roxo e componentes atuais, sem nova navegação principal ou alteração das telas de partida. `EffectCenterController` não acessa estado privado de partida. Expõe análise, geração/retomada de lotes, copiar/abrir ChatGPT, colar/selecionar JSON, validar/revisar/aprovar, salvar/compartilhar/importar conhecimento e histórico/reversão. Processamento pesado fica em `Dispatchers.Default`; streams usam IO.

`EffectAndroidFiles` usa clipboard nativo e `ACTION_VIEW` com `https://chatgpt.com/`, sem payload na URL ou API. SAF `OpenDocument`/`CreateDocument` acessa só documento escolhido, com leitura limitada durante o stream. Compartilhamento usa URI do `FileProvider` não exportado, restrito a `cache/knowledge-share/`, com grant temporário de leitura. Nenhuma permissão de armazenamento foi adicionada. Navegador/serviço externo e compartilhamento só são abertos por ação do usuário.

O seletor pode ser cancelado sem aplicar definições. Conteúdo excessivo não é corrigido/truncado silenciosamente. Erros são recuperáveis; cancelamento de corrotina não é convertido em aprovação e transações impedem escrita parcial. Não há API paga, token, login interno, nuvem obrigatória, modelo generativo, scanner ou bibliotecas de execução novas. Guia de uso: [GUIA_CENTRAL_EFEITOS.md](GUIA_CENTRAL_EFEITOS.md).

### 15.6 Arquivos e validação

Novos fontes: `EffectPromptGenerator.kt`, `EffectResponseText.kt`, `KnowledgePackageCodec.kt`, `EffectAssistanceStore.kt`, `EffectResponseImporter.kt`, `KnowledgeTransferService.kt`, `EffectCenterController.kt`, `EffectCenterPanel.kt`, `EffectAndroidFiles.kt`. Novo recurso `res/xml/knowledge_file_paths.xml`.

Fontes adaptados: `EffectPackage.kt` (identidade compartilhada), `EffectPackageCodec.kt` (guard/canonicalização reutilizáveis), `KnowledgeRepository.kt` (acesso interno e delegação da identidade, sem reescrever execução/revisão), `KnowledgeRecords.kt` (consulta DAO), `TrainerViewModel.kt` (controller independente) e `SoloTrainerApp.kt` (entrada mínima em decks). Manifesto: provider restrito; Gradle: **0.20.0-stage45/code 29**, sem novas dependências. Novos testes: `AssistedKnowledgeContractTest.kt`, `AssistedKnowledgeFlowTest.kt`, `EffectAndroidFilesTest.kt`.

**424 testes em 33 suítes aprovados, zero falhas/erros/ignorados:** 394 anteriores + 30 novos (12 contrato/prompt/portátil, 15 fluxo Room e 3 operações/configuração Android host). Cenário completo demonstrado: deck pendente → prompt persistido → JSON simulado usando DRAW real → prévia → aprovação → persistência → análise suportada → exportação → banco independente com cache próprio → importação/aprovação → outro deck reutilizando a definição → execução pelo motor com 60 cartas conservadas. Nenhum handler específico foi criado para a fixture.

Também verificados: fechar/reabrir banco em disco e retomar lote; JSON inválido, cerca externa, lote/digest/opcode/cláusula inválidos; associação exata da aprovação; cache/geração alterados; conflito/versão antiga; ausência de evidência independente no destino; duplicata sem reativação; revisão diferente tentando contornar desativação local; procedência na reexportação sem notas pessoais; mesclagem mantendo conhecimento alheio ao arquivo; reversão; snapshot/desfazer inalterados e rollback por falha SQL intermediária. Clipboard, Intent HTTPS sem payload e SAF com provedor isolado foram exercitados no Robolectric; configuração de FileProvider/permissões conferida.

Primeira rodada dos testes novos: 423 testes, uma falha na asserção de orçamento que presumiu que 12.000 caracteres seriam insuficientes para um prompt de 11.618. Corrigido o teste para provar divisão pelo tamanho real e recusa de referência longa, sem relaxar limites. Rodada com 424 passou. Um aviso novo `UseKtx` foi eliminado usando `toUri`; a rodada final repetiu toda a suíte.

Build final `scripts/gradle.ps1 assembleDebug assembleDebugAndroidTest lintDebug --offline -Pkotlin.compiler.execution.strategy=in-process`: **BUILD SUCCESSFUL em 7min44s**, 84 tarefas, 23 executadas. **Lint zero erros e 14 avisos anteriores.** Instrumentação compilada, não executada. Sem instalação, inspeção visual em aparelho, sessão real do ChatGPT ou compartilhamento real com outro aplicativo. Os testes Android citados são host/isolados, não validação de todas as interfaces dos aparelhos.

APK: `artifacts/releases/solo-trainer-0.20.0-stage45-debug.apk`, SHA-256 **`5FEF056A1C3F4C0A83671CA4DCA1B776C639838D07DB4D8E964F678EFCE2B418`**. Mesmo certificado `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`, `applicationId=br.com.solotrainer`, código 29, minSdk 26. Quatro decks de 60 e 98 referências PT/EN conferidos no APK e pela suíte. APK AndroidTest, `-validation.json`, `-validation.zip` e `-preservation.json` separados com o mesmo prefixo. Exemplos pareados e relatórios técnicos arquivados, sem chave privada ou banco real.

Preservação: **223 arquivos preexistentes idênticos, 13 alterados intencionalmente, nenhum ausente**. Motor/executor, estratégia do BOT, handlers, catálogo nativo, schema/banco, preferências, assets, testes anteriores, chave e artefatos antigos permanecem idênticos por hash. Mudanças de UI limitadas à entrada/painel de decks e controller independente. Nenhum cache ou build foi limpo.

**Etapas 4 e 5 concluídas na referência histórica.** Limites dessa entrega: interface mínima, sem validação visual em dispositivo; interpretação externa continua manual e revisada; hash não prova autenticidade/semântica; variantes arbitrárias e mecânicas não representáveis continuam bloqueadas. Conflitos exigem tratamento posterior, sem sobrescrita forçada. Só revisões ativas são exportadas; bibliotecas acima do teto não são truncadas. Acesso a arquivo interrompido por encerramento do processo pode exigir selecionar/exportar novamente; solicitações salvas permanecem retomáveis.

## 16. Etapas 6 e 7 — interface e candidata final

Autorizadas conjuntamente, com parada obrigatória antes de instalar APK no dispositivo. Referência anterior preservada por backup verificável. Candidata 0.20.0/código 30; contrato, esquema de efeitos e formato portátil permanecem 1; Room continua 3, sem nova migração.

### Arquitetura e arquivos

- Novo `data/EffectCenterLibrary.kt`: projeção de revisões, cabeçalhos/gerações, origem e histórico, sem modificar dados; agregação de progresso por solicitação.
- `ui/EffectCenterController.kt`: biblioteca/gestão de ativação, desativação e reversão pelo repositório existente; comparação com referências públicas independentes; requisitos locais separados da cobertura usando lookup fixo. Sem GameState ou dados privados no prompt.
- `ui/EffectCenterPanel.kt` e novo `ui/EffectCenterSections.kt`: cinco áreas internas à Central, seletores com quebra de linha, teclado/rolagem, revisão e confirmações. SAF cancelado não modifica biblioteca. Navegação não salva documentos grandes no estado de instância.
- `ui/SoloTrainerApp.kt`: Central ocupa o espaço do editor de decks enquanto aberta; botão voltar fecha a Central. Entrada exclusivamente em Meus Decks.
- `app/build.gradle.kts`: versão candidata, recursos Android e dependências **somente de teste** para Compose no host. Nenhuma dependência de execução nova.
- Novos `EffectCenterUiTest.kt`, `EffectCenterLibraryTest.kt`: UI com Activity de teste, bancos isolados, navegação/tamanhos/fontes, aprovação, histórico, cancelamento SAF e gerações obsoletas.
- Novo `scripts/verify-stage67.py`: verifica suíte/lint/assets/certificado/preservação e arquiva candidato sem sobrescrever releases.

Nativo revisado permanece prioritário; revisões adicionais não substituem os handlers Kotlin. Ativar revisão anterior exige confirmação explícita. Gerações obsoletas impedem alterações e reversões; revisões persistidas e snapshots de sessões não são removidos. A biblioteca mostra lacunas do deck analisado e conflitos da prévia bloqueiam aprovação. Solicitação concluída significa lote aplicado historicamente, não efeito necessariamente ativo hoje.

Resultados, diagnóstico do S23, hashes, evidências, riscos de backup/migração e checklist constam no [relatório específico](VALIDACAO_020_ETAPAS_6_7.md). Não declarar distribuição pronta antes do teste real, nem tratar compilação de AndroidTest como execução no aparelho.


## 17. Entrega vigente: Central/Codex e jogabilidade

Implementada e instalada no Tab S7 FE: 0.20.0/code 30, Room 3, sem schema novo. Quatro areas: visao geral, revisao, biblioteca e transferencia. Somente o fluxo ChatGPT saiu da interface; contratos, tabelas e leitores historicos permanecem. Gerar instrucao para Codex usa CodexInstructionGenerator, sem GameState, e copia/salva Markdown das pendencias. Transferencia, revisoes, desativacao e reversao continuam independentes do assistente.

Precedencia nativa e snapshots fixados por sessao preservados; nenhum catalogo global temporario. Os handlers Kotlin adicionados para os tres decks nao criam opcodes externos. Bibliotecas e importacoes continuam restritas ao contrato e ao validador existentes; carta parcial continua bloqueada. Nenhuma migracao destrutiva ou remocao de registros.

Arquivos centrais: EffectCenterPanel.kt, EffectCenterSections.kt e CodexInstructionGenerator.kt; integracao de jogabilidade em TrainerViewModel, ConfirmedActionExecution, DamageCounterAllocation, TrainingSession e KotlinStrategicBot; catalogo/handlers em TrainingDeckCatalog, TrainingDeckEffects, RulesSupport e SelectedRulesEngine. Assets contem sete listas de 60 e 140 referencias PT/EN.

Validacao final: 473 testes unitarios/38 suites e 17 instrumentados aprovados; lint zero erros/17 avisos anteriores. Atualizacao real Room 2 para 3 preservou todos os registros anteriores e preferencias por hashes. Historico anterior e exemplos ChatGPT abaixo/acima nao representam controles ainda disponiveis. Arquitetura detalhada, arquivos, APK, hashes, backups, fontes, resultados e limites: [relatorio vigente](ENTREGA_020_CENTRAL_CODEX_DECKS.md).


## 04/11/2026 — Extensão nativa 0.20.3

A Central permanece em Meus Decks, com análise e instrução para Codex. A entrega de seis novas listas acrescenta 52 referências nativas: 12 decks distintos/192 referências após reaproveitar a Legião/Dialga. `NovemberEffects` amplia a execução Kotlin; não foram inventadas operações no contrato JSON nem alteradas tabelas Room. Conhecimento externo continua limitado às capacidades declarativas realmente disponíveis. Imagens PT são apresentação independente do executor, da transferência `.stknowledge` e dos snapshots por partida.

527 testes locais e 35 instrumentados no S23 aprovados. Preservação do banco e dos dados anteriores comprovada por backups. [Relatório vigente](ATUALIZACAO_0203.md) e [novo ambiente de compilação](AMBIENTE_WINDOWS.md).

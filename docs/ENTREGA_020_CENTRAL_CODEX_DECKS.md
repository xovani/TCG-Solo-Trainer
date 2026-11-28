# Solo Trainer 0.20.0 — Central, jogabilidade e três decks

Estado: implementação compilada, instalada e validada nos cenários descritos abaixo. Versão preservada em `0.20.0`, código `30`; Room continua na versão `3`. Não representa certificação geral de todas as cartas ou partidas completas.

## Preservação

- Backup anterior às alterações: `artifacts/backups/before-central-codex-gameplay-20261017-213520.zip`, 255 arquivos verificados; SHA-256 `33E9120B8959C3C27BFD18C26918F5EC94E462D7E45E5C70FA1748ECD7BA6ACB`.
- Manifesto: `artifacts/audits/before-central-codex-gameplay-20261017-213520.json`.
- A referência 0.19.0 e todos os APKs anteriores continuam arquivados. Nenhuma limpeza de builds, caches, dependências, SDK, Wrapper ou assinatura.
- Tab S7 FE SM-T735/API 34: versão anterior 0.19.0/código 26, Room 2, quatro decks e uma partida. Backup de duas leituras: `artifacts/backups/[identificador local omitido]-before-gameplay-20261017-230855.tar`, integridade SQLite aprovada; SHA-256 `B0ED652FCD6BA758983EDD88E9EAECDCE65B65E057CFF10F706908AC47300E65`.
- O APK retirado do tablet é idêntico ao estável 0.19.0: SHA-256 `5C86E8E6D05B0FA25BC7B4EDF3C6774D1879C7554E380E72B5D806F3A09E5D93`.

## Central de Efeitos

O acesso permanece **Meus Decks → Central de Efeitos**. Quatro áreas: Visão geral, Revisão de efeitos, Minha biblioteca e Transferência. Foram retirados os controles de prompts, abertura do ChatGPT, colagem/arquivo de respostas e aprovação pelo assistente. Não foram removidas tabelas, revisões, importações, solicitações históricas nem snapshots. Os serviços de leitura/contratos anteriores permanecem para compatibilidade e testes históricos.

**Gerar instrução para Codex** usa o relatório público do deck selecionado. Gera Markdown copiável ou salvável via seletor Android `.md`, com cópias, identidades, componentes pendentes, referências disponíveis e diagnósticos. Componentes suportados não são apresentados como trabalho. Inclui reutilização de handlers Kotlin, testes, conservação, privacidade, persistência e compilação do APK completo. Não consulta partidas, não envia dados e não exige aplicativo externo.

A revisão/aprovação visível recebe somente transferências `.stknowledge`. Validação independente, evidência, conflitos, duplicatas, ativação, desativação, histórico e reversão continuam disponíveis. Não houve alteração de formato JSON, formato portátil ou schema Room nesta entrega. A migração 2→3 preexistente foi usada na atualização do tablet.

## Jogabilidade

- `ConfirmedActionExecution` reúne a ativação e a contabilização privada da Diretiva de Reconhecimento em uma confirmação e um desfazer. A instrução física completa aparece antes de Confirmar. Custos, alvos e escolhas reais de outras habilidades permanecem obrigatórios.
- `DamageCounterAllocation` aplica uma distribuição inteira em memória por meio das escolhas legais existentes; somente o estado final é salvo. Quantidades e alvos inválidos rejeitam a operação inteira. A interface permite repartir os seis marcadores por posição de Banco. O BOT também planeja a distribuição completa, preserva a proposta em retomada e confirma/desfaz o conjunto uma vez.
- **BOT Virtual** é uma terceira modalidade, com um único deck físico do jogador. O BOT executa uma jogada legal, mostra o resultado e aguarda **Ciente** antes de continuar. Reconhecimento, pausa e retomada são persistidos. Modalidades antigas não são convertidas. Moedas, Checape que exige moeda e revelações exigidas por cartas ainda pedem informação física; não são escolhidas pelo BOT.
- A pontuação de ataques considera modificadores reais, recursos conhecidos para ataques condicionais, marcadores do Alakazam, oportunidade de marcadores do Dragapult, Prêmios, risco e custo de devolver Energias. Não presume caras favoráveis. O motor continua enumerando e validando os identificadores. O BOT evita embaralhar seu último Dudunsparce.

## Biblioteca distribuída e efeitos

Sete listas de 60 cartas, 420 cópias e 140 referências públicas PT/EN:

1. Mega Lucario original.
2. Dragapult original.
3. Dialga original.
4. Mewtwo da Equipe Rocket original.
5. Alakazam Dudunsparce, exatamente a lista solicitada.
6. Zoroark ex do N, exatamente a lista solicitada.
7. Lucario Hariyama, exatamente a lista solicitada.

Novos metadados em `TrainingDeckCatalog`; continuações específicas em `TrainingDeckEffects`, integradas a `DeckEffects` e `RulesSupport`. Há reutilização dos handlers de busca, recuperação, evolução, troca, Ferramentas e Treinadores existentes. O cabeçalho português singular `Treinador:` agora é aceito.

Incluem compra ao evoluir, marcadores por tamanho da mão, devolução do Dudunsparce e anexos ao baralho, Troca do Zoroark, cópia dos ataques dos Pokémon do N no Banco, Adrena-cérebro, troca/envenenamento do Pecharunt, buscas e recuperações com filtros próprios, Energias Telepática/Enriquecedora, bloqueio ACE SPEC do Genesect, Jaula, Torre de Vigia, Ferramentas e modificadores das listas. Revelações de mão ficam restritas à continuação explícita de Êri/Purrloin; mãos não reveladas, ordem e Prêmios não entram na projeção do BOT.

As impressões **MEE 13/14/15** foram confirmadas no Limitless e mantêm suas identidades. Como não existem no conjunto MEE servido pelo TCGdex consultado, suas referências básicas locais indicam a fonte independente em `CardIdentity.referenceSource`. Não foram substituídas por SVE. As demais referências foram obtidas publicamente do TCGdex em PT/EN; snapshots em `artifacts/references/training-decks`. Scripts usam o Python do Windows.

Fontes de revisão: [Alakazam](https://limitlesstcg.com/cards/MEG/56), [Zoroark](https://limitlesstcg.com/cards/JTG/98), [MEE 13](https://limitlesstcg.com/cards/MEE/13), [MEE 14](https://limitlesstcg.com/cards/MEE/14), [MEE 15](https://limitlesstcg.com/cards/MEE/15), [Enriquecedora e Dudunsparce — Pokémon](https://www.pokemon.com/uk/strategy/pokemon-tcg-learn-how-to-build-and-play-a-beedrill-ex-deck).

## Compatibilidade e limites

Novos campos opcionais de sessão: `botVirtual`, `botAcknowledgement` e distribuição de marcadores em `PendingBotChoice`. Valores padrão preservam sessões antigas. Snapshots do conhecimento continuam fixados; nenhuma substituição global temporária do catálogo. O identificador de cobertura anterior foi mantido por ser uma ampliação aditiva, evitando invalidar os snapshots existentes. Novos handlers nativos não se tornam automaticamente opcodes JSON exportáveis.

Cobertura das listas não certifica todos os efeitos do Pokémon TCG, cartas futuras, rotação ou legalidade de torneio. Declarações da mão física dependem de informação correta do usuário. O conhecimento exportável continua restrito às capacidades declarativas existentes. A conservação e a legalidade são verificadas pelo motor, não pelo texto livre da carta.

## Validação e artefatos

Compilação final: `assembleDebug assembleDebugAndroidTest lintDebug --offline -Pkotlin.compiler.execution.strategy=in-process`, **BUILD SUCCESSFUL**, 4min10s. **473 testes unitários, 38 suítes, zero falhas/erros/ignorados**. Lint: zero erros/fatais e os 17 avisos anteriores. Rodadas intermediárias corrigiram a expectativa da fixture de Pecharunt, que não deve bloquear Troca do Zoroark, e acrescentaram a verificação de bloqueio dos ataques copiados. A rodada final também cobre que D6 não elimina a espera por Ciente.

**Tab S7 FE SM-T735/API 34: 17 testes instrumentados aprovados, zero falhas, 73,83s.** Classes executadas: `EffectCenterDeviceTest` e `Stage67MatchDeviceTest`. Room em memória/cache e preferências isoladas; não foi executada indiscriminadamente a suíte antiga que utiliza dados do aplicativo. Cobrem Central sem controles ChatGPT, Markdown/copiar, evidência/revisão, transferência e reabertura entre bases independentes, duplicatas/reversão, fontes ampliadas, modalidades, Ciente persistido, distribuição humana agrupada, conservação, desfazer e rolagem. Distribuição do BOT e retomada da proposta também têm teste host com Room isolado.

Instalação `adb install -r` concluída, sem desinstalação ou limpeza. Inicialização real concluiu a migração Room **2→3**. Comparação dos backups confirmou **todos os quatro decks anteriores, a partida e os 103 registros anteriores do catálogo com hashes idênticos**. DataStore preservado byte a byte. Foram acrescentados somente os três presets novos, referências e marcadores de instalação; total atual: sete decks, uma partida, 149 registros de catálogo e cinco tabelas de conhecimento vazias. Nenhum fixture foi instalado nessas tabelas reais. Evidência: `artifacts/audits/tab-s7-fe-020-gameplay-preservation.json`.

Backup posterior: `artifacts/backups/[identificador local omitido]-after-gameplay-20261017-233512.tar`, duas leituras iguais e integridade SQLite aprovada; SHA-256 `45D8E5B904FAFD19AB5DF09F0DD3CB48DFD24118CE27D42E0A8098C5537CA5A4`. A captura inicial/primeira tentativa de backup ficou bloqueada em um cliente ADB; esse cliente foi encerrado e a cópia foi refeita sequencialmente, com verificação completa. Os 17 testes concluíram com sucesso.

APK completo: `artifacts/releases/solo-trainer-0.20.0-central-codex-decks-debug.apk`.

SHA-256: **`279468ABA6DE66F9C7ACD0733039D76E02B601BA694A02DFA84018BC4CF5EAEE`**.

Certificado preservado: `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`. APK AndroidTest e manifesto técnico ao lado, com o mesmo prefixo. `scripts/verify_gameplay_release.py` confere APK, sete listas completas, 140 referências, testes, lint, versão, assinatura e preservação. Nenhum dos 255 arquivos do backup ficou ausente; 19 arquivos protegidos permaneceram idênticos, incluindo assinatura, Wrapper, schemas, manifesto, tema e APKs anteriores. A lista de alterações está no JSON técnico.

Inspeção visual real confirmou tema fixo, Central, documento Codex e cobertura do Alakazam (25 referências), Zoroark do N (28) e Lucario Hariyama (21): cada lista com 60 cartas, cobertura nativa integral e nenhuma pendência. Conferidas Central em paisagem e preparação BOT Virtual em retrato, sem iniciar nova partida real. Capturas em `artifacts/device/tablet-020-*.png`. Não houve nova rodada física no S23 nesta entrega. Não foi simulada uma partida humana completa nem uma transferência Quick Share entre dois aparelhos físicos; a transferência foi exercitada entre bancos independentes e reabertura em disco. TalkBack integral permanece pendente.

Backup final após a inspeção: `artifacts/backups/[identificador local omitido]-final-gameplay-20261017-234436.tar`, SHA-256 `60F8AF5AED1138D247CA633A39DBEAF8701E35CC43A32041ADCF527C97F370E5`. Duas leituras idênticas e integridade SQLite aprovada. Comparação final confirmou novamente todos os registros anteriores e o DataStore intactos; relatório `artifacts/audits/tab-s7-fe-020-gameplay-final-preservation.json`. Rotação livre e configuração original de manter a tela ligada (0) restauradas e verificadas; aplicativo reaberto na tela inicial. A partida preservada já estava finalizada antes dos testes.

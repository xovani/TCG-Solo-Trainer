# Android 0.20.30 / código 61 — Banco fixo e tela ligada

Data: 28/11/2026. Windows permanece 0.2.19. O escopo Android inclui posições físicas do Banco, persistência e apresentação coerente, além de manter a tela ligada enquanto a janela do aplicativo estiver visível.

## Causa e solução

As listas `PlayerBoard.bench` do motor são compactas. As interfaces Android usavam diretamente o índice dessa lista como posição física. Ao promover e remover um Pokémon, os sobreviventes pareciam mudar de posição. O Windows já possuía um mapa independente para resolver isso; seu código foi preservado.

`data/AndroidBenchPositions.kt` mantém mapas por instanceId e lado, sem Pokémon fictícios e sem alterar enumeração de ações legais. Sobreviventes e evoluções conservam a posição; promoção sem Ativo deixa uma vaga; troca/recuo coloca o antigo Ativo na posição do promovido; novos Pokémon ocupam a primeira vaga livre. Vagas são mostradas mesmo quando há Pokémon em posições posteriores.

`LocalTrainerRepository` grava `androidBenchPositionsV1` junto ao JSON da mesma linha da partida. Estado, histórico de desfazer e mapas são persistidos numa única operação SQLite. Room continua versão 3, sem entidades/colunas novas nem migração. Revisões de conhecimento, cartas, partidas, preferências e histórico anterior permanecem intactos.

Cada registro guarda os mapas do estado atual e dos até 30 snapshots existentes. Desfazer identifica o snapshot restaurado mesmo com a trilha de auditoria mantida pelo domínio. O cache por partida é limitado e mescla até 93 chaves para impedir que uma emissão atrasada de leitura descarte o mapa mais recente. As chaves usam dados públicos de posição e identificador de evento, sem serializar mãos ou baralhos. Os metadados nunca são passados à estratégia do BOT.

Registros antigos sem mapa são reconstruídos pela sequência de snapshots disponível. A primeira posição anterior a esse histórico não pode ser recuperada com certeza; nesse ponto usa-se a ordem registrada. Importações `.stsession` continuam com o formato compartilhado existente e não transferem estes metadados exclusivos do Android; o destino reconstrói as posições do histórico disponível.

## Interface

PhoneBattleTable, CompactBattleTable e PhysicalTablePanel usam os slots fixos. Alvos de Energia/evolução/habilidade/promoção/recuo/Ferramenta, distribuição de marcadores, correção da mesa, anexos/efeitos e instruções do BOT usam a mesma numeração. O formatador Android de observações públicas não narra deslocamentos causados somente pela compactação interna. Eventos históricos já salvos não são reescritos. Os números apresentados no modo guiado também acompanham os alvos físicos.

`MainActivity` aplica `FLAG_KEEP_SCREEN_ON`. A janela visível mantém a tela acordada, sem permissão adicional, wakelock permanente, alteração do tempo limite global ou serviço em segundo plano. Ao sair do app, o Android volta ao comportamento normal. Bloqueio manual continua disponível.

## Auditoria do Suplemento Premium Pro — Android e Windows

A partida ativa do Tab S7 FE foi copiada somente para leitura, sem parar o app ou mudar a partida. O histórico do turno 10 registra Suplemento, Megavalentia de Mega Lucario ex e 270 de dano em Talonflame ex DLR88. Talonflame possui Resistência a Luta de 30: **270 + 30 − 30 = 270**. O turno 14, sem Suplemento, registra 240: **270 − 30 = 240**. Cinturão Máximo foi jogado e desfeito no turno 10; a trilha de auditoria preserva esses eventos.

O executor compartilhado já aplicava corretamente o bônus. Não foi alterada essa regra nem recompilado o Windows desnecessariamente. A mesma implementação atende as duas plataformas. Os três casos selecionados também verificam Megavalentia/Golpe de Aura com um e dois Suplementos, dos dois lados, expiração do bônus, round-trip de salvamento e o alvo real com Resistência. Sem Resistência, Megavalentia registra 300 com um Suplemento, ou 330 com dois.

A cópia de diagnóstico está em `artifacts/validation/android-fixed-bench/device-audit-20261128-020640/`; o relatório sanitizado mostra apenas estado público. O TAR local contém dados da partida e não integra o APK nem qualquer transferência de conhecimento. SHA-256 do TAR: `654c48eb2341a4e6c48f91d86e4297c88100b94b252363a42a32e279b4ef4cd6`.

## Preservação e validação

Backup verificado de 893 arquivos: `C:\Users\xovani\Documents\xovani\Projetos VScode\TCG Solo Trainer\artifacts\backups\before-android-fixed-bench-20261128-014418.zip`.
SHA-256: `ede43a3943a31641fc11dd5414787e3658ae90b47b392663706a807d1654e068`.

Três casos selecionados em `AndroidFixedBenchTest`: (1) promoção/vaga/refil/reabertura/desfazer/JSON legado; (2) recuo/evolução/dois lados/correção/rollback/instruções e Suplemento; (3) mesa de celular/vaga/numeração e flag de tela ligada. Os testes usam bancos isolados. Não se utilizou a partida real como fixture de alteração.

Validação final aprovada: BUILD SUCCESSFUL em 1 min 27 s, três casos/zero falhas. As rodadas anteriores passaram; uma adaptação do cache teve erro de compilação no uso de takeLast sobre entries, corrigido com conversão explícita para lista. Logs preservados, sem limpar builds/caches. A regressão do alvo real foi acrescentada aos mesmos três casos, sem executar a suíte completa.

Artefato publicado: `artifacts/releases/solo-trainer-0.20.30.apk`, com todos os 19 decks, 253 referências/imagens PT, recursos e assinatura anteriores. Instalado no Tab S7 FE SM-T735 (código60→61), sem desinstalação. As dez tabelas foram comparadas antes/depois e permaneceram idênticas:20 decks,1 partida,276 registros de catálogo e demais tabelas. mHoldScreenWindow confirmou a janela do app mantendo a tela ligada. Registro device-update.json. Captura da interface registrada sem executar jogadas; não é homologação de partida completa. Detalhes de preservação e hash serão registrados em `artifacts/validation/android-fixed-bench/release.json`.

APK SHA-256: `bfb80a52bc314f6e60205e55c415a9857b17c46cb9f68cb02a60fb34b846a3d0`. Windows0.2.19, motor, corpus, áudio, schemas e282 entradas de assets/áudio do APK anterior preservados.

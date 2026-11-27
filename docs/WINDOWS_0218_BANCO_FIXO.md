# Windows 0.2.18 — posições fixas no Banco

O motor usa uma lista compacta, sem posições vazias. A interface Windows passa a manter um mapa por lado e instanceId: sobreviver/evoluir mantém posição; sair deixa vaga; trocar Ativo/Banco coloca o antigo Ativo na vaga exata do promovido; novos Pokémon ocupam a primeira vaga disponível. Sem placeholders fictícios ou alterações no motor/BOT/Android.

DesktopBenchLayout/nextBenchLayout são projeção Windows. DesktopBenchPositions guarda mapas em preferences, sob chave por sessão e digest de GameState. Nenhuma migração/schema novo. DesktopMatch.update salva sessão e mapas anterior/posterior na mesma transação; erro/conflito reverte tudo. Desfazer reutiliza o mapa do snapshot restaurado, mesmo com auditoria nova. Partidas existentes sem metadados iniciam pelas posições atualmente exibidas; não inventa posições anteriores que não foram registradas.

Mesa tem Banco N visível e vagas vazias. Ações, correções físicas e distribuição usam os mesmos rótulos. DesktopPublicActionHistory é formatador de deltas públicos baseado na implementação existente, apenas com consulta ao mapa Windows; não é executor/regras e não alimenta o BOT. Evita narrar falsos deslocamentos dos Pokémon que não mudaram de posição.

Limitações: metadados visuais pertencem ao banco Desktop e não alteram o formato compartilhado .stsession. Uma transferência para outro banco/dispositivo inicia as posições na ordem do snapshot recebido; nenhum dado de regras é perdido. Histórico antigo já gravado não é reescrito. Maps persistidos não incluem mãos ou Prêmios; digests internos não são enviados ao BOT.

Arquivos alterados: DesktopMatch.kt, DesktopActions.kt, DesktopCounterChoices.kt, DesktopTable.kt, PhysicalBoardEditor.kt, Main.kt, desktop/build.gradle.kts. Novos: DesktopBenchPositions.kt, DesktopPublicActionHistory.kt, DesktopBenchPositionsTest.kt, scripts/archive_windows_fixed_bench.py. Documentação raiz atualizada. Backup verificado de 633 arquivos em artifacts/validation/windows-fixed-bench/backup.json. Três testes selecionados aprovados; instalador e portátil completos publicados.


## Testes

DesktopBenchPositionsTest: 3 casos, zero falhas/erros/ignorados. Promoção real pelo motor deixa a vaga do Banco 2, novo Pokémon ocupa essa vaga sem deslocar Banco 3; rótulo de Energia mostra Banco 3; contagem permanece 60; desfazer/fechar/reabrir preservam os mapas. Recuo real troca na vaga exata; evolução mantém instância/posição; projeção do BOT preserva as vagas e resumo não descreve compactações como movimentos. Ações legais continuam iguais às enumeradas pelo motor. Trigger SQLite isolado força falha ao salvar metadados, provando rollback da sessão; atualização obsoleta é rejeitada e não altera os mapas.

A primeira tentativa falhou na configuração do Gradle por bloqueio temporário ao mover workspace Kotlin DSL. Cache preservado e nova tentativa avançou sem limpeza. Logs iniciais em initial-config.stdout.log e initial-config.stderr.log. Nenhum teste Android/shared, instalação ou homologação visual manual executado.

Histórico técnico do motor é preservado byte a byte nas ações e pode conter seus índices internos compactos; o relato público Windows recém-formatado usa o mapa visual. Não reescreve eventos antigos nem injeta posições no BOT. Pacotes anteriores e APK conferidos e intactos; nenhuma nova síntese Piper ou probe extra.


## Resultado final — 15/11/2026

BUILD SUCCESSFUL em 5min31s, 21 tarefas (8 executadas, 13 atualizadas). Três testes, zero falhas/erros/ignorados. 622 arquivos anteriores preservados; app/shared/game-data/corpus/Piper/schemas iguais ao backup. Arquivos alterados e preservação registrados no manifesto. Recursos Piper completos e JAR do programa conferidos; comparação de worker/manifestos com o portátil0.2.17 aprovada. Nenhuma compilação/instalação Android ou teste com banco real.

- installer: `artifacts\releases\desktop-0.2.18\solo-trainer-desktop-0.2.18-installer.exe`; 271182336 bytes; SHA-256 `915404ce5ad5dd1b6c611b1e648c60afe4116c88647da0208dac658104272b98`.
- portable: `artifacts\releases\desktop-0.2.18\solo-trainer-desktop-0.2.18-windows.zip`; 269441542 bytes; SHA-256 `d1f75a5ad274bba39a431a493311516078fedb261b0152ea5ac4acc46fef60ce`.

Manifesto: artifacts/validation/windows-fixed-bench-release.json. SHA256SUMS.txt acompanha os pacotes. Backups e releases anteriores não foram sobrescritos.

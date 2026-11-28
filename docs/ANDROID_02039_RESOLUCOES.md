# Android 0.20.39/70 — reabrir ações pendentes

28/11/2026. Correção exclusiva da interface Android. Windows0.2.23 e motor compartilhado intactos.

## Diagnóstico confirmado

A partida aberta no Tab S7 FE estava no turno13, com efeito gust do jogador. Ao abrir Resolver ação, apareciam Mostrar todos os Pokémon e0ações: o filtro de um Pokémon selecionado na mesa era preservado ao fechar a janela e excluía GameAction.ResolveEffect. A instrução do efeito continuava visível, porém os alvos legais não apareciam. Filtro de vaga vazia também podia restringir o conjunto a ReportPlayBasic durante uma continuação.

## Alterações

MatchScreen.kt suspende o filtro de Pokémon/vaga e a seleção exclusiva de baixar Básico quando há resolução pendente. DirectMatchActions.kt também deixa passar as ações legais pendentes mesmo quando recebe foco de Pokémon e reinicializa a categoria ao entrar numa resolução/trocar o tipo de etapa. Sem novas ações, sem alterações em custos, efeitos, turnos, BOT ou banco. As ações continuam enumeradas/validadas pelo motor; execução com um toque e Desfazer preservados.

Fechar a janela não resolve nem cancela efeitos. Ao reabrir, o estado da partida é a fonte das opções disponíveis. Categorias e detalhes continuam funcionando. Nenhuma tabela/migração alterada.

## Validação

Dois casos novos PendingActionReopenTest cobrem gust com Pokémon focado, fechar/reabrir repetidamente sem alterar estado, escolha do alvo legal, compra pendente após seleção de categoria, retomada dos controles e conservação60cartas. Um caso existente DirectMatchActionsTest verifica execução de Energia com um toque e Desfazer. Somente esses três casos foram executados, além das verificações offline do corpus. Evidências artifacts/validation/reopen-actions, backup em backup.json. Dados reais usados apenas para leitura e navegação, nunca para confirmar jogadas de teste.

A promoção obrigatória quando não há Ativo também suspende filtros antigos. A primeira passagem confirmou a regressão gust corrigida, mas o teste de compra esperava incorretamente RecordDraw na enumeração de ações: compras físicas são controles dedicados validados por apply. Corrigido o cenário de teste para usar esse fluxo real, sem alterar o motor. Diagnóstico intermediário preservado localmente.


## Entrega confirmada

Três casos aprovados, zero falhas/erros/ignorados (10.685s), build final 4m 46s. Gust com foco antigo, fechar/reabrir repetidamente, escolha legal e promoção obrigatória, compra física por controle dedicado após mudança de categoria, conservação60cartas e Energia com um toque/Desfazer foram verificados em dados isolados. Não houve suíte completa. Verificações offline confirmaram19decks/253referências/imagens. Nenhuma alteração Windows/shared, schema ou estratégia.

Instalado no Tab S7 FE sem desinstalar/apagar dados. Todas as tabelas e preferências idênticas imediatamente após atualizar. A resolução real de gust mostrou os mesmos alvos após fechar/reabrir; nenhuma jogada foi executada. Após navegação, a comparação integral dos JSONs preservou efeito, cartas, histórico, desfazer, posições, resultados e todos os outros campos; somente matchClock pôde mudar pelo tempo ativo da conferência. Aplicativo deixado no início, com partida pausada. Sem validação física no S23.

APK `artifacts/releases/solo-trainer-0.20.39.apk`, 35195002bytes, SHA-256 `f8cab8d1b453f8dd5bd673eb1e8303098a10c48b45ff57e47726e2289d68d61e`. Assinatura `Signer #1 certificate SHA-256 digest: 832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`. Os282arquivos assets/res/raw são idênticos à0.20.38. Backup `C:\Users\xovani\Documents\xovani\Projetos VScode\TCG Solo Trainer\artifacts\backups\before-reopen-actions-20261128-194118.zip`, SHA-256 `83bdb46913e8c54457d183f9cb12adb062df343967ef98e764cfeeb989af7c1d`. Evidências release.json, device-update.json, tablet-ui.json, post-ui-preservation.json e reopened-actions.png locais, sem dados privados dentro do APK.

Arquivos criados: PendingActionReopenTest.kt, scripts validate_reopen_actions.ps1/archive_reopen_actions.py/install_reopen_actions_tablet.py/check_reopen_actions_tablet.py/check_reopen_actions_preservation.py/finalize_reopen_actions.py e este relatório. Alterados: MatchScreen.kt, DirectMatchActions.kt, app/build.gradle.kts, README.md, PROGRESSO.md, CONTEXTO_PROJETO.md e AGENTS.md. Sem migração Room.

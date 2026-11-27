# Android 0.20.25 / código 56 — ações diretas na mesa

Data: 26/11/2026. Base Android 0.20.24/55, Windows 0.2.18 preservado.

DirectMatchActions.kt deixava a ação selecionada em memória e exigia AlertDialog Confirmar jogada antes de submit. Agora o botão chama o mesmo submit existente de MatchScreen, que passa por TrainerViewModel.apply e ConfirmedActionExecution. Não altera regras, ações legais, custos ou motor. A confirmação extra foi retirada para todas as categorias desse painel: Pokémon, Energia, Treinador, Habilidade, Atacar, Recuar e Resolver. Cada botão conserva o alvo do seu LegalAction.

Detalhes abre somente SelectedActionDetails e Fechar, sem caminho de execução. Busy continua desabilitando botões; work do ViewModel já impede operações concorrentes. Confusão continua sorteada automaticamente pelo ViewModel ao atacar. Desfazer permanece. Preservadas as escolhas necessárias e as confirmações de distribuição agrupada, informações físicas, correção/encerramento e Ciente. Os leitores e fluxos legados não foram alterados.

Alterados: DirectMatchActions.kt e app/build.gradle.kts (0.20.25/56), documentação raiz. Novo DirectMatchActionsTest.kt: três casos Robolectric/Compose com ações reais do motor, Energia/Desfazer/60 cartas, Ferramenta com alvo explícito e bloqueio busy/detalhes sem execução. Backup verificado de 637 arquivos em artifacts/validation/android-direct-actions/backup.json. APK e fontes Windows/shared/corpus/schemas/áudio anteriores serão conferidos antes da publicação.

Concluído: testes e build aprovados. Nenhuma instalação em aparelho ou homologação física atribuída.


## Resultado — 26/11/2026

- BUILD SUCCESSFUL em 4min59s, 53 tarefas (24 executadas, 29 atualizadas). Executados somente os três casos DirectMatchActionsTest: zero falhas/erros/ignorados. Testes de Compose no host Android28/Robolectric, com execução real pelo motor. Sem suíte ampla, testes compartilhados/Windows, lint ou instrumentação nesta entrega.
- Ação de Energia executa no primeiro toque, conserva 60 cartas e admite desfazer com auditoria. Ferramenta conserva escolha explícita entre Ativo/Banco e é anexada somente ao alvo escolhido. Busy bloqueia execução; consultar/fechar Detalhes não joga carta; primeiro toque na ação após consulta executa uma vez.
- Assinatura SHA-256 do certificado igual ao APK0.20.24: 832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc. versionName0.20.25/versionCode56. Room3 sem migração. APK antigo preservado.
- 631 arquivos anteriores verificados e preservados; nenhuma mudança em desktop/shared/corpus/schemas/voz. Pacotes Windows0.2.18 intactos. 255 entradas de assets/áudio do APK anterior idênticas; 17 decks completos continuam embarcados, verificação de referências executada no preBuild.
- Avisos de build: compatibilidade de metadados SDK XML3/4, opções kapt/Room e criação redundante de Json em teste antigo. Nenhum erro de compilação ou falha de teste. Não foram atribuídos testes físicos ou preservação medida em dispositivo; atualização mantém assinatura e não altera banco/preferências.

APK: `artifacts\releases\solo-trainer-0.20.25.apk`; 33000282 bytes; SHA-256 `c4e650f63bda9fc16d62e4b97161ffc309d71a93392fa62bd835017c43b09eec`.

Manifesto: artifacts/validation/android-direct-actions-release.json. Publicador scripts/archive_android_direct_actions.py. Hash também em artifacts/releases/solo-trainer-0.20.25.sha256.

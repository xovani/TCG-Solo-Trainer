# Windows 0.2.17 — distribuição de marcadores

Lista rolável de Pokémon permitidos pelas ações legais, com nome/posição e −/quantidade/+. Rascunho local, iniciado em zero e reiniciado quando o estado da partida muda. Botões de confirmação e limpeza fora da lista rolável. Confirmar distribuição aplica todo o lote em uma única gravação e uma única entrada de desfazer.

Distribuição counters exige exatamente o saldo. Munkidori permite escolher até o limite disponível em um único Pokémon; não introduz divisão entre alvos. Quantidades são derivadas da enumeração existente. Avisos de proteção permanecem; o motor valida cada aplicação. Rejeições não persistem lotes parciais. Nenhuma alteração ao executor compartilhado, estratégia, Android, corpus, Piper ou schemas.

Arquivos: DesktopCounterChoices.kt, DesktopActions.kt, DesktopMatch.kt, Main.kt, desktop/build.gradle.kts, DesktopEnergyCounterControlsTest.kt; publicador scripts/archive_windows_counter_distribution.py. Documentação raiz atualizada. Backup verificado de 632 arquivos em artifacts/validation/windows-counter-distribution/backup.json. Releases anteriores preservados.

Validação: três testes selecionados (energia especial preservada; Munkidori com rascunho/confirmar/limite de um alvo; distribuição completa em dois alvos com limites, rejeições, persistência, 60 cartas e desfazer). Resultado final: três casos aprovados, sem falhas/erros/ignorados. Instalador e portátil publicados. Sem testes Android ou instalação em dispositivos. Sem homologação visual manual.


A opção legal finish permanece disponível pelo mesmo botão: se o efeito permitir concluir sem utilização, uma distribuição vazia é aceita com aviso explícito. Essa opção não existe quando o motor exige a distribuição completa. Limpar distribuição somente zera o rascunho; não altera a mesa.

A primeira execução teve dois casos aprovados e uma falha na conclusão opcional vazia do Munkidori: a compilação do código principal já havia iniciado antes do ajuste final, enquanto o teste incluía esse ajuste. Fontes finais sincronizadas e nova compilação dos mesmos três casos iniciada. Resultados iniciais preservados em first.stdout.log, first.stderr.log e first-test-results.xml. Nenhuma regra foi relaxada para resolver a falha.

A segunda execução confirmou a integração da conclusão vazia, mas detectou que o teste reutilizava um snapshot anterior ao desfazer: DesktopStore.saveNext corretamente rejeitou esse estado obsoleto. O teste passou a recarregar a sessão persistida antes da próxima ação. A proteção contra concorrência foi preservada, sem alterar código de armazenamento. Resultados em second-test-results.xml.


## Entrega concluída — 15/11/2026

Compilação final BUILD SUCCESSFUL em 6min58s, 21 tarefas, 5 executadas e 16 atualizadas. Os mesmos três casos selecionados passaram; não foi executada suíte ampla ou testes Android. Nenhum probe adicional de áudio, instalação ou homologação visual manual. Testes usam banco isolado; não modificam partidas reais.

Preservação: 622 arquivos anteriores sem alteração; app/shared/corpus/schemas/Piper iguais ao backup. APK Android 0.20.24 e pacotes Windows 0.2.16 preservados. Verificação inclui recursos completos Piper, manifesto/worker iguais à 0.2.16 e JAR empacotado igual ao compilado. Distribuições incluem os 17 decks, 230 referências/artes e runtime Faber.

Limitação de escopo: a nova lista cobre counters e training-adrena-target. Outras continuações mantêm seus controles existentes. Nenhum novo efeito/restrição/estratégia foi implementado. O overload anterior de distribuição parcial permanece como compatibilidade interna, mas a tela usa exclusivamente o overload por mapa e confirmação completa.

- installer: `artifacts\releases\desktop-0.2.17\solo-trainer-desktop-0.2.17-installer.exe`; 271141376 bytes; SHA-256 `66d2b23da4dd2ffea50181c401c6f327799cea22a89c57fe6b1db77df6fb72a3`.
- portable: `artifacts\releases\desktop-0.2.17\solo-trainer-desktop-0.2.17-windows.zip`; 269407883 bytes; SHA-256 `e6a713644e9df6dba59ac95e3b7e6220d59e260fec06ee0263fe75223c7eff7b`.

Publicador: scripts/archive_windows_counter_distribution.py; hashes também em artifacts/releases/desktop-0.2.17/SHA256SUMS.txt.

# Histórico por participante — Android 0.20.31/62 e Windows 0.2.20

Data:28/11/2026. Preserva a entrega Android0.20.30 (Banco fixo/tela ligada) e Windows0.2.19, todos os19 decks e253 referências/imagens PT.

## Apresentação e metadados

Cabeçalhos nas duas plataformas: `28/11 10:20:30 · JOGADOR · T20` ou `28/11 10:20:30 · BOT · T21`. Windows passou a exibir também data/hora do evento; Android mantém a data/hora já existente. Texto da ação, motivo de correção e origem permanecem. Também se aplica ao histórico Solo Guiado e aos registros experimentais arquivados exibidos no Android.

`GameEvent.actor` é um campo público opcional, padrão null. O executor atribui o participante que está efetivamente agindo antes da transição, inclusive promoção/Prêmios durante o turno adversário e encerramento que muda o turno. `SessionSetup.commit` atribui novos registros que ainda não possuem autor, sem reescrever eventos antigos. Desfazer/finalização e correções manuais possuem autoria explícita; preparações físicas/virtuais são identificadas. Não se usa InformationOrigin como identidade do participante: uma ação do BOT pode ter registro informado pelo usuário.

`presentation/EventHistory` compõe os cabeçalhos sem consultar mãos, Prêmios ocultos ou ordens de baralhos. Para registros antigos sem actor, usa indicação explícita de Prêmio/correção/desfazer quando disponível; nos demais usa o dono do turno a partir de startingPlayer e número do evento. Essa reconstrução é uma classificação de turno, não uma prova infalível da autoria de toda interação histórica sem metadados. O texto histórico e os payloads anteriores não são migrados nem apagados.

Room permanece3 e SQLite Desktop2, sem migração. A versão do conhecimento fixado permanece igual; não há mudanças de regras, custos, estratégias, pontuação, dano, conservação, áudio ou posições do Banco. O novo campo é lido por padrão nas partidas antigas. As duas novas versões transferem .stsession entre si; como o leitor portátil é estrito, arquivos produzidos com o novo campo exigem versão compatível no destino. Pacotes antigos continuam legíveis nas novas versões.

## Auditorias na partida do tablet

1. Turno10: Mega Lucario ex usou Megavalentia após Suplemento Premium Pro contra Talonflame ex DLR88. Resultado270 =270+30−30 de Resistência a Luta. Turno14 sem Suplemento registrou240. Cálculo correto; Cinturão Máximo teve sua jogada desfeita no turno10.
2. Turno20: Okidogi ASC122 usou Acerto de Contas contra Latias ex SSP76. O BOT não pegou Prêmios no turno19. O ataque considera somente os Prêmios pegos no último turno adversário; resultado50 =80+0−30 de Resistência a Luta. Não soma todos os Prêmios pegos na partida.

Nenhuma dessas jogadas exige alterar o motor de dano. As cópias de auditoria são locais, somente leitura, em artifacts/validation/android-fixed-bench/device-audit-* e artifacts/validation/history-actors/okidogi-audit-*. Contêm dados da partida; não integram APK, ZIP Windows ou exportações de conhecimento. Não foram usadas como fixtures de alteração. Nenhuma ação real foi executada por teste.

## Preservação e validação

Backup pré-histórico,898 arquivos: `C:\Users\xovani\Documents\xovani\Projetos VScode\TCG Solo Trainer\artifacts\backups\before-history-actors-20261128-021857.zip`.
SHA-256:`56f0ab2b689128e94d8a2095d309496d821d4d1424fcfafe2fb620741d0c26bd`.

Três casos selecionados em AndroidFixedBenchTest, ampliados com autoria explícita/legada, cabeçalho, encerramento, Prêmio fora do turno e desfazer; mantêm Banco fixo, reabertura, rollback, tela ligada e Suplemento. Incluem Okidogi contra Latias com0/1/2/3 Prêmios no último turno e exclusão de Prêmios antigos, dos dois lados. Os testes executam o mesmo executor Kotlin distribuído no Windows. A suíte completa e a suíte específica Desktop não foram executadas nesta entrega.

Compilação final e publicação concluídas: BUILD SUCCESSFUL em8min05s,3casos/zero falhas. APK Android, runtime portátil e instalador Windows completos com Piper/Faber. Ver logs e STATUS.txt em artifacts/validation/history-actors. Validar assinatura, recursos, JARs, checksums e preservação das versões anteriores antes da entrega. Registrar os hashes no manifesto release.json. 0.20.31 foi publicada, mas não instalada; o tablet ainda usa0.20.30. Surgiu uma correção adicional da moeda, tratada na próxima versão.

Arquivos principais: Models.kt, SelectedRulesEngine.kt, TrainingSession.kt, SessionLifecycle.kt, VirtualBot.kt, PhysicalBot.kt, presentation/EventHistory.kt; HistoryPresentation.kt, MatchScreen.kt, PhysicalMatchScreen.kt, RetiredMatchScreen.kt, TrainerViewModel.kt; DesktopActions.kt e versões/identificação Main.kt; teste selecionado, scripts de validação/publicação e documentação. Não há nova capacidade de cartas ou dependência de serviços externos.

apk: `artifacts\releases\solo-trainer-0.20.31.apk`, SHA-256:`c69240df997727ca720e965cc4e451617815cf697a241a486c02e032a6562aeb`.

installer: `artifacts\releases\desktop-0.2.20\solo-trainer-desktop-0.2.20-installer.exe`, SHA-256:`25b43c09138a054a8c338590c33287e1eca89e62fe1398da826cfc2e030d4e23`.

portable: `artifacts\releases\desktop-0.2.20\solo-trainer-desktop-0.2.20-windows.zip`, SHA-256:`e5859fb9c5b227b85781c8ed1c667186682b0c50903d3b0ecba69eb1add8b8db`.

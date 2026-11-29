# Android0.20.41/72 e Windows0.2.26 — motivo curto da resolução

29/11/2026. Mudança exclusivamente de apresentação. Uma frase acima dos controles explica a ação necessária e sua origem pública, sem repetir o texto completo da carta, o histórico ou quantidades irrelevantes.

## Exemplos e fonte

“Compre 4 cartas porque o BOT jogou Juiz.” Após registrar uma, passa a “Compre 3 cartas”. Habilidades são identificadas pelo Pokémon que as ativou; reações conhecidas de Capacete da Sorte são atribuídas à Ferramenta. Compras doBOT são identificadas como tal, sem expor suas cartas. Não utiliza texto livre dos eventos para determinar origem.

PendingResolutionExplanation em shared/presentation recebe TrainingSession e localizador de nomes. Consulta a etapa pendente e percorre a cadeia contínua de efeitos nos snapshots de Desfazer para identificar a transição inicial. Diferenças tipadas de publicTrainerPlays, botDecisionHistory, usedAbilities e campo público indicam a carta/Pokémon/Energia/Estádio. Reações conhecidas usam anexos/dano públicos anteriores. O limite de30snapshots pode remover a transição inicial; nesses casos, usa somente uma origem BOT compatível do histórico tipado do mesmo turno. Sem evidência, apresenta para concluir o efeito pendente, sem inventar uma carta.

É um resumo de contexto, não outra interpretação de regras. Quantidades vêm da etapa atual. A seleção continua sendo feita pelos controles existentes e validada pelo motor. Não altera a fila, ações legais, contas60cartas, condições, custos, BOTV2 ou tempo. Resumos Ciente/fim de partida não exibem motivo antigo. Sem efeito pendente, não repete uma causa anterior. Não adiciona narração ou confirmação.

## Compatibilidade e escopo

Uma única função serve MatchScreen Android e DesktopActions Windows, com nomes em português dos localizadores existentes. Sem novos campos, schema, migrações ou formatos. Partidas antigas podem exibir a explicação quando conservam informação suficiente; não é preciso iniciar outra partida para esta melhoria. Fechar/reabrir e Desfazer usam os dados já persistidos. Não exige internet.

Arquivos de produto: novo shared/src/main/kotlin/br/com/solotrainer/presentation/PendingResolutionExplanation.kt; integração em MatchScreen.kt e DesktopActions.kt. Versões em app/build.gradle.kts, desktop/build.gradle.kts e Main.kt. Nenhuma alteração em shared/domain, TrainerViewModel, DesktopMatch, bancos, áudio ou corpus. Testes em PendingResolutionExplanationTest.kt; scripts específicos de validação/publicação. Backup completo verificado em artifacts/validation/resolution-explanation/backup.json.

## Validação concluída

Três casos selecionados: Juiz real gerando compra pendente do jogador e contagem restante, round-trip e Desfazer; habilidade Drakloak e reação de Ferramenta; falta de origem, ausência de mutações e preservação de informações ocultas. Fixtures isoladas, sem dados reais. Compilação com -x :app:testDebugUnitTest para respeitar o limite de3casos, sem remover o hook existente. Não declarar suíte completa, homologação de todos os gatilhos ou motor completo.


**Entregue.** Android e Windows mostram acima dos controles uma frase curta com a ação pendente e sua origem: “Compre 4 cartas porque o BOT jogou Juiz.” A quantidade acompanha o restante da resolução. Identifica cartas, habilidades e reações conhecidas por registros públicos tipados; sem evidência suficiente, usa explicação neutra. Não repete o texto completo da carta nem acrescenta confirmação. Funciona também em partidas existentes quando conservam a origem.

Três casos selecionados aprovados (0,760 s), zero falhas/erros/ignorados. Cobrem Juiz no motor real, contagem restante, serialização e Desfazer, habilidade Drakloak, Capacete da Sorte, conservação de cartas, privacidade e ausência de mutações. Build completo em 6 min 15 s; confirmação final dos mesmos três testes em 29 s. Sem suíte completa nem validação manual da interface Windows/Android nesta entrega.

APK 0.20.41/72 instalado sobre 0.20.40/71 no Tab S7 FE; versão conferida pelo gerenciador de pacotes. Todas as tabelas e preferências idênticas após a instalação (20 decks, 5 partidas, 276 referências no catálogo local). Nenhuma jogada executada. Interface do aparelho estava em outro aplicativo na conferência final; não foi interrompida para abrir uma partida. Windows 0.2.26 disponível em instalador e ZIP completo com Piper/Faber, sem instalação Windows.

Motor, estratégia BOT V2, áudio, Room 3/SQLite 2 e formatos persistidos intactos. Os 19 decks, 253 referências/imagens e 282 arquivos de mídia foram conferidos. Backup verificado de 962 arquivos; releases anteriores preservados. Relatório [docs/MOTIVO_RESOLUCOES_02041.md](docs/MOTIVO_RESOLUCOES_02041.md); manifesto/hashes em artifacts/validation/resolution-explanation/release.json. APK em artifacts/releases/solo-trainer-0.20.41.apk e pacotes Windows em artifacts/releases/desktop-0.2.26. Blocos abaixo são históricos.


## Artefatos e integridade

- `artifacts/releases/solo-trainer-0.20.41.apk` — 35227766 bytes; SHA-256 `b7152983683aa1443f1d3aca33ef80f81aec7d6264130c46d34a54d437ca9b93`.
- `artifacts/releases/desktop-0.2.26/solo-trainer-desktop-0.2.26-installer.exe` — 273398272 bytes; SHA-256 `3365fc0d40b55aec01be6b89c5f3597b2c8b659157b30e2d4a11e8a82afd9a58`.
- `artifacts/releases/desktop-0.2.26/solo-trainer-desktop-0.2.26-windows.zip` — 271655228 bytes; SHA-256 `c271143cafcac9994d1b45fe3209037142ab14524ade360bb11cbdbcbf78068a`.

Assinatura Android idêntica à versão anterior. Não houve migração de banco. Evidências privadas de preservação ficam somente na pasta local de validação e não integram os pacotes. A rastreabilidade é limitada pelos snapshots e eventos tipados existentes: gatilhos sem origem verificável recebem motivo genérico, sem atribuição inventada.

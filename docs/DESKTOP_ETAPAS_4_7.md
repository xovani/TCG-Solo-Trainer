# Desktop 0.2.0 e Android 0.20.17 — etapas 4–7

Entrega técnica de 14/11/2026. Estado anterior preservado no backup de 743 arquivos `artifacts/backups/before-desktop-stages-4-7-20261114-111544.zip`, SHA-256 `1C7F770F546B9FFA903BD50D61671D1AF4127178CD93AA142522416665F026CB`. A referência Android 0.20.16 continua em `artifacts/releases/solo-trainer-0.20.16.apk`. Nenhum dispositivo foi instalado, desinstalado ou teve dados apagados nesta entrega.

## Etapa 4 — mesa Windows

- Windows 0.2.0: preparação BOT Autônomo, BOT Virtual e Solo Guiado; dificuldades e seleção de decks, Ativo/Banco, checklist específico. Mesa e painel lateral de ações simultâneos; Ativo central, posições do Banco, artes PT, evolução, anexos, condições, Estádio e Itens públicos do turno.
- Seleção pesquisável por categoria, confirmação/cancelamento próximos, fim de turno fixo, decisão estratégica com justificativa expansível, execução e Ciente no BOT Virtual. No Desktop a condução estratégica é solicitada/confirmada por ação; não foi portado o piloto automático fluido Android.
- Histórico público detalhado, D6/moeda livres com registro, desfazer e encerramento sem apagar histórico. Solo Guiado mantém recomendações físicas conferidas pelo usuário e editor de mesa/contagens; não é um segundo executor de efeitos.
- `DesktopMatch` é orquestração: usa `SelectedRulesEngine`, `ConfirmedActionExecution`, `KotlinStrategicBot`, `BotViewProjector`, `VirtualSessionSetup`, `SoloGuidedTraining`, `PhysicalTraining`, `SessionSetup` e `SessionLifecycle` de `:shared`. Nenhum handler ou estratégia de carta foi duplicado/modificado.
- Legião de Ferro/Fúria Terrestre estavam sendo avaliados apenas no catálogo global, embora usassem referências compiláveis localmente. Corrigido com `KnowledgeCardResolver` e `SessionEffectKnowledge` por sessão, sem instalar/substituir catálogo global. Diagnóstico final: **16 decks completos, 226 referências, 226 artes PT, zero pendências na biblioteca distribuída**.
- Checape aguarda todas as continuações de cartas; compras por efeito continuam disponíveis entre turnos. Salvamento por comparação de digest rejeita ações/janelas desatualizadas sem sobrescrever jogadas.

## Etapa 5 — persistência e transferência

- SQLite JDBC Windows, arquivo próprio `%LOCALAPPDATA%/PokemonTCGSoloTrainer/trainer-desktop.db`, schema **2**. Não reutiliza o banco Android.
- Schema 1: `sessions`, `decks`, `preferences`, `imports`. Migração 1→2 aditiva: `knowledge_revisions`, `knowledge_heads`, `knowledge_history`. Migrações futuras desconhecidas são bloqueadas; não há fallback destrutivo.
- Snapshots completos preservam definições fixadas, histórico, desfazer, dificuldade, zonas virtuais e propostas pendentes. Transações e atualizações otimistas por digest protegem contra falhas/conflitos.
- `.stsession` versão 1 é o mesmo contrato Kotlin nas duas plataformas, com SHA-256 do payload, limite 16 MiB, profundidade 96, validação de modalidade, decks, snapshots/desfazer e conservação das cartas. Não é um pacote de efeitos e não aceita código.
- **Contém mão, ordem e Prêmios do BOT**: transferência explícita, não material para consultar durante treino. A mão privada humana não é solicitada.
- Android: Histórico → transferir partidas; SAF OpenDocument/CreateDocument, prévia e confirmação, sem permissões amplas. Windows: Partidas → importar; Mesa → exportar. Duplicata idêntica é ignorada; revisão diferente do mesmo ID é recusada e a versão local permanece intacta. Não há sincronização automática nem substituição de revisão conflitante.
- `.stknowledge` mantém formato v1 compartilhado e limite 2 MiB/200 definições. Meus decks → Central de Efeitos Windows permite importar/revisar, exportar adicionais ativos, consultar revisões, desativar e reverter. Exige referências locais independentes e o mesmo validador/capacidades do Android. Conhecimento nativo tem prioridade; conflitos não são sobrescritos. Partidas existentes mantêm seus snapshots.

## Etapa 6 — áudio offline

- Os quatro MP3 originais de `app/src/main/res/raw` são empacotados como recursos gerados Desktop; não existe nova fonte editável de áudio/cartas.
- Música alternada em partida, volume persistente, narração opcional e redução para 12% do volume durante fala; resultado toca independentemente de música habilitada. Não toca novamente ao simplesmente retomar partida encerrada.
- Integração Windows Media Player + SAPI, processo oculto, comandos JSON tratados como dados. Não há interpolação de fala em script nem código de cartas externo. Sem API, rede, modelo generativo ou assinatura.
- Voz PT instalada no Windows é requisito da narração; Media Player/SAPI são componentes opcionais para áudio, sem afetar regras. Neste computador, Media Player e voz PT-BR foram encontrados, e o teste real de inicialização/configurações passou.
- Corrigidos na inspeção: fechamento prematuro de SQLite durante recomposição, plugin de serialização necessário ao áudio, codificação UTF-8 com BOM dos helpers PowerShell e contraste dos textos fora de cartões.

## Etapa 7 — evidências e distribuição

- **587 testes Android / 52 suítes; 18 Desktop / 5 suítes; 2 shared / 1 suíte**, zero falhas/erros/ignorados. Lint Android: zero erros e 17 avisos anteriores.
- Desktop: abertura de todos os decks nas três dificuldades (48 preparações), 16 partidas sintéticas completas no Intermediário contra jogador passivo controlado, conservação a cada transição, transferências, SQLite/reabertura, rollback, conflitos, ações inválidas, desfazer, snapshot e conhecimento/reversão, migração e áudio real. Essas partidas não medem qualidade competitiva nem substituem partida física manual.
- Android: dois novos testes Robolectric de importar/retomar/desfazer/idempotência e conflito em banco Room em memória. Toda a suíte anterior foi reexecutada. APK de instrumentação compilado; não executado em aparelho nesta entrega.
- Janela real aberta com banco sintético, mesa/imagens/legibilidade inspecionadas; `artifacts/validation/desktop-ui/mesa.png` e status READY. A validação do controlador revelou erros que foram corrigidos antes de arquivar os pacotes. Não houve partida manual física completa ou homologação de todos os diálogos nas combinações de tamanho/fonte.
- Diagnóstico do executável com runtime incorporado executado offline, exit code 0. Instalador WiX nativo por usuário gerado, mas não instalado neste computador. ZIP portátil inclui runtime, manifesto SHA-256 e instalador PowerShell alternativo por usuário.
- A rotina de empacotamento verificou por comparação com o backup: todos os arquivos anteriores do motor, assets, áudio, Room e chave de assinatura permanecem byte a byte iguais. Apenas código de transferência foi acrescentado ao shared; estratégia/regra antiga não foi alterada. Mesmo certificado Android.
- Log final: `artifacts/validation/desktop-final3-build.stdout.log` (BUILD SUCCESSFUL, 1min38s, 112 tarefas); stderr contém apenas o aviso SDK XML já conhecido. Manifesto: `artifacts/validation/desktop-stages-4-7.json`.

| Artefato | Caminho | SHA-256 |
|---|---|---|
| APK Android 0.20.17/código 48 | `artifacts\releases\solo-trainer-0.20.17.apk` | `17BD21365D0AC49FB525639D51ECD2454245E1D7F1EA87D9796968A1A41A4C40` |
| Instalador Windows 0.2.0 | `artifacts\releases\desktop-0.2.0\solo-trainer-desktop-0.2.0-installer.exe` | `5385B1E030FBAB46A15FFA1696BE176360FA5DF446C179063B024A10BB3C0705` |
| ZIP Windows portátil 0.2.0 | `artifacts\releases\desktop-0.2.0\solo-trainer-desktop-0.2.0-windows.zip` | `B64881668E15301575681E24DC7C2F56D3655FCAA9C92A0EC6D8354A54EEE613` |

## Arquivos principais criados/alterados

- `shared/src/main/kotlin/br/com/solotrainer/domain/SessionTransfer.kt` (único arquivo novo no motor compartilhado; 60 arquivos anteriores preservados).
- `desktop/src/main/kotlin/br/com/solotrainer/desktop/`: `Main`, `DesktopGameData`, `DesktopMatch`, `DesktopStore`, `DesktopSetup`, `DesktopActions`, `PhysicalBoardEditor`, `DesktopKnowledge`, `DesktopKnowledgePanel`, `DesktopAudio`, `DesktopSmoke`, `DesktopUiSmoke`.
- `desktop/src/main/resources/windows-audio.ps1`, `desktop/build.gradle.kts` (SQLite, serialização, runtime e instalador).
- Novos testes Desktop: `DesktopMatchTest`, `DesktopGamesTest`, `DesktopKnowledgeTest`, `DesktopAudioTest`; teste de fundação preservado.
- Android: `SessionExchangeControls.kt`, `TrainerViewModel.kt`, `SoloTrainerApp.kt`, `VirtualConductionUiTest.kt` e versão em `app/build.gradle.kts`. Nenhuma alteração em TrainerDatabase ou migração Room.
- Scripts `package_desktop_020.py`, `install_desktop_user.ps1`, `capture_desktop_window.py`; relatórios e documentação.

## Limitações e próximas validações

- Nenhuma promessa de suporte a qualquer carta: novas mecânicas continuam exigindo implementação/testes em `:shared`. Desktop importa listas e usa o corpus incorporado; não foi acrescentado download geral de novas referências/imagens no Windows.
- Solo Guiado Windows prepara inicialmente sem compensações extras de mulligans; o Android mantém seu fluxo completo existente. O editor exige reconciliação humana das zonas e não executa efeitos físicos.
- BOT Desktop é conduzido por solicitação/confirmação de cada ação; piloto automático fluido e agrupamento avançado de ações Android não foram portados nesta entrega.
- Conflitos de revisão de partida ou conhecimento são recusados, sem resolução automática por substituição. Não existe sincronização contínua entre dispositivos.
- Homologar instalador em outro Windows, transferir uma partida real por SAF e realizar partidas físicas completas, incluindo Solo Guiado, áudio perceptivo, fontes ampliadas e todos os seletores. Não declarar essa homologação executada nesta entrega.

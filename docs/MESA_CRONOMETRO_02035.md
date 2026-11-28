# Android0.20.37/68 e Windows0.2.22 — mesa adaptável e cronômetro

Data28/11/2026. Desenvolvimento autorizado: corrigir corte da mesa Android e adicionar relógio em ambas as plataformas. Usuário aprovou50min regressivos, pausa fora da mesa e aviso sem encerrar automaticamente.

## Layout Android

Diagnóstico por screenshot do Tab S7 FE: coluna externa rolável com mesas dimensionadas por orçamento incompleto; segundo lado ficava cortado. Área principal agora possui duas mesas com altura dividida, cada uma limitada à sua área real. Medidas das cartas reservam espaço para cabeçalhos, dano/Energias/Ferramenta/condições e controles. Barra em linha compacta em alturas menores; nunca sobrepõe a área medida da mesa. Celular deitado usa lados paralelos; em pé usa alturas divididas. Ampliação, anexos, vagas fixas e ações preservados. Detalhes ampliados/Estádio/Itens acessíveis em painel; tablet mantém faixa lateral. Fontes muito ampliadas e áreas extremas têm rolagem local de segurança, sem esconder funcionalidades.

## Relógio compartilhado

MatchClock é metadado opcional de TrainingSession, não GameState. Legados iniciam50:00 ao abrir na versão atual; não inferir tempos passados por timestamps de histórico. Tempo monotônico enquanto mesa em primeiro plano, com checkpoints nas transições e ao sair/pausar. Repaint a cada segundo não grava o banco. Reiniciar/reabrir não cobra horas fora do aplicativo. Desfazer não devolve tempo; permanece separado dos snapshots de cartas. Encerramento real congela o relógio;50min apenas avisa e permite continuar.

BOT Virtual recebe estimativas por decisão: Básico6s, evolução8s, Energia6s, Treinador18s, habilidade10s, ataque12s, recuo8s, escolha de efeito2s, outras1s. São estimativas explícitas, não medição humana ou regra oficial. Em cada turno cobra-se max(tempo real, soma das estimativas), sem duplicar espera/processamento. BOT Autônomo com representação física e Solo Guiado usam tempo real. Resumo Ciente pausa, para não consumir o turno do jogador enquanto escuta o BOT. Turno é identificado por TurnState.actor, não actingPlayer de interações incidentais. Cabeçalho mostra último turno concluído, nome JOGADOR/BOT e sinaliza estimativa quando aplicável.

Android usa lifecycle ON_RESUME/ON_PAUSE. Windows usa página mesa e foco da janela; perder foco pausa. Interface permite consultar explicação do cronômetro. Não muda estratégia, legalidade, efeitos ou vitória. Importação valida limites dos metadados; .stsession novo exige versão de destino que conheça matchClock, pois leitores anteriores são estritos.

## Persistência e compatibilidade

Room3, SQLiteDesktop2, migrações e tabelas inalterados. Snapshot por partida e mapas físicos preservados. Leituras Android grandes continuam em blocos BLOB256KiB. Windows mantém controle de conflito por digest; UI serializa captura de sessão dentro do mutex para evitar checkpoint concorrente obsoleto.

Backup verificado de930arquivos antes da alteração em artifacts/validation/layout-clock/backup.json. Nenhum arquivo/release/cache removido. Corpus único preservado:19decks/253referências/imagens PT, Piper/Faber no instalador e ZIP Windows.

## Validação

Três casos selecionados em MatchLayoutClockTest: aritmética/estimativas/pausa/desfazer/serialização; Room legado grande/reabertura/cartas; limites dos dois lados/barra/celular/tablet/fonte ampliada/vaga. Compilação e verificação final concluídas; resultados e limites detalhados abaixo. Não foi executada a suíte completa. Relatórios em artifacts/validation/layout-clock.

## Ajustes encontrados na conferência física

A primeira compilação foi interrompida por aspas de texto multilinha; corrigidas antes da publicação. Três testes da revisão0.20.35 passaram e Windows0.2.22 foi compilado/publicado. A conferência no tablet0.20.35 mostrou que diminuir a largura do Ativo fazia HP/Ferramenta ocuparem duas linhas, escondendo o contador inferior. Artefatos e imagens intermediárias preservados. Final Android0.20.37/68 mantém a largura legível, cabeçalhos/contadores fixos e rolagem somente no corpo de cada lado. Teste de layout ampliado, dentro do mesmo terceiro caso, com Energias/Ferramenta e verificação dos dois contadores. Relógio centralizado entre status e saída. Windows0.2.22 mantém o mesmo cronômetro e seus pacotes completos; não é necessário regenerá-los para o ajuste exclusivamente Android.

## Ajustes estéticos solicitados durante a entrega

Título completo Pokémon TCG Solo Trainer permanece visível em todas as larguras; barra estreita distribui título/saída e status/relógio em linhas, barra larga mantém relógio central. Nomes de Pokémon/Estádio/Treinadores não usam reticências nem limite fixo de linhas na mesa. Botões principais maiores, com mínimo52dp, repartem toda a largura. Nas posições largas, anexos/dano/Energias/condições ficam à direita da imagem, liberando altura para a carta maior. Ferramenta aparece em miniatura clicável; condições vêm antes da miniatura e popup continua completo. Posições estreitas mantêm apresentação adaptável e rolagem local quando necessário. Teste de layout verifica título, ausência de reticências por TextLayoutResult, anexos laterais e tamanho dos controles dentro do mesmo terceiro caso.

## Resultados finais e limites de validação

Três casos selecionados MatchLayoutClockTest aprovados, zero falhas/erros/ignorados;28,568s. O terceiro cobre tablet, celular deitado/em pé, fonte1,5, título completo, TextLayoutResult sem reticências, anexos laterais, alvo de toque52dp, contadores visíveis e acionamento da vaga. Teste de celular ajustado para buscar o texto na árvore não mesclada do cartão clicável; a falha intermediária foi do seletor de teste. Logs intermediários preservados. Compilação Android final BUILD SUCCESSFUL em9min25s (complete.stdout.log); Windows em8min07s (final.stdout.log).

Tab S7 FE/[identificador local omitido]: adb install -r67→68, sem desinstalação;10tabelas/preferências idênticas antes/depois da atualização. Screenshot android-after.png inspecionado: título integral, nomes completos, relógio central, anexos à direita, cartas maiores e duas contagens acima dos controles. Miniatura de Balão de Ar abriu a carta ampliada (ui-tool-popup.xml); detalhes continuam acessíveis. Após a conferência, post-ui-preservation.json confirma que só matchClock mudou: estado das cartas, histórico, undo, posições e todas as demais tabelas/preferências idênticos.20decks/1partida/276cache preservados. Nenhuma jogada real executada. Partida deixada pausada na tela inicial. Anterior mostra travessão nesta partida antiga até terminar o primeiro turno cronometrado; não se inventaram durações passadas.

Windows compilado, verificação offline19decks/253referências/imagens e hashes/runtime Piper/Faber confirmados nos dois pacotes. Não foi instalado nem exercitado visualmente no Windows nesta entrega; não houve teste físico no S23. Os cenários de celular foram simulados por Compose/Robolectric. O motor continua parcial para cartas fora da cobertura; nenhuma nova regra/estratégia foi implementada nesta entrega. Encerramento abrupto pode perder o intervalo desde o último checkpoint; saídas normais/pausa e operações salvam o tempo. Estimativas não são durações oficiais ou medidas de jogadores humanos.

## Arquivos e preservação

Novos principais: shared/domain/MatchClock.kt; Android ui/MatchClockDisplay.kt, PokemonSideAttachments.kt e teste MatchLayoutClockTest; DesktopMatchClock.kt. Modificados: TrainingSession.kt e SessionTransfer.kt (somente metadado/validação), TrainerViewModel/MatchWorkspace/Layout/SoloTrainerApp/CompactBattleTable/PhoneBattleTable/MatchAdaptiveSizing/PokemonStatus/TableSideRail; DesktopMatch/Main e versões Gradle. Manifesto release.json lista caminhos completos e arquivos alterados; nenhum anterior foi removido. Sem migrações ou tabelas novas; TrainerDatabase/DesktopStore e seus schemas preservados. Estratégia, executores e corpus nativo byte a byte iguais ao backup, excetuando os modelos de sessão/validação de tempo explicitamente autorizados.

Backup: artifacts/backups/before-layout-clock-20261128-101839.zip,930arquivos verificados; SHA256aac28dc0e0391a4af03bcc286a94ee5ead8ff7a02b3cb4932a4493b8ca01b63a. APKs0.20.35/36 e relatórios/imagens intermediários preservados, sem substituir releases anteriores. Artefatos finais abaixo; a extensão .apk não usa Debug no nome. Assinatura Android permanece832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc.

- artifacts\releases\solo-trainer-0.20.37.apk — 36103544bytes; SHA256 a6217f7b758648576d0d38a9e73b7621f81441a3db9b1b480d459424d3975a86.

- artifacts\releases\desktop-0.2.22\solo-trainer-desktop-0.2.22-installer.exe — 273299968bytes; SHA256 1bb980345228f6e425f05c151def051228f15064c1aa9020d2d746b9bd9e6533.

- artifacts\releases\desktop-0.2.22\solo-trainer-desktop-0.2.22-windows.zip — 271558990bytes; SHA256 464d3463ea8e122e0765b05a2e8abbb1da16ae2362e91e3377a7885347264c8b.

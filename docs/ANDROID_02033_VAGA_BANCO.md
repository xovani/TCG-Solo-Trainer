# Android 0.20.34 / código 65 — vagas do Banco

Data: 28/11/2026. Windows0.2.21, motor Kotlin compartilhado, estratégia, corpus, áudio e schema Room3 preservados.

## Diagnóstico da partida real

Cópia somente leitura do tablet SM-T735/[identificador local omitido] no turno26. Quatro Pokémon no Banco, posição física4 vazia após promoção de Mega Lucario ex; Solrock permanece na5. Treze cartas na mão, sem efeito, compra ou Prêmio pendente. Menu Minha jogada apresenta Básicos legais; não foi executada jogada na partida real. Células vazias de Phone/Compact/Physical eram visuais e não possuíam callback. Acesso ao menu existente foi verificado por navegação ADB, sem selecionar ações.

## Comportamento implementado

- Tocar numa vaga da mesa abre somente as ações legais de baixar Básicos para aquela posição. Limites, contagem de cópias e demais requisitos continuam sendo do motor.
- Menu Minha jogada → Pokémon continua disponível; oferece Primeira vaga ou uma posição vazia específica. Botões indicam a posição de destino. Escolher Energia, Ferramenta ou outra ação não reutiliza indevidamente a intenção de baixar Básico.
- Escolha executa no clique, sem nova confirmação. Outros Pokémon permanecem nas posições atuais. Estado da partida reseta a seleção após cada transição.
- Slot é metadado de apresentação, não uma ação arbitrária externa. ViewModel exige ReportPlayBasic e vaga válida; repositório revalida novo instanceId, ausência de ocupante anterior e unicidade. Estado e mapas são gravados em uma linha Room; cache só muda após a gravação.
- Retomada e Desfazer preservam a posição escolhida. Eventos novos de baixar Básico usam o histórico público com posições físicas; não reescrever eventos antigos.
- Solo Guiado conserva seu fluxo próprio de declarações físicas; nenhuma conversão de partidas/modos.

## Arquivos

Alterados: app/build.gradle.kts; data/TrainerDatabase.kt; ui/AndroidBenchPresentation.kt, MatchScreen.kt, DirectMatchActions.kt, PhoneBattleTable.kt, CompactBattleTable.kt, PhysicalTablePanel.kt, TrainerViewModel.kt; AndroidFixedBenchTest.kt. Scripts específicos de validação/publicação/atualização; documentação/contexto/progresso. Nenhuma migração ou dependência nova.

## Preservação e validação

Backup individual verificado em artifacts/validation/bench-vacancy/backup.json. Auditoria privada local em artifacts/validation/bench-vacancy/audit-*; nunca incluir cópias de banco na distribuição. Três casos agrupados selecionados: motor+Room/reabertura/desfazer, ViewModel/ocupação/conservação, Compose celular+tablet/toque/menu e tela ligada. Compilação/verificação final e instalação concluídas; resultados em release.json/device-update.json/tablet-ui.json. Não houve suíte completa nem mudança/validação de interface Windows nesta entrega.

## Ocorrência durante validação

A primeira execução dos três casos falhou em uma asserção de texto do histórico: o mapa já tinha Banco5, mas a descrição ainda usava Banco3. Código final substitui somente os detalhes públicos dos eventos recém-gerados pelo formatador Android com posições físicas. Primeiros logs final.stdout.log/final.stderr.log preservados; repetição dos mesmos casos sobre a revisão final em verified.stdout.log/verified.stderr.log. Não instalar o APK intermediário.

## Leitura de partidas longas

Ao retomar no dispositivo real após a primeira atualização, o Android rejeitou a leitura da linha inteira: Row too big to fit into CursorWindow. A cópia preservada tem 4.160.869 caracteres /4.213.341 bytes no payload. A lista e a consulta da sessão agora leem somente cabeçalho pequeno e blocos BLOB de256KiB, dentro de uma transação de leitura. Decodificar UTF-8 somente depois de juntar os bytes evita corromper acentos/emoji nas fronteiras. Gravação permanece atômica na mesma linha, sem converter ou reduzir histórico/desfazer e sem mudar tabelas/Room3.

Incluído no primeiro dos mesmos três casos: payload sintético >2MiB com acentos/emoji, listagem, busca, fechamento/reabertura e nova gravação. APK técnico0.20.33/64 preservado como artefato intermediário; final0.20.34/65 instalado e conferido. Resultados aprovados em complete.stdout.log.

## Resultados finais

- Três casos selecionados aprovados; zero falhas/erros/ignorados;40,064s. Compilação final BUILD SUCCESSFUL em7min09s. Não executada a suíte completa. Projeção SessionHeader não é entidade: nenhuma alteração de schema/migração.
- Reabertura real do payload4.213.341bytes confirmada no Tab S7 FE. Navegação ADB conferiu Minha jogada → Pokémon → Banco4 e toque na vaga4, mostrando somente Básicos nesse segundo caminho. A partida foi deixada no turno26; nenhuma ação de jogo executada. Colocação efetiva validada nos bancos isolados, incluindo vaga5 enquanto vaga2 está livre, gravação/reabertura/desfazer, rejeição de posição ocupada e fallback automático.
- Atualização adb install -r:64→65, Success, sem desinstalação. Todas as10tabelas/preferências idênticas antes/depois da instalação e da navegação.20decks/1partida/276cache preservados. Janela mantém FLAG_KEEP_SCREEN_ON.
- Motor shared e todo o código/recursos Windows byte a byte iguais ao backup; problema CursorWindow é Android.19decks/253referências/imagens PT e282entradas assets/áudio anteriores preservados. Mesma assinatura SHA256832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc.
- APK artifacts/releases/solo-trainer-0.20.34.apk;35.145.846bytes; SHA25641b5e7ee05b270c5b984494a38f908d6320f286b572d59e6bc7ec487dfea174d. APK0.20.33 e relatórios intermediários preservados separadamente; usar0.20.34.
- Backup artifacts/backups/before-bench-vacancy-20261128-093131.zip:923arquivos verificados, SHA256e297d5cd378b595b88bc97cb28cdb014d3c9b036b72d5f8b46ae4d9e0d9e3248. Nenhum arquivo anterior ausente. Releases estáveis anteriores preservados.
- Scripts: validate_bench_vacancy.ps1, archive_bench_vacancy.py, install_bench_vacancy_tablet.py, check_bench_vacancy_tablet_ui.py e verify_bench_vacancy_data.py. Metadados técnicos separados da distribuição; cópias dos bancos permanecem locais e privadas.

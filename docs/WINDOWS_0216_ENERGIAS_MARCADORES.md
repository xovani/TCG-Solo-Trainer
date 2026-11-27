# Windows0.2.16 — Energias especiais e marcadores

Estado: concluído em15/11/2026. Android0.20.24/código55 intacto.

## Energias

DesktopEnergyBadges mantém o agrupamento legado por tipo como utilitário, mas a mesa usa attachedEnergyMarks. Energias básicas confirmadas (categoria Energia, limite60 e tipo conhecido) permanecem circulares/por tipo. Especiais confirmadas ficam separadas por impressão: quadrado arredondado vermelho com R para efeito rocket-energy, estrela roxa para as demais. Metadados insuficientes resultam em ?, sem inventar tipo, efeito ou suporte.

Badges contam cartas físicas, nunca unidades de Energia. Uma Energia da Equipe Rocket representa uma carta mesmo fornecendo duas unidades conforme o motor. Tooltip informa classificação, nome PT quando disponível, coleção/número e quantidade; clique na especial abre detalhes da carta existentes. Não há cálculo novo de custos/unidades e nenhum efeito foi habilitado por aparência.

## Quantidade de marcadores

DesktopCounterChoices agrupa somente ações legais dos estágios counters e training-adrena-target. Cada alvo tem um botão com quantidade explícita, equivalência10 de dano por marcador e controles +/−. Controles apenas escolhem a quantidade; o botão executa. Quantidades são limitadas àquelas permitidas. Opção finalizar continua acessível.

Munkidori usa uma ação já enumerada com opção1/2/3, conforme dano disponível; um alvo escolhido conclui essa etapa. Não permite repartir uma única escolha de Munkidori em vários alvos. Origem é identificada como Retirar marcadores de; alvos protegidos exibem aviso pelo mesmo RulesSupport usado no motor.

Na distribuição comum, o jogador pode colocar parte do saldo em um alvo e seguir escolhendo para os restantes. DesktopMatch.distributeCounters recompõe o lote com ações unitárias legais, reconsultadas/aplicadas pelo motor; persiste somente no final e cria uma entrada de desfazer. Erro/quantidade inválida não salva lote parcial. Desfazer restaura estado e preserva histórico/auditoria existentes. BOT mantém sua estratégia; descrições de decisões também passam a explicitar a quantidade.

## Escopo e preservação

Arquivos Windows: DesktopEnergyBadges.kt, DesktopTable.kt, DesktopCounterChoices.kt novo, DesktopActions.kt, DesktopMatch.kt, Main.kt, desktop/build.gradle.kts e DesktopEnergyCounterControlsTest.kt novo. Nenhuma alteração em app, shared, schemas, catálogo ou Piper/áudio. Backup verificado629 arquivos em artifacts/validation/windows-energy-counters/backup.json; APK0.20.24 e instalador0.2.15 preservados.

## Validação

Somente três casos selecionados: distinção/contagem de especiais; Munkidori com quantidades, execução e desfazer; distribuição comum com60 cartas, rejeição atômica e desfazer. Primeira execução passou nos dados/execução e falhou em duas comparações de estado completo do desfazer: o projeto conserva eventos anteriores e adiciona auditoria. Expectativa corrigida para comparar todo o estado restaurado exceto essa trilha, verificando também o registro de desfazer. Não foi alterada a implementação compartilhada de desfazer. Resultado inicial preservado em first-test-results.xml; rodada final aprovada.

Compilação/publicação usa T e TEMP/TMP=T:/jp. Gerar instalador e portátil completos com Piper/Faber preservado. Não compilar ou instalar APK Android e não executar testes/probes extras. Nenhuma homologação visual manual atribuída nesta etapa.

## Resultados finais

- Três casos de DesktopEnergyCounterControlsTest aprovados, zero falhas/erros/ignorados. Executados somente esses três casos; não houve suíte Android/shared nem probe nativo extra.
- `final.stdout.log`: BUILD SUCCESSFUL em5min21s, createDistributable/packageExe gerados. Testes verificam quantidades exatas, limites de +/−, IDs legais, estado após execução, rejeição sem persistência parcial,60 cartas e desfazer com auditoria.
-619 arquivos anteriores comparados e preservados; app, shared, dados, schemas e áudio inalterados. Nenhuma migração ou edição de partidas reais. APK0.20.24 SHA-256 `632c8813167b76b877b5e508f7cb2eaec11a3cac8c522521b9b464364fa7ef07` permanece igual ao backup. Sem compilação, instalação ou testes Android.
- Worker/manifestações de integridade Piper comparados também com o ZIP0.2.15 e permanecem iguais. Pacotes completos mantêm Faber/runtime/licenças, sem depender de Python instalado. Não houve nova síntese de validação além dos três testes desta mudança.
- Fontes anteriores alteradas: DesktopEnergyBadges.kt, DesktopTable.kt, DesktopActions.kt, DesktopMatch.kt, Main.kt e desktop/build.gradle.kts, além da documentação. Criados DesktopCounterChoices.kt e DesktopEnergyCounterControlsTest.kt. Motor compartilhado e política do BOT byte a byte iguais.
- Sem homologação manual da interface; controles Compose foram compilados e suas escolhas/modelo testados com dados isolados.

- installer: `artifacts\releases\desktop-0.2.16\solo-trainer-desktop-0.2.16-installer.exe`, 271141376 bytes; SHA-256 `93ed8f814976509f37c3f7a33f51de019a0611cd754f7296d344ad0ecb4e6859`.
- portable: `artifacts\releases\desktop-0.2.16\solo-trainer-desktop-0.2.16-windows.zip`, 269405485 bytes; SHA-256 `cd34d4e94b5495f0b2d8442120edf0c74486e147e65ec462398e8d983b15a576`.

Manifesto: `artifacts/validation/windows-energy-counters-release.json`. Publicador: `scripts/archive_windows_energy_counters.py`, sem sobrescrever releases anteriores. Limitação: controles agrupados reconhecem os estágios nativos counters e training-adrena-target; outros efeitos preservam suas ações existentes. Aparência especial não equivale a suporte integral de regras de uma carta desconhecida.

# BOT estratégico V2 — Android0.20.40/71 e Windows0.2.25

29/11/2026. Evolução autorizada da estratégia compartilhada, com preservação de partidas e regras de cartas. Não se declara desempenho equivalente a jogador profissional.

## Política por sessão

TrainingSession.botPolicyVersion tem default1 para registros antigos. MatchSeriesRules.configure marca novas partidas como2; a continuação de MD3 herda a versão da fonte. Desfazer mantém o metadado fora do GameState. Os três pontos de solicitação (Android decisão/prefetch de marcadores e Windows) passam a versão da sessão. Importação valida1..2; formato de arquivo novo exige leitores atualizados. Room3/SQLiteDesktop2 sem migração.

A política anterior está congelada em LegacyStrategicBot.kt: somente nome/visibilidade mudaram, conferidos contra o backup. KotlinStrategicBot é a fachada. V1 preserva os três níveis históricos. Em V2, Aprendiz é preservado e Intermediário chama a avaliação CompetitivoV1 com o mesmo orçamento e sorteio, ajustando somente o rótulo da justificativa. Demonstrações antigas mantêm compatibilidade. Solo Guiado não recebe um novo jogador automático.

## Novo Competitivo

CompetitiveTurnPlanner usa o executor existente para simular ações conhecidas e escolher exclusivamente um actionId da lista recebida. Recalcula o plano após cada ação real; nenhuma sequência sintética é aplicada diretamente na partida. Custos, turnos, anexos, restrições e efeitos continuam sob SelectedRulesEngine.

Busca em feixe até8ações no mesmo turno, encerrando cedo quando encontra fechamento conhecido. O orçamento padrão total permanece240nós/100ms/feixe4; configurações permitem no máximo2048nós/500ms/feixe8. Um quarto do orçamento é reservado à política-base como fallback; a busca adicional compartilha o limite total de tempo/nós. São limites cooperativos: uma operação já iniciada pode ultrapassar ligeiramente o prazo, não se promete tempo rígido em todo hardware.

Vitória conhecida tem prioridade sobre ganhos menores de campo. O avaliador desconta gastos de cartas/recuo, considera Prêmios, atacantes e ameaça de nocaute por atacantes adversários já preparados e públicos. Banco adversário só conta como resposta imediata quando o Ativo adversário está ausente (promoção gratuita); não inventa recuo, Energia ou Ordem da Chefia na mão do jogador. Continuações ainda pendentes impedem anunciar fechamento como confirmado. Não é minimax completo nem previsão da mão adversária.

StrategicDeckPlan identifica mecânicas disponíveis: dano distribuído, Equipe Rocket/quatro em campo, mão/Alakazam, cópia/Zoroark do N, Energia no Banco/Lucario e Energias/Planta. Decks restantes utilizam avaliação genérica e conhecimento nativo. São perfis por mecânica, não19roteiros completos de torneio. O atacante preferido legado é preservado para manter compatibilidade; os novos bônus complementam a avaliação. Planos não habilitam cartas ou efeitos ausentes.

Referências pesquisadas: [guia oficial Mega Lucario](https://www.pokemon.com/uk/features/pokemon-tcg-deck-list-and-strategy-building-a-mega-lucario-ex-deck) e [análise oficial Worlds2025, incluindo Dragapult](https://www.pokemon.com/uk/features/2025-pokemon-tcg-world-championships-power-rankings). A pesquisa orienta princípios; nenhum serviço de internet participa das decisões no aplicativo. Resultados de torneios não foram convertidos automaticamente em treinamento de modelo.

## Informação pública e limites

BotView ganha apenas metadados públicos de Prêmios, uso de Energia Legado e uma continuação tática completa e restrita. TacticalBotProjection só aceita filas curtas de etapas BOT determinísticas permitidas, sem chosen/ordered e com alvos públicos. Não projeta deck, Prêmios ocultos, semente, eventos livres ou mão do jogador. Buscas, compras, moedas e outras continuações desconhecidas encerram a expansão. Moeda continua aleatória na política original, sem escolher resultado favorável.

A avaliação não simula respostas ocultas, não conhece compras futuras e não cobre planejamento profundo de todos os efeitos. Quando a continuação não é representável com segurança, usa a política anterior. Ausência de suporte de carta continua bloqueada pelo motor. As capacidades de execução das cartas não foram alteradas nesta entrega.

## Preservação e arquivos

Backup verificado de955arquivos antes da mudança, manifesto artifacts/validation/competitive-v2/backup.json. Releases anteriores preservados. Nenhum cache/SDK/build/assinatura/banco removido. Novos LegacyStrategicBot.kt e CompetitivePolicyV2Test.kt; KotlinStrategicBot.kt substituído pela fachada/planejador. Models.kt altera BotView/projetor, não GameState. BotDecisionProvider.kt acrescenta plano/versão. TrainingSession.kt, MatchSeries.kt, SessionTransfer.kt e as chamadas Android TrainerViewModel/Windows DesktopMatch fazem integração de metadados. Versões nos Gradles e Main.kt. Documentação atualizada. Sem dependência nova.

## Validação concluída

Somente três casos selecionados compartilhados. Comparam novo Intermediário com CompetitivoV1, metadados/round-trip/desfazer/MD3, sequência de Energia+três Suplementos antes do ataque vencedor, IDs legais, conservação60cartas, privacidade por permutação de zonas ocultas, moeda nativa, bloqueios, reprodutibilidade e muitas ações com limite de nós/tempo. O cenário de fechamento usa o orçamento padrão dos aplicativos. Não é uma medição de taxa de vitórias dos19decks.

Diagnósticos intermediários preservados: ambiguidade Kotlin sumOf de constante corrigida; cenário de moeda ganhou sourceId nativo válido. Uma compilação própria foi interrompida por PID para incluir a proteção final de fechamento; nenhum aplicativo do usuário foi encerrado e nenhum artefato intermediário publicado. Compilação definitiva em final2.stdout.log/final2.stderr.log; conferir PID build.pid antes de repetir.


## Entrega e resultados

Três casos compartilhados aprovados (2.923s), zero falhas/erros/ignorados. Fechamento com orçamento padrão dos aplicativos; correspondência exata IntermediárioV2/CompetitivoV1 com semente/tempo fixos; versão por sessão/JSON/Desfazer/MD3; informação oculta, moeda e limites em mais de100ações. Todos os60cards conservados na sequência executada. A prova de privacidade compara vistas/decisões ao permutar zonas ocultas e sementes do sistema, sem fornecê-las ao provedor.

APK e pacotes Windows compilados. A passagem final2 terminou suas tarefas assembleDebug/packageExe, mas foi interrompida antes do finalizador Android, que iniciaria uma suíte inteira. Para respeitar o limite de três casos, a confirmação final3 usa explicitamente -x :app:testDebugUnitTest e termina BUILD SUCCESSFUL em27s. Não se removeu o hook do projeto nem se declarou aprovação da suíte completa. A compilação de classes de outros testes na passagem anterior não significa que esses testes foram executados.

APK instalado com install-r no Tab S7 FE (SM-T735/[identificador local omitido]), mesma assinatura, sem desinstalar/limpar. Todas as tabelas e preferências idênticas antes/depois. Conferência limitada à inicialização; nenhuma decisão em jogo real ou nova partida iniciada. Windows não foi instalado nem houve teste manual da GUI nesta entrega. Nenhuma partida real serviu de teste destrutivo.

Arquivo LegacyStrategicBot conferido contra a política do backup após somente renomear/abrir visibilidade dos auxiliares. Prefixo de Models anterior a BotView, incluindo GameState, é idêntico. Executores de cartas, Room e corpus protegidos por hash. Android/Windows empacotam o mesmo shared compilado; JARs do Windows correspondem aos arquivos compilados e DEX contém fachada, Legacy e planejador. São preservados282assets/áudios do APK anterior,19decks/253referências/artes e Piper/Faber idêntico ao0.2.24. Sem dependência nova ou migração.

| Artefato | SHA-256 | Bytes |
| --- | --- | --- |
| `artifacts/releases/solo-trainer-0.20.40.apk` | `36aa7fdfc4b281a972110e2bbdfb2fb2c4de7f0e950895e99920dbfc07ebde21` | 35211382 |
| `artifacts/releases/desktop-0.2.25/solo-trainer-desktop-0.2.25-installer.exe` | `656dbf8ee884526cfbb298b12a9ce631b7e8e454788b2224a058e154c9de99b4` | 273385984 |
| `artifacts/releases/desktop-0.2.25/solo-trainer-desktop-0.2.25-windows.zip` | `9141a527034987c042de57cc4428c391a72e78332588bc5af1dfc029c18881aa` | 271642364 |

Backup `<PASTA_DO_PROJETO>\artifacts\backups\before-competitive-v2-20261129-100154.zip`, SHA-256 `a023c33c8b9178543418cc75eb850c5aa9b6caa3b8e555dc31b81a83e5d8571f`. Arquivos alterados e preservação: release.json; instalação: device-update.json. Dados privados locais fora dos pacotes.

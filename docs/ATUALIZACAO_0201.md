# Atualização 0.20.1 — posições, efeitos visíveis e histórico

Implementação compilada, instalada e testada no S23 Ultra SM-S918B; código Android 32, Room 3. Referência oficial 0.20.0/código 31 preservada. APK completo: `artifacts/releases/solo-trainer-0.20.1.apk`, mantendo todos os sete decks e 140 referências PT/EN.

## Recuos e trocas

O defeito era remover o alvo do Banco e acrescentar o antigo Ativo ao fim. `BenchPositions.kt` passa a trocar com o índice selecionado. Os demais Pokémon conservam suas posições. Promoção com Ativo vazio remove somente o alvo; não cria carta ou posição ocupada fictícia.

Usado por `DeckEffects`, `SelectedRulesEngine`, `RocketEffects`, `DialgaEffects`, recuo legado em `TrainingRulesEngine`, projeções de `KotlinStrategicBot` e editor físico em `PhysicalMatchScreen`. Custos, anexos, limpeza de condições e particularidades continuam nos handlers existentes; os pesos e prioridades do BOT não foram alterados. Partidas antigas conservam sua ordem salva; a atualização não tenta adivinhar a disposição física anterior.

## Opções e efeitos em vigor

`ActionPresentation` usa Jogar, Evoluir e Ligar diretamente, sem “Declaro”, nos rótulos da lista humana. Identificadores e validações permanecem iguais.

`BoardEffectSummary` projeta apenas campo público e conhecimento fixado da partida. `PhysicalTablePanel` abre **Anexos e condições** também quando existe efeito contínuo reconhecido sem anexos ou condições especiais. Dentro da seção, **Efeitos em vigor** identifica fonte, posição, alvos e restrições.

Inclui proteções do Articuno, redução de Bronzong, recuo de Metagross, restrição do Mewtwo, redução de custo da Ursaluna, bônus do Kingambit, bloqueio de ACE SPEC do Genesect, Fraqueza da Clefairy, Estádios implementados e Defesa de Ferro no turno correspondente. São resumos das condições implementadas; habilidades ativáveis não são apresentadas como efeitos contínuos. Não interpreta automaticamente textos desconhecidos nem altera o estado da partida.

## Histórico detalhado

`PublicActionHistory` complementa cada evento aprovado pelo motor real com ação e diferenças públicas: nomes, posições, alvo do ataque, dano acumulado, cura, Energias, ferramentas, condições, restrições temporárias, descarte, recuperação, Zona Perdida, Prêmios e contagens. Etapas de marcadores identificam o alvo e explicam quando uma proteção impediu sua aplicação. Ataque com distribuição pendente distingue dano já processado de marcadores ainda por resolver.

O enriquecimento mantém IDs, origem e quantidade de eventos da transição, preservando persistência, desfazer e uso dos eventos pelo BOT Virtual. O estado só é alterado pela transição original; o histórico não aplica dano ou efeitos. Compras e escolhas privadas não revelam identidades; mãos, ordem do baralho e Prêmios ocultos não são exportados. Não há migração do schema GameEvent/Room.

Histórico físico pode carregar registros anteriores em lotes de 100; não fica limitado aos últimos 100. Novos eventos ficam detalhados. Registros antigos continuam intactos: não se reconstrói informação que não foi registrada, nem se inventam movimentos físicos não informados no Solo Guiado.

## Auditoria solicitada no S23

Backup de duas leituras com integridade SQLite aprovada: `artifacts/backups/DEVICE_SERIAL-before-gameplay-20261018-115902.tar`, SHA-256 `F5A06EA46C44DAFF15CD16850C7CFC67FD00D09FB684E019FB779ECA881062A3`. Sete decks, uma partida e 161 registros de catálogo. Nenhuma edição da partida durante o diagnóstico. Relatório apenas com snapshots públicos: `artifacts/audits/0201-phantom-dive-public-audit.json`.

O snapshot anterior ao ataque tinha Articuno DRI 51 no Ativo e Mewtwo DRI 81 no Banco. O seguinte registrou **200 de dano no Articuno**, com seis marcadores ainda pendentes. Após concluir o efeito, Articuno foi descartado; Mewtwo foi promovido depois, sem herdar dano. Não foi encontrada omissão dos 200 de dano nesse ataque salvo.

A proteção do [Articuno oficial](https://asia.pokemon-card.com/ph/card-search/detail/19600/) impede efeitos de ataques nos Básicos da Equipe Rocket, incluindo marcadores, mas não o dano. O ataque é concluído antes da verificação dos nocautes, conforme o [livro oficial](https://www.pokemon.com/static-assets/content-assets/cms2/pdf/trading-card-game/rulebook/par_rulebook_en.pdf). Assim, a proteção ainda impediu os marcadores no Zubat enquanto o Articuno aguardava o nocaute: **um Prêmio**, não dois. Não se acrescentou dano ao Mewtwo nem se alteraram Prêmios no banco real.

## Verificação

Regressões novas: recuo nas cinco posições/ambos os jogadores; Substituição; conservação de 60 cartas; anexos e evoluções; serialização e desfazer; nomes das opções; efeitos contínuos e abertura do painel sem anexos; privacidade do histórico; três cenários do Mergulho Fantasma com Articuno presente/ausente e promoção posterior.

Rodadas intermediárias: testes de regras passaram; testes host Android encontraram bloqueio de escrita no perfil Windows para lock Robolectric e DLL temporária SQLite. Configuração de testes redirecionada a `.android` e `.android/test-tmp`, dentro do projeto; nenhum cache foi apagado. Teste visual novo foi ajustado para representar a rolagem da tela real antes de clicar na seção. Resultados finais, assinatura e SHA-256 serão registrados no manifesto de validação ao lado do APK.

O bloqueio SQLite persistia porque o daemon Gradle herdara o token restrito. Uma sonda Guava isolada confirmou que a pasta temporária com ACL restrita ao usuário não aceitava escrita pelo token restrito, mas aceitava no processo normal. Validação final com processo novo autorizado, `--no-daemon`, sem apagar ou alterar permissões de caches: `assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug --offline --no-daemon -Pkotlin.compiler.execution.strategy=in-process`, **BUILD SUCCESSFUL em 3min05s**. **489 testes/43 suítes, zero falhas/erros/ignorados; lint zero erros e três avisos**. Os 475 testes anteriores foram mantidos; 14 novos casos cobrem as melhorias. A sonda e diretórios temporários permanecem como diagnóstico local, sem inclusão no APK.

**20 testes instrumentados aprovados no S23, zero falhas, 60,529s**: `EffectCenterDeviceTest` (9), `Stage67MatchDeviceTest` (8), `Stage0201EffectsDeviceTest` (3). Somente classes auditadas: Room em memória/cache e preferências isoladas ou campo sintético imutável. Não executada a suíte antiga indiscriminadamente sobre dados reais. A nova classe confere o painel de Articuno sem anexos, justificativa recolhida e troca/rótulo curto. Captura sintética em tema real conferida: `artifacts/device/0201-s23-articuno-protection.png`. Log completo `artifacts/device/0201-s23-instrumentation.txt`.

Instalação por `adb install -r`, sem desinstalação ou limpeza. Tela inicial real capturada com **Versão 0.20.1**; aplicativo deixado no início. Não foi jogada uma partida física completa nesta revisão nem executada nova rodada física no tablet. A mesa sintética da captura não foi salva na biblioteca ou nas partidas do usuário.

Comparação de **todas as linhas das tabelas e do DataStore**, antes/depois, confirmou preservação integral: sete decks, uma partida, 161 registros de catálogo e duas solicitações históricas, além das tabelas de conhecimento. As mesas da partida preservada somam **60 cartas para cada jogador**. Nenhum dano, Prêmio ou ordem antiga foi corrigido artificialmente. Backup final: `artifacts/backups/DEVICE_SERIAL-final-gameplay-20261018-123312.tar`, SHA-256 `42B90C7B1C28D883B75E1E22BC93FCD9B609B238FDB607BA07395859A741B5A1`, duas leituras consistentes e integridade SQLite aprovada. Relatório: `artifacts/audits/0201-s23-preservation.json`.

APK: **`artifacts/releases/solo-trainer-0.20.1.apk`**, SHA-256 **`2B248B587EFF9A3518C0E099AF66715D3DBD1C02F1C4532CB67FF019D78CD22F`**. Certificado compatível `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`; variante técnica mantida, sem debug no nome distribuído. Assets dos presets idênticos ao APK oficial anterior. Manifesto técnico e AndroidTest separados ao lado; testes/lint/relatórios públicos em `solo-trainer-0.20.1-test-reports.zip`. Script de verificação `scripts/archive_0201_release.py`.

Preservação de arquivos: nenhum dos 255 arquivos da referência de backup ficou ausente; 18 protegidos, incluindo chave, Wrapper, schemas, manifesto, tema e APKs anteriores, permanecem idênticos. O Gradle mudou intencionalmente para versão 32/0.20.1 e temporários de teste no projeto. Manifesto de hashes de todos os fontes atuais: `artifacts/audits/0201-final-preservation-files.json`. O motor segue limitado às cartas e operações implementadas; histórico detalhado e visibilidade de efeitos não adicionam mecânicas desconhecidas.

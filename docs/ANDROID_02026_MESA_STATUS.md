# Android 0.20.26/57 — anexos, estados e mesa adaptável

27/11/2026. Base Android0.20.25/56; Windows0.2.18 preservado.

PokemonTableStatus mostra nome da Ferramenta mesmo sem Energia, condições especiais e indicadores de bloqueio/proteção no Ativo e Banco, dos dois lados. PokemonPublicStatuses lê a instância e predicados públicos do motor: bloqueios de ataque/recuo só no turno indicado, habilidade bloqueada por Estádio, escudos e proteções de efeitos/marcadores. Não altera regras nem lê mãos. Indicadores compactos são resumidos; detalhe explica alcance e limitações, sem confundir dano com efeito.

CardArtwork aceita opcionalmente PokemonInPlay/GameState. Nas mesas Phone/Compact/Physical, a ampliação recebe o Pokémon específico, distinguindo cópias iguais. Mostra imagem e painel rolável com dano/PV, recuo, evolução, Energias por impressão/quantidade física, Ferramenta/referência, condições e restrições. Fechar fica fixo. Sem imagem local ainda permite abrir dados. Outras cartas/Itens/Estádios conservam ampliação simples, sem inventar anexos. Metadados conhecidos são atualizados por recomposição; bloqueios expirados não são exibidos como ativos.

MatchWorkspaceFrame separa mesa/barra no fluxo de medição, limita barra a26% da altura (mínimo52dp), permite rolagem de controles excessivos e recorta o viewport da mesa. Layout compacto por largura/altura útil ou fonte grande. Fonte base/padding dos controles diminuem sem suprimir escala de acessibilidade. Cartas/posições usam área útil medida, largura, número de posições, linhas de estados e escala da fonte; mínimos conservam legibilidade/toque e mantêm rolagem se não houver espaço. Não promete eliminar toda rolagem ou caber todo conteúdo em telas extremas. Modais de ações continuam sendo sobreposições intencionais.

DirectMatchActions acrescenta filtros à direita de Treinador: Todas, Item, Apoiador, Estádios, Ferramentas; Outros somente se necessário. Classificação deriva da ação e metadados da carta, não do nome. Usar Estádio fica em Estádios. Filtros não alteram ações/alvos e não restabelecem confirmação intermediária.

Novos: PokemonStatus.kt, MatchAdaptiveSizing.kt, PokemonTablePresentationTest.kt e publicador Android. Alterados: CardArtwork.kt, PhoneBattleTable.kt, CompactBattleTable.kt, PhysicalTablePanel.kt, EnergyTypeBadges.kt, MatchWorkspaceLayout.kt, DirectMatchActions.kt e app/build.gradle.kts. Sem migração Room3. Backup verificado639 arquivos em artifacts/validation/android-pokemon-status/backup.json. Documentação raiz atualizada.

Validação planejada: três testes Robolectric/Compose — celular com Ferramenta sem Energia, condições e popup por instância; tablet/BOT com anexos e expiração/privacidade; medição em tamanhos/fontes diferentes e subdivisões de Treinador com execução direta. Sem instalação/homologação física atribuída.


## Conclusão 0.20.26

Três casos aprovados, zero falhas/erros/ignorados, compilação final2min16s. Primeira tentativa detectou cálculo de Board indevidamente repetido na faixa PhoneTrainerStrip; faixa original restaurada, sem mudar seu comportamento. Logs iniciais em first.stdout/stderr.log. Rodada intermediária aprovou os três casos; fonte compacta depois foi aplicada no tema dos próprios botões Material, seguida de nova compilação e repetição dos mesmos casos (pre-font-tests.xml preservado). Sem suíte ampla ou instalação física. Avisos SDK XML3/4 e kapt anteriores permanecem.

627 arquivos anteriores preservados, shared/Windows/corpus/bancos/voz intactos. Assinatura compatível com0.20.25;17 decks e255 entradas de assets/áudio idênticos. APK0.20.26 preservado como entrega técnica antes do pedido adicional de foco de áudio, que será0.20.27.

APK `artifacts\releases\solo-trainer-0.20.26.apk`, 33878334 bytes; SHA-256 `119147b91971e1b32936393f220cb5173e84028127689e333b231ed9435fc1c7`.

# BOT com baralho virtual — 0.8.0

## Experiência de jogo

1. Importe dois decks de 60 cartas. Baixe as referências para consulta em português/inglês se necessário. Confira as pendências de implementação em Meus decks.
2. Organize as 60 cartas físicas do BOT por identidade, em caixa ou fichário. Elas representam seu inventário; não forme uma pilha física embaralhada para o BOT.
3. Em Nova partida, selecione decks e dificuldade. Prepare o próprio deck físico normalmente; informe apenas Ativo, Banco, mulligans e compras de compensação.
4. Toque em Preparar baralho virtual do BOT. O sistema sorteia uma mão válida, escolhe Ativo/Banco usando apenas essa mão e separa seis Prêmios virtuais. Coloque os Pokémon indicados na mesa e confirme o checklist.
5. Durante a partida, solicite uma decisão, execute o movimento público indicado e confirme. Uma carta que sai da mão virtual para o campo/descarte é retirada do organizador. Uma carta devolvida do campo/descarte à mão ou ao deck virtual volta ao organizador. Uma busca para a mão não exige montar uma mão física separada.
6. Compras e Prêmios do BOT permanecem virtuais e ocultos. Não é necessário separar seis cartas físicas de Prêmio para ele. Seus próprios Prêmios continuam físicos.
7. Escolhas estratégicas de descartes, buscas, alvos e efeitos são feitas pelo BOT entre as opções legais. Moedas e movimentos do jogador continuam sendo informados fisicamente.

Os Pokémon iniciais do BOT são escolhidos por uma heurística simples e independente da dificuldade, com preferência por Básicos de um Prêmio. O desenvolvimento estratégico durante a partida reaproveita o provedor Kotlin existente. Não há uma promessa de preparação inicial ideal para qualquer arquétipo.

## Autoridade e informações ocultas

- `VirtualBotZones`, no estado canônico, guarda ordem do deck, posições dos Prêmios, semente, contador de embaralhamentos e versão do algoritmo.
- `BotViewProjector` continua projetando somente campo público, mão própria e modificadores permitidos. Não projeta `virtualBot` nem eventos livres.
- O sistema consulta o topo ou o conteúdo elegível somente quando a regra implementada exige. Os resultados permitidos aparecem como ações legais; o provedor seleciona um desses IDs. Busca considera cartas efetivamente no deck, excluindo Prêmios.
- `SelectedRulesEngine.apply` valida a transição e avança operações mecânicas ocultas. Nunca confirma automaticamente uma decisão estratégica ou um movimento público.
- A cada transição virtual, contagens e multiconjunto das 60 cópias precisam coincidir com a lista original, incluindo evolução, Energias, ferramentas, Estádio, descarte e Zona Perdida. Inconsistência rejeita a operação inteira.
- Mão humana nunca é armazenada por identidade. Declarações de cartas do jogador permanecem condicionais, como no motor anterior.

## Efeitos integrados

Compras normais e por efeito, Prêmios, buscas simples/múltiplas, evolução do deck, recuperação para o deck, Lillie, Iono, Unfair Stamp, Recon e Tatsugiri usam as zonas virtuais. Recon coloca a carta não escolhida no fundo; Tatsugiri embaralha as cartas restantes, inclusive quando nenhum Apoiador é encontrado. Iono embaralha apenas a mão retornada antes de colocá-la no fundo, preservando o topo anterior. A compra obrigatória sem cartas aplica derrota; compras por efeito continuam limitadas pela quantidade disponível.

Mulligans usam a diferença entre as quantidades dos dois jogadores. O jogador informa quantas compras opcionais efetivamente fez; o BOT aceita todas as compensações disponíveis. Referência de preparação: [livro oficial de regras Pokémon TCG](https://www.pokemon.com/static-assets/content-assets/cms2/pdf/trading-card-game/rulebook/par_rulebook_en.pdf), seção de preparação e mulligans. As referências mais recentes do conjunto de regras existente permanecem documentadas no README; esta versão não certifica formato/rotação.

## Persistência e reprodutibilidade

Novos campos são opcionais na serialização; a estrutura Room permanece na versão 2. Não há exclusão/migração destrutiva ou conversão de partidas antigas. `pendingBotChoice` salva ID e explicação da proposta; retomar revalida o ID na lista atual antes de exibir a confirmação. Confirmação e cancelamento removem a proposta salva. Confirmar persiste o estado antes de exibi-lo na interface.

Desfazer restaura mão, ordem, Prêmios e contador de embaralhamentos, preservando a auditoria. Os movimentos físicos também precisam ser revertidos pelo jogador. A preparação descartada antes do início não é salva como partida.

Algoritmo 1 usa Fisher–Yates da biblioteca Kotlin com `Random(seed + shuffles)`; sementes e contadores são persistidos no sistema e não exibidos ao decisor. Em caso de mudança do algoritmo em atualização futura, mantenha a implementação anterior para partidas existentes ou adicione migração explícita. A semente reproduz operações de baralho com a mesma sequência de ações; não promete reproduzir decisões sujeitas a desempates e prazo de cálculo. Decisões confirmadas e propostas são registradas separadamente.

## Como ampliar o motor

Downloads de textos nunca se transformam em código executável. A ampliação é feita por versões do aplicativo, sem backend obrigatório:

1. Liste as impressões pendentes com `RulesCoverage.forDeck`. O relatório distingue quantidade implementada, identidades pendentes e prontidão geral do deck.
2. Confira o texto e as exceções em uma fonte oficial; preserve coleção/número textual e traduções como referências.
3. Reutilize primitivas existentes (`EffectStep`: compra, descarte, busca, recuperação, ligação, troca, contadores etc.) ou implemente uma nova primitiva no motor. Nunca aproxime um efeito desconhecido por outro parecido.
4. Acrescente o tratamento específico em `DeckEffects`/regras gerais e os fatos revisados em `ExpandedCatalog` ou em novo módulo de catálogo agregado por `CardCatalog`.
5. Registre capacidades novas nas listas explícitas de `RulesCoverage` e atualize sua versão. Um código de habilidade/efeito desconhecido continua bloqueado mesmo que alguém marque a definição como validada.
6. Teste requisitos, custos, limites por turno, alvos, interações, privacidade e conservação de cartas; execute toda a regressão. Para nova operação sobre zonas, acrescente o tratamento em `VirtualBot` e testes de ordem/embaralhamento/desfazer.
7. Distribua a atualização do app. Os decks salvos são novamente resolvidos pelo catálogo atual; não precisam ser apagados nem importados outra vez para ganhar a cobertura nova.

O motor continua com as 51 definições reais previamente implementadas. Efeitos desconhecidos, outras Energias especiais e interações fora do conjunto ainda exigem desenvolvimento; uma lista importada não recebe suporte automático. O provedor generativo opcional permanece separado e futuro.

## Verificação desta entrega

- 165 testes unitários aprovados, incluindo 20 novos testes virtuais.
- Preparações de 200 combinações de deck/semente, compensações, compras, buscas/custos, recuperação, trocas de mão, topo/fundo, Prêmios, derrota por compra, corrupção, serialização, desfazer e filtragem de informação.
- 40 cenários com até 120 ações legais cada verificam conservação após cada transição.
- Compilação do APK principal e do APK instrumentado; lint sem erros, 14 avisos existentes.
- **20 testes instrumentados aprovados no S23 Ultra SM-S918B/Android 16**, incluindo os dois novos de preparação pela interface e proposta persistida/retomada/confirmação/desfazer; teste antigo de seleção atualizado para bloquear decks sem efeitos. Corrigido o snapshot anterior à confirmação para desfazer também o histórico estratégico.
- 0.8.0 instalada e confirmada no aparelho. Backups antes/depois preservam exatamente três decks, uma partida original e 77 referências bilíngues; nenhum registro temporário restante. Capturas da tela inicial e preparação verificadas.

Antes de instalar/testar no aparelho, faça backup com `scripts/backup_device.ps1`; preserve `android.injected.androidTest.leaveApksInstalledAfterRun=true` e compare os dados antes/depois. Não reinstale apagando dados.

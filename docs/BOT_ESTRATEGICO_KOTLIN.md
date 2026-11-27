# BOT estratégico Kotlin — 0.7.0

Implementação da instrução de 15/10/2026: adversário estratégico local, sem Gemma, modelo generativo, API, backend, conta, GPU ou NPU. O modo de mesa física por tabela da 0.6.0 foi preservado e seu desenvolvimento está pausado. O novo provedor usa o motor validado já existente.

## Diagnóstico e plano apresentados antes da implementação

O projeto tinha ações legais enumeradas pelo motor, confirmação física, estado filtrado e uma política de pontuações fixas (`OfflinePolicy`). Não havia contrato de provedor, busca de sequências, projeção de turnos próprios, histórico estratégico estruturado ou limite explícito de trabalho.

O plano foi acrescentar `BotDecisionProvider`, manter a autoridade das regras, avaliar preparação/recursos/risco/Prêmios, executar o cálculo fora da interface e cobrir legalidade, privacidade, reprodução e desempenho por testes. Nenhuma reconstrução do app ou do catálogo foi necessária.

## Contrato e privacidade

`BotDecisionRequest` recebe:

- `BotView`: painéis públicos, mão própria do BOT, turno, Estádio e modificadores públicos implementados, habilidades usadas e momento dos nocautes públicos.
- Ações legais fornecidas pelo motor, dificuldade e limites da busca.
- Histórico tipado de ações confirmadas do próprio BOT, limitado na persistência a 64 registros e na requisição aos 32 mais recentes.
- `BotStrategyConfig`: atacante principal, preservação de recursos e aversão ao risco. O atacante pode ser escolhido na preparação; sem escolha, é inferido entre as definições implementadas do próprio deck.

Não recebe listas humanas completas, histórico livre, observações, mão humana, ordem de baralhos ou identidades de Prêmios desconhecidos. O histórico tipado vem de `GameAction`, nunca da análise do texto livre de eventos. Identidades do BOT vistas legalmente por uma busca chegam apenas nas opções legais já fornecidas pelo fluxo existente.

`BotDecisionResult` é `Selected` com `DecisionExplanation` ou `Unavailable` com motivo. O resultado selecionado inclui `actionId`, justificativa em português, pontuação, rolagens D6, estados avaliados, horizonte projetado e indicação de limite atingido. Sem ações, não inventa “encerrar”. IDs vazios/duplicados e conjunto de regras sem suporte são rejeitados.

O ViewModel verifica o ID contra a lista original e novamente contra o motor. Na confirmação, verifica o estado inteiro e a ação legal de novo. Decisão, compra ou jogada não são executadas automaticamente só porque o provedor terminou de pensar.

## Três níveis

| Recurso | Aprendiz | Intermediário | Competitivo |
|---|---|---|---|
| Ações | Somente as ações legais recebidas | Idem | Idem |
| Campo e Energia | Desenvolvimento simples e tipo útil | Preparação de reserva e liberação de ataque | Recursos, preparação e risco |
| Nocautes e Prêmios | Favorece dano/desenvolvimento; reconhece vitória evidente | Nocaute disponível e Prêmios imediatos | Disputa dos últimos Prêmios e valor do alvo |
| Sequências no turno | Avaliação imediata | Busca curta | Busca mais profunda, com limite |
| Turnos próprios futuros | Sem projeção | Até um | Até dois |
| Justificativa | Educativa, em português | Recursos e objetivo | Prêmios, risco e objetivo |

As pontuações são heurísticas locais, não probabilidades nem uma escala oficial de força. Uma pontuação de uma posição não deve ser comparada como medida absoluta com outra posição ou nível.

O BOT considera tipo da Energia, ataque efetivamente liberado, reserva preparada, pagamentos do recuo, dano/PV públicos, quantidade explícita de Prêmios por carta, dano no próprio atacante, proteção Tera, custo reduzido implementado e modificadores de dano representados pelo motor. Custos e dano das transições suportadas continuam sob autoridade das mesmas regras usadas na partida. Compartilhar `RulesSupport.attackCost/attackDamage` evita ter uma fórmula diferente para o BOT.

Não assume que todo ataque máximo impresso do adversário já está pronto: avalia as Energias publicamente ligadas. A ameaça é uma heurística com base no ataque público preparado, sem supor uma carta na mão adversária. Cartas de custo Incolor que liberam apenas um ataque de dano zero não devem suplantar a Energia que libera um ataque com dano. Compras úteis, preservação de ACE SPEC/atacante e pagamentos com recursos excedentes entram na avaliação. Bônus que expiram e trocas sem benefício não devem ser gastos só por estarem disponíveis.

## Busca, incerteza e custo

As simulações usam uma cópia formada somente pela visão filtrada. Reconstituem apenas as próprias cartas já conhecidas para consultar transições do motor; não criam uma ordem de deck nem uma suposta mão humana.

A busca curta explora alternativas do próprio turno, usando o motor para aplicar movimentos suportados. Para em compras, buscas/olhadas sem resultado informado, moedas não resolvidas, Prêmios e respostas adversárias. Não consulta o repositório, rede ou dados ocultos para completar uma simulação.

A projeção de um ou dois turnos próprios é **condicional**, com o campo adversário mantido: avalia ligações manuais de Energias e evoluções que já estão na mão do BOT. Não compra cartas hipotéticas, não joga pelo adversário e não é minimax de duas rodadas completas. Considera o turno futuro correto para os bloqueios de ataque. A justificativa distingue a projeção de uma garantia.

Por padrão: até 240 estados contados, feixe de quatro alternativas e orçamento de 100 ms verificado entre operações. Esses parâmetros limitam a busca; não são garantia de tempo real, pois uma operação iniciada pode terminar depois do prazo. O resultado informa truncamento. Em esgotamento anterior à avaliação, retorna a primeira ação legal com aviso. Empates dentro do conjunto avaliado usam o D6 existente, sem viés. Testes usam semente e relógio controlado para reproduzir a busca; o corte por tempo real pode variar entre dispositivos.

Geração das ações e avaliação rodam em `Dispatchers.Default`; estado e persistência continuam serializados no ViewModel. Não foi adicionada dependência de processamento ou de serviço externo.

## Interface e persistência

- Nova partida mantém decks, checklist, mão do BOT, dificuldade e seleção do jogador inicial existentes.
- O chip principal identifica **BOT estratégico Kotlin • local**. **IA generativa • futura** é apenas indicação desabilitada.
- O modo **Motor validado • cartas cobertas** usa o novo provedor. A mesa física por tabela permanece preservada, sem ampliar sua implementação.
- Atacante principal opcional também fica disponível na preparação do modo validado.
- A tela existente continua com solicitar decisão, justificativa/pontuação, confirmação, cancelamento e histórico.
- Estratégia e histórico tipado têm defaults compatíveis com snapshots anteriores. Nenhuma migração destrutiva do Room, alteração do SDK ou dependência nova.

## Limitações e próximos passos

O motor não é completo. A cobertura automática continua nas 51 definições reais já implementadas; baixar as referências do Dialga ou de outro deck não implementa seus efeitos. O novo BOT não elimina essa restrição do motor, nem libera cartas desconhecidas como se fossem legais.

As heurísticas não garantem jogo ótimo. Probabilidades de topdeck, todas as combinações, respostas ocultas adversárias e um formato competitivo completo não foram modelados. Busca e avaliação podem ser refinadas com cenários reais e perfis de deck sem adicionar um modelo generativo.

O contrato permite outros provedores no futuro; eles terão de respeitar a mesma lista de ações legais e validação final. Um provedor remoto opcional exigirá proteção de segredos no servidor. Nenhum servidor é exigido pelo provedor Kotlin atual.

## Validação final em 15/10/2026

`connectedDebugAndroidTest testDebugUnitTest lintDebug assembleDebug`: **BUILD SUCCESSFUL**, **145 testes unitários e 18 testes de interface no S23** aprovados; zero erros e 14 avisos de lint. As 15 verificações de interface anteriores continuam passando. Assinatura do APK verificada e 0.7.0 instalada no S23.

Os 23 novos testes locais cobrem IDs pertencentes à lista, vazio/IDs inválidos, privacidade, restrições, todos os níveis, Energias, reservas, nocautes/Prêmios, recuo, dano no atacante, incerteza, preservação de recursos, D6 com semente, orçamento, histórico/snapshots e projeções de zero/um/dois turnos. Os três novos testes de interface verificam confirmação/histórico/prêmios/retomada, Energia correta/cancelamento e tempo de avaliação no aparelho.

No S23, 20 avaliações de um cenário de nocaute apresentaram mediana 6 ms, p95 11 ms e máximo 12 ms. O teste local com 6.000 candidatos confirma seleção válida e limite de 24 estados. Esses cenários não substituem medição em todos os aparelhos ou partidas completas.

Backups antes/depois confirmaram três decks e uma partida com payloads exatamente preservados, 77 referências bilíngues e nenhuma fixture temporária restante. Detalhes, hash do APK e próximos passos em `PROGRESSO.md`.

# Condução automática do BOT Kotlin — 0.14.0

O aplicativo administra o baralho virtual do BOT: embaralhamento, mão, consultas permitidas, compras e cartas de Prêmio. O usuário mantém as 60 cartas do adversário organizadas e coloca na mesa apenas as cartas públicas indicadas. A condução automática encadeia as decisões sem exigir o botão de solicitar a cada etapa.

## Como jogar

1. Em **Nova partida**, selecione os decks suportados e deixe **Condução automática do BOT** ativada. Prepare o baralho virtual e siga o checklist.
2. No turno do BOT, o painel **Próximo movimento na mesa** aparece no topo. Execute a instrução com as cartas físicas e toque **Fiz o movimento • próxima jogada**.
3. O motor valida e aplica a ação, salva o estado e prepara a próxima decisão. Compras e Prêmios virtuais não precisam de identificação manual. A justificativa fica em **Por que esta jogada?**.
4. Quando chegar sua vez, jogue com seu deck físico e registre os movimentos públicos no app. Sua mão continua privada. Moedas, Checape e outras informações físicas pendentes são informadas pelos controles existentes.

Em partidas virtuais anteriores, a condução pode ser ativada pelo controle no topo da mesa. Partidas antigas mantêm a opção desativada por padrão; novas preparações a oferecem ativada. Preferências globais de idioma/dificuldade não são alteradas.

**Pausar condução** preserva a proposta. **Cancelar proposta e pausar** cancela somente a proposta ainda não aplicada. Desfazer pausa para permitir conferir e reverter a mesa física antes de retomar. Opção e pausa são salvas na partida. Sair para outra tela impede novas propostas; a proposta já salva permanece disponível na retomada.

## Controle e limites

`BotConduction` decide somente quando é permitido agendar uma decisão. O motor continua gerando a lista legal e verificando a ação antes da aplicação. `KotlinStrategicBot` recebe a visão filtrada, nunca a ordem do deck, semente, Prêmios fechados ou identidades da mão humana. As operações virtuais continuam no sistema, sem escolha arbitrária de compras ou Prêmios pelo decisor.

A avaliação roda em `Dispatchers.Default`. Há no máximo uma operação em andamento, uma proposta persistida por estado e limite de 128 preparações por turno antes de pausa explícita. Um erro pausa a condução e aparece na interface. Nenhuma jogada pública é aplicada antes da confirmação física. O modo não executa uma sequência de movimentos públicos sem acompanhamento nem decide moedas por você.

Este modo usa os efeitos já implementados. Não substitui o registro do seu turno por interpretação de texto livre e não habilita cartas desconhecidas. Partidas com regras ausentes permanecem bloqueadas. O fluxo manual de pedir/confirmar continua disponível ao desativar a condução. Não exige modelo generativo, rede, backend ou novas bibliotecas.

## Validação

Testes unitários cobrem elegibilidade, pausa, confirmação pendente, vez humana, moedas/Checape, efeito desconhecido, promoção e compatibilidade da serialização. Os testes de interface verificam ligação de Energia seguida de ataque, parada para o turno humano, ausência de execução antes da confirmação, cancelamento, retomada, desfazer, recriação da tela e moeda de Confusão. Resultados da compilação e do S23 em `PROGRESSO.md`.

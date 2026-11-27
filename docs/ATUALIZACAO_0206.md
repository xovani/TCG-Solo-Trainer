# Atualização 0.20.6 — Itens do jogador e do BOT na mesa

## Diagnóstico

A 0.20.4 desenhava Itens exclusivamente na mesa do BOT e apenas quando existia `botDecisionHistory` de Treinador confirmado. Uma jogada humana aceita pelo motor não gerava esse registro e `TableTrainerCards` descartava qualquer Item do lado humano. Por isso Ferramentas apareciam (lidas diretamente de `PokemonInPlay.tool`), mas o Item do jogador no modo Autônomo não aparecia.

Os testes visuais anteriores usavam histórico do BOT pré-preenchido. Foram acrescentadas regressões da ação real no motor e ViewModel até o quadro da mesa, para cobrir o fluxo que faltava.

## Correção

`PublicItemPlay` e `PublicItemHistory` registram somente identidade pública, jogador, turno e quantidade do Item utilizado. `SelectedRulesEngine.applyInternal` acrescenta o registro **depois** de aceitar `PlayTrainer`. Rejeições não criam imagem. Ferramentas, Estádios e Apoiadores não são classificados como Itens.

`GameState.publicItemPlays` possui valor padrão vazio e integra o JSON interno da partida. Sem alteração de tabela ou migração Room. Partidas antigas continuam legíveis; snapshots/desfazer mantêm o registro correspondente ao estado restaurado.

`tableTurnItems` serve às duas mesas. Para o BOT, o histórico antigo continua sendo lido como compatibilidade e as quantidades são conciliadas por máximo, evitando duplicar um mesmo uso existente nas duas fontes. O registro novo não depende do limite de 64 decisões da estratégia. Mãos, descarte e texto livre não são usados para deduzir jogadas.

- **BOT Autônomo e BOT Virtual:** Item do jogador/BOT aparece após jogada aceita e permanece visível durante custos, escolhas, compras, busca e conferência. É um registro do turno, separado da zona de descarte.
- **Solo Guiado e mesa física antiga:** Item do BOT é registrado ao confirmar a proposta. No turno humano, `Item jogado por você` oferece o seletor e `Registrar Item jogado na mesa`. Registra somente o Item que o usuário confirma ter usado; movimentações e contagens continuam sendo atualizadas manualmente como nesse modo.
- A mudança de turno encerra a exibição daquele turno; desfazer restaura a apresentação anterior. Ferramentas e Estádio mantêm os comportamentos existentes.

O registro não entra em `BotView`, não revela outras cartas da mão e não altera custos, efeitos, dano, Prêmios, ações legais ou estratégia. Não é uma nova zona; a contagem das 60 cartas permanece baseada nas zonas reais.

## Preservação e limites

Versão 0.20.6/código 37/Room 3. Biblioteca mantida: 12 decks, 192 referências e 192 imagens PT. Assets e instalador da 0.20.5 preservados, incluindo o mecanismo de inclusão única do Dragapult Dudunsparce. Sem novos serviços, permissões ou dependências.

Backup anterior: `artifacts/backups/before-0206-public-items-20261111-194833.zip`, CRC verificado, SHA-256 `D8C8BE0F47076D6BDC0E35F74A2D5A8E25AADA46B83A913EF9D71F80CF020DEA`. APKs anteriores e chave preservados, sem limpeza de builds ou caches.

Itens humanos jogados antes desta correção não possuem registro tipado recuperável com segurança. Não são reconstruídos por inferência do descarte ou de eventos que podem incluir ações desfeitas. A exibição automática passa a valer para as novas jogadas confirmadas após atualizar.

## Validação

Concluída a compilação: **546 testes locais em 48 suítes**, sem falhas, erros ou ignorados. Lint sem erros, três avisos anteriores. A instrumentação foi compilada, mas não executada; não havia aparelho conectado. O APK não foi instalado nesta revisão e está pronto para instalação manual, conforme a preferência vigente do usuário.

Regressões incluem jogadas aceitas/rejeitadas pelo motor, Item do BOT sem histórico de estratégia, jogador até a imagem real no Compose por ViewModel, Ultra Bola com custos/busca, persistência/retomada/desfazer, compatibilidade JSON anterior, ausência de informações privadas no decisor, conservação das cartas e registro físico sem movimentação automática. A instrumentação contém casos para Autônomo, Virtual e Solo Guiado, ainda pendentes de execução em aparelho.

[APK completo 0.20.6](../artifacts/releases/solo-trainer-0.20.6.apk), código 37, 24.843.284 bytes. SHA-256 `0172B3F001F7F775F37D5D0547F8BAAB12EE65E787A2D44594537C5C63A129FD`. Assinatura compatível com as versões anteriores: `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`.

Manifesto: `artifacts/releases/solo-trainer-0.20.6-validation.json`. Todos os assets são idênticos aos da 0.20.5; schema, repositórios, estratégia e chave foram comparados ao backup. As mudanças no domínio são o campo JSON com padrão vazio, a inclusão do registro público após aceitação da jogada e o novo helper de metadados. Não há declaração de motor completo para cartas não suportadas.


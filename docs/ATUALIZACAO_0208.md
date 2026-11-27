# Atualização 0.20.8 — Mesa como centro do jogo

## Objetivo e comportamento
A tela de treino virtual e de BOT autônomo deixa de ser uma única coluna de rolagem com botões no final. A mesa é a superfície principal, e um rodapé **sempre visível** apresenta os comandos contextuais. Controles detalhados surgem em painel inferior sobreposto sem deslocar a mesa.

## Entregas
- **Mesa compacta:** BOT no topo, Estádio central e mesa humana abaixo, com Ativo, Banco rolável horizontalmente, cartas com arte em português, contadores de dano, Energias, ferramentas, mão (quantidades), Deck, Prêmios, descarte e itens recentes. A ordem das cartas da mão e dos Prêmios ocultos não é revelada. Detalhes completos permanecem disponíveis por expansão.
- **Rodapé fixo:** botão Ciente direto ao lado de **Ver resumo**, sem rolar; narração Android TTS do resumo no rodapé, sem segunda instância ao abrir o painel. Durante o turno humano, **Minha jogada/Resolver ação**, **Mais** e **Mesa** abrem a área certa ou retornam visualmente à mesa. Desfazer fica acessível. O BOT Autônomo, quando aguarda o jogador fazer fisicamente uma jogada proposta, mostra **Fiz o movimento** no rodapé; ataques de Confusão continuam pedindo moeda.
- **Painel inferior:** ações e efeitos em uma aba, configurações/controles assistidos/histórico em outra. Fechar o painel volta à mesa. Para ações especiais, etapas e escolhas permanecem no painel; nenhuma decisão é executada automaticamente pelo painel.
- **Pokémon interativos:** selecionar **Ações** sob o Pokémon humano abre o painel de ações já filtrado para aquele Pokémon. Selecionar Todas no painel desfaz o filtro. Cartas continuam ampliáveis por toque na arte.
- **Compatibilidade:** sem alterações nos motores de regras e estratégia, Central de Efeitos, biblioteca, cartas ou schema Room 3. Versão funcional 0.20.8, versionCode 39.

## Segurança e testes
Backup anterior às mudanças: `artifacts/backups/before-table-first-20261113-184404.zip`, SHA-256 `d25779eaea863a45ab6b67c3e19612c98ffd7e8369155cccdc0f27dd76e45b89`. APK 0.20.7 anterior permanece imutável. Testes locais incluem Ciente fixo sem rolagem, abertura do painel na parte inferior, fluxo BOT, itens públicos e regressões de cartas.

## Limitações e próximos refinamentos
- Em partidas do modo Solo Guiado com `PhysicalMatchScreen`, o painel original continua intocado nesta entrega para evitar mudança do fluxo físico já validado; a nova superfície cobre BOT Virtual e BOT Autônomo da `MatchScreen`.
- Informações detalhadas, pesquisa e resolução de ações ainda podem demandar rolagem **dentro do painel inferior**, mas não mais para alcançar o botão Ciente ou voltar à mesa.
- Interação física/voz em smartphone e tablet ainda requer teste manual; testes instrumentados são compilados, mas não assumidos como executados sem dispositivo autorizado.
- A seleção da mão humana é por ações legais e declaração de carta real, sem inventar cartas da mão física.

## Validação
**Validação final (13/11/2026):** `assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug` — BUILD SUCCESSFUL. **551 testes unitários aprovados em 49 suítes, nenhuma falha/erro/ignorado; lint sem erros, 17 avisos.** O teste de migração do Room foi estabilizado para o caso do singleton `preferencesDataStore` atrelado a outro sandbox Robolectric: a preferência é sempre verificada funcionalmente; os bytes são comparados quando o arquivo pertence ao sandbox atual. APK de instrumentação compilado, testes instrumentados não executados. Assinatura original confirmada, assets de 12 decks, 192 referências e 192 imagens portuguesas idênticos à 0.20.7. APK final: `artifacts/releases/solo-trainer-0.20.8.apk` (25.726.484 bytes), SHA-256 `48B8997AA93403BDD6D982C0542E822835DAABAFA6CC93C3C91361E64B051967`; relatório `artifacts/releases/solo-trainer-0.20.8-validation.json`. Sem instalação ou alteração de dados nos dispositivos.

# Atualização 0.20.7 — Turno fluido e interação rápida

## Objetivo
Reduzir toques e confirmações durante treinos com baralho físico, sem alterar legalidade, decisões do BOT, informação oculta ou a biblioteca de cartas. Funcionalidade nova: versão de produto 0.20.7, Android code 38. Room permanece 3.

## Alterações no código
- **BOT Virtual, Turno fluido:** acumula as ações públicas que o motor realmente confirmou e dispensa Ciente após operações intermediárias. Apresenta um resumo quando termina o turno, há alteração física no tabuleiro do jogador, o ataque acontece, é necessária informação/decisão humana ou a partida termina. Modo Passo a passo permanece como alternativa. Cada decisão do motor continua aplicada e salva individualmente, com limite anterior de passos.
- **Narração:** Text-to-Speech do Android em pt-BR, com controle de voz e reprodução do último resumo. Não utiliza ChatGPT, API paga nem envia a descrição a um backend próprio. Voz instalada/disponibilidade offline dependem do mecanismo do Android. A fala deriva das ações aceitas, não da justificativa inventada pelo BOT.
- **Treinadores:** o resumo identifica nominalmente o Item, Apoiador ou Estádio usado e inclui a instrução do efeito associada à jogada. Informações privadas (por exemplo, carta examinada sem revelação) não são narradas.
- **Pendências físicas:** diferencia mudanças de dano, condições, Energias, Ferramentas, Ativo, saída de Pokémon, Prêmios e descarte na mesa do jogador, sem inferir regras ou resultados novos.
- **Entrada humana:** categorias roláveis Pokémon/Energia/Treinador/Habilidade/Atacar/Recuar/Outras filtram somente opções legalmente fornecidas pelo motor. Tocar em Pokémon da mesa humana filtra ações compatíveis; Mostrar todas as ações restaura a lista. O mecanismo de busca/voz existente permanece disponível com confirmação única.
- **Compatibilidade:** botTurnNarration e botStepByStep são campos opcionais serializados dentro da sessão JSON, sem alteração de schema Room. A Central de Efeitos, botão Codex, 12 decks, motor estratégico, assinatura e assets não devem mudar.

## Limitações deliberadas
- Agrupar todas as decisões até o fim seria incorreto quando alguma ação exige resolução física ou escolha do jogador; essas situações continuam interrompendo o turno.
- A síntese por voz usa texto de jogadas verificadas e pode ser indisponível se o aparelho não tiver voz pt-BR. A transcrição visual continua.
- Fala multi-ação, escolha automática de vários alvos por uma sentença e registro físico sem qualquer confirmação ainda não são implementados. A busca por voz existente apenas localiza uma das ações legais e a execução exige confirmação.
- O painel de pendências é um resumo das diferenças públicas antes/depois, não um segundo sistema de regras.
- Interface em dispositivo, fala real, fluxo completo de partidas e continuidade com ações especiais devem ser validados antes de afirmar homologação final.

## Arquivos principais
`TrainingSession.kt`, `TrainerViewModel.kt`, `BotConductionControls.kt`, `BotTurnNarrator.kt`, `PhysicalTurnChanges.kt`, `PhysicalTablePanel.kt`, `MatchScreen.kt`, `SearchableChoice.kt`. Testes adicionais em `PhysicalTurnChangesTest.kt` e `BotConductionTest.kt`; teste legado do Ciente ajustado ao modo Passo a passo.

## Entrega
Backups: `artifacts/backups/before-fluid-round-20261113-174718.zip` (SHA-256 `69db7960386db492200387db6ffbc1156ac36c0fb743bc9309ca7bf0ad8099c1`).
**Validação final concluída em 13/11/2026:** Gradle `assembleDebug assembleDebugAndroidTest lintDebug`: BUILD SUCCESSFUL; 550 testes unitários em 49 suítes, zero falhas/erros/ignorados; lint sem erros e 17 avisos. APK instrumentado compilado, mas os testes instrumentados não foram executados em dispositivo. Os assets de 12 decks, 192 referências e 192 imagens PT são byte a byte idênticos à 0.20.6. APK completo em `artifacts/releases/solo-trainer-0.20.7.apk` (25.628.387 bytes); SHA-256 `837FBBD1EE5115D5CA8CA76FD61830D5593BBCA32F1148ABDDE434EF9F0EF553`. A assinatura foi conferida pelo apksigner contra o certificado anterior; manifesto em `artifacts/releases/solo-trainer-0.20.7-validation.json`. Não houve instalação, alteração dos dados nos aparelhos ou teste real de voz/partida física.

# Atualização 0.20.15 — decks com regras Kotlin

A entrega foi dedicada a Basic Box, Mega Rayquaza, Dhelmise (Esconde-Some) e Slowking, mantendo 16 decks, 226 referências PT/EN e 226 artes PT offline.

## Regras integradas

- O motor Kotlin existente (`FourDeckEffects`, `DeckEffects`, `SelectedRulesEngine`, `RulesSupport`) continua sendo único, sem duplicação.
- Habilidade Mergulho Animado de Talonflame ex ativável da mão quando existe Megaevolução ex incolor em jogo e espaço no Banco. O BOT usa somente a carta realmente presente na mão privada; o jogador faz declaração física da carta. A habilidade preserva o limite de ligação de Energia.
- Moedas repetidas de Combo de Disparo Rápido (Mega Kangaskhan ex): sorteio seguro no app, histórico de Cara/Coroa, ataque copiado pelo Mew ex preserva ID do ataque de origem.
- Copiar ataques pelo Mew ex: continuação para o descarte opcional de três Energias Metálicas acompanha o ID do ataque copiado, sem supor que o ataque pertence à carta impressa do Mew.
- Tempestade Esmeralda do Mega Rayquaza ex: Energia Legado conta como uma Energia compatível para o cálculo do dano.
- Preservados os handlers e testes prévios: Dhelmise e Esconde-Some, Slowking (Inspiração), Kyurem, Estádios de duas metades, Academia à Noite, equipamentos, Energia Bumerangue e Energia Legado.
- O manifesto dos quatro decks não contém marcação `pendingEffects`; o diagnóstico de cobertura agora valida efetivamente as 60 cópias por deck.

## Compilação

`assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug`: BUILD SUCCESSFUL, **583 testes unitários em 52 suítes, 0 falhas, 0 erros, 0 ignorados**, lint 0 erros e 17 avisos. Confirmação de assinatura original e arquivos de áudio/imagens anteriores byte a byte. APK `artifacts/releases/solo-trainer-0.20.15.apk`, SHA-256 `1c5c27e9c053e19161e5a0e82a7e57e4e391433fdf9eb383b029eaf64e7f032a`, versão 0.20.15/código 46. Testes Android empacotados em `artifacts/releases/solo-trainer-0.20.15-androidTest.apk`.

## Teste real e instalação no tablet

- Galaxy Tab S7 FE (SM-T735, Android 14), ADB `[identificador local omitido]`.
- Backup antes da instalação: `artifacts/device-backups/tablet-before-0215-20261113-234039.tar` (7.395.328 bytes, SHA-256 `33fce9850bf6358d04ec1c1a99e851448cedeaabd57125d66ea7784b57850aeb`), verificado por inspeção TAR; inclui bancos e DataStore.
- `adb install -r` confirmou **Success**. Versão instalada confirmada pelo Package Manager: 0.20.15/código 46. Não houve limpeza de dados.
- Primeiro comando de instrumentação imediatamente após reinstalar o APK de testes foi interrompido pelo processo de instalação Android; na nova execução, `FourDeckReadinessDeviceTest` passou **OK (1 test)** em 1,913 s. Valida os quatro decks, referências PT, suporte de 60 cartas, partidas virtuais iniciais com quatro sementes por deck, conservação e ações legais.
- Não foi realizada partida inteira manual com cada baralho nem lançamentos aleatórios durante uma sessão pessoal salva.

## Procedimento de referência

Foi lido o documento `Instruções dicionar DECK ao motor.txt`, de autoria assistida pelo Codex. O procedimento aplicado é auditoria por componente → reutilização de handlers → extensões Kotlin somente onde faltam → teste de estado e ação legal → pacote e teste no Android. Para próximas cartas, preferir mecânicas compartilhadas e tabelas de cobertura antes de criar código.

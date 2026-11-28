# Moeda do efeito — Android0.20.32/63 e Windows0.2.21

Data:28/11/2026. Inclui as entregas anteriores de Banco fixo/tela ligada e histórico com data/hora/JOGADOR/BOT.19 decks e253 referências/imagens PT continuam embarcados.

## Diagnóstico real

A cópia somente leitura da partida ativa do Tab S7 FE mostrou turno25/BOT, etapa coin com sourceId `four:kang:twodeck-meg-104-0`: Combo de Disparo Rápido de Mega Kangaskhan ex. O ataque já havia aplicado200 de dano ao Lunatone e aguardava moedas antes de concluir efeitos/nocaute/Prêmios. O histórico continha também uma “Moeda virtual: Cara” registrada como sorteio livre, explicitamente sem executar o efeito.

Duas falhas de ligação da interface: o controle de moeda livre não encaminhava uma moeda de efeito pendente; o método de resolução Android sempre enviava heads/tails, mas esse efeito nativo aceita exclusivamente a ação legal flip, na qual o próprio motor sorteia. Portanto, o botão podia registrar algo sem avançar ou ter sua escolha rejeitada.

## Implementação

- Android flipCoin detecta etapa coin e encaminha para flipPendingEffectCoin; sem etapa pendente, mantém o sorteio livre anterior.
- A resolução consulta as ações legais. Se existe a escolha flip, executa exatamente essa ação e deixa o sorteio com o executor nativo. Não sorteia antes nem tenta impor Cara/Coroa. Outros efeitos mantêm o protocolo heads/tails anterior.
- O botão ao lado do D6 passa a mostrar “Resolver moeda do efeito” quando há etapa coin. O resultado exibido aceita também os eventos do Combo de Disparo Rápido, além das moedas comuns.
- Windows randomEvent também encaminha a moeda pendente à ação legal flip ou ao protocolo de resultado existente. O controle lateral muda o nome conforme o contexto. D6 e moedas livres continuam independentes quando não há resolução.
- Não há mudança na mecânica de moedas, dano, condições, Prêmios, estratégia, preços de recuo ou legalidade. O efeito nativo já sorteia até Coroa e guarda as Caras acumuladas, aplicando o bônus na conclusão. Enquanto sair Cara, ainda existe uma próxima moeda a resolver.
- Sorteios livres anteriores não são reaplicados retroativamente como efeitos. Nenhuma jogada real foi alterada para testar a correção.

Ação legal e fonte do sorteio são a autoridade. Não há geração de ação externa, mudança de baralho, leitura de informações ocultas, rede, biblioteca adicional ou alteração de schemas.

## Preservação e testes

Backup903 arquivos: `C:\Users\xovani\Documents\xovani\Projetos VScode\TCG Solo Trainer\artifacts\backups\before-effect-coin-20261128-023900.zip`.
SHA-256:`fdcb37637c632f5042f78cec0606e27ec37e8b59ff3678ead420fb877ffa5c69`.

Mesmos três casos agrupados de AndroidFixedBenchTest. O caso de integração agora cria uma partida sintética com moeda four:kang, banco Room isolado e TrainerViewModel real; executa o controle geral, verifica evento nativo/ausência de sorteio livre, conserva60 cartas, desfaz e executa o método de resolução dedicado. Não exige Cara nem Coroa predeterminadas: verifica que o sorteio legítimo ocorreu e foi persistido, inclusive quando ainda resta moeda. Mantém testes de posições, cabeçalhos/autores, persistência, rollback, tela ligada e os cálculos auditados de Suplemento/Okidogi.

Compilação final aprovada: BUILD SUCCESSFUL em7min56s. Três casos/zero falhas, incluindo dois caminhos reais do ViewModel para a moeda nativa. Não executar suíte completa ou atribuir testes Windows de interface que não foram realizados. Windows é compilado com o mesmo JAR shared e verificação offline da biblioteca completa. Room3 e SQLite2, assinatura, corpus, áudio/TTS e versões estáveis anteriores devem permanecer iguais onde não há alteração prevista.

Arquivos alterados: TrainerViewModel.kt, MatchRandomControls.kt, EffectControls.kt, DesktopMatch.kt, Main.kt, versões Gradle e teste selecionado; scripts de validação/publicação e documentação. Nenhum arquivo do motor shared precisa mudar para corrigir o encaminhamento.

Artefatos publicados: solo-trainer-0.20.32.apk, instalador e ZIP Windows0.2.21. Manifesto final, hashes e evidências em artifacts/validation/effect-coin. Instalado no Tab S7 FE SM-T735: versão0.20.30/código61→0.20.32/código63, sem desinstalação. Todas as tabelas e o arquivo de preferências foram comparados e permaneceram idênticos:20 decks,1 partida e276 registros de catálogo. mHoldScreenWindow confirmou a janela mantendo a tela ligada. A moeda da partida real foi mantida pendente para o usuário; não se executou lançamento ou jogada real. Ver device-update.json. A auditoria original está em artifacts/validation/history-actors/coin-audit-* e não integra os pacotes distribuídos.

## Arquivos finais

- `artifacts\releases\solo-trainer-0.20.32.apk` — 35129462 bytes; SHA-256:`9309ecb34b0d476bb0bf481a3bf2421e74aa987da7440a08a9983abacee7a715`.
- `artifacts\releases\desktop-0.2.21\solo-trainer-desktop-0.2.21-installer.exe` — 273250816 bytes; SHA-256:`cd9902079276ac2f96442b43a93e4653edf983b39d8015b1466b044f1e8d6f34`.
- `artifacts\releases\desktop-0.2.21\solo-trainer-desktop-0.2.21-windows.zip` — 271513317 bytes; SHA-256:`315a99b3ac5656fc8bbb5571fc8d95caf89e569c7ccbe4d7ebf2b33e86ba5d83`.

Assinatura Android anterior preservada;282 entradas de assets/áudio comparadas, todos os arquivos shared/main e todo o corpus canônico inalterados nesta correção. Pacotes Windows incluem runtime e Piper/Faber com hashes conferidos. Nenhum release ou backup anterior foi sobrescrito. Windows não foi instalado/homologado em interface real nesta entrega; não se executou a suíte completa.

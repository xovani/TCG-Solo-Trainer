# Windows 0.2.3 — alvos de Ferramentas, Energias e identificação dos decks

Data: 14/11/2026. Android permanece 0.20.18/código 49, sem alteração nesta entrega. A referência 0.2.2 e os seus pacotes continuam preservados.

## Alterações

- Ferramentas aparecem uma vez por carta na lista. Ao selecionar a carta, o painel exige escolher o Pokémon em uma lista suspensa com rolagem; Confirmar permanece desabilitado até a escolha. Somente alvos presentes nas ações legais do motor são oferecidos. Pokémon com Ferramenta já anexada não são oferecidos quando o motor proíbe nova anexação.
- O identificador exato da ação correspondente ao alvo selecionado é enviado ao controlador, sem criar ações novas ou alterar o motor. Cancelar não aplica o efeito.
- Rótulos de Energia e Ferramenta usam nome e posição: `Riolu - Ativo`, `Riolu - Banco 1`. Alvos do próprio jogador não incluem a palavra Jogador. Alvos adversários mantêm identificação do lado quando necessária.
- No painel esquerdo da mesa, abaixo de turno/modalidade, os nomes aparecem separados sob `Seu deck` e `Deck do BOT`, com títulos roxos. Mesmo quando ambos usam a mesma lista, cada lado fica identificado.

## Arquivos

- `desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopActions.kt`: agrupamento de Ferramentas, seleção explícita e rótulos.
- `desktop/src/main/kotlin/br/com/solotrainer/desktop/Main.kt`: identificação dos decks e versão visível.
- `desktop/src/test/kotlin/br/com/solotrainer/desktop/DesktopImprovementsTest.kt`: dois testes novos.
- `desktop/build.gradle.kts`, `scripts/install_desktop_user.ps1`: Windows 0.2.3.
- `scripts/archive_desktop_023.py`: empacotamento verificável, sem sobrescrever releases.
- README, CONTEXTO_PROJETO, PROGRESSO, AGENTS e documentos multiplataforma: estado vigente.

## Testes e preservação

630 testes aprovados: 587 Android + 35 Desktop + 8 shared, sem falhas, erros ou ignorados. Novos testes verificam seleção de alvos distintos, agrupamento sem perder opções, aplicação exclusivamente no Banco escolhido, bloqueio de alvos ocupados, conservação das cartas, desfazer e rótulos de Pokémon com o mesmo nome em posições diferentes.

Primeira bateria encontrou erro de smart cast entre módulos apenas no teste novo; corrigido com conversão explícita. Repetição completa aprovada: `artifacts/validation/desktop-023-final2.stdout.log`. Após incluir os rótulos dos decks, nova bateria Desktop/recursos/distribuição em `desktop-023-final3.stdout.log`. Lint zero erros/17 avisos anteriores. Sem testes de aparelho, instalação ou homologação física manual nesta entrega.

16 decks de 60 cartas e 226 referências/imagens PT preservados. Motor compartilhado, estratégia, efeitos, Room 3, SQLite Desktop 2 e dados existentes não alterados. Instrumentação Android não executada. Atualização Windows não requer desinstalar.

Backup incremental pré-alterações: `artifacts/backups/before-desktop-023-20261114-145358.zip`, CRC verificado, SHA-256 `EE45363D447811EBD5A6EDED2EE929C29DC987E6ED298EE642AAF3B1463BC9E9`. Backups completos anteriores permanecem disponíveis.

## Artefatos

Compilação final aprovada e pacotes verificados; manifesto `artifacts/validation/desktop-023-release.json`. Nenhuma nova inspeção visual manual da versão 0.2.3 foi realizada; verificações desta entrega são automatizadas. Limitações gerais da versão anterior permanecem documentadas em `ATUALIZACAO_DESKTOP_022.md`; não foi ampliada a cobertura de cartas nesta alteração de interface.

- `artifacts\releases\desktop-0.2.3\solo-trainer-desktop-0.2.3-installer.exe` — SHA-256 `59E6937CFBA8214AB640ABB84FB5B8139119DF4FE22D24BA5E1907C6C43902B5`.

- `artifacts\releases\desktop-0.2.3\solo-trainer-desktop-0.2.3-windows.zip` — SHA-256 `F4E9FAAED7F5FBDB5F2BA7634B263F8C6EBC831DAE6DF008E2CBF141370724DB`.

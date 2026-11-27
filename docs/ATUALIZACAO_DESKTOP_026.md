# Windows 0.2.6 — ações diretas

Data: 14/11/2026. Android permanece 0.20.19/código 50.

## Alteração

No painel Minha jogada, clicar no botão da ação envia imediatamente seu identificador legal ao controlador. Removida a etapa genérica de seleção seguida de Cancelar/Confirmar. Categorias, busca, histórico e Desfazer permanecem disponíveis.

Ferramentas continuam exigindo um alvo válido: clicar na carta abre automaticamente a lista dos Pokémon elegíveis; clicar no Pokémon aplica a Ferramenta, sem nova confirmação. Fechar a lista ou voltar às ações não executa nada. Botão Detalhes separado abre a carta sem jogá-la.

A validação continua em DesktopMatch.executeHuman e no motor Kotlin. Custos, escolhas de efeitos, moedas, turnos, persistência e snapshots de desfazer mantêm a lógica existente. Não são fabricados actionIds nem alterados estados pelo componente visual.

Confirmações que registram movimentos físicos do BOT/Solo Guiado, Ciente do resumo, exclusão e encerramento assistido permanecem com seus significados existentes. A alteração remove a confirmação redundante dos botões Minha jogada, não a necessidade de informar escolhas das regras.

## Arquivos e preservação

- `desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopActions.kt`: execução direta, alvo da Ferramenta e acesso independente a detalhes.
- `Main.kt`, `desktop/build.gradle.kts`, `scripts/install_desktop_user.ps1`: versão Windows 0.2.6.
- `scripts/archive_desktop_026.py`: pacotes sem substituir releases existentes.
- Documentação principal/multiplataforma e este relatório.

Backup incremental CRC verificado: `artifacts/backups/before-desktop-026-20261114-154446.zip`, SHA-256 `E8A291254A060154543753A69D28E1490018D50B45102284217527BFEBD965F5`. Backups anteriores preservados; nenhuma limpeza de builds/caches ou dados de usuário.

Sem alteração do motor, estratégia, Room 3/SQLite Desktop 2, APK Android ou biblioteca de 16 decks/226 referências e artes PT.

## Validação

**636 testes aprovados** (590 Android + 38 Desktop + 8 shared), sem falhas/erros/ignorados. Lint zero erros/17 avisos anteriores; compilação e pacotes verificados. Bateria de regressão inclui os testes existentes de aplicação por identificador legal, anexação no alvo selecionado, conservação, persistência e desfazer. Não foram criados testes que apenas repetem a alteração trivial do callback visual.

Logs: `artifacts/validation/desktop-026-final.stdout.log` e stderr correspondente. Manifesto final: `artifacts/validation/desktop-026-release.json`. Sem instalação ou nova partida física/inspeção manual de interface nesta entrega.

- `artifacts\releases\desktop-0.2.6\solo-trainer-desktop-0.2.6-installer.exe` — 92756992 bytes. SHA-256 `A3F0E7E823650A90EAFEBF1A2476EE0273DDA6E6639B9C217457D32A07BD697A`.

- `artifacts\releases\desktop-0.2.6\solo-trainer-desktop-0.2.6-windows.zip` — 90978939 bytes. SHA-256 `477B4AF1603D8C3576F7DFE3D86B12DED7C397424B0B0954834AF6ACFF02B4B8`.

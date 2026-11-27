# Windows 0.2.5 — indicadores de Energia na mesa

Data: 14/11/2026. Android permanece 0.20.19/código 50.

## Implementação

Ativo e Banco de ambas as mesas mostram símbolo em círculo colorido e quantidade por tipo, reproduzindo a apresentação do `EnergyTypeBadges.kt` Android. A linha informa Sem Energia quando não há anexos; cada tipo tem descrição acessível em português. A faixa permite rolagem horizontal quando houver muitos tipos.

As cores, símbolos e rótulos seguem o Android: Planta ♣, Fogo ✦, Água ≈, Elétrica ϟ, Psíquica ◉, Lutador ✊, Sombria ☾, Metálica ⚙, Fada ✿, Incolor ◇ e Dragão ◈. Especial sem tipo identificado usa ? cinza. São indicadores visuais do aplicativo, não novos arquivos de arte oficiais.

As quantidades representam cartas anexadas, não unidades fornecidas para pagar ataques. Por exemplo, uma Energia especial que fornece duas unidades continua contando como uma carta. Não é presumido um tipo ausente: consulta usa o catálogo fixado da sessão e o mesmo fallback do Android. Não são consultadas mãos nem Prêmios ocultos.

A linha substitui o contador genérico E/Energias no Ativo e Banco. Dimensionamento do Banco reserva mais 22 dp de legenda; imagens continuam adaptáveis à altura de cada mesa, sem introduzir rolagem vertical central. Ferramentas continuam com sua própria miniatura. Nenhuma regra ou estratégia foi alterada.

## Arquivos

- Novo `desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopEnergyBadges.kt`: agrupamento e componentes visuais.
- `DesktopTable.kt`: integração Ativo/Banco e reserva de altura.
- Novo `desktop/src/test/kotlin/br/com/solotrainer/desktop/DesktopEnergyBadgesTest.kt`: agrupamento, cartas especiais, referência desconhecida e ausência de anexos.
- `Main.kt`, `desktop/build.gradle.kts`, `scripts/install_desktop_user.ps1`: versão 0.2.5.
- `scripts/archive_desktop_025.py`: empacotamento sem sobrescrever releases anteriores.
- Contexto, progresso e documentos multiplataforma atualizados ao final.

## Preservação e validação

Backup incremental CRC verificado: `artifacts/backups/before-desktop-025-20261114-153648.zip`, SHA-256 `FF6EC9BB10C6BDA7603A79E6700A98E098B55F9B5F14C833C421CF0E51364247`. Backups/releases anteriores preservados.

Motor único, estratégia, Room 3/SQLite Desktop 2 e APK Android não alterados. Mantidos 16 decks de 60 cartas, 226 referências e artes PT. Biblioteca/recursos offline e regressão completa são verificados pela mesma bateria Gradle. Teste existente de dimensionamento cobre 45 combinações de tamanho/evoluções/condições/Ferramentas usando a nova reserva de altura.

**636 testes aprovados**: 590 Android + 38 Desktop + 8 shared, sem falhas/erros/ignorados. Lint zero erros/17 avisos anteriores. Três testes novos de Energias e dimensionamento existente aprovados. Compilação e pacotes verificados. Logs em `artifacts/validation/desktop-025-final.stdout.log` e stderr correspondente. Manifesto final `artifacts/validation/desktop-025-release.json`. Sem instalação, partida física manual ou nova inspeção visual em outro PC nesta entrega. Limitações gerais de regras permanecem as das versões anteriores.

- `artifacts\releases\desktop-0.2.5\solo-trainer-desktop-0.2.5-installer.exe` — 92756992 bytes, SHA-256 `3FC75AA9768569222BAED31BE93CF00733219B20768BFB2327FED654A18D6CBD`.

- `artifacts\releases\desktop-0.2.5\solo-trainer-desktop-0.2.5-windows.zip` — 90976791 bytes, SHA-256 `E965D9CA71B99029E6344C6C15AC52D8436DE71161260F5D486D0F692FC2CD50`.

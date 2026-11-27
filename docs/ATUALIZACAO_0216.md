# Atualização 0.20.16 — Ações sempre no painel moderno

## Correções de usabilidade
- **Unificação geral de Minha jogada:** a coluna de categorias permanece fixa à esquerda enquanto as ações rolam independentemente à direita em estados normais e em **todos os estados com efeito ou resolução pendente**. O painel moderno não volta ao antigo `MatchActionPicker` após evoluir, baixar Pokémon, jogar Treinador ou ativar Habilidade.
- **Meowth ex (Captura de Última Hora):** ao baixar a carta, a resolução da habilidade aparece em **Habilidade** e os botões de escolha/conclusão são exibidos diretamente à direita, com confirmação em diálogo contextual — sem o seletor antigo de "Ação disponível".
- **Demais efeitos:** `ResolveEffect`, `RecordPeek`, `ReportSearch`, `RecordDraw`, `ResolveCheckup` e resoluções complementares aparecem no painel moderno, com seção **Resolver** e controles contextuais; não são deslocados para o menu antigo.
- **Revelar, buscar e registrar cartas:** onde havia lista suspensa antiga, o modo moderno usa caixa de pesquisa e **opções clicáveis em lista direta**, com filtro por nome/coleção. O painel antigo permanece apenas no fluxo legado do Solo Guiado, que não utiliza `MatchWorkspace`.
- **Título da tela:** "Minha jogada" permanece fixo no topo do sheet. "Minha ação" passa a integrar uma `Column` com limites mensuráveis, acima das duas colunas, eliminando sobreposição com os filtros laterais.
- **Navegação:** após ações comuns, manter `Minha jogada` aberto e recalcular ações válidas. Quando o turno **HUMAN** passa para **BOT**, voltar automaticamente à mesa. Botão fixo **Encerrar turno • voltar à mesa** permanece acessível mesmo com o painel aberto, além do botão existente no rodapé.
- **Outras resoluções e controles** mantém acesso a controles adicionais, mas não chama o antigo seletor de ações. O botão **Mais** continua apresentando ajustes e histórico.

## Segurança
- Nenhuma mudança no motor de efeitos, cartas, regras, estratégias ou banco Room; somente interface Kotlin.
- Todos os **16 decks**, **226 referências bilíngues** e **226 artes em português** continuam incluídos no APK. Áudios e todos os assets anteriores foram validados byte a byte contra 0.20.15.
- Assinatura Android idêntica, esquema Room 3, nenhum apagamento/reinstalação de dados.
- Backup pré-edição: `artifacts/backups/before-action-unification-20261113-235250.zip` (SHA-256 `3DD3D794C09ACF2E19E6718471332014BCCBDD1F231F46850CF10C2EC756FE8A`).
- Backup **antes da atualização do tablet**: `artifacts/device-backups/tablet-before-0216-20261114-000713.tar` (SHA-256 `6C00632F15E3D142F6408E3C2913A19DA5CA178C80EA907177E28E40ED8F919A`), com banco e DataStore verificados.

## Compilação, testes e instalação
- Versão **0.20.16**, código 47. `assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug` — **BUILD SUCCESSFUL**.
- **585 testes unitários em 52 suítes, 0 falhas/0 erros/0 ignorados**; lint **0 erros, 17 avisos**.
- `VirtualConductionUiTest`: **8 testes aprovados**, incluindo Meowth após entrada em jogo, habilidade no submenu, painel sem lista suspensa antiga, título acima das categorias, persistência do painel após ações comuns e fechamento ao encerrar turno.
- APK `artifacts/releases/solo-trainer-0.20.16.apk` — **32.660.130 bytes**, SHA-256 `E56E849E15267B623FF2348930ABC7777EE9F06FEB05F40AC6FA3C95080D0B19`.
- Android real: instalação por `adb install -r` em **Samsung Galaxy Tab S7 FE (SM-T735, Android 14)**; Package Manager confirmou **0.20.16/código 47**, arquivos `solo-trainer.db` e DataStore presentes depois da atualização.
- **2 testes instrumentados aprovados no tablet**: `FourDeckReadinessDeviceTest` (inicialização dos 4 decks novos) e `CardArtworkDeviceTest` (226 imagens PT offline).
- **Limite da validação:** a navegação do painel moderno foi verificada pelo teste Compose/Robolectric local; não houve execução manual completa de uma partida real no tablet após esta versão. Isso não deve ser confundido com teste de todas as ações físicas.
- Relatório estruturado: `artifacts/releases/solo-trainer-0.20.16-validation.json`; logs Android `artifacts/audits/tablet-0216-instrumentation-1.txt` e `...-2.txt`.

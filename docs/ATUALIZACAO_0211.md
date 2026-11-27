# Atualização 0.20.11 — ações fixas, compras e descartes agrupados, moeda e Energias

## Escopo
1. **Painel Minha jogada:** categorias sempre fixas à esquerda em retrato/paisagem (94–176 dp), com rolagem vertical própria. Ações legais do grupo aparecem à direita e rolam **independentemente**. A janela principal do painel não precisa mais rolar para selecionar ações comuns. Confirmação contextual continua vinculada ao motor.
2. **Comprar várias cartas:** quando um efeito obriga 2 ou mais compras consecutivas da mão física humana e o deck possui cartas suficientes, o botão “Comprei N cartas • confirmar uma vez” executa o conjunto com validação etapa a etapa e **uma única persistência/desfazer**. Não pede identidades ocultas.
3. **Descartar várias cartas:** para um custo de descarte obrigatório de 2 ou mais cartas, o painel permite escolher quantidades por identidade real da mão, com botões +/- e confirmação de todo o lote. A operação é atômica; se uma carta não for legal, nenhuma alteração é salva. Efeitos opcionais com escolhas condicionais continuam na mecânica anterior.
4. **Martelo Esmagador:** elimina a escolha manual Cara/Coroa. Ao jogar a carta, o botão “Jogar moeda do Martelo” abre a confirmação do sorteio usando o `VirtualCoin` já existente; o resultado é aplicado diretamente pelo motor e registrado no histórico. Se sair Cara, a escolha de Energia adversária permanece obrigatória; Coroa encerra o efeito. Nenhum sorteio gratuito altera a partida.
5. **Energias em mesa:** substituir “⚡ N” por pequenos símbolos circulares coloridos agrupados por **tipo da Energia** e quantidade. Suporta Energia especial de tipo não identificado como “?” em vez de inventar o tipo; ferramentas continuam indicadas. Mantém a linha horizontal em apenas 21 dp, com rolagem horizontal independente se houver vários tipos.

## Segurança
- Mesmas 12 listas de decks, 192 referências e imagens, biblioteca cumulativa, arquivos MP3 embutidos e Central de Efeitos.
- Schema Room 3 sem migração. Bot estratégico, histórico, conhecimento offline e assinatura preservados.
- Backup anterior à alteração: `artifacts/backups/before-grouped-actions-20261113-195235.zip`, SHA-256 `3324A8456F03E07054E35E4AB94A1FC3C897A97A86D525752E937E71224C9768`.
- O dispositivo não foi acessado/instalado automaticamente. Ajustes de interação precisam de validação visual nos celulares e tablets.

## Validação
**Validação final (13/11/2026):** Gradle `assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug` — **BUILD SUCCESSFUL**. **556 testes unitários aprovados em 50 suítes; zero falhas/erros/ignorados; lint zero erros e 17 avisos.** O teste UI verifica colunas e rolagem independente; testes de lote verificam compra/descarte e ausência de alterações parciais. Assinatura do APK preservada. Todos os assets e MP3s idênticos à versão 0.20.10. APK completo `artifacts/releases/solo-trainer-0.20.11.apk` (29.503.061 bytes); SHA-256 `D677920A962E88AAD551399E42309836ADA0CB3F0417952B43E6D764F7E98697`. Manifesto: `artifacts/releases/solo-trainer-0.20.11-validation.json`. Instrumentação compilada, não executada; teste visual em dispositivo ainda pendente.

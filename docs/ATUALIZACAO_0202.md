# 0.20.2 — seleção de ações e informações da mesa

Entregue em 18/10/2026: versão 0.20.2/código 33/Room 3, instalada por atualização no S23 Ultra. Todos os sete decks e 140 referências PT/EN permanecem no APK, idênticos à distribuição anterior. Assinatura preservada; nenhuma alteração no motor, estratégia, persistência ou permissões.

- `SearchableChoice.kt`: Cancelar/Confirmar logo após a escolha e antes dos detalhes; removido o parágrafo repetido do Drakloak fora da caixa. A dica de busca fica somente antes de selecionar. Moeda de Confusão continua obrigatória, com botão desabilitado até informar o resultado.
- `ActionPresentation.kt`: rótulos de alvo com nome do Pokémon e posição, sem repetir nomes já presentes na ação. Energia omite o lado: “Ligar Energia Psíquica • Dreepy • Banco 1”. Pokémon homônimos são diferenciados pelo Banco.
- `SoloGuidedControls.kt`: usa a mesma identificação de alvo, inclusive ao ligar Energia.
- `BoardEffectSummary.kt` e `PhysicalTablePanel.kt`: Estádio com nome/descrição em Anexos e condições, mesmo sem anexos ou alvos contínuos. Prefere o texto da referência local PT/EN; usa resumo nativo se necessário e avisa se não houver texto, sem presumir mecânicas.

Backups CRC verificados: `artifacts/backups/before-0202-action-layout-*` e `before-0202-targets-stadium-*`. Nenhum APK anterior sobrescrito. Mudanças de produção limitadas aos cinco arquivos de interface acima e versão no Gradle; fontes de domínio/dados e assets preservados por comparação de hashes com a entrega 0.20.1.

Build final offline em processo novo: `assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug --offline --no-daemon -Pkotlin.compiler.execution.strategy=in-process`, **BUILD SUCCESSFUL em 7min07s**. **491 testes/43 suítes aprovados**, zero falhas/erros/ignorados. Lint: zero erros e três avisos. A primeira compilação dos botões passou antes das instruções adicionais de alvos/Estádio; a rodada final inclui todas as alterações.

**29 testes instrumentados aprovados no S23, zero falhas, 62,879s**: `EffectCenterDeviceTest` (9), `Stage67MatchDeviceTest` (8), `Stage0201EffectsDeviceTest` (4), `ActionPickerDeviceTest` (8). Room/preferências isolados ou componentes imutáveis; sem uso da partida real como fixture. Verificados botões visíveis acima de detalhes longos, seleção sem executar, cancelamento, confirmação única, invalidação da seleção, Confusão, nomes de dois Dreepy, descrição de Estádio sem anexos e regressões das modalidades/Central. Log: `artifacts/device/0202-s23-instrumentation.txt`.

Backup anterior à instalação: `artifacts/backups/DEVICE_SERIAL-before-gameplay-20261018-131105.tar`, SHA-256 `BB1DE232B4D2D7CCFEB67FDE5DF2AB2AFEC2696445B7ADF305FA2281B81AE452`. Backup final: `artifacts/backups/DEVICE_SERIAL-final-gameplay-20261018-131423.tar`, SHA-256 `1E4328BAD9FD3465717482EF03B43D6682B346E0B1D0B1F524139F03283C6DE3`. Duas leituras consistentes e integridade SQLite aprovadas em ambos. Comparação confirmou **todas as linhas do banco e DataStore idênticos**: sete decks, uma partida, 161 registros de catálogo e duas solicitações históricas preservados. As mesas continuam com 60 cartas cada. Não foi executada ação na partida real.

Tela inicial real confirmou Versão 0.20.2 (`artifacts/device/s23-0202-version.png`); aplicativo reaberto no início. Relatório de preservação: `artifacts/audits/0202-s23-preservation.json`. Não houve nova rodada física no tablet ou partida física completa nesta revisão. Histórico detalhado e cobertura das cartas são os da 0.20.1; não se acrescentaram efeitos desconhecidos.

APK: **`artifacts/releases/solo-trainer-0.20.2.apk`**.

SHA-256: **`5E56E37B37408388F698077C393CE773008E427B9B021626F152D2BD5676BEB3`**.

Manifestos técnico/dispositivo, AndroidTest e ZIP de relatórios ao lado do APK, com prefixo `solo-trainer-0.20.2`. Variante técnica mantida; arquivo distribuído sem debug no nome. Próxima correção: 0.20.3, código Android superior a 33.

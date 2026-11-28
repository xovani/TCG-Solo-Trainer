# Atualização 0.20.14 — instalação real no Galaxy Tab S7 FE

## Instalação e salvaguardas
- Tablet via ADB: Samsung Galaxy Tab S7 FE, SM-T735, Android 14, ID ADB [identificador local omitido].
- Versão anterior instalada: 0.20.13/código 44. Versão instalada por `adb install -r`: **0.20.14/código 45**. Após a instalação, o Android confirmou versão 45.
- **Não houve desinstalação, limpeza de dados, exclusão de decks nem redefinição de banco.**
- Antes da instalação, foi criado backup consistente dos diretórios privados `databases` e `files` do aplicativo (incluindo DataStore), após fechar o processo: `artifacts/backups/tablet-SM-T735-v02013-before-update-20261113-220018.tar`, 5.302.272 bytes, SHA-256 `f23ef6b8dfda15f49a19585709bc251a92267b0e5a70b4c03fecca02c0c111d9`. Backup verificado por leitura do arquivo TAR.
- O aplicativo voltou à tela inicial e o botão **Continuar partida** permaneceu disponível.

## Testes de compilação e integridade
- Gradle: `assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug` — **BUILD SUCCESSFUL**.
- **560 testes unitários (51 suítes)**, 0 falhas, 0 erros, 0 ignorados; lint 0 erros, 18 avisos.
- Conferência do pacote: **16 decks, 226 referências EN/PT, 226 imagens PT**.
- Todos os recursos de áudio e as 211 artes PT existentes em 0.20.13 permaneceram byte por byte idênticos na 0.20.14.
- Certificado de assinatura idêntico ao da 0.20.13: `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`.
- APK arquivado: `artifacts/releases/solo-trainer-0.20.14.apk`, 32.611.006 bytes, SHA-256 `ea30686d30a4e2c707bb615e9bb49ec0e502cb1bf514ee470060ffdd46822621`.

## Regressões em aparelho
1. **Bug reproduzido antes do upgrade** (0.20.13): sessão real do jogador com Martelo Esmagador pendente; tocar **Resolver ação** provocou `java.lang.IllegalStateException: Vertically scrollable component was measured with an infinity maximum height constraints`. Log salvo em `artifacts/audits/repro-crash-martelo-02013.log`.
2. **Após atualização** (0.20.14): reaberta a mesma sessão pelo botão **Continuar partida**. Tocar **Resolver ação** exibiu os controles de Martelo Esmagador sem fechar o app. Abrir **Jogar moeda do Martelo** exibiu o diálogo **Moeda do Martelo Esmagador**, com botão de sorteio e Voltar à mesa, sem `FATAL EXCEPTION` no Logcat. Não foi realizado o lançamento efetivo, preservando o estado da partida do usuário.
3. **Outras resoluções e controles**: teste de regressão com sessão sintética no Robolectric/Compose; abre o painel, mostra a navegação e retorna às ações rápidas sem falha. O teste está dentro de `VirtualConductionUiTest`, executado com sucesso na tarefa Gradle `testDebugUnitTest --tests br.com.solotrainer.ui.VirtualConductionUiTest`. Não houve execução desse fluxo específico na sessão real do tablet, porque ela estava bloqueada em uma resolução de moeda.
4. **Artes PT no dispositivo**: APK de instrumentação instalado e teste de Android real `CardArtworkDeviceTest#everyBundledPrintingDecodesOfflineInNativeAndroid` executado: **OK (1 test)**; decodificou as 226 imagens de cartas incorporadas, sem internet. Registro `artifacts/audits/tablet-0214-artwork-instrumentation.txt`.

## Limitações de cobertura e pendências
- A validação desta entrega cobre **instalação segura, integridade de assets, navegação e reprodução do crash**; não comprova jogabilidade integral dos quatro decks novos.
- A biblioteca identifica **Basic Box, Mega Rayquaza, Dhelmise (Esconde-Some) e Slowking** com `pendingEffects=true`. Portanto, estão incorporados para consulta, mas **os efeitos nativos desses quatro decks ainda não devem ser declarados integralmente implementados ou jogáveis**.
- Os testes no tablet não executaram um lançamento de moeda que alterasse a partida do usuário, nem uma partida completa com os quatro decks.
- A auditoria de todas as origens de moedas no motor Kotlin foi iniciada, mas **não há comprovação de cobertura 100% das moedas** em Confusão, todos os ataques, treinadores e Checape; evitar anúncio de conclusão até testes específicos.

## Arquivos de verificação
- `artifacts/releases/solo-trainer-0.20.14-validation-device.json`.
- `artifacts/audits/tablet-0214-ui-navigation.log`.
- `artifacts/audits/repro-crash-martelo-02013.log`.
- `artifacts/audits/tablet-0214-artwork-instrumentation.txt`.

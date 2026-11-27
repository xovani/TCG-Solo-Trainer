# Conferência para publicação — 27/11/2026

Fontes Android 0.20.25/código 56 e Windows 0.2.18. O código do aplicativo e seus efeitos não foram alterados para esta publicação.

Uma invocação Gradle executou `:app:verifyDeckLibraryAssets`, `:game-data:verifySharedCardAssets`, `:shared:test`, `:desktop:verifyDesktopOffline`, `:app:testDebugUnitTest --tests br.com.solotrainer.ui.DirectMatchActionsTest` e `:app:assembleDebug`, com as dependências locais disponíveis.

Resultado: **BUILD SUCCESSFUL**, 62 tarefas, 5 executadas e 57 atualizadas. Biblioteca offline: **17 decks completos, 230 referências PT/EN e 230 artes PT-BR**. Os relatórios disponíveis dos testes selecionados registram 3 casos Android e 24 compartilhados, sem falhas ou erros; as tarefas de testes foram reutilizadas pelo Gradle quando consideradas atualizadas. Não foi executada a suíte completa Android/Desktop, não houve instalação em aparelho e não foi feita nova homologação visual.

O SDK emitiu aviso de metadados XML de versões diferentes, sem impedir a compilação. Uma primeira tentativa de captura de logs foi interrompida pelo tratamento de saída nativa do PowerShell; a execução com stdout/stderr separados terminou corretamente.

A publicação preserva os fontes do motor, listas, referências, artes e áudios. Exclui bancos pessoais, exportações de partidas, caches/builds, SDK/JDK, backups e chaves. Capturas de versões anteriores ilustram a apresentação no README. O runtime/modelo Piper do Windows é uma dependência externa documentada em [RECURSOS_PIPER.md](RECURSOS_PIPER.md), não um pacote distribuído por este repositório.

# Biblioteca de recursos PT-BR — origem única

Este módulo **não possui uma segunda coleção editável**. A origem canônica continua em `../app/src/main/assets/` para preservar os scripts e o APK Android atuais.

O Gradle `:game-data` empacota exatamente esses arquivos num JAR de recursos Java usado pelo aplicativo Desktop.

Conteúdo de referência (14/11/2026): 16 decks completos, 226 referências oficiais PT/EN e 226 artes PT-BR em WebP.

Para adicionar cartas: atualizar primeiro `../app/src/main/assets/presets` e `../app/src/main/assets/card-images`, e o efeito Kotlin em `../shared/src/main/kotlin`.

Não copiar manualmente imagens ou JSON para `desktop`; não editar os arquivos dentro de `build/` ou dos JARs.
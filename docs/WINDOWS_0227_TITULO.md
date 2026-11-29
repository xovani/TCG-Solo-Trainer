# Windows 0.2.27 — título da janela e metadados de versão

29/11/2026. Correção exclusiva Windows. O título tinha o literal 0.2.21, enquanto o rótulo interno e o instalador eram atualizados separadamente. Não era uma versão antiga do motor.

## Implementação

`desktopReleaseVersion` em `desktop/build.gradle.kts` é a única definição editável da versão Windows. Alimenta `packageVersion`, o diretório isolado de distribuição e a tarefa `generateDesktopVersion`. Esta tarefa declara a versão como entrada Gradle e gera `desktop-version.properties`, incluído por `processResources`.

`DesktopBuild` lê e valida o recurso empacotado. `Main.kt` usa `DesktopBuild.windowTitle` no título e `DesktopBuild.label` no rodapé. Uma próxima atualização modifica somente `desktopReleaseVersion`; não deve editar números separados na interface. Metadados ausentes ou inválidos são erro explícito, sem mostrar uma versão antiga como fallback.

## Preservação e verificação

Backup dos seis arquivos preexistentes alteráveis antes da edição: manifesto em `artifacts/validation/window-version/backup.json`. Sem Git no diretório. Nenhuma limpeza, desinstalação, alteração de bancos, regras, BOT, preferências, áudio ou dados de usuário. Android permanece 0.20.41/72. Pacotes anteriores não são substituídos.

Compilação aprovada em 8 min 15 s e publicação concluída. Verificações aprovadas: 19 decks e 253 referências/imagens PT-BR; recurso da versão dentro do JAR final; leitura em tempo de execução do título e do rodapé; igualdade de motor, corpus, Piper/Faber, recursos e runtime com o pacote anterior. Nenhuma suíte completa ou partida real necessária para esta alteração de metadados. Não foi aberta GUI nem instalado o Windows no computador do usuário.

Scripts: `validate_window_version.ps1` e `archive_window_version.py`. Saída isolada `desktop/build/compose/releases/0.2.27`. Evidências em `artifacts/validation/window-version`.

## Resultado e artefatos

**Entregue.** Corrigido o título da janela, que ainda mostrava 0.2.21. A versão Windows agora tem uma única origem: `desktopReleaseVersion` no Gradle. Ela gera o recurso empacotado usado tanto no título quanto no rodapé e também define a versão do instalador. Nesta entrega, todos usam **0.2.27**.

Compilação aprovada em 8 min 15 s. Verificação em tempo de execução do JAR final confirmou “Pokémon TCG Solo Trainer Desktop · 0.2.27” e “Windows 0.2.27”, sem abrir interface ou banco. Os 19 decks/253 referências/artes foram validados. Sem suíte completa, instalação Windows ou teste de partidas reais nesta correção de metadados.

Instalador e ZIP completos em `artifacts/releases/desktop-0.2.27`, com Piper/Faber e runtime preservados. O ZIP final tem 2.167 arquivos de distribuição, mais manifesto e auxiliares de instalação. Uma primeira cópia omitiu arquivos por caminhos longos; foi retida na validação, substituída antes da entrega por empacotamento pelo alias T: e conferida contra o pacote anterior e o manifesto Piper. Android 0.20.41/72 e seus APKs, motor, corpus, áudio, dados e releases anteriores intactos. Backup anterior à edição verificado. Relatório [docs/WINDOWS_0227_TITULO.md](docs/WINDOWS_0227_TITULO.md); evidências e hashes em `artifacts/validation/window-version/release.json`. Blocos abaixo são históricos.

- `artifacts/releases/desktop-0.2.27/solo-trainer-desktop-0.2.27-installer.exe`: 273406464 bytes; SHA-256 `23fa019a192c8db5dd83c1b73e03ed9caada1669663d753e85985ef58ba68a84`.
- `artifacts/releases/desktop-0.2.27/solo-trainer-desktop-0.2.27-windows.zip`: 271656993 bytes; SHA-256 `2da0b340337d91ed1c624d1bd87351435288b40e0706a52f42824f65772ea5e3`.

O ZIP intermediário incompleto está somente em artifacts/validation/window-version/portable-long-path-incomplete.zip; não usar para instalar. A versão válida é a publicada acima. O instalador foi produzido pelo caminho curto desde o início. A verificação do recurso utilizou um pequeno programa Java isolado contra o classpath empacotado; não abriu banco nem GUI. Não houve alteração em arquivos Android/shared ou migração.

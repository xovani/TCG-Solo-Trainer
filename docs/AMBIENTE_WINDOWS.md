# Ambiente Windows e mudança de pasta

Pasta atual: `<PASTA_DO_PROJETO>`.

Os scripts descobrem o projeto pela própria localização. As tarefas do VS Code usam `${workspaceFolder}`, com diretório de trabalho explícito. Não utilizam a pasta antiga da Área de Trabalho. Abra esta pasta como workspace.

```powershell
.\scripts\check_environment.ps1
.\scripts\gradle.ps1 assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug --offline --no-daemon -Pkotlin.compiler.execution.strategy=in-process
```

O ambiente utiliza JDK 17 e SDK de `%USERPROFILE%\AndroidDev`; `local.properties` aponta para esse SDK, que não foi movido. Python é o comando `python` do Windows. A compilação não depende do Python nem dos arquivos externos de listas.

Caminhos longos: `project_paths.ps1` reutiliza um alias `subst` correspondente ao projeto, ou cria uma letra livre entre T: e Z:. O alias é somente outro nome para a mesma pasta; não copia nem move o projeto e não substitui unidades existentes. Nesta máquina foi usado T:. Após reiniciar o Windows, o script pode recriar o alias. Evite iniciar Gradle simultaneamente por caminhos diferentes. Prefira o script ou as tarefas configuradas, em vez de executar o wrapper diretamente.

Caches, builds, Wrapper, dependências, APKs anteriores e chave `.android/debug.keystore` foram preservados. O cache de transformação de `ui-test-release` que falhava ao concluir a renomeação foi recuperado por cópia verificada pelo caminho curto; temporários originais e a primeira cópia incompleta foram preservados. Evidência: `artifacts/audits/0203-gradle-path-repair.json`.

`scripts/november_refs.py` aceita `SOLO_TRAINER_DECK_SOURCE` para consultar listas originais em outra localização e possui fallback nas cópias de `docs/examples/novembro-2026`. As referências e imagens já embarcadas permitem compilar offline.

Os registros e manifestos de entregas antigas mantêm seus caminhos históricos. Eles não configuram o ambiente atual e não foram reescritos como se tivessem sido produzidos nesta pasta.

## Listas externas para ferramentas de desenvolvimento

Para `scripts/fetch_new_decks_random.py`, `scripts/package_new_decks_random.py` e `scripts/november_refs.py`, configure `SOLO_TRAINER_DECK_SOURCE` com a pasta das listas. O valor padrão é a pasta `Pokemon TCG/Decks` dentro do diretório do usuário atual. Nenhum caminho pessoal do autor é necessário.

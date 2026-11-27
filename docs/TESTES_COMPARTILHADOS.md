# Testes e comandos — Kotlin compartilhado

Entrega aprovada:662 testes; Piper Faber autossuficiente; Android0.20.21/52; Windows0.2.13; pacote final verificado. Ver [relatório](PIPER_WINDOWS_0213.md).

Estado validado15/11/2026: Windows0.2.13 usa Piper oficial1.8.0/Faber com runtime incluído; Android0.20.21/52 compartilha correção da troca forçada perante Véu Repelente. Estratégia, bancos e corpus17decks/230cartas preservados. Resultados finais em [relatório Piper](PIPER_WINDOWS_0213.md); blocos0.2.12/Kokoro abaixo são históricos.

Atualização Windows0.2.12: Kokoro pré-carregado silenciosamente, primeiro trecho menor e preparação do próximo durante reprodução. Compilação/empacotamento sem testes nesta entrega, por solicitação explícita; resultados0.2.11 abaixo são históricos. Android0.20.20/51 e motor sem alterações. Ver [pipeline](KOKORO_PIPELINE_0212.md).

Estado vigente: Windows0.2.11 usa Kokoro offline pf_dora42/pt-br, modelo FP32 e runtime CPU incluídos no instalador e portátil, sem SAPI. Android permanece0.20.20/51; motor,17 decks/230 referências/artes e bancos inalterados.655 testes aprovados; ZIP final validado após extração em pasta com acento. Ver [relatório Kokoro](KOKORO_WINDOWS_0211.md). Seções anteriores específicas de versões são históricas.

## Atualização vigente — Android 0.20.20/51 · Windows 0.2.10

Gustavo incluído: 17 decks/230 referências e imagens PT; quatro novas impressões em catálogo shared, handlers/estratégia preservados. União Desktop deduplicada, instalação Android aditiva. 648 testes aprovados, lint zero erros/3 avisos; assinatura e schemas preservados. IO de eventos de áudio protegido contra falha do controle. [Relatório](DECK_GUSTAVO.md), manifesto `artifacts/validation/gustavo-release.json`. Instrumentação só compilada, sem instalação automática. Histórico abaixo.

## Atualização vigente — Windows 0.2.9 · Android 0.20.19/50

Ciente interrompe leitura atual/pendente via evento ordenado, sem desativar voz futura ou parar música. Sessões independentes preservadas. 639 testes aprovados; motor/schemas/Android inalterados. [Relatório](ATUALIZACAO_DESKTOP_029.md), manifesto `artifacts/validation/desktop-029-release.json`. Histórico mantido abaixo.

## Atualização vigente — Windows 0.2.8 · Android 0.20.19/50

Música/foreground em processos e sessões independentes; verificações Core Audio reais substituem a checagem insuficiente de propriedades100 das versões anteriores. Inicialização música40/voz100, migração musical única e persistência posterior. 638 testes aprovados; motor/schemas/Android preservados. [Relatório](ATUALIZACAO_DESKTOP_028.md), manifesto `artifacts/validation/desktop-028-release.json`. Histórico mantido abaixo.

## Atualização vigente — Windows 0.2.7 · Android 0.20.19/50

Sons de resultado em ganho 100 como voz, independentes da música; slider exclusivo da trilha. 637 testes aprovados, lint sem erros. Motor/bancos/Android preservados. [Relatório](ATUALIZACAO_DESKTOP_027.md), manifesto `artifacts/validation/desktop-027-release.json`. Histórico preservado abaixo.

## Atualização vigente — Windows 0.2.6 · Android 0.20.19/50

Minha jogada executa diretamente, Ferramentas após escolher alvo legal; Desfazer e validações do motor preservados. 636 testes aprovados, lint sem erros. Motor/bancos/Android inalterados. [Relatório](ATUALIZACAO_DESKTOP_026.md), manifesto `artifacts/validation/desktop-026-release.json`. Histórico preservado abaixo.

## Atualização vigente — Windows 0.2.5 · Android 0.20.19/50

Indicadores de Energia por tipo no Ativo/Banco Windows, equivalentes à apresentação Android; quantidades por carta e reserva de altura. 636 testes aprovados, lint sem erros. Motor/bancos/Android preservados. [Relatório](ATUALIZACAO_DESKTOP_025.md), manifesto `artifacts/validation/desktop-025-release.json`. Histórico preservado abaixo.

## Atualização vigente — Windows 0.2.4 · Android 0.20.19/50

Voz Windows com ganho 100 independente da música; saída/mixer do sistema respeitados. Atenuação/restauração testadas no worker nativo. 633 testes aprovados; motor, bancos e APK Android inalterados. [Relatório](ATUALIZACAO_DESKTOP_024.md). Pacotes/hashes em `artifacts/validation/desktop-024-release.json`. Histórico preservado abaixo.

## Atualização vigente — Android 0.20.19/50 · Windows 0.2.3

Barra/cabeçalho Android adaptáveis em telas baixas, sem alteração de motor, bancos, Windows ou Solo Guiado. **633 testes aprovados**, lint sem erros. APK/assinatura/recursos verificados; instrumentação somente compilada, homologação no aparelho pendente. [Relatório](ATUALIZACAO_0219.md). Empacotador `scripts/archive_android_02019.py`. Seções seguintes preservam o histórico.

## Atualização vigente — Windows 0.2.3

Seleção explícita de alvo de Ferramentas, posições em Energia/Ferramenta e identificação dos decks na mesa. Motor/bancos/Android 0.20.18 inalterados; 630 testes aprovados. Pacotes e evidências em [relatório 0.2.3](ATUALIZACAO_DESKTOP_023.md). Empacotador `scripts/archive_desktop_023.py`. Seções seguintes preservam o histórico.

## Atualização vigente — Windows 0.2.2 / Android 0.20.18 (49)

628 testes aprovados (587 Android + 33 Desktop + 8 shared), sem falhas/erros/ignorados. Lint zero erros/17 avisos. Mesma bateria Gradle completa abaixo; empacotamento atual scripts/archive_desktop_022.py. Log desktop-022-final.stdout.log, manifesto desktop-022-release.json. Instrumentação apenas compilada.

[Relatório atual](ATUALIZACAO_DESKTOP_022.md). Seções seguintes preservam o histórico das versões anteriores.

## Validação vigente — etapas 4–7

Executar numa única chamada a `scripts/gradle.ps1`:

```powershell
.\scripts\gradle.ps1 :shared:test :game-data:verifySharedCardAssets :desktop:test :desktop:verifyDesktopOffline :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug :desktop:createDistributable :desktop:packageExe --offline --no-daemon '-Pkotlin.compiler.execution.strategy=in-process'
```

Último resultado: **587 Android + 18 Desktop + 2 shared = 607**, sem falhas/erros/ignorados, lint zero erros/17 avisos. Log final `artifacts/validation/desktop-final3-build.stdout.log`, manifesto `artifacts/validation/desktop-stages-4-7.json`. Instrumentação apenas compilada. Abertura real Windows e áudio usam bancos/arquivos temporários isolados.

`--check-data` no executável verifica recursos offline; `--smoke-session` simula partidas isoladas; `--ui-smoke` abre a mesa com banco sintético. Capturas devem usar `scripts/capture_desktop_window.py HWND arquivo.png`, exclusivamente para a janela Solo Trainer. Não capturar a tela inteira ou interagir com outros aplicativos.

`verify_stages_1_3.py` continua sendo um verificador da fundação histórica (versão 47/60 arquivos), não deve ser usado como critério da entrega atual. O empacotamento atual é `scripts/package_desktop_020.py`, que não sobrescreve releases existentes.

[Relatório e limites de homologação](DESKTOP_ETAPAS_4_7.md). O texto seguinte registra a validação histórica.


Executar a partir da raiz em PowerShell, sem privilégios de administrador.

```powershell
.\scripts\gradle.ps1 :shared:test
.\scripts\gradle.ps1 :game-data:verifySharedCardAssets
.\scripts\gradle.ps1 :desktop:test :desktop:verifyDesktopOffline
.\scripts\gradle.ps1 :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

**Atalhos Windows:** `powershell -ExecutionPolicy Bypass -File .\scripts\desktop.ps1 -Mode verify` (sem GUI), `-Mode run` (abre a interface), `-Mode test` (testes), `-Mode portable` (prepara pasta portátil).

## O que é verificado

- `:shared:test`: carrega a biblioteca do JAR de recursos, verifica 60 cartas e identidades, realiza aberturas virtuais determinísticas e checagem de conservação quando o deck está marcado como pronto.
- `:game-data:verifySharedCardAssets`: todas as imagens do índice existem, são PT e possuem exatamente o tamanho esperado; quantidade de referências igual à de imagens.
- `:desktop:test`: usa o motor compartilhado, carrega listas e abre uma arte WebP em ambiente JVM.
- `:desktop:verifyDesktopOffline`: verifica a biblioteca de decks, o índice de referências e **cada uma** das imagens embutidas, sem rede ou GUI.
- `:app:testDebugUnitTest`: suíte de regressão Android preservada; os pequenos ajustes feitos nos testes explicitam anulabilidade nas APIs entre módulos, sem alterar as regras.
- `:app:assembleDebug`: mesma assinatura, `br.com.solotrainer`, código 47 e Room 3.

**Comparação de efeitos:** ambas as aplicações recebem o JAR `:shared`. Não há segunda implementação de regras na pasta `desktop` ou em `app`. Para testes com aleatoriedade, utilizar sementes/valores determinísticos.

**Não realizar:** `clean`, apagar `.gradle-user-home`, APKs históricos, bancos do tablet ou rodar instaladores que apaguem dados.
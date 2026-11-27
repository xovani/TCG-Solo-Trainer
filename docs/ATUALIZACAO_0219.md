# Android 0.20.19 — barra adaptável da mesa

Data: 14/11/2026. `versionCode = 50`. Windows permanece 0.2.3.

## Diagnóstico

A captura do celular em paisagem mostrava a barra inferior em três linhas (ações, encerrar turno e desfazer), reduzindo fortemente a área disponível para as cartas. A mesa já era medida em uma Column com peso, portanto o problema principal era a altura reservada para controles; não foi removida a reserva de espaço para criar uma sobreposição real.

## Implementação

- `MatchWorkspaceLayout.kt`: frame mede cabeçalho, mesa rolável com peso e barra inferior separadamente. Em altura útil inferior a 480 dp, cabeçalho compacto e controles em uma faixa horizontal. Em telas mais altas, mantém duas linhas acessíveis para a jogada/encerramento.
- Botões continuam com alvos de toque padrão do Material. Em fontes grandes ou larguras insuficientes, a faixa rola horizontalmente em vez de empilhar os controles. Não limita tamanho de fonte do sistema.
- Ações pendentes continuam indicadas por “Resolver ação”. Encerramento mantém a mesma validação e estado desabilitado. “Desfazer última ação confirmada” permanece em Mais; removida somente a cópia redundante da barra.
- No resumo do BOT, Ciente aparece primeiro na faixa compacta; Ver resumo abre o texto completo. Voz ligada/desligada e Ouvir continuam disponíveis na mesma faixa. Narração automática e atenuação musical preservadas.
- Proposta física do BOT mantém Detalhes e confirmação em uma linha em telas baixas; não altera a execução nem elimina a confirmação.
- Retrato/tablet continuam usando o espaço disponível e o tema preto/roxo existente. Solo Guiado mantém o fluxo anterior, pois não usa MatchWorkspace; esta correção não o converte em modo autônomo.

## Arquivos

`app/src/main/java/br/com/solotrainer/ui/MatchWorkspace.kt`, novo `MatchWorkspaceLayout.kt`, `BotTurnNarrator.kt`, `app/build.gradle.kts`, novo `app/src/test/java/br/com/solotrainer/ui/MatchWorkspaceLayoutTest.kt`, `scripts/archive_android_02019.py`, documentação principal e este relatório.

## Testes e preservação

Três testes Compose/Robolectric verificam geometria sem interseção mesa/barra, mais de metade da altura disponível para a mesa nos cenários de teste, botões funcionais, encerramento bloqueado quando ilegal, retrato e paisagem com fonte de 160%. As verificações de geometria usam a estrutura real extraída do workspace e controles reais, com conteúdo sintético na região da mesa; não equivalem a uma partida física completa em aparelho.

Backup incremental com CRC verificado: `artifacts/backups/before-android-02019-20261114-151313.zip`, SHA-256 `029F070EB853D6B43670F51373384D377F1C7E0A1C33E6A63E59036D8419D773`. Backups/releases anteriores, builds, SDK, caches e chave preservados.

Motor único e estratégia não alterados. Room 3, SQLite Desktop 2 e dados existentes preservados; nenhuma migração. 16 decks de 60 cartas, 226 referências PT/EN e 226 imagens PT continuam embarcados. O verificador compara recursos com o APK 0.20.18, assinatura e JAR compartilhado com o pacote Windows 0.2.3.

Nenhum aparelho listado no ADB; sem instalação/desinstalação, instrumentação executada ou alteração de dados em dispositivo. APK de instrumentação compilado. Homologação visual no celular real ainda necessária; o conjunto de regras continua limitado aos efeitos implementados.

## Resultado da validação

Compilação/regressão aprovadas: **633 testes** (590 Android + 35 Desktop + 8 shared), sem falhas/erros/ignorados; lint zero erros/17 avisos anteriores. Os três testes novos de layout passaram. Log: `artifacts/validation/android-02019-final.stdout.log`; manifesto final em `artifacts/validation/android-02019-release.json`.

APK: `artifacts\releases\solo-trainer-0.20.19.apk` (32676569 bytes). SHA-256 `B6001BD1AA70326B3636539FFE2ACA69EAAECEAF2B2E2974EE9935DE804CC490`. Assinatura SHA-256 `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`.

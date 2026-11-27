# Atualização 0.20.12 — Sons de vitória, derrota e desistência

## O que mudou
- Duas faixas de efeito fornecidas pelo usuário foram incorporadas **dentro do próprio APK**, em `res/raw/som_vitoria.mp3` e `res/raw/som_derrota.mp3`. Os MP3 originais permanecem na raiz do projeto, sem alterações.
- Quando uma partida **em andamento** é encerrada com vitória do jogador (`GameResult.winner == HUMAN`), toca **Som Vitória.mp3** uma vez.
- Quando vence o BOT (`winner == BOT`), toca **Som Derrota.mp3** uma vez.
- Quando a partida termina por desistência/abandono (`abandoned == true`), toca **Som Derrota.mp3** uma vez, independentemente de `winner`.
- Empate/interrupção sem vencedor, e sem desistência, não toca nenhum desses sons.
- A trilha musical de fundo já para automaticamente quando `result != null`. O som de resultado é independente da configuração que liga/desliga música de fundo; usa o volume de mídia do aparelho e não repete em loop.
- Reabrir uma partida já terminada no histórico **não repete o som**: a reprodução é acionada somente quando o resultado muda de partida em andamento para encerrada na tela de partida. Sair da tela ou colocar o aplicativo em segundo plano libera/interrompe o reprodutor.

## Implementação
- `MatchOutcomeSound.kt`: classificação pura de resultado, observação da transição de estado por sessão, player nativo Android e gestão de ciclo de vida.
- `SoloTrainerApp.kt`: integra o áudio de encerramento na mesma árvore Compose do jogo, sem editar o motor.
- `MatchOutcomeSoundTest.kt`: quatro testes para vitória, derrota/desistência, ausência de som em empate e incorporação de MP3.
- `app/build.gradle.kts`: versão funcional **0.20.12**, `versionCode 43`. Room 3 permanece inalterado.

## Validação
- Gradle `assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug`: **BUILD SUCCESSFUL**.
- **560 testes unitários em 51 suítes**, 0 falhas, 0 erros, 0 ignorados. Lint: 0 erros, 17 avisos.
- APK assinado e arquivado: `artifacts/releases/solo-trainer-0.20.12.apk` (29.667.011 bytes); SHA-256 `62EB193B8FBC1805C881E89CDB1B41B8CEA02953D547234A78F874F02B3CF5B4`.
- Ambos os MP3 foram verificados **byte a byte** contra os arquivos da raiz dentro do APK.
- Mesma assinatura da 0.20.11; os assets anteriores, 12 decks, 192 referências/imagens e as duas músicas de fundo foram preservados sem alterações.
- Cópia de segurança pré-edição: `artifacts/backups/before-outcome-audio-20261113-202018.zip`.
- Relatório detalhado: `artifacts/releases/solo-trainer-0.20.12-validation.json`.

**Pendente:** teste de reprodução real em celular/tablet. Os testes instrumentados foram compilados, mas não executados no dispositivo; nenhum APK foi instalado automaticamente.

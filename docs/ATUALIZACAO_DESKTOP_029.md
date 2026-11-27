# Windows 0.2.9 — Ciente interrompe a leitura

Data: 14/11/2026. Android permanece 0.20.19/código 50.

## Comportamento

Ao clicar em Ciente no resumo do BOT, a interface solicita parar a fala antes de confirmar o resumo da partida. Evento ordenado `stopSpeech` chega ao worker foreground e purga a leitura atual e as falas anteriores pendentes. Não desativa a preferência de narração nem cancela sons de vitória/derrota; próximos resumos podem ser lidos normalmente.

Quando a fala termina por interrupção, o worker musical detecta o estado e restaura o volume escolhido. Não para a trilha nem altera volume geral do Windows. A fila separada do estado continua evitando que navegação ou configurações apaguem o cancelamento. Tempo de reação depende do processamento assíncrono dos workers, com sondagem a cada 100 ms.

## Arquivos e preservação

- `DesktopAudio.kt`: evento stopSpeech e método de interrupção.
- `windows-audio.ps1`: tratamento do cancelamento com purga SAPI, sem modificar o player de resultado.
- `Main.kt`: callback Ciente solicita interrupção antes de acknowledge; versão visível.
- `DesktopAudioTest.kt`: teste nativo de interrupção durante fala, fala ainda pendente, restauração da música e manutenção da reprodução.
- `desktop/build.gradle.kts`, `scripts/install_desktop_user.ps1`: Windows 0.2.9.
- `scripts/archive_desktop_029.py`: pacotes sem sobrescrever releases, preservando a evidência nativa de isolamento registrada na 0.2.8.

Backup incremental com CRC verificado: `artifacts/backups/before-desktop-029-20261114-202132.zip`, SHA-256 `4DCF47DBD3D500885C38BF6D533C175CB47995B8FE81A2D0698B3EA108AA47C4`. Backups e versões anteriores mantidos.

Não altera motor, estratégia, schemas, partidas, APK Android, 16 decks/226 referências/artes ou volumes independentes. Dados de teste usam bancos temporários; nenhuma instalação ou manipulação de partidas reais.

## Validação

**639 testes aprovados** (590 Android + 41 Desktop + 8 shared), sem falhas/erros/ignorados. Seis testes nativos de áudio passaram; cancelamento de fala em execução e pendente verificados com música continuando em reprodução. Lint zero erros/17 avisos anteriores. Compilação e pacotes aprovados. Logs `artifacts/validation/desktop-029-final.stdout.log` e stderr correspondente. Manifesto final `artifacts/validation/desktop-029-release.json`. Sem nova homologação visual em outro PC nesta entrega; a interrupção é verificada pelo worker real Windows, sem equivaler a medição acústica do dispositivo.

- `artifacts\releases\desktop-0.2.9\solo-trainer-desktop-0.2.9-installer.exe` — 92761088 bytes, SHA-256 `D873CB7216B809526DDBCFEA17B18484DF7C83615BC5FCC5CC26CA699FD0B24A`.

- `artifacts\releases\desktop-0.2.9\solo-trainer-desktop-0.2.9-windows.zip` — 90982476 bytes, SHA-256 `267693DC9B6612D6131FAE4B347B885B8C7BF01C40E6E5D9008C88ED08AB5CB9`.

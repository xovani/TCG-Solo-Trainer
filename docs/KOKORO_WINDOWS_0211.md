# Windows 0.2.11 — Kokoro TTS com pf_dora

## Implementação

Narração Windows substituída por **Kokoro-82M v1.0 FP32**, voz brasileira `pf_dora`, speaker ID42 confirmado nos metadados ONNX, fonemização `pt-br`, saída mono24kHz PCM16. Runtime JNI sherpa-onnx1.13.8 Windowsx64 com ONNX Runtime CPU, duas threads. Não usa SAPI, voz instalada no Windows, Python no dispositivo, API, GPU, download na execução ou serviço remoto. Android permanece0.20.20/código51, com sua arquitetura de áudio anterior.

Modelo e runtime incluídos tanto no EXE instalador quanto no ZIP portátil; extraia o ZIP inteiro e abra `PokemonTCGSoloTrainerDesktop.exe`. `compose.application.resources.dir` tem precedência sobre caminhos de desenvolvimento. Os recursos não são duplicados no JAR principal. Avisos e fontes do componente de fonemização são distribuídos em `app/resources/licenses`.

## Fluxo e volume

`KokoroModel` verifica os recursos por SHA-256 antes de abrir a sessão nativa. Uma instância carregada sob demanda é reutilizada. `KokoroNarrator` usa worker próprio, com no máximo uma tarefa pendente, texto limitado a120.000 caracteres, trechos de até150 caracteres e cancelamento por geração. JNI tem callback de interrupção; resultados antigos são descartados mesmo quando a inferência termina depois do Ciente. A liberação do modelo acontece no próprio worker, nunca enquanto outra thread executa inferência.

Áudio é gravado em WAV pelo Kotlin/NIO para aceitar nomes Unicode. O worker foreground Windows Media Player reproduz os WAVs Kokoro e sons de resultado em100; música permanece em processo/sessão independente. O controle musical continua separado, padrão40 em migração única, preservando escolhas posteriores. Durante fala a música usa12% do valor escolhido e depois restaura. Ganho do sistema e mute são respeitados, sem alterar endpoint/master ou sessões de terceiros.

Ciente interrompe fala atual e pendente antes de confirmar o resumo; desabilitar narração também cancela a leitura. Ouvir novamente/Testar voz continuam disponíveis. O resumo e o painel Áudio mostram preparação, narração ou erro; nenhuma falha aciona voz de sistema como fallback. Partida continua utilizável sem áudio.

Eventos JSON são somente dados. WAVs aceitos pelo worker têm nomes locais fixos `voice-<geração>-<trecho>.wav`, dentro de sua pasta temporária; não são URLs nem caminhos arbitrários. Falha de IO no controle substituível não pode descartar eventos ordenados de parada/resultado. Teste de falha injetada foi preservado.

## Portátil e caminhos com acento

Teste real inicial detectou encerramento do loader eSpeak com caminho Unicode (buscava `/usr/share/espeak-ng-data`). Corrigido usando caminho curto Windows quando disponível e, caso necessário, junction local temporária com nome ASCII para os mesmos recursos. O alias não copia/edita modelo e é removido sem percorrer o destino. O helper é código interno fixo; recebe caminhos por variáveis de ambiente, não por interpolação em comandos. Falha ao criar alias é comunicada antes de chamar JNI. Não depende de caminho T: na distribuição.

## Escolha do modelo

Comparação local no Intel Core7 150U, frase “O BOT encerrou o turno. Sua vez de jogar.”, sem reprodução: INT8/quatro threads13.398ms; FP32/duas threads1.676ms. FP32 foi selecionado por latência, apesar do arquivo325.560.556 bytes. Dados complementares e hashes em `artifacts/validation/kokoro-provenance.json`. Esses tempos são medições deste computador, não garantia de desempenho em qualquer máquina. Primeira narração também carrega/verifica o modelo; trechos são gerados em sequência e podem ter pequenas pausas.

## Preservação

Backup verificado de823 fontes/documentos/assinatura: `artifacts/validation/kokoro-backup.json`. Uma tentativa inicial excessiva de copiar caches foi interrompida e mantida, sem remoções; não é usada como ponto de restauração. Fontes do motor, estratégia, catálogo, cartas/decks, Android, SQLite2 e Room3 permanecem inalterados. Versão0.2.10 e seus instaladores permanecem disponíveis. Não houve instalação, desinstalação, limpeza de dados ou migração de banco nesta entrega.

## Arquivos

- Novos: `KokoroNarrator.kt`, `KokoroNativeFiles.kt`, `kokoro-native-path.ps1`, `KokoroNarratorTest.kt`, runtime em `desktop/libs`, recursos em `desktop/tts/common`, `scripts/archive_kokoro_release.py`.
- Ajustados: `DesktopAudio.kt`, `windows-audio.ps1`, `DesktopActions.kt` (status da narração), `Main.kt` (versão/status/diagnóstico isolado), `desktop/build.gradle.kts`, `DesktopAudioTest.kt`, `scripts/install_desktop_user.ps1` e documentação.
- Registro e fontes oficiais: [Kokoro](https://huggingface.co/hexgrad/Kokoro-82M), [modelo ONNX](https://huggingface.co/csukuangfj/kokoro-multi-lang-v1_0), [runtime](https://github.com/k2-fsa/sherpa-onnx/releases/tag/v1.13.8).

## Validação

**655 testes aprovados**: 597 Android +50 Desktop +8 shared, zero falhas/erros/ignorados. Sete testes específicos Kokoro e seis testes nativos de áudio (reprodução WAV real, ganho Core Audio independente, atenuação, Ciente/fila/falha de IO, resultado musical desligado) aprovados. Testes legados foram preservados. Lint Android: zero erros, três avisos existentes.

Build offline completo aprovado: `artifacts/validation/kokoro-final2.stdout.log` (4m29s); logs anteriores preservados. Verificação da biblioteca:17 decks de60,230 referências PT/EN e230 artes PT, zero pendências na biblioteca embarcada.

ZIP final íntegro, extraído em pasta `Kokoro portátil-final-...`, executado sem instalação usando somente runtime/modelos do próprio pacote. Diagnóstico `kokoro-portable-final.json`: pf_dora42,24kHz,34.752 amostras; PCM16 não silencioso validado. Caminho de modelo confirmado dentro da extração, sem depender do projeto/T:/Python. Diagnóstico terminou em8.927ms incluindo início frio, verificação, resolução de caminho e geração neste teste; não é tempo por frase em uso contínuo.

Painel Áudio do executável final aberto com banco sintético e inspecionado visualmente: identificação Kokoro pf_dora, controles, texto e versão0.2.11 legíveis. Captura em `artifacts/validation/kokoro-audio-panel.png`, registro `kokoro-gui.json`. O volume0 da captura é preferência exclusiva da fixture silenciosa, não alteração do padrão40.

Preservação comparou500 arquivos críticos com backup, incluindo motor/testes, Android/dados, schemas e assinatura. APK Android gerado continua byte a byte igual ao0.20.20 já publicado. Nenhuma instalação sobre dados reais foi feita. Manifesto técnico: `artifacts/validation/kokoro-release.json`.

## Pacotes finais

- Portátil: `artifacts/releases/desktop-0.2.11/solo-trainer-desktop-0.2.11-windows.zip`,462.439.121 bytes.
- Instalador: `artifacts/releases/desktop-0.2.11/solo-trainer-desktop-0.2.11-installer.exe`,464.519.680 bytes.
- SHA-256 de ambos em `artifacts/releases/desktop-0.2.11/SHA256SUMS.txt` e no manifesto técnico. Não foram sobrescritos artefatos0.2.10.

## Limitações e próximos passos

Windows x64/CPU nesta distribuição. Continua usando Windows Media Player apenas como reprodutor de música/WAV/resultado, e PowerShell interno para essa ponte; não como sintetizador. PC sem componente Media Player recebe diagnóstico de áudio indisponível. Não foi homologado em outro computador nem instalada a atualização automaticamente. Pronúncia de nomes próprios das cartas pode variar; validação humana de naturalidade permanece recomendada. Android não migrou para Kokoro. Não há mudança em efeitos ou decisão do BOT.

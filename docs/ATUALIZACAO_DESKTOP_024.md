# Windows 0.2.4 — volume da narração independente

Data: 14/11/2026. Android permanece 0.20.19/código 50.

## Causa e correção

O worker atribuía `config.volume` tanto à música quanto a `SAPI.SpVoice.Volume`. Assim, reduzir a música também reduzia a leitura do BOT, inclusive silenciando a voz quando a música estava em zero.

Agora `SpVoice.Volume` usa 100, sem atenuação adicional do aplicativo. O volume efetivo segue os controles de saída e mixer do Windows. Nenhum volume geral ou sessão do sistema é alterado pelo aplicativo. O controle existente foi identificado como “Volume da música e efeitos”; preferências salvas continuam válidas para música/efeitos. Ativação da voz permanece independente.

Durante a fala, a música continua a 12% do volume escolhido e retorna ao valor anterior quando a narração termina. A fila de eventos, seleção de voz portuguesa, resumo público e limites de privacidade permanecem iguais. Não foi alterada a estratégia do BOT.

## Arquivos

- `desktop/src/main/resources/windows-audio.ps1`: ganho da voz e telemetria `voiceVolume`; preservado BOM para PowerShell 5.
- `desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopAudio.kt`: rótulo e explicação dos controles.
- `desktop/src/test/kotlin/br/com/solotrainer/desktop/DesktopAudioTest.kt`: teste real de reprodução/narração ampliado para verificar independência entre música e voz.
- `Main.kt`, `desktop/build.gradle.kts`, `scripts/install_desktop_user.ps1`: versão Windows 0.2.4.
- `scripts/archive_desktop_024.py`: pacotes independentes, sem substituir releases anteriores.
- Documentação principal e técnica atualizada ao final da validação.

## Preservação e testes

Backup incremental verificado por CRC: `artifacts/backups/before-desktop-024-20261114-152847.zip`. SHA-256 `BEA2D0E5AEF412BAE60A538D75B9202F1FA6E1D269EE92758AB3D8D4C892B721`. Backups completos anteriores permanecem preservados.

Motor, handlers, estratégia, Room 3 e SQLite Desktop 2 não alterados. 16 decks/226 referências e imagens PT preservados. Nenhuma alteração em bancos reais, instalação, limpeza de caches ou assinatura.

O teste usa banco temporário e o worker real Windows: música avançando com volume zero, voz nativa em 100 durante fala, fator musical 0,12, restauração a 1,0 e voz mantida em 100 ao mudar a música para 3. Uma frase curta é emitida; telemetria comprova as configurações, sem prometer medição acústica da saída física. O volume do sistema não é modificado pelo teste.

**633 testes aprovados**: 590 Android + 35 Desktop + 8 shared, sem falhas/erros/ignorados. Lint zero erros/17 avisos anteriores. Teste de áudio real aprovado, sem medição acústica humana. Compilação e pacotes verificados; nenhuma instalação do pacote nesta entrega. Logs `artifacts/validation/desktop-024-final.stdout.log` e `.stderr.log`. Manifesto final `artifacts/validation/desktop-024-release.json`.

## Limitações

Requer voz portuguesa SAPI disponível no Windows; áudio continua dependendo do dispositivo e do mixer do sistema. Não foi instalado o pacote em outro PC nesta entrega. Limites gerais de regras e transferência permanecem os da versão anterior.

- `artifacts\releases\desktop-0.2.4\solo-trainer-desktop-0.2.4-installer.exe` — 92748800 bytes. SHA-256 `BB27919F1B9384C99A525DB1C2AA75E6CA61437143DFD5984A0A56C4457E3BC0`.

- `artifacts\releases\desktop-0.2.4\solo-trainer-desktop-0.2.4-windows.zip` — 90962787 bytes. SHA-256 `14422E12B8BBD6F484E41BB13CFC8330818E0CDF54E30ADB105CD93D5EE82290`.

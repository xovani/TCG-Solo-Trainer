# Windows 0.2.7 — volume dos sons de vitória e derrota

Data: 14/11/2026. Android permanece 0.20.19/código 50.

## Correção

O worker ainda atribuía o volume da música ao player de sons de resultado. Agora esse player inicia e executa vitória/derrota com ganho 100, como a voz SAPI. Volume efetivo respeita saída/mixer do Windows; nenhum controle do sistema é modificado. Os arquivos MP3 não foram alterados ou normalizados, portanto ganho do aplicativo não é uma medição de intensidade acústica igual entre gravações.

O slider passa a se chamar “Volume da música” e afeta somente a trilha musical. Voz e sons de resultado funcionam independentemente da música estar desligada ou em zero. A ativação da narração continua controlada separadamente. Música mantém a redução a 12% durante fala e restauração posterior.

## Arquivos

`desktop/src/main/resources/windows-audio.ps1`: volume do player de resultado e telemetria de volume/reprodução/faixa/posição; BOM PowerShell 5 preservado.

`desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopAudio.kt`: rótulo e explicação dos controles.

`desktop/src/test/kotlin/br/com/solotrainer/desktop/DesktopAudioTest.kt`: novo teste nativo dos dois sons com música desligada em zero, verifica volume 100, avanço temporal, faixa correta e evento preservado após atualização das configurações.

`Main.kt`, `desktop/build.gradle.kts`, `scripts/install_desktop_user.ps1`: versão Windows 0.2.7. Empacotamento por `scripts/archive_desktop_027.py`, sem sobrescrever releases.

## Preservação

Backup incremental CRC verificado: `artifacts/backups/before-desktop-027-20261114-155145.zip`, SHA-256 `53695242101B916916C4DE99C48C930A8D394F36EE61DBC8A483AFA5225E8415`. Backups, builds, caches e releases anteriores preservados.

Motor, estratégia, dados reais, Room 3/SQLite Desktop 2, APK Android, 16 decks/226 referências/artes e arquivos MP3 inalterados. Testes usam banco temporário e não gravam partidas reais.

## Validação

**637 testes aprovados** (590 Android + 39 Desktop + 8 shared), sem falhas/erros/ignorados. Lint zero erros/17 avisos anteriores. Reprodução real dos dois sons em volume 100 verificada, música em zero preservada; compilação e pacotes aprovados. Logs `artifacts/validation/desktop-027-final.stdout.log` e stderr correspondente. Manifesto final `artifacts/validation/desktop-027-release.json`. Sem instalação ou homologação física/manual do pacote em outro PC. Testes de áudio verificam configuração e reprodução nativa, não medem loudness do alto-falante.

- `artifacts\releases\desktop-0.2.7\solo-trainer-desktop-0.2.7-installer.exe` — 92761088 bytes, SHA-256 `FBB78E7B50BA717E9DEC17FCC47E444067AD4EBB469713D121D1E80ED10782DC`.

- `artifacts\releases\desktop-0.2.7\solo-trainer-desktop-0.2.7-windows.zip` — 90979052 bytes, SHA-256 `228ECC86499A4793860BAF150A57D6A5376152578305BAA8D7278AD696A0C3D7`.

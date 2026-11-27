# Windows 0.2.8 — independência real entre música e voz

Data: 14/11/2026. Android permanece 0.20.19/código 50.

## Diagnóstico comprovado

As correções 0.2.4/0.2.7 fixaram propriedades SAPI/WMPlayer em 100, mas isso não comprovava o volume efetivo da sessão. Medição isolada Core Audio mostrou que `WMPlayer.settings.volume` alterava o ganho da sessão compartilhada: música 0 => sessão 0; música 40 => sessão 0,4; música 100 => sessão 1. A propriedade SAPI.Volume permanecia 100 em todos os casos. Portanto, a mesma sessão atenuava voz e sons de resultado, inclusive durante o ducking da música.

Evidência anterior: `artifacts/validation/desktop-028-coupling-before.json`. Primeiro diagnóstico com caminho relativo de MP3 falhou; foi repetido com caminho absoluto, aprovado antes da alteração do executor de áudio.

A documentação Microsoft explica que o ganho de uma sessão é aplicado a todos os seus streams e que as sessões padrão são específicas por processo: [Audio Sessions](https://learn.microsoft.com/en-us/windows/win32/coreaudio/audio-sessions). O valor da propriedade do player não substitui essa verificação: [Settings.volume](https://learn.microsoft.com/en-us/previous-versions/windows/desktop/wmp/settings-volume).

## Correção

Dois workers locais PowerShell STA independentes:

- `music`: somente player musical; slider e atenuação atuam nesta sessão.
- `foreground`: SAPI e sons de vitória/derrota em 100, sem controle musical no mesmo processo.

`windows-session-volume.cs` usa Core Audio para consultar a sessão padrão do próprio processo. Na inicialização de foreground, restaura somente o ganho herdado dessa sessão para 1, corrigindo o valor baixo persistido pelas versões antigas. Não utiliza controle do endpoint, não altera volume geral, não enumera nem modifica sessões de outros aplicativos e não remove mute do Windows.

O slider continua exclusivo da música. A migração de preferência `audio.independentSessions.v1` ajusta música para 40 uma única vez; depois mantém escolhas explícitas em futuras aberturas. Voz inicia com propriedade 100 e sessão 1. Não há migração de schema: apenas nova chave nas preferências Desktop.

Music lê o estado de fala de foreground e aplica fator 0,12 somente na trilha; com música 40, o valor arredondado durante fala é 5. Ao terminar, volta a 40. Telemetria de fala expirada há mais de 3 segundos deixa de manter redução indefinidamente.

Fila durável de eventos preservada, consumida somente por foreground; atualizações do slider não apagam resumos/sons. Cada worker tem status/log/telemetria próprios; Kotlin agrega os estados. Ambos são encerrados ao fechar o áudio. Código C# é recurso estático confiável do aplicativo; JSON não escolhe código nem métodos.

## Validação nativa antes da compilação

`scripts/diagnose_audio_isolation.ps1` passou com processos temporários: música em 0/40/100 manteve foreground em 1 e PIDs diferentes. Durante fala, música ficou em 0,05 e foreground em 1. Evidência: `artifacts/validation/desktop-028-isolation.json` e logs correspondentes. Isto mede ganho de sessão/reprodução, sem equivaler a medição acústica de alto-falantes.

## Arquivos

- `desktop/src/main/resources/windows-audio.ps1`: canais separados, status, leitura de fala e telemetria real.
- Novo `windows-session-volume.cs`: interop Core Audio escopado à própria sessão.
- `DesktopAudio.kt`: dois processos, preferências iniciais, agregação e encerramento.
- `DesktopUiSmoke.kt`: fixture sintética marca migração como aplicada para manter seu volume zero explícito.
- `DesktopAudioTest.kt`: valores reais de sessão, PIDs distintos, música 0/40/100, voz/resultado em sessão 1 e preferência 40 inicial/35 preservada ao reabrir.
- `Main.kt`, `desktop/build.gradle.kts`, `scripts/install_desktop_user.ps1`: Windows 0.2.8.
- Scripts de diagnóstico e `scripts/archive_desktop_028.py`; documentação atualizada ao final.

## Preservação

Backup incremental CRC verificado: `artifacts/backups/before-desktop-028-20261114-195012.zip`, SHA-256 `5E3EA196DBC3CEAA49B78435AFA1073DA8B31D05854EE3D9F189F7F7296111E8`. Backups/releases anteriores mantidos. Nenhuma instalação/desinstalação ou limpeza de builds/caches.

Motor, estratégia, Room 3/SQLite Desktop 2, dados de partidas, catálogo, APK Android, 16 decks/226 referências/artes e MP3 não alterados. Ajuste de preferência musical é intencional e limitado à primeira abertura da nova arquitetura.

## Regressão e entrega

Primeira bateria passou no novo teste de sessões independentes, mas detectou NPE ao ler telemetria durante escrita concorrente. Corrigido com publicação atômica de snapshots e leitura única no teste; nenhuma entrega arquivada a partir dessa bateria falha. Segunda bateria detectou que PowerShell 5 convertia o null de File.Replace em caminho vazio e mantinha a telemetria antiga. Corrigido com [NullString]::Value, erros inesperados deixam de ser ocultados; diagnóstico nativo repetido e aprovado. **Terceira bateria aprovada: 638 testes** (590 Android + 40 Desktop + 8 shared), zero falhas/erros/ignorados. Cinco testes nativos de áudio passaram. Lint zero erros/17 avisos anteriores. Compilação e pacotes verificados; helper Core Audio incluído no JAR distribuído, evidências de ganho real incluídas no manifesto. Logs `artifacts/validation/desktop-028-final3.stdout.log` e stderr correspondente. Manifesto final `artifacts/validation/desktop-028-release.json`.

## Limitações

Duas instâncias locais de PowerShell consomem mais memória que o worker único anterior, sem bibliotecas ou serviços novos. Requer componentes Windows Media Player, Core Audio, .NET e voz portuguesa SAPI. Alteração do dispositivo padrão durante execução pode exigir reiniciar o aplicativo. Mute/volume geral do Windows continuam sob controle do usuário. Não foi instalado o pacote em outro PC ou realizada uma partida física completa nesta entrega.

- `artifacts\releases\desktop-0.2.8\solo-trainer-desktop-0.2.8-installer.exe` — 92756992 bytes. SHA-256 `555ED008693BF8E363F2CFDC669F5A9DCF07C65F4D9644B1911B6BB0723E58C9`.

- `artifacts\releases\desktop-0.2.8\solo-trainer-desktop-0.2.8-windows.zip` — 90982189 bytes. SHA-256 `C16C1FA0635C6C308F5EE0864418E5ADA2D553A73D1C1AB13859688C0909F7E2`.

"""Finalize documentation only after the actual release and preservation checks."""
from pathlib import Path
import json,re,hashlib,xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/match-series'
report=json.loads((v/'release.json').read_text('utf-8'))
assert report['tests']==dict(tests=3,failures=0,errors=0,skipped=0)
install=json.loads((v/'device-update.json').read_text('utf-8'))
ui=json.loads((v/'tablet-ui.json').read_text('utf-8'))
preserved=json.loads((v/'post-ui-preservation.json').read_text('utf-8'))
assert install['tablesAndPreferencesIdentical'] and ui['formatPreparationVerified'] and preserved['allTablesAndPreferencesIdentical']
assert not ui['gameStarted'] and not ui['gameActionsExecuted']
for key in ['apk','installer','portable']:
 f=r/report[key]['path'];assert hashlib.file_digest(f.open('rb'),'sha256').hexdigest()==report[key]['sha256']
roots=[ET.parse(r/x).getroot() for x in ['app/build/test-results/testDebugUnitTest/TEST-br.com.solotrainer.ui.MatchSeriesTest.xml','desktop/build/test-results/test/TEST-br.com.solotrainer.desktop.DesktopMatchSeriesTest.xml']]
seconds=sum(float(x.get('time','0')) for x in roots)
log=(v/'final2.stdout.log').read_text('utf-8',errors='replace')
duration=re.search(r'BUILD SUCCESSFUL in (.+)',log).group(1).strip()
report.update(deviceInstalled=True,physicalDeviceTested=True,physicalDeviceValidationScope='Preparation only: MD1/MD3 selection; no game started, no real actions or overtime played',allTablesAndPreferencesPreserved=True,windowsGuiTested=False,fullSuiteExecuted=False,testSeconds=seconds,finalBuildDuration=duration,status='complete')
(v/'release.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),'utf-8')
paragraph=f"""**Entregue.** Escolha do formato na preparação nas duas plataformas. MD1: 30 minutos, encerramento imediato por Prêmios conquistados e empate se iguais, sem prorrogação. MD3: 50 minutos compartilhados entre até três jogos, encerrando antes com duas vitórias; placar JOGADOR X BOT junto do relógio. Somente MD3 recebe turno atual0 mais três turnos extras, limitados a dez minutos ativos adicionais. No corte, compara os Prêmios conquistados no jogo atual. Cada jogo tem histórico próprio e continuação transacional com mesmos decks/dificuldade. Partidas antigas mantêm o comportamento anterior.

**Validação:** três casos selecionados aprovados, zero falhas/erros/ignorados ({seconds:.3f}s); compilação final {duration}. APK0.20.38/69 instalado no Tab S7 FE. Seleção MD1/MD3 conferida na preparação, sem iniciar jogos ou executar ações. Todas as tabelas e preferências idênticas antes/depois da instalação e navegação. Room3/SQLiteDesktop2, efeitos de cartas, estratégia, corpus19decks/253referências/imagens, áudio e organização da mesa preservados. Não houve suíte completa, partida física de prorrogação ou teste de GUI/instalação Windows.

APK: artifacts/releases/solo-trainer-0.20.38.apk. Windows0.2.23: instalador eZIP completo com Piper/Faber em artifacts/releases/desktop-0.2.23. Backup verificado948arquivos e releases anteriores preservados. Relatório docs/MD1_MD3_02038.md; manifesto, hashes e evidências em artifacts/validation/match-series. Blocos abaixo são históricos.

"""
for name in ['README.md','PROGRESSO.md','CONTEXTO_PROJETO.md']:
 p=r/name;s=p.read_text('utf-8');start=s.index('## Android0.20.38/69');body=s.index('\n\n',start)+2;end=s.index('## Android0.20.37/68',body);s=s[:body]+paragraph+s[end:];p.write_text(s,'utf-8')
p=r/'docs/MD1_MD3_02038.md';s=p.read_text('utf-8')
s='\n'.join('Backup verificado antes da mudança: artifacts/validation/match-series/backup.json (948arquivos). Validação concluída conforme resultados abaixo.' if line.startswith('Backup verificado antes da mudança:') else line for line in s.split('\n'))
s+=f"""

## Resultado final

Três casos selecionados aprovados (dois Android e um Windows), zero falhas/erros/ignorados; {seconds:.3f}s. A passagem definitiva final2.stdout.log registra BUILD SUCCESSFUL em {duration}. MD1 sem prorrogação, MD3 com turnos extras e teto10min, placar, dois resultados vencedores, JSON round-trip, legado, limite de tempo após troca de turno, conservação60cartas, Room/SQLite reabertos, idempotência e rollback transacional foram exercitados pelos casos descritos. Os19decks/253referências/imagens foram verificados offline. Não se executou a suíte completa.

APK instalado com install-r no Tab S7 FE (SM-T735, DEVICE_SERIAL), mesma assinatura da0.20.37. Todas as tabelas e preferências idênticas após instalar e após navegar pela preparação. MD1 e MD3 selecionáveis; screenshot preparation-md3.png e XMLs locais registram a conferência. Nenhum novo jogo foi iniciado, nenhum lance executado e a partida real foi preservada, inclusive relógio/histórico/desfazer/posições. Aplicativo deixado no início. Não houve teste físico de prorrogação no tablet, teste no S23, execução manual da GUI Windows ou instalação Windows nesta entrega.

Preservados os19decks embarcados,253referências/artesPT, áudio e Piper/Faber, Room3/SQLite2, executores de cartas e pesos/projeção do BOT. Assinatura Android: {report['signature']}. Novos arquivos de sessão com matchSeries exigem leitores atualizados. Evidências: release.json, device-update.json, tablet-ui.json e post-ui-preservation.json em artifacts/validation/match-series. Backups privados de dados são locais e não fazem parte dos pacotes.

| Artefato | SHA-256 | Bytes |
| --- | --- | --- |
"""
for key in ['apk','installer','portable']:
 a=report[key];s+=f"| `{a['path']}` | `{a['sha256']}` | {a['bytes']} |\n"
s+='\nArquivo de preservação anterior: `'+report['backup']+'`; SHA-256 `'+report['backupSha256']+'`. Nenhum release estável foi sobrescrito. Lista dos arquivos alterados/novos no manifesto release.json.\n'
p.write_text(s,'utf-8')
(v/'STATUS.txt').write_text('Concluído: Android0.20.38/69 eWindows0.2.23 publicados. MD1 sem prorrogação; sóMD3 com extras. Três casos aprovados. Instalado/conferido no Tab S7 FE, todos os dados idênticos; nenhuma partida iniciada/jogada. Ver release.json e docs/MD1_MD3_02038.md.\n','utf-8')
print(json.dumps(dict(status='complete',tests=report['tests'],build=duration,seconds=seconds,deviceDataPreserved=True),ensure_ascii=False))

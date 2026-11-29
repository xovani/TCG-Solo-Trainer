"""Finalize only after complete releases and a non-destructive device update."""
from pathlib import Path
import json,hashlib,re
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/competitive-v2'
a=json.loads((v/'release.json').read_text('utf-8'));device=json.loads((v/'device-update.json').read_text('utf-8'))
ui=json.loads((v/'tablet-ui.json').read_text('utf-8'))
assert ui['versionVisible'] and ui['allTablesAndPreferencesIdentical'] and not ui['gameActionsExecuted']
assert a['tests']==dict(tests=3,failures=0,errors=0,skipped=0) and device['tablesAndPreferencesIdentical']
for k in ['apk','portable','installer']:
 assert hashlib.file_digest((r/a[k]['path']).open('rb'),'sha256').hexdigest()==a[k]['sha256']
log=(v/'final3.stdout.log').read_text('utf-8',errors='replace');duration=re.search(r'BUILD SUCCESSFUL in (.+)',log).group(1).strip()
a.update(status='complete',androidDeviceInstalled=True,androidDevice='Tab S7 FE / SM-T735',windowsInstalled=False,
 allDeviceTablesAndPreferencesPreserved=True,realGameActionsExecuted=False,finalIncrementalVerification=duration)
(v/'release.json').write_text(json.dumps(a,ensure_ascii=False,indent=2),'utf-8')
paragraph=f"""**Entregue.** Nas novas partidas/séries, o Intermediário utiliza a avaliação do Competitivo anterior; o novo Competitivo compara sequências legais de até8ações no turno, fechamento por Prêmios, gastos, preparação e ameaças públicas já prontas. Perfis inferidos por mecânica complementam a avaliação genérica. PolíticaV1 preservada e conferida contra o backup; cada sessão guarda a versão, inclusive retomada, transferência, Desfazer e continuaçãoMD3. Partidas/séries antigas mantêm o comportamento anterior. Sem IA generativa, internet nas partidas ou acesso a informações ocultas.

Três casos selecionados aprovados ({a['testSeconds']:.3f}s), zero falhas/erros/ignorados. Fechamento com Energia+três Suplementos+ataque verificado com o orçamento padrão240nós/100ms/feixe4; demais cenários cobrem compatibilidade, metadados, privacidade, moeda e muitas ações. Nenhuma declaração de nível profissional ou taxa de vitória dos19decks. Sem suíte completa/GUI Windows/decisões em partida real. Confirmação incremental final {duration}, após compilar APK e pacotes nativos.

APK0.20.40/71 instalado no Tab S7 FE: todas as tabelas e preferências idênticas após atualizar; nenhuma partida aberta/jogada para testar o BOT. Efeitos de cartas, Room3/SQLite2, layout, áudio, MD1/MD3 e corpus19decks/253referências/artes preservados. APK em artifacts/releases/solo-trainer-0.20.40.apk; Windows0.2.25 instalador/ZIP completos com Piper/Faber em artifacts/releases/desktop-0.2.25. Backup verificado955arquivos; releases anteriores preservados. Relatório docs/BOT_COMPETITIVO_V2_02040.md e manifesto/hashes artifacts/validation/competitive-v2/release.json. Blocos abaixo são históricos.

"""
for name in ['README.md','CONTEXTO_PROJETO.md','PROGRESSO.md']:
 f=r/name;s=f.read_text('utf-8');start=s.index('## Android 0.20.40/71');body=s.index('\n\n',start)+2;end=s.index('## Windows 0.2.24',body);s=s[:body]+paragraph+s[end:];f.write_text(s,'utf-8')
f=r/'docs/BOT_COMPETITIVO_V2_02040.md';s=f.read_text('utf-8').replace('## Validação em andamento','## Validação concluída');s+=f"""

## Entrega e resultados

Três casos compartilhados aprovados ({a['testSeconds']:.3f}s), zero falhas/erros/ignorados. Fechamento com orçamento padrão dos aplicativos; correspondência exata IntermediárioV2/CompetitivoV1 com semente/tempo fixos; versão por sessão/JSON/Desfazer/MD3; informação oculta, moeda e limites em mais de100ações. Todos os60cards conservados na sequência executada. A prova de privacidade compara vistas/decisões ao permutar zonas ocultas e sementes do sistema, sem fornecê-las ao provedor.

APK e pacotes Windows compilados. A passagem final2 terminou suas tarefas assembleDebug/packageExe, mas foi interrompida antes do finalizador Android, que iniciaria uma suíte inteira. Para respeitar o limite de três casos, a confirmação final3 usa explicitamente -x :app:testDebugUnitTest e termina BUILD SUCCESSFUL em{duration}. Não se removeu o hook do projeto nem se declarou aprovação da suíte completa. A compilação de classes de outros testes na passagem anterior não significa que esses testes foram executados.

APK instalado com install-r no Tab S7 FE (SM-T735/DEVICE_SERIAL), mesma assinatura, sem desinstalar/limpar. Todas as tabelas e preferências idênticas antes/depois. Conferência limitada à inicialização; nenhuma decisão em jogo real ou nova partida iniciada. Windows não foi instalado nem houve teste manual da GUI nesta entrega. Nenhuma partida real serviu de teste destrutivo.

Arquivo LegacyStrategicBot conferido contra a política do backup após somente renomear/abrir visibilidade dos auxiliares. Prefixo de Models anterior a BotView, incluindo GameState, é idêntico. Executores de cartas, Room e corpus protegidos por hash. Android/Windows empacotam o mesmo shared compilado; JARs do Windows correspondem aos arquivos compilados e DEX contém fachada, Legacy e planejador. São preservados282assets/áudios do APK anterior,19decks/253referências/artes e Piper/Faber idêntico ao0.2.24. Sem dependência nova ou migração.

| Artefato | SHA-256 | Bytes |
| --- | --- | --- |
"""
for k in ['apk','installer','portable']:
 p=a[k];s+=f"| `{p['path']}` | `{p['sha256']}` | {p['bytes']} |\n"
s+=f"\nBackup `{a['backup']}`, SHA-256 `{a['backupSha256']}`. Arquivos alterados e preservação: release.json; instalação: device-update.json. Dados privados locais fora dos pacotes.\n"
f.write_text(s,'utf-8')
f=r/'AGENTS.md';s=f.read_text('utf-8');s+='\n\n## BOTV2 — Android0.20.40/71, Windows0.2.25 —29/11/2026\n- TrainingSession.botPolicyVersion default1 preserva registros antigos; MatchSeriesRules.configure define2 em novas partidas, next herda fonte. Os3pontos de request passam versão. Não atualizar silenciosamente partidas/séries existentes. Arquivos novos precisam de leitores atualizados; sem migração Room3/SQLite2.\n- LegacyStrategicBot congela política anterior (somente nome/visibilidade), comprovada contra backup. Fachada KotlinStrategicBot: V1 histórico; V2 Aprendiz preservado, Intermediário=CompetitivoV1, Competitivo com busca até8ações no turno e perfis por mecânica. Não prometer jogador profissional/minimax de mão oculta.\n- TacticalBotProjection aceita somente continuações completas restritas, sem chosen/ordered, alvos públicos e etapasBOT. Nenhuma zona virtual/seed/mão adversária no request. Moeda aleatória original. Fallback seguro em continuações não representáveis. Autoridade dos efeitos continua SelectedRulesEngine.\n- Orçamento padrão240nós/100ms/feixe4 compartilhado com fallback; deadline cooperativo. Vitória só confirmada sem continuações pendentes. Perfis atuais: spread/rocket/hand/copy/fighting/grass, demais genéricos. Não inventar ações/efeitos.\n- Três casos selecionados aprovados; sem suíte completa, GUI Windows ou jogo real. Gradle assembleDebug tem finalizer testDebugUnitTest: quando autorizado limitar aos3casos compartilhados, usar -x :app:testDebugUnitTest explicitamente, documentar e não alterar/remover o hook.\n- APK instalado no Tab S7 FE com todas as tabelas/preferências idênticas. Windows instalador/ZIP publicados com Piper/Faber completo, sem instalaçãoWindows. Backup955arquivos e releases anteriores preservados. Relatório docs/BOT_COMPETITIVO_V2_02040.md, evidências artifacts/validation/competitive-v2. Saída desktop/build/compose/releases/0.2.25. Não limpar builds/caches/SDK/backups.\n';f.write_text(s,'utf-8')
b=json.loads((v/'backup.json').read_text('utf-8'))
a['roomSchema']=3
a['searchDefaults']=dict(maxNodes=240,maxMillis=100,beamWidth=4,maxSameTurnActions=8)
a['modifiedPreviousFiles']=[n for n,h in b['files'].items() if (r/n).is_file() and hashlib.file_digest((r/n).open('rb'),'sha256').hexdigest()!=h]
a['newImplementationFiles']=[p.relative_to(r).as_posix() for base in ['shared/src','scripts','docs'] for p in (r/base).rglob('*') if p.is_file() and '__pycache__' not in p.parts and p.relative_to(r).as_posix() not in b['files']]
(v/'release.json').write_text(json.dumps(a,ensure_ascii=False,indent=2),'utf-8')
(v/'STATUS.txt').write_text('Concluído: Android0.20.40/71 eWindows0.2.25 completos publicados;3casos aprovados, políticaV1 preservada/versionada, sem suíte completa. APK instalado Tab S7 FE sem alterar tabelas/preferências; nenhum jogo real/GUI Windows executado. Ver release.json e docs/BOT_COMPETITIVO_V2_02040.md.\n','utf-8')
print(json.dumps(dict(status='complete',tests=a['tests'],incrementalVerification=duration,androidInstalled=True,dataPreserved=True),ensure_ascii=False))

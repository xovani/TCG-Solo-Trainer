"""Update documentation only after actual successful checks."""
from pathlib import Path
import json,re,hashlib
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/reopen-actions'
a=json.loads((v/'release.json').read_text('utf-8'));d=json.loads((v/'device-update.json').read_text('utf-8'));u=json.loads((v/'tablet-ui.json').read_text('utf-8'));p=json.loads((v/'post-ui-preservation.json').read_text('utf-8'))
assert a['tests']==dict(tests=3,failures=0,errors=0,skipped=0)
assert d['tablesAndPreferencesIdentical'] and u['sameTargetsAfterReopen'] and p['allGameDataPreserved']
assert not u['gameActionsExecuted']
assert hashlib.file_digest((r/a['apk']['path']).open('rb'),'sha256').hexdigest()==a['apk']['sha256']
log=(v/'final.stdout.log').read_text('utf-8',errors='replace');duration=re.search(r'BUILD SUCCESSFUL in (.+)',log).group(1).strip()
a.update(status='complete',deviceInstalled=True,device='Tab S7 FE / SM-T735',uiPendingReopenVerified=True,gameActionsExecuted=False,gameDataPreserved=True,onlyClockMetadataChanged=p['onlyClockMetadataChanged'],buildDuration=duration,fullSuiteExecuted=False)
(v/'release.json').write_text(json.dumps(a,ensure_ascii=False,indent=2),'utf-8')
paragraph=f"""**Entregue.** A janela de ações mantém as opções legais ao fechar/reabrir com efeitos pendentes. Filtros de Pokémon, categoria e vaga do Banco não escondem resoluções nem promoção obrigatória. Corrigido apenas MatchScreen.kt/DirectMatchActions.kt; motor, estratégia, Windows0.2.23, MD1/MD3, áudio e banco preservados.

Três casos selecionados aprovados ({a['testSeconds']:.3f}s), sem falhas/erros/ignorados; compilação final {duration}. APK completo com19decks/253referências/imagens, mesma assinatura e282arquivos de cartas/áudio idênticos. Instalado no Tab S7 FE: a troca pendente da partida real voltou a exibir os alvos após fechar/reabrir. Nenhuma jogada confirmada. Cartas, efeito pendente, histórico, desfazer, posições, demais tabelas e preferências preservados; somente o cronômetro contabilizou a navegação. Partida deixada pausada no início. Sem suíte completa ou teste físico no S23.

APK artifacts/releases/solo-trainer-0.20.39.apk. SHA-256 `{a['apk']['sha256']}`. Relatório docs/ANDROID_02039_RESOLUCOES.md e evidências artifacts/validation/reopen-actions. Backup verificado e releases anteriores preservados. Blocos abaixo são históricos.

"""
for name in ['README.md','CONTEXTO_PROJETO.md','PROGRESSO.md']:
 f=r/name;s=f.read_text('utf-8');start=s.index('## Android 0.20.39/70');body=s.index('\n\n',start)+2;end=s.index('## Android0.20.38/69',body);s=s[:body]+paragraph+s[end:];f.write_text(s,'utf-8')
f=r/'docs/ANDROID_02039_RESOLUCOES.md';s=f.read_text('utf-8').replace('Em andamento. Dois casos novos','Dois casos novos').replace('Somente esses três casos serão executados','Somente esses três casos foram executados');s+=f"""

## Entrega confirmada

Três casos aprovados, zero falhas/erros/ignorados ({a['testSeconds']:.3f}s), build final {duration}. Gust com foco antigo, fechar/reabrir repetidamente, escolha legal e promoção obrigatória, compra física por controle dedicado após mudança de categoria, conservação60cartas e Energia com um toque/Desfazer foram verificados em dados isolados. Não houve suíte completa. Verificações offline confirmaram19decks/253referências/imagens. Nenhuma alteração Windows/shared, schema ou estratégia.

Instalado no Tab S7 FE sem desinstalar/apagar dados. Todas as tabelas e preferências idênticas imediatamente após atualizar. A resolução real de gust mostrou os mesmos alvos após fechar/reabrir; nenhuma jogada foi executada. Após navegação, a comparação integral dos JSONs preservou efeito, cartas, histórico, desfazer, posições, resultados e todos os outros campos; somente matchClock pôde mudar pelo tempo ativo da conferência. Aplicativo deixado no início, com partida pausada. Sem validação física no S23.

APK `{a['apk']['path']}`, {a['apk']['bytes']}bytes, SHA-256 `{a['apk']['sha256']}`. Assinatura `{a['signature']}`. Os282arquivos assets/res/raw são idênticos à0.20.38. Backup `{a['backup']}`, SHA-256 `{a['backupSha256']}`. Evidências release.json, device-update.json, tablet-ui.json, post-ui-preservation.json e reopened-actions.png locais, sem dados privados dentro do APK.

Arquivos criados: PendingActionReopenTest.kt, scripts validate_reopen_actions.ps1/archive_reopen_actions.py/install_reopen_actions_tablet.py/check_reopen_actions_tablet.py/check_reopen_actions_preservation.py/finalize_reopen_actions.py e este relatório. Alterados: MatchScreen.kt, DirectMatchActions.kt, app/build.gradle.kts, README.md, PROGRESSO.md, CONTEXTO_PROJETO.md e AGENTS.md. Sem migração Room.
""";f.write_text(s,'utf-8')
f=r/'AGENTS.md';s=f.read_text('utf-8');s+='\n\n## Android0.20.39/70 — reabrir resoluções —28/11/2026\n- Pendências têm prioridade sobre filtros de Pokémon/vaga/categoria. MatchScreen suspende foco/placementOnly durante resolução, inclusive promoção sem Ativo; DirectMatchActions também preserva ações legais e reinicia categoria ao entrar/trocar tipo da etapa. Não substituir isso por cancelar efeito ao fechar a janela.\n- Windows0.2.23/shared/corpus/Room3/áudio intactos. Três casos selecionados aprovados. Instalado/conferido no Tab S7 FE: nenhuma jogada real; efeito/histórico/cartas/desfazer/posições e demais dados preservados, só matchClock de navegação. Partida pausada no início. Relatório docs/ANDROID_02039_RESOLUCOES.md; evidências artifacts/validation/reopen-actions. Preservar APKs/backups/builds e leitura BLOB em blocos.\n';f.write_text(s,'utf-8')
(v/'STATUS.txt').write_text('Concluído: Android0.20.39/70 publicado/instalado,3casos aprovados; reabertura da resolução real conferida sem jogar, todos os dados preservados exceto tempo ativo de navegação. Windows/shared intactos. Ver release.json e docs/ANDROID_02039_RESOLUCOES.md.\n','utf-8')
print(json.dumps(dict(status='complete',tests=a['tests'],build=duration,deviceInstalled=True,gameDataPreserved=True),ensure_ascii=False))

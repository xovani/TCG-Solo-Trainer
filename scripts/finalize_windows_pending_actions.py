"""Document only the actually published and validated Windows release."""
from pathlib import Path
import json,re,hashlib
r=Path(__file__).resolve().parents[1];v=r/'artifacts/validation/windows-pending-actions'
a=json.loads((v/'release.json').read_text('utf-8'));assert a['tests']==dict(tests=3,failures=0,errors=0,skipped=0)
for k in ['installer','portable']:
 assert hashlib.file_digest((r/a[k]['path']).open('rb'),'sha256').hexdigest()==a[k]['sha256']
log=(v/'build.stdout.log').read_text('utf-8',errors='replace');duration=re.search(r'BUILD SUCCESSFUL in (.+)',log).group(1).strip()
a.update(status='complete',buildDuration=duration)
(v/'release.json').write_text(json.dumps(a,ensure_ascii=False,indent=2),'utf-8')
paragraph=f"""**Entregue.** Resoluções pendentes ignoram busca textual e categoria antigas. Durante a pendência, os filtros ficam suspensos e a lista apresenta todas as opções legais; ao concluir, a busca normal volta. Proteção inclui descarte/escolhas, compra, Prêmios, promoção e demais pendências reconhecidas. Nenhuma nova ação ou efeito é inventado. Android0.20.39/70, shared, executores, estratégia, bancoSQLite2, MD1/MD3, áudio e corpus preservados.

Três casos selecionados aprovados ({a['testSeconds']:.3f}s), zero falhas/erros/ignorados, compilação {duration}. Cenários isolados cobrem jogar Ordem da Chefia após pesquisa, resolver gust, fechar/reabrir banco e Desfazer com pendência, compra, promoção, busca normal e conservação60cartas. A lista Compose utiliza a mesma projeção exercitada pelos testes. Não houve teste manual da GUI, instalação Windows, suíte completa ou uso dos dados reais do usuário.

Instalador eZIP portátil completos em artifacts/releases/desktop-0.2.24, com19decks/253referências/imagens, Piper/Faber e runtime. Backup verificado, versões anteriores e APK Android preservados. Relatório docs/WINDOWS_0224_RESOLUCOES.md; hashes/manifesto em artifacts/validation/windows-pending-actions/release.json. Blocos abaixo são históricos.

"""
for name in ['README.md','CONTEXTO_PROJETO.md','PROGRESSO.md']:
 f=r/name;s=f.read_text('utf-8');start=s.index('## Windows 0.2.24');body=s.index('\n\n',start)+2;end=s.index('## Android 0.20.39/70',body);s=s[:body]+paragraph+s[end:];f.write_text(s,'utf-8')
f=r/'docs/WINDOWS_0224_RESOLUCOES.md';s=f.read_text('utf-8').replace('Em andamento: três casos selecionados','Três casos selecionados');s+=f"""

## Resultado da entrega

Três casos aprovados em{a['testSeconds']:.3f}s, zero falhas/erros/ignorados. BUILD SUCCESSFUL em{duration}. Verificação offline:19decks,253referências/artes, sem pendências no corpus embarcado. Protegidos e verificados por hash {a['protectedFilesVerified']}arquivos, incluindo Android completo/APK0.20.39, shared, recursos Piper, DesktopMatch/Store/Audio e releases0.2.23. Não houve alteração de estratégia, persistência, clock, MD1/MD3 ou execução de cartas.

Pacotes contêm runtime, Piper/Faber e recursos completos, com manifesto por arquivo. JARs desktop/shared/game-data do pacote conferidos byte a byte com os JARs compilados; recursos de cartas conferidos com sua origem única. Arquivos privados de partidas, biblioteca do usuário e bancos não fazem parte dos pacotes. Testes usaram somente bancos temporários. Sem instalação ou teste manual da GUI Windows; testes de integração/projeção não equivalem a homologação manual de todas as telas. Sem suíte completa. Nenhum APK novo produzido.

| Artefato | SHA-256 | Bytes |
| --- | --- | --- |
"""
for k in ['installer','portable']:
 p=a[k];s+=f"| `{p['path']}` | `{p['sha256']}` | {p['bytes']} |\n"
s+=f"\nBackup `{a['backup']}`, SHA-256 `{a['backupSha256']}`. Lista dos arquivos: DesktopActions.kt, Main.kt, desktop/build.gradle.kts, DesktopPendingActionsTest.kt, scripts validate_windows_pending_actions.ps1/archive_windows_pending_actions.py/finalize_windows_pending_actions.py, documentação e esta nota. Nenhuma migração.\n"
f.write_text(s,'utf-8')
f=r/'docs/VERIFICACAO_WINDOWS_RESOLUCOES_0223.md';s=f.read_text('utf-8');s+='\n## Correção posterior\n\nRisco tratado no Windows0.2.24. Ver WINDOWS_0224_RESOLUCOES.md e artifacts/validation/windows-pending-actions/release.json. O diagnóstico acima descreve somente a inspeção histórica da0.2.23.\n';f.write_text(s,'utf-8')
f=r/'AGENTS.md';s=f.read_text('utf-8');s+='\n\n## Windows0.2.24 — filtros de resolução —28/11/2026\n- DesktopActions usa desktopResolutionPending/desktopVisibleActions para priorizar ações legais pendentes sobre busca/categoria antigas. Durante a resolução, busca/categorias ficam suspensas (Todas); fora dela, busca normal preservada. Não cancelar efeitos nem alterar executor para resolver filtro de UI.\n- Três casos isolados de integração/projeção aprovados (1,894s);19decks/253referências/artes verificados. Windows instalador/portátil publicados com Piper/Faber completo. Sem GUI manual ou instalação Windows; sem dados reais/suíte completa. Android0.20.39/70, shared, Store/Match/Audio e schema2 intactos.\n- Saída por versão desktop/build/compose/releases/0.2.24, preservando executáveis abertos/releases anteriores. Relatório docs/WINDOWS_0224_RESOLUCOES.md e artifacts/validation/windows-pending-actions/release.json. Preservar APKs, backups, builds e caches.\n';f.write_text(s,'utf-8')
(v/'STATUS.txt').write_text('Concluído: Windows0.2.24 instalador/portátil completos publicados,3casos aprovados; Android/shared/dados reais intocados. Sem GUI manual ou instalação Windows. Ver release.json e docs/WINDOWS_0224_RESOLUCOES.md.\n','utf-8')
print(json.dumps(dict(status='complete',version='0.2.24',tests=a['tests'],build=duration,androidUnchanged=True),ensure_ascii=False))

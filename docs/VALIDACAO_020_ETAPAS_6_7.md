# Solo Trainer 0.20.0 — Etapas 6 e 7

## Situação

Interface da Etapa 6 implementada e validação automatizada da Etapa 7 aprovada. **Atualização posterior:** o usuário autorizou “Pode instalar e testar”; a instalação no S23, a migração preservando dados e 14 testes instrumentados passaram. [Relatório real, backups e limites](VALIDACAO_020_S23.md). As seções abaixo preservam o diagnóstico e o ponto de confirmação da fase anterior à autorização. Versão `0.20.0`, código 30, pacote `br.com.solotrainer`, minSdk 26 e Room 3. Não generalizar a qualificação do S23 para todos os dispositivos/cenários.

## Preservação

Backup anterior às alterações: `artifacts/backups/before-stage67-20261017-190010.zip`, 262 arquivos, CRC e conteúdo de cada entrada conferidos por SHA-256. Digest do ZIP: `A675AAD72367638550B2A99C15844E28645A8DF5A26C9EFB493B3E9B320F22F5`. Manifesto: `artifacts/audits/before-stage67-20261017-190010.json`.

Não há repositório `.git` ou Git disponível; o ponto de restauração é o backup verificado. APKs estáveis/técnicos e backups anteriores preservados. Nenhuma limpeza, alteração de schema, handler, opcode, pesos ou estratégia do BOT.

O backup de fontes inclui a chave e é privado: não deve acompanhar o pacote público de evidências. Não contém backup dos dados ativos do S23.

## Interface e arquitetura

Entrada exclusiva em **Meus Decks → Central de Efeitos**, sem adicionar destinos à navegação principal. Ao abrir, a Central ocupa a área dos decks; voltar fecha a Central. Cinco áreas com seletores que quebram em linhas, alvo mínimo de 48 dp, rolagem da tela, tratamento de teclado e retorno ao título ao trocar de área:

- Visão geral: deck salvo, cópias, referências distintas, percentual, seis classes de cobertura, diagnósticos e validação local separada da legalidade oficial.
- Assistente: preparar lotes, retomar solicitações, copiar/abrir serviço externo, colar/selecionar JSON e validar. Solicitação parcialmente resolvida significa alguns lotes completos; a aprovação de cada lote continua atômica. Conclusão registra aplicação histórica, não necessariamente ativação atual.
- Revisão: texto e idioma, nome/identidade, interpretação PT, operações/parâmetros, capacidades, digests e comparação com catálogo independente. Aprovação permanece explícita e bloqueada se incompatível ou divergente. JSON válido não garante interpretação oficial.
- Minha biblioteca: revisões imutáveis, origem, revisão ativa, alterações, ativação/desativação e reversão com confirmação. Voltar a uma revisão anterior é explicitamente indicado. Atualizações posteriores bloqueiam reversões automáticas obsoletas.
- Transferência: salvar/compartilhar/importar conhecimento adicional; prévia na revisão, duplicatas/conflitos e aprovação de mesclagem. Cancelar SAF preserva biblioteca e informa resultado.

`EffectCenterLibrary.kt` projeta registros existentes para a interface; não muda o schema ou a autoridade de ativação. `EffectCenterController` consulta referências públicas e usa `FixedCardLookup` para a validação local do deck, sem trocar catálogo global. Ativação e reversão passam pelo `KnowledgeRepository` com controle de geração. O motor e as sessões continuam usando a arquitetura fixada da Etapa 2.

## Diagnóstico somente de leitura do S23

- Serial selecionado automaticamente porque havia exatamente um aparelho autorizado: `DEVICE_SERIAL`.
- Fabricante Samsung; modelo **SM-S918B (S23 Ultra)**; **Android 16 / API 36**.
- Instalado: **0.19.0 / código 26**, minSdk 26 / target 35, modo debug.
- APK instalado copiado somente para inspeção em `artifacts/audits/s23-installed-019-stage67.apk`. SHA-256 `5C86E8E6D05B0FA25BC7B4EDF3C6774D1879C7554E380E72B5D806F3A09E5D93`: idêntico ao estável arquivado. Nenhuma instalação ou execução de teste no aparelho.
- Certificado instalado SHA-256: `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`, igual ao esperado do projeto.
- `run-as br.com.solotrainer id` funciona. Existem `databases/solo-trainer.db`, `-wal`, `-shm` e `files/datastore`. Foram consultados nomes e tamanhos, sem divulgar conteúdo de partidas.
- `allowBackup=false`: não há promessa de backup convencional Android. Acesso debug permite planejar cópia privada dos dados, mas copiar somente o `.db` aberto é insuficiente. Nenhum backup consistente dos dados ativos foi realizado nesta fase.

Comandos executados: `devices -l`, `getprop`, `dumpsys package`, `pm path`, `run-as id`, `run-as ls` e `pull` do APK. Não foram usados `install`, `uninstall`, `pm clear`, force-stop, reinicialização, abertura de atividade ou alterações do banco.

## Risco da atualização e recuperação

O salto 26→30 mantém pacote/certificado e deve preservar dados. A migração Room 2→3 adiciona cinco tabelas, sem apagar tabelas anteriores; testes isolados precisam continuar aprovados. Toda migração real ainda envolve risco de falha, armazenamento insuficiente ou interrupção. A presença de WAL exige estratégia consistente de backup.

Antes de instalar, solicitar autorização específica e propor, também com autorização, encerrar o aplicativo sem apagar dados, copiar privadamente banco e seus arquivos auxiliares mais DataStore/preferências, verificar checksums e abertura de uma cópia isolada. Se isso não puder ser verificado, recomendar dispositivo secundário/instalação isolada. Não usar partidas reais para fixtures.

Reinstalar o APK 0.19.0 sobre um banco já migrado para Room 3 não constitui recuperação segura: o APK antigo usa Room 2 e não há downgrade destrutivo autorizado. Recuperação exige backup consistente anterior e procedimento específico aprovado; nunca desinstalar ou limpar dados como atalho.

## Checklist de teste real após autorização

1. Conferir serial, versão, assinatura e backup consistente; interromper se divergirem.
2. Atualizar com preservação de dados; abrir e conferir migração, decks, partidas e preferências anteriores sem editar seus conteúdos.
3. Central: navegar cinco áreas; conferir quatro decks; rolar em retrato/paisagem e fontes ampliadas; verificar teclado e acessibilidade.
4. Fixture isolada: gerar/copiar prompt, abrir ChatGPT e retornar, colar/selecionar JSON, rejeitar inválidos, revisar/aprovar, fechar/reabrir e conferir persistência.
5. Transferência: salvar/compartilhar, importar arquivo controlado, cancelar seletor, conferir duplicata, conflito, desativação e reversão.
6. Ambos os modos: partida de teste isolada, ação legal, desfazer e retomada; conferir logs sem dados privados.
7. Registrar ações manuais necessárias e resultados. Não declarar distribuição pronta enquanto teste real estiver pendente.

## Evidências automatizadas

Comando final: `scripts/gradle.ps1 assembleDebug assembleDebugAndroidTest lintDebug --offline -Pkotlin.compiler.execution.strategy=in-process`. **BUILD SUCCESSFUL em 4min14s**, 86 tarefas, 21 executadas. **434 testes em 35 suítes, zero falhas/erros/ignorados**: 424 anteriores e 10 novos (7 Compose/UI e 3 biblioteca/progresso). APK debug e AndroidTest compilados; instrumentação não executada.

Lint final: **zero erros/fatais e 17 avisos**. Os 14 anteriores permanecem; três adicionais são sugestões de versões mais recentes nas dependências exclusivamente de teste (BOM, JUnit AndroidX e runner). Não foi feita atualização de bibliotecas de produção ou supressão dos avisos. Avisos antigos de Kapt/Json também aparecem no compilador, sem erro.

A suíte completa continua cobrindo migração Room 2→3, reabertura/persistência, revisão/reversão/idempotência/rollback, transferência entre bancos independentes, cobertura dos quatro decks, ação legal, privacidade do BOT, conservação, retomada e desfazer e as duas modalidades. Nenhuma dessas verificações usou banco real do usuário. Novos testes exercitam cinco áreas/estados vazios, telefone de 320 dp com fonte 160%, tablet em paisagem, requisitos separados da cobertura, JSON inválido sem aprovação, aprovação semântica/comparação independente, desativação confirmada/cancelada e cancelamento do SAF por um registry Android de teste.

Evidências Compose do host: `app/build/reports/effects-stage67/ui-*.txt`, seis árvores semânticas (telefone vazio, telefone com fonte ampliada, tablet/análise, JSON inválido, biblioteca desativada e seleção de arquivo cancelada). São evidências de execução da interface em ambiente simulado, **não capturas de aparelho real**. O teste de mensagens/ações repetidas completa os sete casos. Compilar AndroidTest não equivale a executar instrumentação. Capturas reais, teclado do dispositivo, retorno de outro aplicativo, TalkBack e compartilhamento entre apps continuam no checklist manual.

### Falhas corrigidas durante a preparação

Primeiras compilações offline identificaram dependências de testes ausentes (Tracing, versões transitivas antigas de JUnit/runner). Alinhadas as versões de testes com a instrumentação já usada e obtido Tracing 1.1.0; build final novamente offline. Corrigida também nulabilidade do owner no fixture Compose. Primeira rodada de UI teve sete timeouts porque a fila principal pausada do Robolectric não progredia durante a espera por Room. O helper passou a drenar o Looper e o scope é criado após a regra de teste; uma rodada de navegação passou e a suíte completa foi repetida com sucesso. Nenhum bloqueio do motor foi relaxado para obter aprovação.

## Candidato e integridade

- APK: [`artifacts/releases/solo-trainer-0.20.0-debug.apk`](../artifacts/releases/solo-trainer-0.20.0-debug.apk).
- SHA-256: **`70A242A25145BC6A2AADB09AE3FC55EE99F3E0997509B27F1E3C0BCC62784A96`**.
- Certificado SHA-256: **`832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`**, igual ao APK 0.19.0 instalado.
- APK AndroidTest: `artifacts/releases/solo-trainer-0.20.0-androidTest.apk`, SHA-256 `567869AF4ED28E6C2CFC04AB273C65F329A63F1D41459F9FC4B47968D5E9B541`.
- Validação automática: `artifacts/releases/solo-trainer-0.20.0-validation.json`. O script `python scripts/verify-stage67.py` confere testes, lint, manifesto, certificado, assets, backup e arquivos protegidos antes de arquivar, sem substituir releases existentes.
- Preservação detalhada: `artifacts/releases/solo-trainer-0.20.0-preservation.json`. Relatórios XML/HTML, árvores semânticas e documentação congelados separadamente em `artifacts/releases/solo-trainer-0.20.0-validation.zip`, com lista de arquivos e SHA-256 em `solo-trainer-0.20.0-validation-archive.json`. O ZIP de evidências não inclui chave privada, backups ou banco do usuário.
- Quatro decks e 98 referências PT/EN conferidos **dentro do APK** e cobertura dos decks exercitada pela suíte.
- Sem arquivos anteriores ausentes. Nove arquivos preexistentes alterados intencionalmente; 253 de 262 idênticos. Dentre eles, 158 arquivos protegidos (motor, dados, schemas, assets, testes anteriores, APKs anteriores, manifesto/tema/chave) têm SHA-256 inalterado. Novos arquivos documentados na seção 16 da auditoria.

**Pendente para encerrar a Etapa 7:** autorização específica, backup consistente dos dados ativos, instalação como atualização, migração real, inspeção visual, fluxos entre aplicativos e checklist real. Nenhum APK foi instalado. Sem essa validação, a candidata não deve ser anunciada como pronta para distribuição.

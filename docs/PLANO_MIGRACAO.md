# Plano de migração — Android + Desktop

Entrega aprovada:662 testes; Piper Faber autossuficiente; Android0.20.21/52; Windows0.2.13; pacote final verificado. Ver [relatório](PIPER_WINDOWS_0213.md).

Estado validado15/11/2026: Windows0.2.13 usa Piper oficial1.8.0/Faber com runtime incluído; Android0.20.21/52 compartilha correção da troca forçada perante Véu Repelente. Estratégia, bancos e corpus17decks/230cartas preservados. Resultados finais em [relatório Piper](PIPER_WINDOWS_0213.md); blocos0.2.12/Kokoro abaixo são históricos.

Atualização Windows0.2.12: Kokoro pré-carregado silenciosamente, primeiro trecho menor e preparação do próximo durante reprodução. Compilação/empacotamento sem testes nesta entrega, por solicitação explícita; resultados0.2.11 abaixo são históricos. Android0.20.20/51 e motor sem alterações. Ver [pipeline](KOKORO_PIPELINE_0212.md).

Estado vigente: Windows0.2.11 usa Kokoro offline pf_dora42/pt-br, modelo FP32 e runtime CPU incluídos no instalador e portátil, sem SAPI. Android permanece0.20.20/51; motor,17 decks/230 referências/artes e bancos inalterados.655 testes aprovados; ZIP final validado após extração em pasta com acento. Ver [relatório Kokoro](KOKORO_WINDOWS_0211.md). Seções anteriores específicas de versões são históricas.

## Atualização vigente — Android 0.20.20/51 · Windows 0.2.10

Gustavo incluído: 17 decks/230 referências e imagens PT; quatro novas impressões em catálogo shared, handlers/estratégia preservados. União Desktop deduplicada, instalação Android aditiva. 648 testes aprovados, lint zero erros/3 avisos; assinatura e schemas preservados. IO de eventos de áudio protegido contra falha do controle. [Relatório](DECK_GUSTAVO.md), manifesto `artifacts/validation/gustavo-release.json`. Instrumentação só compilada, sem instalação automática. Histórico abaixo.

## Atualização vigente — Windows 0.2.9 · Android 0.20.19/50

Ciente interrompe leitura atual/pendente via evento ordenado, sem desativar voz futura ou parar música. Sessões independentes preservadas. 639 testes aprovados; motor/schemas/Android inalterados. [Relatório](ATUALIZACAO_DESKTOP_029.md), manifesto `artifacts/validation/desktop-029-release.json`. Histórico mantido abaixo.

## Atualização vigente — Windows 0.2.8 · Android 0.20.19/50

Música/foreground em processos e sessões independentes; verificações Core Audio reais substituem a checagem insuficiente de propriedades100 das versões anteriores. Inicialização música40/voz100, migração musical única e persistência posterior. 638 testes aprovados; motor/schemas/Android preservados. [Relatório](ATUALIZACAO_DESKTOP_028.md), manifesto `artifacts/validation/desktop-028-release.json`. Histórico mantido abaixo.

## Atualização vigente — Windows 0.2.7 · Android 0.20.19/50

Sons de resultado em ganho 100 como voz, independentes da música; slider exclusivo da trilha. 637 testes aprovados, lint sem erros. Motor/bancos/Android preservados. [Relatório](ATUALIZACAO_DESKTOP_027.md), manifesto `artifacts/validation/desktop-027-release.json`. Histórico preservado abaixo.

## Atualização vigente — Windows 0.2.6 · Android 0.20.19/50

Minha jogada executa diretamente, Ferramentas após escolher alvo legal; Desfazer e validações do motor preservados. 636 testes aprovados, lint sem erros. Motor/bancos/Android inalterados. [Relatório](ATUALIZACAO_DESKTOP_026.md), manifesto `artifacts/validation/desktop-026-release.json`. Histórico preservado abaixo.

## Atualização vigente — Windows 0.2.5 · Android 0.20.19/50

Indicadores de Energia por tipo no Ativo/Banco Windows, equivalentes à apresentação Android; quantidades por carta e reserva de altura. 636 testes aprovados, lint sem erros. Motor/bancos/Android preservados. [Relatório](ATUALIZACAO_DESKTOP_025.md), manifesto `artifacts/validation/desktop-025-release.json`. Histórico preservado abaixo.

## Atualização vigente — Windows 0.2.4 · Android 0.20.19/50

Voz Windows com ganho 100 independente da música; saída/mixer do sistema respeitados. Atenuação/restauração testadas no worker nativo. 633 testes aprovados; motor, bancos e APK Android inalterados. [Relatório](ATUALIZACAO_DESKTOP_024.md). Pacotes/hashes em `artifacts/validation/desktop-024-release.json`. Histórico preservado abaixo.

## Atualização vigente — Android 0.20.19/50 · Windows 0.2.3

Barra/cabeçalho Android adaptáveis em telas baixas, sem alteração de motor, bancos, Windows ou Solo Guiado. **633 testes aprovados**, lint sem erros. APK/assinatura/recursos verificados; instrumentação somente compilada, homologação no aparelho pendente. [Relatório](ATUALIZACAO_0219.md). Empacotador `scripts/archive_android_02019.py`. Seções seguintes preservam o histórico.

## Atualização vigente — Windows 0.2.3

Seleção explícita de alvo de Ferramentas, posições em Energia/Ferramenta e identificação dos decks na mesa. Motor/bancos/Android 0.20.18 inalterados; 630 testes aprovados. Pacotes e evidências em [relatório 0.2.3](ATUALIZACAO_DESKTOP_023.md). Empacotador `scripts/archive_desktop_023.py`. Seções seguintes preservam o histórico.

## Atualização vigente — Windows 0.2.2 / Android 0.20.18 (49)

Melhorias Windows concluídas, tradução Android/Windows concluída após Windows. Testes, pacotes e documentação aprovados. Mantidas pendências de homologação física/manual longa e instalador em outro PC; sem migração de banco. Turno fluido substitui a limitação de condução somente por ação do registro 0.2.0.

[Relatório atual](ATUALIZACAO_DESKTOP_022.md). Seções seguintes preservam o histórico das versões anteriores.

## Situação vigente — 14/11/2026

| Etapa | Resultado atual |
|---|---|
| 1–3 | Fundação preservada; motor e assets únicos |
| 4 | Mesa, ações e turnos Windows implementados; 16 partidas sintéticas completas |
| 5 | SQLite schema 2, partidas/undo, transferência `.stsession` Android–Windows e `.stknowledge` com revisões |
| 6 | Música, efeitos e TTS offline Windows; inicialização real testada |
| 7 | APK, ZIP portátil e instalador nativo gerados/verificados; janela real inspecionada; homologação física e instalação em outro PC ainda pendentes |

Windows **0.2.0**, Android **0.20.17/código 48**. Limites: Desktop conduz BOT por ação, Solo Guiado sem compensação extra na preparação, sem download geral de novos catálogos e sem sobrescrita de conflitos. [Relatório completo](DESKTOP_ETAPAS_4_7.md).

O plano abaixo é o registro histórico da fundação; não o status vigente.


## Fases 1–3 (14/11/2026)

| Fase | Escopo | Estado |
|---|---|---|
| 1 | Backup, auditoria, Gradle e janela inicial Compose Desktop | Implementada; compilar e executar o smoke-test |
| 2 | Motor Kotlin verdadeiro em módulo `:shared`, ambos os apps dependem dele | 60 arquivos Kotlin migrados; testes de paridade JVM |
| 3 | Biblioteca PT-BR e artes unificadas, sem duplicar fontes | `:game-data` empacota a origem canônica do Android |

**Preservação:** Android 0.20.16/código 47, assets e Room existentes; nenhum arquivo/cache/backup histórico removido, nem tablet reinstalado.

## Itens futuros não implementados agora

| Fase | Entrega |
|---|---|
| 4 | Mesa Windows interativa (BOT e jogador), categorias fixas e ações lado a lado |
| 5 | Banco de dados Desktop e importação/exportação Android–Windows |
| 6 | Reprodução de música/efeitos e narração de voz no Windows |
| 7 | Testes de partidas completas, publicação Windows portátil e instalador |

**Regras para novas cartas:** editar exclusivamente `shared/src/main/kotlin/br/com/solotrainer/domain/` e `app/src/main/assets/`; executar `:shared:test`, `:game-data:verifySharedCardAssets`, `:desktop:test`, `:app:testDebugUnitTest`; só depois gerar distribuições específicas.

**Backups iniciais:** `artifacts/backups/before-desktop-foundation-20261114-091415.zip`; o ZIP contém 486 arquivos, SHA-256 `6F07DD73C5AE9840517E84CE102087CDB8CC3881FF1A068B498997D81672E6F6`.

**Revisão de recursos futuros:** uma alteração na interface apenas do Android não precisa alterar a versão Windows; uma alteração no motor deverá passar nas duas plataformas.
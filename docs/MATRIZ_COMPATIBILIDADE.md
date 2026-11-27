# Matriz de compatibilidade — após fundação Desktop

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

Windows agora oferece turno fluido do BOT com pausas humanas/resumo/Ciente/TTS, áudio com atenuação, biblioteca reorganizada, categorias fixas, exclusão confirmada e mesa adaptável. Tradução de tipos visuais em ambos. 16 decks/226 artes preservados. As linhas abaixo sobre condução por ação registram 0.2.0, não o estado atual.

[Relatório atual](ATUALIZACAO_DESKTOP_022.md). Seções seguintes preservam o histórico das versões anteriores.

## Matriz vigente — 14/11/2026

| Recurso | Android 0.20.17 | Windows 0.2.0 |
|---|---|---|
| Motor/BOT | `:shared` | Mesmo `:shared`, sem cópia |
| Biblioteca offline | 16 decks/226 artes PT | Mesmos recursos |
| Mesa e ações | Existente | Disponível, painel simultâneo |
| Condução fluida automática | Existente | Solicitar/confirmar por ação |
| Solo Guiado | Fluxo existente completo | Preparação sem compensações extras; efeitos físicos conferidos |
| Banco | Room 3/DataStore | SQLite schema 2 |
| Transferir partida | SAF `.stsession` | Seletor `.stsession` |
| Transferir conhecimento | `.stknowledge` existente | Mesmo contrato, referências locais e revisão |
| Áudio | Android existente | MP3 offline/Media Player e voz PT SAPI |
| Download de novas referências | Android existente | Não acrescentado nesta entrega |
| Pacote | APK completo, mesma assinatura | Instalador e ZIP com runtime |

Conflitos são recusados; não existe sincronização automática. **607 testes aprovados** e janela Desktop inspecionada, sem partida física manual completa nesta entrega. [Evidências e limites](DESKTOP_ETAPAS_4_7.md).

A matriz abaixo registra a fundação histórica.


| Recurso | Android 0.20.16 | Windows Desktop 0.1.0 |
|---|---|---|
| Motor Kotlin, regras e efeitos | Módulo compartilhado | Mesmo módulo compartilhado |
| BOT estratégico Kotlin offline | Compartilhado | Código disponível no JAR; interface de partida pendente |
| Catálogo de cartas e decks | 16 decks no APK | 16 decks via recursos offline |
| Referências PT/EN | 226 incorporadas | Mesmos 226 recursos |
| Imagens PT-BR | 226 incorporadas | Mesmas 226; pré-visualização no Desktop |
| Abrir janela gráfica | App Android | Interface Desktop inicial de 3 regiões |
| Mesa de jogo operacional | Disponível | Etapa 4 (pendente) |
| Ações e resoluções | Disponível | Etapa 4 (pendente) |
| Partida completa contra BOT | Disponível | Etapa 4 (pendente) |
| Persistência | Room/DataStore existentes | Etapa 5 (pendente) |
| Importar/exportar conhecimento | Recursos Android existentes | Etapa 5 (pendente) |
| Música, sons, TTS | Android existente | Etapa 6 (pendente) |
| Gerar APK | Mesmo package/versão 0.20.16 | Não aplicável |
| Executar no Windows | Não aplicável | `scripts/desktop.ps1 -Mode run` |

**Atenção de auditoria:** o smoke-test JVM encontrou 2 decks cujo relatório atual de `RulesCoverage` não retorna `ready`. Isso é diagnóstico do motor pré-existente; a migração não adiciona nem remove efeitos. A biblioteca permanece importável, com as listas e imagens íntegros.
# Arquitetura multiplataforma — Pokémon TCG Solo Trainer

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

Motor único em :shared com 62 arquivos. PublicTrainerHistory fornece metadados públicos com default vazio; BotView não recebe informações extras. DesktopTable/DesktopLibrary separam apresentação; DesktopMatch orquestra turno fluido mantendo estratégia; DesktopAudio usa worker STA e fila. Room 3/SQLite 2 sem migração.

[Relatório atual](ATUALIZACAO_DESKTOP_022.md). Seções seguintes preservam o histórico das versões anteriores.

## Estado vigente — entrega 14/11/2026

Android **0.20.17/código 48/Room 3** e Windows **0.2.0/SQLite schema 2**. O único motor permanece em `:shared` (61 arquivos: 60 originais + SessionTransfer), com assets únicos em `app/src/main/assets`; `:game-data` empacota a mesma origem. Áudio Desktop usa recursos gerados diretamente dos MP3 Android.

Windows acrescenta `DesktopMatch` (orquestração do motor/BOT), `DesktopStore` (SQLite/transações/CAS), `DesktopKnowledge` (codec/validador compartilhado/revisões), interface Compose e `DesktopAudio` (Media Player/SAPI via JSON). Nenhum handler antigo ou estratégia foi alterado. Partidas fixam `SessionEffectKnowledge`; não há troca temporária de catálogo global. Transferência é por `.stsession`/`.stknowledge`, nunca por compartilhamento direto dos bancos.

[Entrega, evidências e limitações atuais](DESKTOP_ETAPAS_4_7.md). As seções seguintes descrevem a fundação histórica 0.1.0.


## Estado após as etapas 1–3 (14/11/2026)

**Android 0.20.16 (código 47)** permanece com o mesmo package, assinatura, recursos, Room e dados existentes. Nenhum comando de limpeza, desinstalação ou instalação no tablet é necessário nesta migração de arquitetura.

**Windows Desktop 0.1.0 (fundação):** aplicação independente construída em Kotlin 2.1.20 e Compose Desktop 1.8.2, com janela de três regiões, lista de decks e pré-visualização de cartas com arte PT-BR. A mesa interativa e o fluxo de partida completo pertencem à etapa 4; persistência à etapa 5 e áudio à etapa 6.

## Módulos reais — não são duas cópias do motor

```text
TCG Solo Trainer/
├── app/          Android original; views, Room, áudio e telas.
├── shared/       MOTOR ÚNICO: 60 arquivos Kotlin domain + domain/effects.
│   ├── src/main/kotlin/br/com/solotrainer/domain/
│   └── src/test/kotlin/ (testes JVM puros).
├── game-data/    JAR de recursos oficiais para Desktop; sem cópias-fonte.
├── desktop/      Compose Desktop GUI e testes JVM.
│   └── src/main/kotlin/br/com/solotrainer/desktop/
├── scripts/      Ferramentas históricas Android preservadas e comandos Desktop.
├── docs/         Documentação e histórico preservados.
└── artifacts/    Backups e releases anteriores preservados.
```

**Fluxo de compilação:** Android `:app` → depende de `:shared`; Windows `:desktop` → depende de `:shared` e `:game-data`.

**Regra permanente:** novos efeitos, ataques, cartas Kotlin, BOT, validações e modelos são implementados exclusivamente em `shared/src/main/kotlin/br/com/solotrainer/domain/`. Nenhum código do motor é duplicado em `app` ou `desktop`.

## Fonte única de cartas — decisão conservadora

As 16 listas oficiais, 226 referências PT/EN e 226 imagens PT-BR **continuam fisicamente** em `app/src/main/assets/`. Isso preserva sem alteração todos os scripts atuais de importação, o instalador da biblioteca Android e os testes de distribuição.

O módulo `:game-data` **não duplica os arquivos**: o `sourceSets.main.resources` referencia essa pasta como fonte e a empacota automaticamente em um JAR de recursos do Desktop. Essa cópia binária gerada na compilação não é uma segunda origem de edição.

Quando uma carta nova for adicionada: (1) atualizar `app/src/main/assets` e o catálogo Kotlin em `shared`; (2) executar testes de `:shared`, `:game-data`, `:desktop` e `:app`; (3) gerar distribuições independentes. Ambos recebem a mesma impressão e efeito.

## API de plataforma / isolamento

- **Somente Android:** Compose Android, Android Activity, DataStore, Room SQLite e `BitmapFactory` em `app/`.
- **Motor compartilhado JVM:** modelos, RulesEngine, `SelectedRulesEngine`, componentes JSON, BOT estratégico, sorteio e regras em `shared/` — sem importações `android.*` ou `androidx.*`.
- **Windows:** Compose Desktop, renderização Skia e leitura de recursos pelo classpath em `desktop/`. Sem criar um segundo motor, sem requisições de rede para consultar imagens incorporadas.
- O motor utiliza Kotlin JVM e bibliotecas `kotlinx.serialization`/`kotlinx.coroutines`. Esta primeira extração compartilha com **Android e Windows**, não promete iOS nativo.

## Controle e segurança

- Backup inicial verificável: `artifacts/backups/before-desktop-foundation-20261114-091415.zip` (486 itens; SHA-256 `6F07DD73C5AE9840517E84CE102087CDB8CC3881FF1A068B498997D81672E6F6`). Nenhum cache/build foi apagado.
- O Android ainda usa `br.com.solotrainer`, `versionCode=47`, `versionName=0.20.16`, Room 3 e a mesma assinatura. O Tablet não é modificado nesta entrega.
- Teste `:shared:verifySingleEngineSources` falha caso um gerador volte a colocar cópias Kotlin do motor dentro de `app/src/main/java/br/com/solotrainer/domain`.
- A migração converteu alguns modificadores `internal` em visibilidade de API da biblioteca Kotlin e ajustou acessos com smart-cast para propriedades de outro módulo; **não altera semântica de cartas e jogadas**.

## Próximas etapas explicitamente fora do escopo

**Etapa 4:** mesa e ações simultaneamente funcionais, partidas completas no Windows e adaptação dos controles. **Etapa 5:** SQLite Desktop, persistência/importação/exportação. **Etapa 6:** música e TTS Desktop. **Etapa 7:** distribuição portátil com runtime, instalador, testes manuais em computador.

## Referências de tecnologia

- Kotlin 2.1.20 mantido para compatibilidade com Android, Gradle 8.11.1 e Compose Desktop 1.8.2.
- Gradle `:desktop:run` inicia interface gráfica; `:desktop:verifyDesktopOffline` valida arquivos e motor sem abrir tela.

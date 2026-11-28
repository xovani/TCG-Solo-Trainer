# Pokémon TCG Solo Trainer

**Treine suas decisões, acompanhe a mesa e pratique com os decks disponíveis.** Aplicativo para Android e Windows, desenvolvido por **xovani**.

![Mesa do Solo Trainer no Windows](docs/images/desktop.png)

| Plataforma | Versão do código publicado |
| --- | --- |
| Android | 0.20.25 · código 56 · Android 8 ou superior |
| Windows | 0.2.19 · aplicação desktop em Kotlin/Compose |
| Biblioteca | 19 decks com listas de 60 cartas e recursos de referência embarcados |

## Escolha como treinar

- **BOT Autônomo:** o programa usa o motor de regras implementado e um baralho virtual. A cobertura depende das cartas e efeitos suportados; não é um simulador completo de todas as cartas de Pokémon TCG.
- **Solo Guiado:** dois decks físicos, prioridades, D6/moeda e resolução humana. Esse modo continua separado da lógica do BOT Autônomo.
- **Recursos:** biblioteca de decks, detalhes das cartas, ações legais, histórico, controles de mesa e persistência. As versões Android e Windows têm interfaces e limitações próprias, descritas nos relatórios.

<details>
<summary><strong>Veja também a interface Android</strong></summary>

<p align="center"><img src="docs/images/android.png" alt="Mesa de treino no Android com Ativo, Banco e controles" width="320"></p>

</details>

*Capturas reais de versões anteriores: Windows 0.2.1 e Android 0.20.22. Ilustram a interface e não representam uma homologação visual das versões atuais.*

## Como executar e compilar

O repositório contém **código-fonte e recursos das cartas**; os instaladores e o portátil estão disponíveis no release indicado acima. Comece pelo [guia de compilação](docs/COMPILAR.md). Você não precisa de token GitHub, Firebase ou conta do autor para executar o aplicativo.

1. Baixe em **Code → Download ZIP** e extraia a pasta, ou clone o repositório.
2. Instale JDK 17. Para Android, prepare também Android SDK 35 e Build Tools 35.0.0.
3. No Windows, execute `powershell -ExecutionPolicy Bypass -File scripts/gradle.ps1 :app:assembleDebug` para compilar Android ou `powershell -ExecutionPolicy Bypass -File scripts/gradle.ps1 :desktop:run` para executar o desktop.
4. Para a narração Windows, leia antes [Recursos externos Piper](docs/RECURSOS_PIPER.md). O runtime e o modelo de voz não acompanham o clone; não confunda o código-fonte com a distribuição portátil completa.

As primeiras compilações precisam baixar Gradle e dependências. `.gradle`, SDK/JDK, builds, bancos, backups, exportações pessoais e chaves de assinatura não são publicados. A instalação de um APK compilado por outra pessoa pode ter assinatura diferente da sua instalação existente; preserve seus dados e não desinstale o aplicativo para forçar uma atualização.

## Estrutura do projeto

| Pasta | Responsabilidade |
| --- | --- |
| `app/` | Interface Android, persistência Room e origem dos assets. |
| `shared/` | Motor compartilhado, efeitos suportados e lógica comum. |
| `game-data/` | Usa os mesmos assets do Android como recursos do Windows. |
| `desktop/` | Interface Windows, persistência própria e integração de áudio. |
| `scripts/` | Ferramentas de compilação, catálogo e verificações de desenvolvimento. |
| `docs/` | Arquitetura, funcionamento, limitações e relatórios históricos. |

O banco Android e o banco Windows são separados. Transferências usam os formatos previstos pelo aplicativo; não copie diretamente bancos entre plataformas. Preserve decks, partidas e preferências ao atualizar.

Projeto independente, sem afiliação à Pokémon. Cartas, imagens e marcas pertencem aos respectivos titulares. As dependências de terceiros mantêm suas próprias licenças; veja também a documentação do Piper.

---

## Histórico técnico de desenvolvimento

Os registros abaixo descrevem entregas e verificações feitas ao longo do desenvolvimento. Caminhos `artifacts/` são evidências locais e não significam que esses arquivos estejam disponíveis para download neste repositório. Resultados antigos não são testes novos da publicação.


# Pokémon TCG Solo Trainer


## Android 0.20.25 / código 56 — ações da mesa no primeiro toque

O painel Minha jogada executa o botão de ação sem a janela intermediária Confirmar jogada. Detalhes é consulta opcional, sem executar. Alvos e continuações legais, distribuição agrupada, Ciente, validações do motor e Desfazer preservados. Somente interface Android; Windows 0.2.18, shared, cartas, banco e voz intactos. Três testes Robolectric/Compose aprovados e APK completo compilado em 4min59s: artifacts/releases/solo-trainer-0.20.25.apk, mesma assinatura da 0.20.24. Os 17 decks e 255 entradas de assets/áudio preservados. Nenhuma instalação ou teste em aparelho nesta entrega. Relatório docs/ANDROID_02025_ACOES_DIRETAS.md e manifesto artifacts/validation/android-direct-actions-release.json. Blocos anteriores são históricos.



## Windows 0.2.18 — Banco com posições fixas

Posições visuais por instância, persistidas separadamente no Windows. Promoção deixa vaga; trocas usam a vaga exata do promovido; novos Pokémon ocupam a primeira vaga livre. Mesa, ações, marcadores e relato usam as mesmas posições. Desfazer restaura o mapa e a atualização é atômica com a partida. Android, motor compartilhado, BOT, corpus e Piper preservados. Três testes direcionados aprovados; compilação final em 5min31s. Instalador e portátil completos em artifacts/releases/desktop-0.2.18/. Android 0.20.24/55 e pacotes anteriores preservados por SHA-256. Ver docs/WINDOWS_0218_BANCO_FIXO.md e artifacts/validation/windows-fixed-bench-release.json. Sem instalação ou homologação visual manual. Registros anteriores são históricos.



## Windows 0.2.17 — distribuição com confirmação única

Lista de Pokémon com nome/posição e controles −/+ para ajustar marcadores, sem executar ações durante a escolha. Um único botão Confirmar distribuição aplica o conjunto em gravação atômica e com um único desfazer; Limpar distribuição zera somente o rascunho. Distribuição comum exige todo o saldo; Munkidori preserva as quantidades legais e um único alvo. Conclusão sem marcadores somente quando finish for permitido pelo motor.

Três testes selecionados aprovados, zero falhas/erros/ignorados. Build final concluído em 6min58s. Android 0.20.24/55, motor, BOT, corpus, bancos e Piper inalterados; APK e releases anteriores conferidos por SHA-256. Instalador e portátil completos em artifacts/releases/desktop-0.2.17/. Manifesto artifacts/validation/windows-counter-distribution-release.json e relatório docs/WINDOWS_0217_DISTRIBUICAO.md. Sem instalação ou homologação visual manual. Blocos anteriores são históricos.


## Windows0.2.16 — Energias especiais e marcadores — concluído em15/11/2026

**Somente Windows.** Energias especiais têm ícones distintos: R vermelho para Equipe Rocket e estrela roxa para outras especiais, com identificação ao passar o mouse e detalhes ao clicar. Básicas continuam por tipo; metadados desconhecidos não são inventados. Quantidades são cartas anexadas, sem confundir com unidades fornecidas.

Ações de marcadores mostram quantidade e equivalência em dano, com +/− por alvo. Munkidori reúne as escolhas legais1/2/3 em um seletor por Pokémon. Distribuição comum permite aplicar uma parte do saldo a cada alvo em lote atômico, com desfazer único e auditoria preservada. Estratégia do BOT e regras não mudaram.

**Três testes específicos aprovados**, sem falhas/erros/ignorados. Incluem energia especial, Munkidori/quantidades/execução e distribuição/rejeição/desfazer/conservação60.619 arquivos anteriores preservados; app, shared, schemas, catálogo e Piper intactos. Android continua0.20.24/código55, APK idêntico ao backup, sem compilação ou instalação.

Instalador e portátil em `artifacts/releases/desktop-0.2.16/`. Hashes e resultados em `artifacts/validation/windows-energy-counters-release.json`; [relatório](docs/WINDOWS_0216_ENERGIAS_MARCADORES.md). Backups e releases anteriores mantidos. Registros abaixo são históricos.

## Windows0.2.15 · Android0.20.24/55 — concluído em15/11/2026

**Windows:** Piper/Faber prepara o resumo inteiro em uma única síntese e um único WAV antes de reproduzir. Eliminada a alternância entre blocos65/150 caracteres. Ciente, modelo persistente, volumes e atenuação musical preservados. Reprodução longa usa duração do WAV; texto excedente é rejeitado com aviso, sem truncar silenciosamente.

**Ambos:** nomes/posições deixam de repetir do BOT; interações com a outra mesa recebem do Jogador. Exemplo: Spidops no Banco2 e Mewtwo ex no Ativo do Jogador. Android conserva seu serviço padrão e sua rotina de síntese; somente as frases mudaram nele.

**Validação final limitada a três testes, por pedido do usuário:** síntese nativa única de resumo acima de1.024 caracteres com cancelamento Ciente; regressão do ganho de vitória/derrota; identificação compartilhada das mesas. Três aprovados, zero falhas/erros/ignorados. Suíte Android explicitamente excluída da compilação; sem testes/probes extras na publicação. A bateria ampla anterior ao novo limite está registrada separadamente e não é apresentada como validação integral aprovada desta versão.

APK `artifacts/releases/solo-trainer-0.20.24.apk`; instalador/portátil em `artifacts/releases/desktop-0.2.15/`. Assinatura Android mantida;613 arquivos anteriores preservados, incluindo motor/decks/schemas. Modelos/runtime Piper iguais; alterados somente worker/protocolo e sua integridade. Sem migrações, instalação ou alteração de dados reais. [Relatório](docs/PIPER_RESUMO_INTEGRAL.md); hashes e resultados em `artifacts/validation/whole-summary-release.json`. Releases anteriores preservados; registros abaixo são históricos.

## Relato natural do BOT — Android0.20.23/54 · Windows0.2.14 — concluído em15/11/2026

Tela e TTS agora compartilham um apresentador de fatos públicos em português: buscas, cartas jogadas, trocas, dano/cura, nocautes e Prêmios. Contagens técnicas de mão/baralho e identificadores de etapas saem do resumo; o registro completo continua acessível em **Detalhes do registro**, além do histórico existente. Resumos anteriores também são apresentados pelo novo formatador, sem regravar partidas antigas. Android descreve resultados confirmados em vez de repetir instruções de escolha.

**682 testes aprovados**:608 Android,53 Windows e21 shared, incluindo13 regressões novas. Zero falhas/erros/ignorados; lint zero erros/17 avisos. Runtime Faber extraído do ZIP gerou áudio real do exemplo do usuário:22.050Hz,12,78s, síntese1.845ms nessa medição. Não é garantia de latência em outros PCs. Voz padrão Android, Piper/Faber Windows, Ciente, volumes e atenuação preservados.

Motor63 arquivos,251 arquivos de dados/imagens e três schemas byte a byte preservados. Sem mudanças de regras, estratégia, Room3/SQLite2 ou decks.611 arquivos anteriores comparados, backup ZIP verificado e releases0.20.22/0.2.13 mantidos. Nenhuma instalação ou teste com dados reais nesta entrega; aparelho conectado apareceu sem autorização ADB. Instrumentação Android compilada, não executada fisicamente.

Arquivos finais: `artifacts/releases/solo-trainer-0.20.23.apk` e instalador/ZIP em `artifacts/releases/desktop-0.2.14/`. Assinatura Android igual à anterior. Manifesto e hashes em `artifacts/validation/natural-summary-release.json`. [Relatório](docs/RELATO_NATURAL_BOT.md). Blocos abaixo são históricos.

## Android 0.20.22 — S23 e voz padrão — concluído em 15/11/2026

Atualização exclusiva Android, código53, instalada no S23 Ultra sobre0.20.21 sem desinstalação. Narração usa o serviço padrão configurado no aparelho, com consulta TTS no manifesto, filas limitadas e interrupção por Ciente. Mesa do telefone em paisagem mostra BOT/jogador lado a lado; em pé, mesas empilhadas com largura inteira. Barra compacta e faixa de Estádio/Itens sem coluna fixa no celular. Caminho visual do tablet preservado; Tab S7 FE não estava conectado para homologação física.

**608 testes unitários Android e7 testes no S23 aprovados**, sem falhas/erros/ignorados. Lint sem erros,17 avisos (14 de atualização de dependências e3 já existentes) e uma informação. Fonte ampliada1,5×, retrato/paisagem, síntese real em português e Ciente verificados com mesas sintéticas. Banco e preferências reais comparados ao backup: conteúdo idêntico,17 decks e duas partidas preservados.93 arquivos Windows/motor conferidos por hash, sem alterações. Windows continua0.2.13.

APK: `artifacts/releases/solo-trainer-0.20.22.apk`, assinatura anterior mantida. SHA-256: `4cf400988a72fbc874c697929d5c287d4a30140a8d6d3835d849d9b3dc4f07d8`. Evidências em `artifacts/validation/android-02022-release.json` e [relatório](docs/ANDROID_02022_S23.md). Releases e backups anteriores preservados. Blocos abaixo são históricos.

## Entrega concluída —15/11/2026 — Windows0.2.13/Piper Faber · Android0.20.21/52

**662 testes aprovados** (601Android +53Desktop +8shared), zero falhas/erros/ignorados; lint zero erros/três avisos. Piper oficial1.8.0/Faber brasileiro incluído no instalador e portátil, sem Kokoro, Python global ou vozWindows. Conjunto de107arquivos críticos verificado na abertura e1971arquivos na distribuição. ZIP final extraído com acentos/PATH restrito executou Faber22050Hz; inicialização completa+primeira fala11272ms (antes34586ms), síntese1137ms nessa medição. Tempos variam por computador.

Véu Repelente protege Básicos Rocket, inclusive Articuno, contra efeitos de ataques; funciona no Banco/Ativo e não impede dano direto. Corrigida a troca forçada do Metagross que ignorava essa proteção, incluindo continuação salva. Estratégia do BOT, bancos Room3/SQLite2 e corpus17decks/230referências/artes preservados.

Instalador/ZIP em `artifacts/releases/desktop-0.2.13/`, APK em `artifacts/releases/solo-trainer-0.20.21.apk`, mesma assinatura anterior. Hashes em `SHA256SUMS.txt` e `artifacts/validation/piper-release.json`. Backups e versões anteriores mantidos. Nenhuma instalação ou alteração de dados reais. [Relatório completo](docs/PIPER_WINDOWS_0213.md). Registros abaixo incluem etapas intermediárias/histórico.


## Windows0.2.13 — Piper TTS com voz Faber (em validação)

Narração Windows migrada para **Piper oficial1.8.0/OHF-Voice**, voz brasileira **pt_BR-faber-medium**. Kokoro/Sherpa e seus modelos não integram mais a compilação/distribuição; estão preservados em `artifacts/legacy/kokoro-0.2.12`, além dos backups e releases anteriores. Runtime autossuficiente inclui CPython isolado e dependências; não exige Python instalado, voz Windows ou rede.

Mantidos preparo silencioso, primeiro trecho menor, um trecho reproduzindo e outro preparado, cancelamento por Ciente, música em sessão separada e resultado/voz100. Processo Piper persistente mantém a Faber carregada; inferência CPU limitada a duas threads. Modelo Faber63.221.984 bytes; áudio22.050Hz. Medição inicial: carga564ms, primeira frase2.178ms, repetição781ms (não é garantia em outros PCs).

Testes e empacotamento em andamento. A dispensa de testes da0.2.12 foi específica daquela entrega; nesta migração a suíte volta a ser executada. Android0.20.21/52 inclui a correção do Véu;17 decks/230 referências/artes e bancos preservados. Backup `artifacts/validation/piper-backup.json`. Ver `docs/PIPER_WINDOWS_0213.md`.


Revisão adicional solicitada em15/11/2026: Véu Repelente também protege o próprio Articuno e funciona no Banco, apenas contra efeitos de ataques sobre Básicos Rocket. Dano direto passa. Corrigido o efeito de troca forçada do Metagross que ignorava essa proteção, incluindo continuação salva. Novos testes cobrem ambos os jogadores.

## Windows0.2.12 — narração com preparo antecipado

Kokoro pf_dora agora pré-carrega o modelo e aquece a inferência silenciosamente em worker ao abrir o programa (quando narração habilitada). Primeiro trecho de até65 caracteres; demais até150. Geração e reprodução usam workers separados: no máximo um trecho tocando e outro preparado, sem acumular áudio ilimitado. Ciente e troca de narração mantêm cancelamento por geração e descarte de resultados antigos. Modelo/runtime/voz continuam incluídos tanto no instalador quanto no portátil.

Compilação concluída (`kokoro-pipeline-build.stdout.log`,7m43s). Instalador e ZIP portátil completos em `artifacts/releases/desktop-0.2.12/`; hashes em `SHA256SUMS.txt` e manifesto `artifacts/validation/kokoro-pipeline-release.json`. **Testes não executados nesta atualização por solicitação explícita do usuário**, inclusive sem teste de síntese/GUI/portátil. Os655 testes documentados abaixo pertencem à0.2.11, não validam esta alteração. Android0.20.20/51, motor,17 decks/230 referências/artes e bancos permanecem sem alterações. Backup em `artifacts/validation/kokoro-pipeline-backup.json`;0.2.11 preservada. Ver `docs/KOKORO_PIPELINE_0212.md`.


## Entrega vigente — Windows 0.2.11 · Kokoro pf_dora

Kokoro offline incorporado ao Windows, incluindo modelo FP32, runtime CPU e voz brasileira pf_dora no instalador e no ZIP portátil. SAPI removido da narração. Ciente cancela fala/geração pendente, música mantém volume independente e abaixa durante leitura. Status do preparo no resumo; correção para pastas com acento. Android0.20.20/51, 17 decks/230 referências/artes, motor e bancos preservados.

**655 testes aprovados** (597 Android +50 Desktop +8 shared), zero falhas/erros/ignorados; lint zero erros/três avisos. ZIP final extraído em pasta com acento executou síntese real com o próprio modelo e runtime. Backup verificado de823 arquivos;500 arquivos críticos/assinatura comparados. APK Android0.20.20 permanece idêntico.

[Detalhes e limitações](docs/KOKORO_WINDOWS_0211.md). Instalador e ZIP portátil completos em `artifacts/releases/desktop-0.2.11/`, hashes em `SHA256SUMS.txt` e `artifacts/validation/kokoro-release.json`. Não houve instalação ou alteração de dados reais. Registros anteriores abaixo são históricos.


## Entrega vigente — 14/11/2026 — Android 0.20.20/51 · Windows 0.2.10

Incluída **Mewtwo da Equipe Rocket — Gustavo**, variante separada de 60 cartas/24 referências (14 Pokémon, 34 Treinadores, 12 Energias), sem substituir os decks Rocket existentes. Quatro impressões adicionadas ao catálogo nativo (PRE102, MEG173, PRE117, MEE1), reutilizando handlers revisados e preservando códigos/quantidades. Corpus agora **17 decks de60, 230 referências PT/EN e 230 imagens PT exatas**; MEE1 utiliza PNG original do Limitless.

Motor único shared com63 fontes; estratégia e handlers anteriores inalterados. Android mantém instalador aditivo, edições/exclusões e lista importada; Windows deduplica composição preservando nome/ID personalizado na biblioteca e preparação. Sem migração de schema (Room3/SQLite2). Corrigida falha de IO Desktop encontrada na regressão: erro no control.json não descarta mais evento de áudio/Ciente; teste nativo injeta essa falha.

**648 testes aprovados** (597 Android +43 Desktop +8 shared), zero falhas/erros/ignorados. Lint zero erros/3 avisos reportados. Novos testes de equivalência, Kit, recuperação, ACE SPEC/bônus antes de Fraqueza, BOT em3 níveis, conservação, snapshots, retomada/desfazer e atualização Room sem duplicar ou alterar dados. Testes antigos com números fixos foram alinhados ao novo corpus; logs das falhas e correções preservados.

Pacotes: `artifacts/releases/solo-trainer-0.20.20.apk` (assinatura preservada), instalador/ZIP em `artifacts/releases/desktop-0.2.10/`. [Relatório completo](docs/DECK_GUSTAVO.md), manifesto `artifacts/validation/gustavo-release.json` com SHA-256 e verificações de preservação. Backup verificado de791 arquivos e versões anteriores mantidos. Instrumentação compilada, não executada; nenhuma instalação automática/homologação física nesta entrega. Conteúdo seguinte registra histórico.

## Entrega vigente — 14/11/2026 — Windows 0.2.9 · Android 0.20.19/50

Ciente interrompe a leitura do BOT antes de confirmar o resumo. Evento stopSpeech ordenado purga fala atual e anteriores pendentes, sem desativar narração de próximos turnos nem cancelar sons de resultado. Música volta ao volume escolhido e continua tocando. Sessões independentes e inicialização musical40/voz100 da 0.2.8 preservadas.

**639 testes aprovados** (590 Android + 41 Desktop + 8 shared), zero falhas/erros/ignorados; lint zero erros/17 avisos anteriores. Seis testes nativos de áudio aprovados, incluindo interrupção/fila e restauração da música. Motor, estratégia, schemas, partidas, APK Android e 16 decks/226 referências/artes preservados.

Instalador/ZIP em `artifacts/releases/desktop-0.2.9/`. [Relatório](docs/ATUALIZACAO_DESKTOP_029.md), hashes/verificações em `artifacts/validation/desktop-029-release.json`. Backup e versões anteriores preservados. Nenhuma instalação nesta entrega. Conteúdo seguinte registra histórico.

## Entrega vigente — 14/11/2026 — Windows 0.2.8 · Android 0.20.19/50

Resolvida a causa real do volume baixo: WMPlayer ajustava o ganho da sessão compartilhada, apesar de SAPI.Volume mostrar 100. Música e voz/resultado agora usam dois processos e sessões independentes. Core Audio mede o ganho real e restaura ganho herdado baixo somente na própria sessão foreground; volume geral/mute e sessões de terceiros não são modificados.

Primeira abertura da nova arquitetura ajusta música40 uma única vez; voz/resultado iniciam100. Escolhas musicais posteriores persistem. Durante fala só a sessão musical é reduzida (40 => 5), voz mantém sessão1. Diagnósticos e testes confirmaram música0/40/100 com foreground1 e PIDs distintos.

**638 testes aprovados** (590 Android + 40 Desktop + 8 shared), zero falhas/erros/ignorados; lint zero erros/17 avisos anteriores. Cinco testes de áudio aprovados com leitura nativa de sessão, reprodução/duck, resultados e preferências. As duas baterias anteriores desta etapa falharam na leitura/publicação de telemetria; correções de atomicidade e PowerShell5 concluídas antes do release.

Instalador/ZIP em `artifacts/releases/desktop-0.2.8/`. [Relatório de causa raiz](docs/ATUALIZACAO_DESKTOP_028.md), manifesto com hashes/evidências `artifacts/validation/desktop-028-release.json`. Motor, estratégia, schemas, partidas, APK Android, 16 decks/226 referências/artes preservados; somente preferência musical recebe migração de chave. Backups anteriores mantidos. Nenhuma instalação nesta entrega. Conteúdo seguinte registra histórico e correções antigas substituídas por esta.

## Entrega vigente — 14/11/2026 — Windows 0.2.7 · Android 0.20.19/50

Vitória e derrota agora usam ganho 100 do aplicativo, como a voz, respeitando saída/mixer Windows sem modificá-los. O slider “Volume da música” ajusta somente a trilha; sons de resultado funcionam mesmo com música desligada/em zero. Atenuação musical durante fala preservada.

**637 testes aprovados** (590 Android + 39 Desktop + 8 shared), zero falhas/erros/ignorados; lint zero erros/17 avisos anteriores. Novo teste de reprodução real de vitória/derrota com volume 100, faixa correta e avanço temporal. Motor, estratégia, bancos, APK Android, 16 decks/226 referências e artes preservados.

Instalador/ZIP em `artifacts/releases/desktop-0.2.7/`. [Relatório](docs/ATUALIZACAO_DESKTOP_027.md), hashes/verificações em `artifacts/validation/desktop-027-release.json`. Backups e releases anteriores preservados; nenhuma instalação nesta entrega. Seções seguintes são histórico.

## Entrega vigente — 14/11/2026 — Windows 0.2.6 · Android 0.20.19/50

Botões de Minha jogada executam no clique, sem a confirmação intermediária. Ferramentas abrem automaticamente os alvos legais e executam ao escolher o Pokémon. Detalhes permanece separado; Desfazer preservado. Confirmações de registros físicos do BOT/Solo Guiado e Ciente continuam com seu significado existente.

**636 testes aprovados** (590 Android + 38 Desktop + 8 shared), zero falhas/erros/ignorados; lint zero erros/17 avisos anteriores. Motor, estratégia, bancos, APK Android e biblioteca 16 decks/226 referências/artes inalterados. Backup e releases anteriores preservados.

Instalador/ZIP em `artifacts/releases/desktop-0.2.6/`. [Relatório](docs/ATUALIZACAO_DESKTOP_026.md), hashes/verificações em `artifacts/validation/desktop-026-release.json`. Sem instalação ou nova homologação visual manual nesta entrega. Seções seguintes registram histórico.

## Entrega vigente — 14/11/2026 — Windows 0.2.5 · Android 0.20.19/50

Windows exibe símbolos, cores e quantidades por tipo de Energia no Ativo e Banco de ambas as mesas, seguindo a apresentação Android. Conta cartas anexadas, não unidades fornecidas por Energias especiais. Ausência de anexos indica Sem Energia; tipos desconhecidos permanecem ?. Banco reserva altura para a nova linha, mantendo mesas/imagens adaptáveis.

**636 testes aprovados** (590 Android + 38 Desktop + 8 shared), zero falhas/erros/ignorados; lint zero erros/17 avisos anteriores. Novos testes de tipos, contagem de cartas especiais e ausência de anexos. Motor, estratégia, bancos, 16 decks/226 referências e artes preservados; APK Android inalterado.

Instalador/ZIP em `artifacts/releases/desktop-0.2.5/`. [Relatório](docs/ATUALIZACAO_DESKTOP_025.md), hashes/verificações em `artifacts/validation/desktop-025-release.json`. Backup incremental e releases anteriores preservados; sem instalação ou nova homologação visual manual nesta entrega. Seções seguintes são histórico.

## Entrega vigente — 14/11/2026 — Windows 0.2.4 · Android 0.20.19/50

Corrigido volume baixo da voz Windows: ganho SAPI em 100, independente do volume da música. Volume final respeita saída/mixer do Windows, sem alterar os controles do sistema. Música continua reduzida a 12% do volume escolhido durante a fala e volta depois. Controle identificado como “Volume da música e efeitos”.

**633 testes aprovados** (590 Android + 35 Desktop + 8 shared), zero falhas/erros/ignorados. Teste real Windows verificou voz 100 com música em zero, atenuação/restauração e independência após alterar música. Lint zero erros/17 avisos anteriores. Motor, estratégia, bancos, 16 decks e 226 referências/artes preservados. Android e seu APK não foram alterados.

Instalador/ZIP em `artifacts/releases/desktop-0.2.4/`. [Relatório](docs/ATUALIZACAO_DESKTOP_024.md), hashes e verificações em `artifacts/validation/desktop-024-release.json`. Backups e releases anteriores preservados. Nenhuma instalação nesta entrega. Seções seguintes registram histórico.

## Entrega vigente — 14/11/2026 — Android 0.20.19/50 · Windows 0.2.3

Corrigida a altura excessiva da barra da mesa no celular em paisagem: para altura útil inferior a 480 dp, cabeçalho reduzido e controles em faixa única com rolagem horizontal quando necessário. Mesa medida acima da barra; Desfazer continua em Mais. Resumo completo abre em painel, com Ciente primeiro na faixa compacta e narração preservada. Retrato mantém duas linhas de controles principais. Solo Guiado não foi alterado.

**633 testes aprovados**: 590 Android + 35 Desktop + 8 shared, zero falhas/erros/ignorados. Três testes novos de geometria, toque, encerramento bloqueado, paisagem/fonte 160% e retrato. Lint zero erros/17 avisos. Instrumentação compilada, não executada; nenhum aparelho listado no ADB, sem instalação nesta entrega.

APK completo: `artifacts/releases/solo-trainer-0.20.19.apk`. Mesma assinatura, mesmos 16 decks/226 referências/artes; 250 recursos APK preservados byte a byte. Motor compartilhado idêntico ao JAR Windows 0.2.3, estratégia e bancos inalterados. Backup incremental verificado e versões anteriores preservados.

[Relatório Android 0.20.19](docs/ATUALIZACAO_0219.md), manifesto `artifacts/validation/android-02019-release.json`. Seções seguintes são histórico, não substituem este estado vigente.

## Entrega vigente — 14/11/2026 — Windows 0.2.3

Ferramentas agora exigem selecionar explicitamente o Pokémon antes da confirmação, a partir dos alvos legais. Energia/Ferramenta mostram `nome - Ativo` ou `nome - Banco n`, sem “Jogador” para alvos próprios. Painel esquerdo identifica `Seu deck` e `Deck do BOT` separadamente.

**630 testes aprovados** (587 Android + 35 Desktop + 8 shared), sem falhas/erros/ignorados; lint zero erros/17 avisos anteriores. Instalador e ZIP em `artifacts/releases/desktop-0.2.3/`; manifesto/hashes `artifacts/validation/desktop-023-release.json`. Android permanece 0.20.18/código 49, sem alteração. Nenhuma instalação ou teste físico nesta entrega.

Motor, estratégia, bancos e 16 decks/226 artes preservados; backup incremental verificado e versões anteriores mantidas. [Relatório](docs/ATUALIZACAO_DESKTOP_023.md). Seções seguintes registram entregas anteriores.

## Entrega vigente — 14/11/2026 — Windows 0.2.2 / Android 0.20.18 (49)

Concluídas as melhorias de interface e condução Windows solicitadas, incluindo cartas maiores com dimensionamento adaptável para manter as duas mesas na tela principal. Tradução visual dos tipos de Pokémon aplicada depois no código compartilhado Android/Windows. **628 testes aprovados: 587 Android + 33 Desktop + 8 shared**, sem falhas, erros ou ignorados. Lint: zero erros, 17 avisos. Instrumentação Android compilada, não executada nesta entrega.

- Contadores incluem mão; mesas dividem a altura disponível, sem rolagem vertical central. Ativo pode chegar a 300 dp com espaço disponível; Banco e anexos ajustam os limites. Arte original com filtragem de alta qualidade; ampliação permanece necessária para ler letras pequenas.
- Itens/Apoiadores e Estádio aparecem na faixa à direita, entre as mesas e ações. Cartas do turno anterior do BOT permanecem durante o resumo; Estádio persiste conforme o estado real.
- Ações curtas com categorias visíveis e detalhes opcionais; janela ampliada com arte central de 580 dp. Meus Decks reorganizado em painéis com títulos e contagens.
- Turno fluido do BOT usa as mesmas ações legais/estratégia: pausa nas interações humanas e apresenta resumo público com Ciente. Narração inclui Checape, protege escolhas privadas e reduz música durante a fala. Condução passo a passo continua disponível.
- Música corrigida com worker Windows STA e fila de eventos; controles de teste/volume e estado real de reprodução. Exclusão de partidas exige confirmação e não apaga decks ou outras partidas.
- Tipos como `{D}` e “tipo Darkness” são apresentados como Escuridão em português, sem alterar texto canônico, digests, programas ou custos.
- 16 decks de 60 cartas, 226 referências PT/EN e 226 imagens PT preservados. Motor único `:shared` (62 arquivos); estratégia do BOT inalterada. Room 3 e SQLite Desktop 2 sem migração.
- Pacotes: `artifacts/releases/desktop-0.2.2/solo-trainer-desktop-0.2.2-installer.exe`, ZIP portátil no mesmo diretório e `artifacts/releases/solo-trainer-0.20.18.apk` com assinatura anterior.
- Backup de 762 arquivos e banco preservados/verificados. Nenhuma instalação/desinstalação/limpeza de dados em dispositivo nesta entrega. Inspeção Windows com banco sintético; instalação em outro PC e partida física manual completa ainda não homologadas.

[Relatório técnico](docs/ATUALIZACAO_DESKTOP_022.md). Manifesto com hashes: `artifacts/validation/desktop-022-release.json`. O conteúdo posterior registra etapas anteriores, inclusive metas intermediárias 0.2.1, e não substitui este estado vigente.

## Entrega Android + Windows — 14/11/2026

Windows **0.2.0** com mesa e ações simultâneas, persistência SQLite, transferência de partidas/conhecimento e áudio offline. Android **0.20.17/código 48**, com importação/exportação de partidas no Histórico e Room 3 preservado. **607 testes aprovados**, 16 decks e 226 artes PT. [Relatório completo e limites](docs/DESKTOP_ETAPAS_4_7.md).

- Windows: `artifacts/releases/desktop-0.2.0/solo-trainer-desktop-0.2.0-installer.exe` ou extraia **todo** o ZIP `solo-trainer-desktop-0.2.0-windows.zip` e abra `PokemonTCGSoloTrainerDesktop.exe`. Java já incluído.
- Android: `artifacts/releases/solo-trainer-0.20.17.apk` (mesma assinatura anterior, sem instalação automática).
- Partidas: `.stsession`, importação com prévia/confirmação e rejeição de conflitos. Inclui zonas privadas do BOT; não consulte o arquivo durante o treino.
- Efeitos: Meus Decks → Central de Efeitos; `.stknowledge`, referências locais verificadas e prioridade nativa.
- Windows salva em `%LOCALAPPDATA%/PokemonTCGSoloTrainer/trainer-desktop.db`. Nenhum banco Android é compartilhado diretamente.


## Versão 0.20.16 — painel de ações unificado

Em BOT Virtual e BOT Autônomo, todas as ações e resoluções são exibidas no painel moderno, com categorias fixas à esquerda e ações roláveis à direita. Habilidades ativadas ao baixar Pokémon, como Captura de Última Hora de Meowth ex, não abrem o seletor antigo; busca e revelação de cartas são pesquisáveis diretamente na lista. O título não se sobrepõe aos botões. Jogadas normais mantêm o painel aberto e o encerramento do turno o fecha automaticamente antes das ações do BOT. O botão de encerrar turno fica fixo dentro do próprio painel.

A versão **0.20.16 (código 47)** foi compilada e instalada no Galaxy Tab S7 FE com 585 testes unitários e 2 instrumentados aprovados, mantendo 16 decks/226 imagens PT, assinatura e dados. [APK](artifacts/releases/solo-trainer-0.20.16.apk). [Relatório detalhado](docs/ATUALIZACAO_0216.md).



Aplicativo Android nativo, em português brasileiro, para acompanhar partidas **com cartas físicas**. App de fã não oficial, sem afiliação ou endosso da The Pokémon Company. Exibe imagens de cartas em português para apoio ao treino; não utiliza câmera, scanner ou OCR.

## Atualização 0.20.6 — Itens nas duas mesas

Corrigida a ausência dos Itens jogados pelo usuário: o registro visual anterior dependia exclusivamente das decisões do BOT. Autônomo e Virtual agora mostram o Item na mesa correta após a jogada aceita. No Solo Guiado, o jogador tem **Item jogado por você → Registrar Item jogado na mesa**; as contagens físicas continuam sendo informadas como antes.

Registros públicos acompanham salvar, retomar e desfazer; não alteram descarte, legalidade, contagem ou estratégia. Compatibilidade com registros anteriores do BOT preservada sem duplicar usos. Itens humanos antigos sem registro tipado não são reconstruídos; a correção vale para novas jogadas após atualizar.

[APK completo 0.20.6](artifacts/releases/solo-trainer-0.20.6.apk), código 37, pronto para instalar manualmente. **546 testes locais aprovados**, lint sem erros. Instrumentação compilada, não executada; esta versão não foi instalada em aparelho. Mesmos 12 decks/192 referências/imagens PT. [Relatório](docs/ATUALIZACAO_0206.md). SHA-256 `0172B3F001F7F775F37D5D0547F8BAAB12EE65E787A2D44594537C5C63A129FD`.

## Atualização 0.20.5 — Preparação e moeda virtual

Modos e opções de quem começa lado a lado; decks do jogador e BOT em listas suspensas com rolagem. Durante a partida, a moeda virtual fica ao lado do D6, com resultado registrado no histórico. Continuações e ações da partida permanecem separadas dos sorteios livres.

A lista Dragapult Dudunsparce do arquivo é igual à já embarcada. Ao abrir esta atualização, o aplicativo inclui esse preset somente se estiver ausente, verificando ID e impressão/quantidades para evitar repetição. Preserva listas editadas e as demais exclusões.

[APK final 0.20.5](artifacts/releases/solo-trainer-0.20.5.apk), código 36, pronto para instalação manual. **537 testes locais aprovados**, lint sem erros. A versão preliminar de interface foi instalada no tablet; o APK final com inclusão única do deck não foi instalado, conforme a opção do usuário. Biblioteca: 12 decks/192 referências/imagens PT. [Relatório e limites](docs/ATUALIZACAO_0205.md). SHA-256 `15125743947988351AD4F6E850908C838317163FBB1F9CE06F6A1E29BF99D756`.

## Atualização 0.20.4 — Cartas de Treinador na mesa

- Estádio com imagem e nome enquanto estiver em jogo, até remoção ou substituição.
- Itens recentes utilizados pelo BOT visíveis durante o turno.
- Ferramentas anexadas visualmente aos Pokémon, acompanhando Ativo/Banco. Toque nas cartas para ampliar.

[APK completo 0.20.4](artifacts/releases/solo-trainer-0.20.4.apk), código 35, instalado no Tab S7 FE. **531 testes locais e 37 instrumentados aprovados**, lint sem erros. Dez decks locais, partida e preferências do tablet preservados. Motor, estratégia, Room e todos os assets dos 12 decks/192 referências/imagens permanecem iguais aos anteriores. [Relatório e limites](docs/ATUALIZACAO_0204.md). SHA-256 `07F4E79C99E42085D4BB9BB0350CF963B288155EED45C6211CF919E443584F2A`.

## Atualização 0.20.3 — Biblioteca e imagens

As seis listas solicitadas foram incorporadas com seus efeitos nativos. Legião de Ferro reutiliza o preset Dialga equivalente, evitando duplicação. A biblioteca completa passa a ter **12 decks de 60 cartas e 192 referências**.

Ativo e Banco exibem **imagens em português**, com ampliação ao tocar. As 192 artes embarcadas funcionam offline. A consulta de cartas também prepara o cache de imagens PT para novos decks quando a fonte estiver disponível.

Ambiente ajustado à pasta `C:\Users\xovani\Documents\xovani\Projetos VScode\TCG Solo Trainer`: scripts e tarefas do VS Code usam o caminho atual e um alias curto para a compilação Windows. [Configuração e comandos](docs/AMBIENTE_WINDOWS.md).

Versão **0.20.3/código 34/Room 3**. Suíte completa: **527 testes em 45 suítes, sem falhas**; lint sem erros. **35 testes no S23 aprovados**, atualização instalada e dados anteriores preservados. [APK completo 0.20.3](artifacts/releases/solo-trainer-0.20.3.apk), aproximadamente 25,5 MB. SHA-256 `608DB93184429DDB1459E1B943FE6F927DA4EE8304E1FDB4D75F4B21AB8094FB`. [Detalhes, preservação e limites](docs/ATUALIZACAO_0203.md). As seções abaixo documentam versões anteriores.

## Atualização 0.20.2

Na seleção de ações, **Cancelar** e **Confirmar** ficam imediatamente abaixo da opção escolhida, antes dos detalhes da carta. Removido o parágrafo redundante da habilidade de Drakloak fora da caixa; instrução e referência continuam na caixa **Efeito e detalhes da seleção**. A moeda de Confusão permanece obrigatória quando exigida, com confirmação desabilitada até informar o resultado.

Alvos identificados pelo nome e posição, sem repetir nomes já presentes na ação. Energia usa, por exemplo, **Ligar Energia Psíquica • Dreepy • Banco 1**, sem “Jogador”; o Solo Guiado também identifica o alvo. **Anexos e condições** mostra nome e efeito do Estádio em jogo mesmo sem anexos, usando referência local ou resumo nativo, sem inventar textos ausentes.

[APK completo 0.20.2](artifacts/releases/solo-trainer-0.20.2.apk), código 33, instalado no S23: **491 testes locais e 29 instrumentados aprovados**. Todos os sete decks e 140 referências, assinatura compatível e dados preservados. SHA-256 `5E56E37B37408388F698077C393CE773008E427B9B021626F152D2BD5676BEB3`. [Relatório e limites](docs/ATUALIZACAO_0202.md); manifestos de validação ao lado do APK. As seções seguintes registram entregas anteriores.

## Atualização 0.20.1

Recuos e trocas entre Ativo e Banco passam a substituir exatamente a posição escolhida, preservando a ordem dos demais Pokémon. Inclui o ajuste físico do Solo Guiado e simulações do BOT com a mesma organização. Opções da lista de ações usam diretamente **Jogar**, **Evoluir** e **Ligar**, sem “Declaro”.

**Anexos e condições** inclui efeitos contínuos reconhecidos, com fonte, posição e proteção. Novas ações ganham histórico detalhado de nomes, alvos, dano e movimentos públicos, mantendo cartas ocultas privadas. [Relatório e auditoria da partida](docs/ATUALIZACAO_0201.md).

[APK completo 0.20.1](artifacts/releases/solo-trainer-0.20.1.apk), código 32, instalado no S23: **489 testes unitários e 20 instrumentados aprovados**, lint sem erros. Sete decks/140 referências e assinatura compatível; banco inteiro, preferências e partida preservados por hashes. SHA-256 `2B248B587EFF9A3518C0E099AF66715D3DBD1C02F1C4532CB67FF019D78CD22F`. Manifestos de validação ao lado do APK. A referência oficial 0.20.0 continua preservada; versões seguintes são histórico.

## Versão oficial 0.20.0

[APK oficial completo](artifacts/releases/solo-trainer-0.20.0.apk), código Android **31**. Inclui os sete decks e 140 referências PT/EN, a Central de Efeitos, BOT Virtual e a apresentação compacta das ações. A tela inicial lê `BuildConfig.VERSION_NAME`, sem versão fixa no texto. Os artefatos anteriores permanecem preservados; seus resultados de instalação descritos abaixo são históricos.

A partir desta referência, correções incrementam a versão (próxima: 0.20.1) e cada atualização incrementa o `versionCode`. Arquivos entregues usam `solo-trainer-VERSAO.apk`, sem sufixo debug; isso não altera a assinatura nem implica mudança automática da variante de compilação. O nome exibido no Android permanece Pokémon TCG Solo Trainer. Manifesto técnico e SHA-256 da versão oficial ficam ao lado do APK.

## 0.20.0 — Central para Codex, BOT Virtual e sete decks

**Revisão visual de 18/10:** ações do BOT mostram título, separador roxo e efeito; a justificativa estratégica abre em **Por que esta jogada?**. [APK completo com a apresentação compacta](artifacts/releases/solo-trainer-0.20.0-compact-bot-actions-debug.apk). Versão/código e todos os decks mantidos; validação desta revisão no JSON ao lado do APK, sem instalação no dispositivo. Os testes físicos abaixo referem-se à entrega anterior.

Entrega instalada e testada no **Tab S7 FE**; versão/código mantidos em **0.20.0/30**. **473 testes unitários e 17 instrumentados aprovados**, lint sem erros. A Central permanece em **Meus Decks**, com análise, biblioteca, revisão e transferência `.stknowledge`. O fluxo ChatGPT saiu da interface. **Gerar instrução para Codex** prepara somente as pendências do deck, para copiar ou salvar em Markdown.

[APK completo validado](artifacts/releases/solo-trainer-0.20.0-central-codex-decks-debug.apk). SHA-256: `279468ABA6DE66F9C7ACD0733039D76E02B601BA694A02DFA84018BC4CF5EAEE`. Atualização sem desinstalar, com decks anteriores, partida e preferências preservados.

Há três modalidades: BOT Autônomo, BOT Virtual com pausas **Ciente** e Solo Guiado. Diretiva de Reconhecimento exige uma confirmação da instrução física completa; a distribuição de marcadores pode ser confirmada e desfeita em conjunto. Custos e escolhas reais continuam obrigatórios.

O pacote passa a conter **sete decks de 60 cartas e 140 referências PT/EN**: os quatro anteriores, Alakazam Dudunsparce, Zoroark ex do N e Lucario Hariyama. Não depende dos dados previamente instalados. Os handlers novos foram revisados contra referências públicas; cobertura dessas listas não significa motor completo nem validação de torneio. [Relatório desta entrega e limites](docs/ENTREGA_020_CENTRAL_CODEX_DECKS.md) · [Guia atual da Central](docs/GUIA_CENTRAL_EFEITOS.md).

Os resultados, APKs e fluxos descritos a seguir são históricos. Consulte o relatório acima para a validação desta entrega, incluindo atualização do Tab S7 FE e preservação de sua partida.

## Histórico — preparação anterior da Central 0.20.0

**0.20.0/código 30 instalada e testada no S23 Ultra:** Central com cinco áreas, revisão com evidência independente e gestão de revisões; **434 testes unitários e 14 instrumentados aprovados**, build offline, lint sem erros/17 avisos. Migração Room 2→3 e backups verificados; quatro decks, catálogo e preferências preservados. [APK](artifacts/releases/solo-trainer-0.20.0-debug.apk), quatro decks/98 referências, assinatura preservada. SHA-256: `70A242A25145BC6A2AADB09AE3FC55EE99F3E0997509B27F1E3C0BCC62784A96`. [Relatório real e limites](docs/VALIDACAO_020_S23.md) · [Auditoria/validação anterior](docs/VALIDACAO_020_ETAPAS_6_7.md). Tablet físico, partida completa e compartilhamento com segundo aparelho permanecem pendentes; não é homologação geral de distribuição. Resultados das Etapas 4/5 abaixo são históricos.

**Preparação da 0.20.0 — Etapas 4 e 5 concluídas.** Em **Meus Decks → Central de Efeitos**, há análise offline, geração/retomada de lotes, copiar prompt e abrir ChatGPT externo, colar/selecionar JSON, revisar/aprovar e transferir conhecimento `.stknowledge`. O motor continua Kotlin e o ChatGPT é opcional, sem API/token. **424 testes aprovados**, build offline aprovado, lint zero erros/14 avisos anteriores; ciclo completo entre dois bancos Room isolados. [Guia de uso](docs/GUIA_CENTRAL_EFEITOS.md) · [Formato portátil](docs/FORMATO_STKNOWLEDGE.md) · [Auditoria e resultados](docs/CENTRAL_EFEITOS_020.md).

O acesso visual do build anterior é mínimo; a candidata da Etapa 6 o organiza em cinco áreas. Definições só podem ser ativadas após validação e aprovação explícita; transferência exige referências independentes no destino. Cartas parcialmente suportadas continuam bloqueadas e partidas mantêm suas revisões fixadas. APK técnico anterior: [0.20.0-stage45, código 29](artifacts/releases/solo-trainer-0.20.0-stage45-debug.apk), sem instalação em dispositivo. APK estável 0.19.0, builds técnicos anteriores e backups intactos; Room permanece 3, sem migração nova ou mudança de estratégia do BOT. Não fazer downgrade de banco Room 3 com APK Room 2. Trechos antigos sobre Gemma neste README são históricos.

## 0.19.0 — Mesa compacta (referência estável)

Ativo centralizado, cinco posições de Banco em linha e separador roxo. Evoluções mostram o atual em negrito primeiro, seguido dos anteriores menores, cinza e tachados: **Drakloak ← Dreepy**. Análise das contagens no rodapé e somente total da mesa no topo. Status/turno junto do título; ações e ajustes lado a lado quando couber. Histórico e detalhes expansíveis. Troca de turno volta ao topo, e confirmações mantêm o foco nas ações. Backup da 0.18.4 preservado em `artifacts/backups`. APK estável: `artifacts/releases/solo-trainer-0.19.0-debug.apk`.

**Validada e instalada no Tab S7 FE:** 318 testes unitários aprovados, lint sem erros (14 avisos anteriores) e um teste instrumentado de rolagem aprovado. Aparência em paisagem conferida; comparação antes/depois confirmou todos os decks e a partida preservados. [Captura no tablet](artifacts/device/tablet-layout-final-0190.png). Em telas estreitas, Banco tem rolagem horizontal e seções ficam em coluna.

## 0.18.4 — Totais por mesa e correção das contagens

Cada mesa mostra **cartas na mesa** (campo com evoluções/anexos + Prêmios + descarte + Zona Perdida + Estádio) e **total geral**, acrescentando mão e baralho. Cartas sob evoluções aparecem explicitamente. Correções com contagens conhecidas precisam fechar 60 antes de salvar; o editor permite ajustar a quantidade da mão sem expor identidades. Estádio físico transfere carta da mão e anterior ao descarte em conjunto. A partida do Tab S7 FE foi auditada: já somava 60; faltava exibir o Dreepy sob Drakloak. APK atual: `artifacts/releases/solo-trainer-0.18.4-debug.apk`.

Agora é possível **Remover Pokémon desta posição** na correção do Ativo/Banco, escolhendo mão, baralho com embaralhamento ou descarte, com motivo e desfazer. A carta e seus anexos são preservados no destino, sem registrar nocaute ou Prêmio. Para um Pokémon baixado a mais pelo Poffin, devolva ao baralho. APK: `artifacts/releases/solo-trainer-0.18.3-debug.apk`.

Lista com opções curtas (ação + nome da carta e alvo quando necessário), linhas mais espaçadas e divisórias. Instrução completa e texto da carta baixado aparecem após selecionar. **Na 0.18.2, Cancelar/Confirmar ficam diretamente abaixo do efeito, sem botão Revisar nem janela intermediária.** Moeda de Confusão, quando necessária, também é informada no próprio painel. APK atualizado: `artifacts/releases/solo-trainer-0.18.3-debug.apk`.

**Corrigir mesa** permite ajustar Pokémon no Ativo/Banco com motivo, auditoria e desfazer. No autônomo, a correção respeita estágio, linha evolutiva e cópias do deck; a carta correta do BOT precisa estar na mão virtual, sem alterar deck ou Prêmios. No Solo Guiado, o botão abre o editor físico de cada lado, incluindo a mão do BOT.

As ações do jogador usam lista suspensa rolável com busca. **Falar opção** transcreve em português e procura uma opção disponível; a execução exige confirmação. Reconhecimento local depende do suporte do Android; usar o serviço de voz do sistema exige escolha explícita e pode utilizar internet. O Solo Guiado reutiliza o seletor para adicionar possibilidades conferidas, preservando prioridades, D6 e moeda.

[Instruções e limites](docs/ACOES_E_CORRECOES.md). Backup da versão anterior preservado em `artifacts/backups/version-0.17.0-before-voice-corrections-20261016-214817.zip`. Todos os decks e efeitos já implementados continuam no pacote, sem migração ou limpeza de dados e sem remoção do ambiente de compilação.

A versão 0.18.0 permanece em `artifacts/releases`. Ela passou em **303 testes unitários**, compilação e lint sem erros (14 avisos anteriores); os novos fluxos de interface e microfone ainda não foram testados no aparelho. Assinatura mantida para atualização sem desinstalar. A validação e os hashes da entrega atual estão em `PROGRESSO.md`.

**0.18.4 validada:** 318 testes unitários aprovados, compilação e lint sem erros (14 avisos anteriores), quatro decks completos e assinatura conferidos. Instalada e conferida no Tab S7 FE: totais 60/60 e bloqueio de rascunho com 59 verificados; rascunho cancelado. Backup antes/depois confirmou decks e partida idênticos. Detalhes em `PROGRESSO.md`.

## Preservação do ambiente de compilação

Orientação vigente de 16/10/2026: **não apagar arquivos necessários à compilação nem limpar automaticamente após entregas**. Manter distribuição/dependências/caches do Gradle e Kotlin, builds, SDK/JDK, Wrapper e assinatura. O auxiliar de limpeza foi ajustado para não remover builds ou caches. Os registros de limpeza abaixo são históricos e não autorizam repetir a remoção desses arquivos.

Ambiente reposto após essa orientação e verificado com compilação `--offline`: Gradle, dependências, caches, builds e relatórios atuais permanecem no projeto. O auxiliar também rejeita caminhos protegidos de compilação.

## Histórico de limpeza local do projeto

Em 15/10/2026 foram removidos builds, caches locais do Gradle/Kotlin, distribuição baixada do Gradle, arquivos temporários, binários antigos do LiteRT/Gemma, PDFs com textos já extraídos e capturas antigas. Pasta reduzida de aproximadamente **1,60 GiB para 41 MiB**. Fontes, testes, configurações, chave de assinatura, arquivos do Gradle Wrapper, backups `.tar` e entradas usadas pelos geradores foram preservados. Referências a capturas/relatórios de builds anteriores nas seções históricas podem apontar para arquivos removidos nesta limpeza.

APK da limpeza preservado em **`artifacts/releases/solo-trainer-0.14.0-debug.apk`**, com o mesmo SHA-256 daquela entrega. Após compilar/testar a 0.15.0, os novos APKs e relatórios foram guardados em `artifacts/releases` e os caches/builds novamente removidos: pasta com aproximadamente **53 MiB**. JDK e SDK externos permanecem configurados; recompilar exigirá baixar novamente Gradle/dependências.

O auxiliar `scripts/clean_workspace.ps1` mostra uma prévia por padrão; use `-Apply` para limpar novamente após encerrar compilações/daemons do Gradle. Ele valida que os alvos ficam no projeto, rejeita links, guarda o APK atual e confere hashes de fontes, configuração, chave e backups. Não é necessário recompilar apenas para concluir a limpeza.

Após a entrega 0.15.1, pasta novamente limpa: aproximadamente **70 MiB**, mantendo APKs, relatórios e backups das entregas. Recompilar exige recriar os caches.

## Entrega anterior — 0.17.0 · Solo Guiado

Novo modo para jogar com **dois decks físicos cadastrados**: o usuário movimenta cartas e resolve efeitos; o app orienta prioridades e sorteia decisões incertas por **cara/coroa**, com **D6** para alternativas. Resultados e propostas ficam salvos, com retomada e desfazer. Uma opção recusada por Coroa não é sorteada novamente no mesmo turno. Os lançamentos livres de dado e moeda também mostram o resultado e entram no histórico.

Na preparação, escolha primeiro **BOT Autônomo / Solo Guiado**, depois dificuldade. Cada modo tem seus campos e checklist; o autônomo mantém sua lógica e baralho virtual. Solo Guiado aceita efeitos resolvidos fisicamente sem fingir que foram implementados. Tema preto/roxo e os quatro decks completos PT/EN mantidos. [Como usar e limites](docs/SOLO_GUIADO.md).

**290 testes unitários aprovados**, compilação aprovada e lint sem erros (14 avisos anteriores). Quatro novos cenários de interface compilados, ainda não executados no aparelho. APK completo: `artifacts/releases/solo-trainer-0.17.0-debug.apk`. Backup integral anterior e relatório de preservação registrados em `PROGRESSO.md`; nenhuma instalação ou alteração de dados do celular nesta entrega.

## Entrega anterior — 0.16.0 · Tema preto e roxo fixo

Visual inspirado na referência enviada: fundo preto, superfícies escuras, títulos e controles roxos, cartões arredondados com degradê discreto e menus maiores. A tela inicial apresenta instruções mais curtas. O tema é fixo e não acompanha o modo claro/escuro nem as cores do papel de parede. As barras do sistema usam ícones claros.

Preservados os fluxos, dados e os quatro decks completos da 0.15.2, com referências PT/EN e efeitos já implementados. **276 testes unitários aprovados**, compilação aprovada e lint sem erros (14 avisos anteriores). APK de entrega: `artifacts/releases/solo-trainer-0.16.0-debug.apk`. Apenas geração do APK; aparência ainda não conferida no aparelho. Resultados e limites da validação em `PROGRESSO.md`.

## Entrega anterior — 0.15.2 · Biblioteca completa no APK

Toda compilação deve distribuir todos os decks aprovados e seus efeitos implementados. Esta versão inclui **Mega Lucario, Dragapult, Dialga e Mewtwo da Equipe Rocket**, com 60 cartas cada e 98 referências distintas PT/EN. Uma instalação nova já recebe as quatro listas e pode preparar partidas sem baixar cartas. As correções de rolagem, idioma e condução da 0.15.1 foram mantidas.

A instalação da biblioteca é aditiva: preserva partidas, referências existentes, edições e exclusões registradas, evitando duplicar listas idênticas já salvas. O manifesto `app/src/main/assets/presets/deck-library.json` reúne os decks distribuídos. As tarefas de compilação conferem listas/referências e executam os testes unitários, incluindo cobertura offline dos efeitos. Para novos decks, ampliar o pacote e os testes; mecânicas desconhecidas continuam bloqueadas até serem implementadas.

**276 testes unitários aprovados**, compilação aprovada e lint sem erros (14 avisos anteriores). APK: **`artifacts/releases/solo-trainer-0.15.2-debug.apk`**. Nesta entrega, somente geração do APK, conforme solicitado; sem instalação ou testes no aparelho conectado. A orientação permanente também está registrada em `AGENTS.md`.

## Entrega anterior — 0.15.1 · Rolagem e idioma da partida

Ao iniciar ou abrir uma partida, a mesa começa no topo, sem herdar rolagem ou foco da preparação. Nomes de cartas, ataques e habilidades nas opções, confirmações, instruções, justificativas e histórico acompanham o idioma das cartas. As traduções vêm das referências já baixadas, incluindo caches antigos; mudar o idioma não altera a jogada escolhida nem o estado salvo. Também corrigida a condução das escolhas pendentes de ataques antes do Checape, incluindo Mewtwo e Mimikyu.

**0.15.1 instalada no S23 Ultra:** 268 testes unitários e 39 testes de interface aprovados na rodada final completa; build aprovado e lint sem erros (14 avisos anteriores). Três decks anteriores, uma partida, 77 referências e preferências preservados integralmente; acrescentados somente o preset Mewtwo e suas referências. APK: `artifacts/releases/solo-trainer-0.15.1-debug.apk`. Auxiliares Python executados com `python` do Windows (3.13), conforme preferência do usuário; não dependem do Python do QGIS.

## Entrega anterior — 0.15.0 · Mewtwo da Equipe Rocket

Deck enviado incluído na biblioteca: **60 cartas, 24 impressões, com efeitos nativos e referências PT/EN incluídas para uso sem internet**. Implementadas Energia Especial de duas unidades, habilidades de evolução, proteção do Articuno, cópia por Mimikyu, Apoiadores da Equipe Rocket, Fábrica e movimentação de Energias. A inclusão inicial preserva decks e referências existentes e respeita futuras edições/exclusão do preset. Condução automática do BOT mantida. [Uso, efeitos, fontes e limitações](docs/DECK_ROCKET_MEWTWO.md).

**256 testes unitários aprovados**, build aprovado e lint sem erros (14 avisos anteriores). APK de entrega: `artifacts/releases/solo-trainer-0.15.0-debug.apk`. Testes Android compilados, ainda não executados nesta versão: o S23 não foi detectado por USB, portanto a 0.15.0 ainda não está instalada no celular. Efeitos desconhecidos de outras cartas permanecem bloqueados.

## Entrega anterior — 0.14.0 · Condução automática do BOT

O BOT Kotlin prepara a próxima jogada automaticamente após cada movimento físico confirmado. Baralho, mão, compras e Prêmios continuam virtuais; o painel de instruções fica no topo da mesa. Inclui pausa/retomada, justificativa e pausa ao cancelar/desfazer. Novas preparações oferecem a opção ativada; partidas virtuais anteriores permitem ativá-la na mesa. Seu turno e moedas físicas continuam sendo informados. [Como usar e limites](docs/CONDUCAO_AUTOMATICA.md).

**0.14.0 instalada no S23:** 219 testes unitários e 32 cenários instrumentados distintos aprovados entre as rodadas, incluindo os quatro testes novos de condução. Build/lint aprovados, sem erros. Um teste do editor físico antigo teve timeout intermitente e passou na repetição isolada; detalhes no progresso. Decks, cache e preferências preservados. O motor continua sendo a autoridade e cartas desconhecidas permanecem pendentes.

## Entrega anterior — 0.13.0 · Efeitos do deck Dialga

Implementadas as mecânicas pendentes da lista Dialga salva no aplicativo, sem trocar suas cartas: **60/60 cópias, 34 impressões distintas**, utilizando 27 definições revisadas novas e os efeitos já reconhecidos pelo motor. Inclui reduções/proteções de dano, recuo gratuito, restrições temporárias, ataques variáveis, descartes opcionais e consultas limitadas ao topo. [Cobertura, referências e limites](docs/DECK_DIALGA.md).

**0.13.0 instalada no S23 Ultra:** 213 testes unitários e 28 instrumentados aprovados, build aprovado e lint sem erros. Seleção/início de partida Dialga, decisão Waitress, persistência e desfazer verificados. Três decks, 77 referências PT/EN e preferências preservados. Novos decks continuam sujeitos às regras implementadas; nenhuma IA remota foi adicionada.

## Entrega anterior — 0.12.0 · Retorno ao motor Kotlin

Gemma encerrado por solicitação do usuário. O aplicativo volta ao motor de regras com BOT estratégico Kotlin, baralho virtual e três dificuldades. Importação/cache PT/EN, compilador de efeitos reconhecidos e gestão de partidas preservados. Cartas sem efeitos implementados continuam pendentes; ampliaremos as mecânicas por atualizações do APK.

Runtime, telas e dependência LiteRT-LM retirados do APK. Eventuais partidas experimentais permanecem arquivadas, sem conversão para o motor. Fontes do experimento guardadas em docs/archive. [Mudanças, limites e possibilidade futura com ChatGPT](docs/RETORNO_MOTOR_KOTLIN.md).

**0.12.0 instalada no S23 Ultra:** 197 testes unitários e 26 testes instrumentados aprovados, lint sem erros. Backup comparado: três decks, 77 referências PT/EN e preferências preservados, sem partidas temporárias restantes. Tela inicial e preparação conferidas. As seções abaixo são histórico das versões anteriores.

## Experimento encerrado — 0.11.1 · Gemma real testado, automação ainda não aprovada

O modelo importado executa localmente no S23: respondeu `PRONTO` em cerca de cinco segundos e escolheu corretamente `Beam` em uma pergunta focada sobre custo. **Os testes de preparação e turno pelo aplicativo falharam**, por resposta fora do contrato ou tempo esgotado. Não há aprovação de partidas autônomas. O modo anterior permanece disponível. [Resultados e limites do teste real](docs/TESTE_GEMMA_REAL.md).

Corrigidos tratamento de timeout, serialização dos textos e instruções por fase. Modelo e dados existentes são preservados. O teste de inferência simples não deve ser confundido com validação de jogadas.

Versão **0.11.1 instalada no S23**. Build/lint, 213 testes unitários e quatro testes de interface do contrato aprovados. Os três cenários com modelo real tiveram **um aprovado e dois reprovados**; não constituem aprovação da automação. Dados e arquivo do modelo conferidos após os testes.

## Histórico do experimento — 0.11.0

Novo fluxo **Nova partida Gemma** com duas opções: representar o adversário com um segundo deck físico ou acompanhar sua mesa no aplicativo. Usa textos baixados e não exige efeitos implementados no motor anterior. Inclui importação de modelo `.litertlm`, teste de inferência local, relato do turno humano, propostas com explicação, operações de cartas, sequência digital, histórico e desfazer.

Runtime LiteRT-LM Android 0.8.0 integrado; execução real depende da importação de um modelo compatível. Não há modelo simulado no aplicativo nem fallback silencioso. A validação posterior do Gemma 3 1B confirmou inferência, mas não aprovou a automação de partidas. **O modo anterior permanece até essa validação**, conforme solicitado. Decks e sessões antigas são preservados.

Instruções de download e arquitetura: [GEMMA_LOCAL.md](docs/GEMMA_LOCAL.md).

Build, lint e **211 testes unitários aprovados**. No S23: 25 testes de regressão e quatro testes do fluxo Gemma aprovados; estes usam provedor injetado de teste e não comprovam inferência real. **0.11.0 instalada**, dados conferidos por backup. App deixado em Configurações para importar o modelo.

## Entrega anterior — 0.10.0 · Compilador de efeitos e gestão de partidas

O texto reconhecido agora gera um **programa de efeitos tipado**, com etapas ordenadas, requisitos, custos, seletores e versão. O motor valida esse programa e suas escolhas antes de executar. A gramática permite novas composições sem cadastrar cada impressão e alcança habilidades simples por turno e efeitos adicionais de ataques. Textos parcialmente compreendidos continuam pendentes; não é um interpretador universal das regras.

**Finalizar partida** e **Excluir partida e histórico** estão disponíveis nas telas de partida e no histórico. Finalizar permite terminar sem resultado ou informar vitória, mantendo os registros. Excluir pede confirmação e remove somente aquela partida; decks e cartas baixadas permanecem salvos.

Veja a [arquitetura, operações suportadas e limites](docs/ARQUITETURA_COMPILADOR_EFEITOS.md). Resultados de compilação, testes e instalação constam no [progresso](PROGRESSO.md).

**0.10.0 instalada no S23:** 195 testes unitários e 25 instrumentados aprovados, lint sem erros. Três decks, uma partida, 77 referências bilíngues e preferências preservados. Nenhuma partida real foi excluída durante os testes.

## Entrega anterior — 0.9.0 · Reconhecimento automático nativo

Ao baixar as cartas de um deck, o aplicativo conserva os dados estruturados em inglês, reconhece regras inteiramente suportadas e habilita sua execução sem cadastrar cada impressão no código. O reconhecimento é refeito localmente ao carregar o cache; português continua disponível para consulta e não altera a lógica. Não há editor manual, modelo generativo ou serviço de IA.

O interpretador inicial cobre Energias Básicas reconhecidas, Pokémon sem habilidades/regras especiais com ataques de dano fixo, Treinadores com compras/buscas simples e reimpressões de 27 textos completos já revisados. Custos, primeiro turno, Apoiador, evolução, tipos, Prêmios e zonas virtuais continuam sujeitos ao motor. **Uma cláusula desconhecida bloqueia a carta inteira; não há suporte automático a qualquer deck.** O motivo aparece ao consultar a carta.

Para decks já baixados na versão anterior, use **Configurações → Atualizar cartas dos decks salvos** uma vez para obter os campos estruturados. Depois, as regras reconhecidas funcionam offline. Cartas dentro das famílias compreendidas deixam de exigir recompilação; mecânicas novas ainda exigem ampliar o interpretador. [Funcionamento, limites e testes](docs/RECONHECIMENTO_AUTOMATICO.md).

0.9.0 instalada no S23: **178 testes unitários e 22 instrumentados aprovados**, lint sem erros. Três decks e uma partida original preservados, com 77 referências PT/EN atualizadas. Dialga passou de 1/60 para 25/60 cartas executáveis, incluindo 24 reconhecidas automaticamente; continua pendente pelas demais cartas.

## Entrega anterior — 0.8.0 · BOT com baralho virtual

Novas partidas usam um baralho virtual do BOT: o aplicativo embaralha, compra sete cartas, resolve mulligans, escolhe Ativo/Banco e separa seis Prêmios. As 60 cartas físicas do BOT ficam organizadas para retirar somente as cartas indicadas nas jogadas públicas. O jogador mantém seu próprio deck físico e informa apenas informações públicas.

Compras, buscas, consultas ao topo, embaralhamentos, recuperação para o deck, trocas de mão e Prêmios do BOT agora usam zonas virtuais persistidas. A estratégia Kotlin e seus três níveis continuam escolhendo exclusivamente ações legais; **o decisor não recebe a ordem virtual, a semente nem identidades dos Prêmios**. Cada movimento público continua exigindo confirmação física. Decisões propostas são salvas para retomada, e desfazer restaura também a ordem do baralho.

O modo por tabela e os campos de mão inicial do BOT foram retirados da criação de novas partidas. Partidas antigas permanecem acessíveis no fluxo original; não há conversão que invente a ordem de um baralho físico existente. Nenhum deck ou registro do usuário foi removido.

**Cobertura atualizável:** o download salva referências PT/EN; efeitos executáveis chegam por atualizações do aplicativo, com catálogo validado, capacidades explícitas e testes de regressão. Importar outra lista continua permitido. Cartas sem implementação aparecem como pendências e bloqueiam novas partidas automatizadas. Não há suporte genérico a todos os decks. Veja [baralho virtual e ampliação do motor](docs/BOT_BARALHO_VIRTUAL.md).

Validação da 0.8.0: **instalada no S23 Ultra**, **165 testes unitários e 20 instrumentados aprovados**, lint com zero erros e 14 avisos. Backup antes/depois conferido: três decks, uma partida original e 77 referências PT/EN preservados. Corrigido o desfazer de uma decisão para restaurar também o histórico estratégico. Capturas da tela inicial e da preparação verificadas no aparelho.

## Entrega anterior — 0.7.0 · BOT estratégico Kotlin

O adversário do **motor validado** agora usa `BotDecisionProvider` e avaliação estratégica local: prepara Ativo/reserva, escolhe Energias úteis, considera nocautes/Prêmios, recursos e ameaças públicas, e explica a decisão com pontuação. Aprendiz avalia o imediato; Intermediário e Competitivo fazem busca curta e projeções condicionais de até um e dois turnos próprios, respectivamente. O cálculo usa apenas cartas conhecidas e para quando depende de compras, buscas ou outros dados físicos ainda não informados.

Sem Gemma, modelo generativo, backend, assinatura ou serviço externo para decidir. A geração das ações e a avaliação rodam fora da interface, com limite de trabalho. O BOT seleciona somente IDs da lista legal; o app verifica a ação e o estado novamente antes de confirmar. Estratégia por deck e histórico tipado são persistentes; texto livre e informações ocultas humanas não entram no decisor. [Contrato, funcionamento e limitações](docs/BOT_ESTRATEGICO_KOTLIN.md).

O desenvolvimento de **Regras e dados • mesa física** está pausado por solicitação do usuário, com código e registros preservados. A cobertura automática do motor continua nas 51 definições reais existentes; o novo decisor não implementa efeitos de cartas externas apenas por terem sido baixadas. Tablet e provedor generativo opcional seguem para etapas futuras.

**0.7.0 instalada no S23:** `connectedDebugAndroidTest testDebugUnitTest lintDebug assembleDebug` aprovados, **145 testes unitários e 18 instrumentados**, zero erros e 14 avisos de lint. Medição de 20 avaliações de um cenário no S23: mediana 6 ms, p95 11 ms, máximo 12 ms. Três decks, uma partida e 77 referências bilíngues foram preservados; backups antes/depois conferidos. Consulte o [progresso](PROGRESSO.md).

## Entrega anterior — 0.6.0 · BOT Offline por regras e dados

Adaptação dos itens 1 a 11 de **Pokémon TCG — Modo Solo de Treinamento**, no chat indicado pelo usuário. Em **Nova partida → Regras e dados • mesa física**, decks reais de 60 cartas identificadas podem iniciar treino sem exigir uma implementação específica de cada efeito. A lista Dialga importada no S23 é o caso de regressão; o funcionamento é genérico para referências disponíveis, não restrito a ela.

O BOT propõe movimentos usando sua mão informada, campo público, prioridades por dificuldade e D6 nos empates. O usuário confere os requisitos nas cartas, executa fisicamente e registra a resolução nos painéis. Ataques, custos e efeitos desconhecidos não são declarados como automaticamente validados. Propostas impossíveis podem ser descartadas com motivo; compras, resolução e Checape têm confirmação explícita. Atacante principal opcional, guia dos onze itens, histórico e sugestão de progressão estão disponíveis.

**Motor validado • cartas cobertas** preserva o funcionamento anterior para Mega Lucario/Dragapult e o catálogo selecionado. Decks, referências bilíngues, preferências e partidas antigas continuam no mesmo armazenamento. IA e tablet permanecem adiados.

Veja [como jogar e as limitações](docs/MODO_OFFLINE_REGRAS_DADOS.md) e o [progresso](PROGRESSO.md). **0.6.0 instalada no S23:** `connectedDebugAndroidTest testDebugUnitTest lintDebug assembleDebug` aprovados, **122 testes unitários e 15 instrumentados**, zero erros e 14 avisos de lint. Backup antes/depois confirmou os três decks com payloads idênticos, nenhuma sessão anterior e as 77 referências bilíngues preservadas. Nenhuma fixture temporária permaneceu no banco. A partida física completa ainda requer avaliação do usuário.

## Entrega anterior — 0.5.0 · efeitos Mega Lucario/Dragapult · prioridade S23 Ultra

O desenvolvimento prioriza o **S23 Ultra**. As duas listas exatas de Mega Lucario e Dragapult fornecidas pelo usuário agora têm definições de regras implementadas e passam pela validação que habilita a seleção para jogar. Custos, buscas, alvos, moedas e compras são resolvidos por etapas com movimentos físicos confirmados. A criação de decks fictícios foi removida da interface; os registros antigos continuam preservados. Tablet e IA seguem adiados.

Cobertura atual: as **44 impressões das listas do usuário**, além do conjunto inicial, totalizando 51 definições reais após deduplicar as impressões compartilhadas. [Efeitos, limites e testes](docs/EFEITOS_DECKS_USUARIO.md). O [catálogo online/offline](docs/CATALOGO_OFFLINE.md) continua separado: baixar outra carta não habilita automaticamente seus efeitos.

**APK 0.5.0 instalado e validado no S23:** `app/build/outputs/apk/debug/app-debug.apk`. Os dez testes instrumentados passaram no SM-S918B/Android 16 após a reconexão, incluindo seleção dos decks reais e os novos fluxos de efeitos. Os dois decks anteriores e o cache bilíngue foram preservados.

### Consultar suas listas

1. Em **Meus decks**, cole a lista e informe um nome. **Conferir importação** consulta os dados locais, sem rede.
2. Toque **Consultar cartas online e salvar offline** com conexão. O app baixa as identidades distintas nas duas línguas, sem enviar a lista inteira ou estados de partida. Ao salvar o deck, seus identificadores e nomes originais permanecem intactos.
3. Abra **Ver cartas e efeitos** no deck salvo e toque numa carta para ler os textos. Os dados baixados sobrevivem ao fechamento do app e ficam disponíveis offline. Dados ausentes exigem conexão; o app não os inventa.
4. Em **Configurações → Idioma das cartas**, escolha **Português** ou **English**. Português ausente na fonte usa inglês com aviso no detalhe. Nomes baixados também são usados na preparação e nos painéis da mesa; instruções/auditoria do motor mantêm os textos do catálogo implementado.
5. **Atualizar cartas dos decks salvos** faz uma atualização explícita, inclusive de traduções. Falhas de rede preservam o cache existente. Não há download de todas as cartas do jogo nem atualização em segundo plano.

As listas de [Mega Lucario](docs/examples/mega-lucario-usuario.txt) e [Dragapult](docs/examples/dragapult-usuario.txt) agora podem ser selecionadas para treino livre de 60 cartas. Isso não certifica formato/rotação ou todas as possíveis variantes desses arquétipos; outras impressões continuam exigindo suporte próprio.

### Recursos implementados

- Kotlin, Compose, Material 3 e navegação local entre início, decks, preparação, mesa, histórico, configurações e sobre.
- Criar, editar, excluir e importar decks locais com Room; nomes originais e números como `002` e `097` permanecem textuais. Linhas inválidas e conflitos de identificador são informados. Decks incompletos podem ser salvos para edição, mas não iniciam partidas.
- Contagem por categoria conhecida ou não resolvida. Limites não são deduzidos do texto ou de tradução de nomes.
- Resolução por coleção/número contra catálogo revisado e regras automaticamente reconhecidas, preservando número e nome originais. Nomes PT/EN vêm das referências; nomes desconhecidos não são traduzidos automaticamente. Variantes textuais `63`/`063` compartilham identidade sem alterar o identificador importado.
- Criação de decks fictícios removida da interface. O motor legado permanece apenas para compatibilidade com registros e testes anteriores; a preparação oferece decks reais.
- Seleção de dois decks, dificuldade e jogador inicial; checklist físico/virtual, compensações por mulligan e campo público humano. Mão, Ativo e Banco iniciais do BOT são preparados pelo aplicativo.
- Painel de ambos os lados: Ativo, Banco, dano, Energias, condições, Prêmios, contagem conhecida do deck, tamanho do descarte e Zona Perdida.
- Compras físicas humanas informadas e compras virtuais do BOT, Básicos no Banco, uma Energia manual por turno com tipo explícito, evolução, recuo com escolha de pagamento, ataques selecionados e dano no atacante. Nocautes simultâneos descartam a pilha de evolução e resolvem os Prêmios de ambos antes das promoções/vitória.
- Potion cura até 30 de dano de alvo próprio ferido; Switch troca o Ativo sem gastar recuo normal; Nemona respeita Apoiador/primeiro turno e compra até três cartas disponíveis, virtualmente para o BOT e com registro físico para o jogador. Esgotar o deck por efeito não é derrota por compra inicial.
- Condições especiais informadas com motivo/auditoria; Adormecido e Paralisado restringem ataque/recuo, Confusão exige moeda física informada, e o Checape resolve Envenenado, Queimado, Adormecido e Paralisado. Moedas não são escolhidas pelo BOT e uma proposta cancelada exige nova informação.
- BOT Offline com três prioridades de dificuldade, escolha entre ações legais enumeradas e desempates D6 auditados. A proposta exige confirmação após o movimento físico. Semente disponível no domínio para testes reprodutíveis.
- Mão do jogador desconhecida: suas cartas são informadas somente ao serem jogadas publicamente. Cartas compradas e Prêmios do jogador permanecem privados. O sistema administra compras/Prêmios virtuais do BOT e mantém sua ordem inacessível ao decisor.
- Histórico com horário, turno e origem; estados, decks usados e até 30 estados para desfazer são salvos no Room. O desfazer mantém a trilha de auditoria e exige reverter também as cartas físicas.
- Correção assistida do painel do jogador com motivo obrigatório, encerramento assistido, D6 avulso e registro de efeito não suportado. Efeitos pendentes bloqueiam decisões até o usuário registrar a reconciliação física.
- Preferências em DataStore, incluindo idioma de cartas. Modo IA indisponível; a rede serve apenas às consultas públicas de catálogo solicitadas pelo usuário.
- Painéis lado a lado em largura a partir de 700 dp, tema claro/escuro, rolagem, áreas seguras e controles de toque. Validação inicial realizada no S23 Ultra em retrato/paisagem; tablet e acessibilidade completa ainda pendentes.

## Treinar no S23

Novas partidas usam o **BOT com baralho virtual**, com listas integralmente cobertas pelo motor revisado ou pelo reconhecimento automático. O botão **Preencher exemplo real de treino (60)** carrega uma lista auxiliar; o [exemplo em texto](docs/examples/treino-real-60.txt) não é lista competitiva ou sugestão de compra. A mesma lista pode representar dois decks físicos distintos. A 0.9.0 está instalada e passou nos 22 testes instrumentados no S23.

Para jogar:

1. Em **Meus decks**, importe e salve as listas reais. Os decks existentes são resolvidos novamente pelo catálogo de regras ao abrir a versão nova; não é necessário apagá-los e recriá-los.
2. Em **Nova partida**, selecione decks, dificuldade e jogador inicial. Prepare seu próprio deck físico e organize o inventário de 60 cartas do BOT. Toque em **Preparar baralho virtual do BOT**, coloque os Pokémon iniciais indicados na mesa, informe seu campo público/compensações e confirme o checklist.
3. Na mesa, registre suas compras físicas sem informar identidades. Compras e Prêmios do BOT são virtuais e automáticos; não separe uma pilha física embaralhada para ele.
4. Solicite a decisão BOT, execute fisicamente o movimento público indicado e confirme. Retire cartas do organizador quando entrarem em campo/descarte; devolva ao organizador cartas que retornarem à mão ou ao deck virtual.
5. Registre moedas físicas quando solicitadas. Efeitos não suportados usam registro assistido e bloqueio até reconciliação; nenhum efeito ausente recebe funcionamento inventado. Decks com pendências não iniciam a nova automação.
6. Feche e reabra o app; use **Continuar partida** para a partida não encerrada mais recente ou **Histórico** para escolher outra. Partidas guardam os decks usados, mesmo se os cadastros forem excluídos posteriormente.

Nas novas partidas, buscas e habilidades que olham o topo usam somente as cartas efetivamente na zona virtual correspondente. Partidas antigas mantêm o registro físico de compras/buscas/topo e não recebem ordem virtual inventada. Partidas reais anteriores à 0.5.0 pedem apenas a contagem pública da mão humana ao retomar.

## Ambiente configurado neste workspace

| Ferramenta | Versão/caminho |
| --- | --- |
| JDK | Temurin 17.0.20.1+1 — `%USERPROFILE%\AndroidDev\jdk-17` |
| Android SDK | `%USERPROFILE%\AndroidDev` |
| Gradle Wrapper | 8.11.1 |
| Android Gradle Plugin | 8.9.2 |
| Kotlin, plugins Compose/Serialization/KAPT | 2.1.20 |
| Compose BOM estável | 2025.03.00 |
| Activity Compose | 1.10.1 |
| Lifecycle | 2.9.2 |
| Room | 2.7.2 |
| DataStore Preferences | 1.1.7 |
| kotlinx.serialization JSON | 1.8.0 |
| JUnit | 4.13.2 |
| AndroidX Test runner / ext:junit | 1.6.2 / 1.2.1 |
| compileSdk / targetSdk / minSdk | 35 / 35 / 26 |
| Build Tools | 35.0.0 |

O Wrapper é oficial e não requer uma instalação global do Gradle. O checksum do ZIP foi corrigido e comparado com a [publicação oficial](https://services.gradle.org/distributions/gradle-8.11.1-bin.zip.sha256):

```text
ZIP: f397b287023acdba1e9f6fc5ea72d22dd63669d59ed4a289a29b1a76eee151c6
JAR: 2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046
```

`local.properties` aponta para o SDK desta máquina e é ignorado no Git. `.vscode/settings.json` configura os próximos terminais do VS Code. O script `scripts/gradle.ps1` também encontra o JDK/SDK em `AndroidDev`, define caches do Gradle e diretório Android dentro do workspace e chama o Wrapper, preservando seu código de saída. Não altera variáveis permanentes do Windows.

### Build e testes no PowerShell

Na raiz do projeto, mesmo em um terminal antigo que ainda não herdou as variáveis:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/check_environment.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/gradle.ps1 --version
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/gradle.ps1 assembleDebug testDebugUnitTest lintDebug
# Com o S23 conectado, desbloqueado e autorizado no ADB:
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/gradle.ps1 connectedDebugAndroidTest
```

Ou configure o terminal e use diretamente os comandos solicitados no arquivo mestre:

```powershell
$env:JAVA_HOME = Join-Path $env:USERPROFILE 'AndroidDev\jdk-17'
$env:ANDROID_HOME = Join-Path $env:USERPROFILE 'AndroidDev'
$env:ANDROID_USER_HOME = Join-Path (Get-Location) '.android'
$env:GRADLE_USER_HOME = Join-Path (Get-Location) '.gradle-user-home'
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
```

O primeiro build requer internet para ferramentas/dependências. O aplicativo usa `INTERNET` para o catálogo HTTPS; o cache e o treino suportado funcionam offline. No VS Code, `Ctrl+Shift+B` executa a tarefa de build.

- APK de depuração: `app/build/outputs/apk/debug/app-debug.apk`.
- Relatório JUnit: `app/build/reports/tests/testDebugUnitTest/index.html`.
- Relatório lint: `app/build/reports/lint-results-debug.html`.
- Relatório instrumentado: `app/build/reports/androidTests/connected/debug/index.html`.

### Instalação por ADB

Habilite a depuração USB no aparelho, conecte-o e autorize o computador:

```powershell
& "$env:USERPROFILE\AndroidDev\platform-tools\adb.exe" devices
& "$env:USERPROFILE\AndroidDev\platform-tools\adb.exe" install -r .\app\build\outputs\apk\debug\app-debug.apk
& "$env:USERPROFILE\AndroidDev\platform-tools\adb.exe" shell am start -n br.com.solotrainer/.MainActivity
```

Com múltiplos aparelhos, acrescente `-s SERIAL` antes do comando ADB. O APK usa assinatura de depuração; nenhum release foi publicado.

### Recriar as ferramentas em outra máquina

Instale um [JDK Temurin 17 para Windows](https://adoptium.net/temurin/releases/?version=17) e baixe as [Android Command Line Tools oficiais](https://developer.android.com/studio#command-tools). Organize `cmdline-tools/latest/bin/sdkmanager.bat` dentro do SDK. Com `JAVA_HOME` e `ANDROID_HOME` definidos, leia e aceite interativamente as licenças, se concordar, e instale:

```powershell
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat" --sdk_root="$env:ANDROID_HOME" --licenses
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat" --sdk_root="$env:ANDROID_HOME" 'platform-tools' 'platforms;android-35' 'build-tools;35.0.0'
```

Ajuste `local.properties` para o SDK local usando barras normais, por exemplo `sdk.dir=C:/Android/Sdk`. Android Studio não é necessário como editor.

## Validação anterior — 0.5.0

- JDK, SDK 35, Build Tools, licenças e Gradle 8.11.1 encontrados; diagnóstico de ambiente aprovado.
- `scripts/gradle.ps1 assembleDebug testDebugUnitTest lintDebug`: **BUILD SUCCESSFUL**, inclusive após as correções encontradas no teste por USB.
- **103 testes unitários aprovados**, sendo 42 novos cenários das listas do usuário: início de partida, ACE SPEC, custos e buscas, habilidades, ferramentas, efeitos de ataques, devolução, Prêmios, contagem pública, snapshots e opções físicas de busca.
- Lint: **zero erros, 14 avisos**. Onze apontam versões mais novas de dependências, incluindo as de instrumentação; os demais tratam de KAPT/KSP, qualificador de SDK e ícone monocromático opcional. As versões fixadas foram mantidas após build/testes bem-sucedidos; a migração de ferramentas será uma alteração separada.
- APK de depuração assinado. A versão 0.4.0 adiciona somente `INTERNET` às permissões anteriores, sem câmera; tráfego HTTP sem TLS desabilitado.
- S23 Ultra SM-S918B, Android 16, conectado por USB: instalação/atualização, navegação, importação com `002`, persistência de decks/preferências, preparação, compra BOT informada, proposta/confirmação/desfazer, D6, histórico e retomada após encerrar o processo exercitados na interface. Nenhum marcador de crash do app no buffer consultado.
- Corrigidos no aparelho: linha inteira das opções/checklist acionável, rolagem até o formulário ao editar deck e abertura das telas no início da rolagem. APK corrigido instalado preservando os dados.
- [Relatório do teste no S23 Ultra](docs/TESTE_S23_ULTRA.md). Capturas locais e metadados estão em `artifacts/device/`, ignorados no Git. O auxiliar `scripts/device_ui.ps1` restringe os toques a telas visíveis do pacote do app.
- **0.5.0: dez testes instrumentados aprovados no S23**, sem falhas ou erros. Incluem os sete cenários anteriores e três novos: seleção dos dois decks sem criação fictícia, contadores após recriação da Activity e cartas do topo antes da escolha BOT. `connectedDebugAndroidTest`: BUILD SUCCESSFUL. Backup antes/depois confirmou os dois decks existentes com payloads exatamente iguais, nenhuma sessão anterior e 44 referências bilíngues preservadas. Nenhuma fixture temporária ficou no banco.
- Catálogo das listas Mega Lucario/Dragapult: **44/44 identidades distintas baixadas em português e inglês**, sem conflitos de nomes. Backup anterior e comparação após os testes confirmaram que os dois decks existentes foram preservados exatamente na migração; o aparelho não tinha sessões anteriores. `scripts/verify_app_backup.py` permite repetir a comparação local sem restaurar/apagar dados.
- Incidente na validação: o runner Gradle inicialmente desinstalou o app ao terminar e os dados locais anteriores foram removidos. A versão 0.3.0 foi reinstalada. `android.injected.androidTest.leaveApksInstalledAfterRun=true` agora está fixado em `gradle.properties`; a suíte passou novamente e manteve o aplicativo instalado. Um exemplo de 60 cartas foi salvo pela interface antes de nova execução e permaneceu disponível após os quatro testes e reinício do processo. A limpeza dos cenários não usa exclusão geral do banco.
- Sem emulador instalado neste SDK. Testes no Tab FE ficam adiados; TalkBack, tema claro, fontes alternativas e partidas completas com cartas físicas ainda não constituem cobertura integral.

## Arquitetura e arquivos principais

```text
app/src/main/java/br/com/solotrainer/
  MainActivity.kt                 entrada e injeção simples
  ui/TrainerViewModel.kt          StateFlow, eventos, gravação e revalidação de propostas
  ui/SoloTrainerApp.kt            início, decks, preparação, histórico e preferências
  ui/MatchScreen.kt               painel adaptável e confirmação de movimentos físicos
  ui/Theme.kt                     tema Material 3
  data/PreferencesRepository.kt   DataStore
  data/TrainerDatabase.kt         Room, DAOs, decks e snapshots de partidas
  domain/Models.kt                estado canônico, ações, resultados e visão filtrada
  domain/DeckImporter.kt          leitura textual e validação estrutural
  domain/DemoCatalog.kt           catálogo sintético e decks fictícios
  domain/CardCatalog.kt           identidades reais e referências verificadas
  domain/ExpandedCatalog.kt       definições explícitas das 44 impressões das listas
  domain/DeckEffects.kt           custos, buscas, habilidades e continuações persistentes
  domain/EffectDescriptions.kt    instruções físicas por efeito
  domain/SelectedRulesEngine.kt   transições do catálogo real selecionado
  domain/RulesSupport.kt          custos, dano, resoluções e projeção de ator
  domain/TrainingSession.kt       preparação, snapshots e desfazer auditado
  domain/TrainingRulesEngine.kt   transições determinísticas limitadas
  domain/OfflinePolicy.kt         política anterior e desempates D6 compatíveis
  domain/BotDecisionProvider.kt   contrato, estratégia, orçamento e histórico tipado
  domain/KotlinStrategicBot.kt    avaliação estratégica local e projeções limitadas
app/schemas/                     schemas Room v1/v2 e migração explícita 1→2
app/src/test/                    importador, regras sintéticas, informação e snapshots
app/src/androidTest/             cenários Compose + Room no S23
scripts/                         diagnóstico e execução do Wrapper
.vscode/                         tarefas e variáveis do terminal
```

Fluxo unidirecional: Compose emite eventos, ViewModel valida e grava antes de publicar o novo estado, repositório persiste em Room; preferências passam por DataStore. Operações de alteração são serializadas pelo ViewModel. `CardCatalogRepository` coordena cache e resolução; `TcgdexRemote` usa HTTPS GET com limites de tamanho/tempo e sem chaves. Não há cliente IA ou Hilt.

Room guarda tabelas separadas de decks, partidas e cache de catálogo. A migração 1→2 cria apenas a tabela do cache e preserva as anteriores. O payload de partida mantém snapshot, histórico e pilha limitada de desfazer atomicamente. Schemas exportados; nenhuma recriação destrutiva. Texto do editor, checklist ainda não confirmado e proposta BOT sobrevivem à rotação no ViewModel, mas precisam ser refeitos após morte do processo; partidas confirmadas e catálogo baixado já estão persistidos.

`BotViewProjector` permite painéis públicos, turno/ator de resolução, cobertura, mão própria do BOT e os modificadores públicos implementados (Estádio, bônus do turno, habilidades usadas e momento dos nocautes). Histórico livre, observações, justificativas de correção e listas completas dos decks não integram a projeção. O novo histórico estratégico contém somente campos tipados das ações confirmadas do próprio BOT. O motor enumera ações; o provedor escolhe; a confirmação verifica novamente a ação e o estado da proposta. Jogadas de cartas da mão humana não são entradas do BOT.

## Limites do modo anterior e segurança

As regras do motor descritas abaixo se aplicam ao modo anterior. No modo Gemma, os efeitos são interpretados pelo modelo e as operações são verificadas quanto à estrutura, referências e inventário; isso não certifica a legalidade da interpretação. Consulte [os limites do modo Gemma](docs/GEMMA_LOCAL.md).

O motor legado de demonstração é preservado para retomar as partidas 0.2.0. Partidas reais usam `selected-real-v1`; metadados e efeitos vêm do catálogo local, nunca do texto livre importado. Valores de Prêmio são explícitos por definição. O primeiro turno global não permite atacar nem jogar Apoiador; evolução bloqueia o primeiro turno de cada jogador e o turno de entrada/última evolução. A posse de cartas do jogador continua sendo declaração física.

Habilidades, Estádio e Ferramentas **das duas listas fornecidas** têm efeitos explícitos; cartas externas, Energias especiais e outros modificadores continuam bloqueados. Empates por vitórias simultâneas pedem um jogo de desempate separado, sem criá-lo automaticamente. A correção assistida não edita todas as zonas nem cria Energias tipadas a partir de contagens; use desfazer para registros incorretos. A contagem pública da mão humana é mantida sem armazenar suas identidades. Buscas e moedas são declarações físicas verificadas apenas quanto às restrições representadas no motor.

Uma lista de 60 cartas não é automaticamente legal em torneio. O validador confere o catálogo, limites por identidade, exceção de Energias básicas e presença de Básico para treino livre; **não verifica rotação, banimentos ou formato competitivo**. Nomes fora dos aliases conhecidos exigem correção explícita. Decks fictícios seguem verificação própria; nenhum conjunto admite bypass de quantidade ou legalidade por dificuldade.

Referência principal confirmada em 15/10/2026: livro oficial PT-BR **ME05, última atualização julho/2026**, indicado pela [página oficial de como jogar](https://tcg.pokemon.com/en-us/how-to-play/) e [disponível no CDN vinculado por ela](https://d1i787aglh9bmb.cloudfront.net/assets/img/global/tcg-rulebook/ME05_Web_Rulebook_pt-br.pdf). A edição antiga ME02 de novembro/2025 não rege os novos cenários. [Fontes, hash e cobertura por carta](docs/MARCO_2_REGRAS.md).

Sem chave secreta, telemetria ou câmera. Apenas coleção/número e idioma das consultas públicas vão à TCGdex por HTTPS, junto aos metadados normais da conexão; listas completas, mãos, partidas e justificativas não são enviadas. Links de fonte/Limitless abrem no navegador por ação explícita. Backup automático Android desativado. Banco/cache/preferências ficam no armazenamento privado do aplicativo. O BOT Kotlin não exige backend; um futuro provedor remoto opcional deverá proteger suas chaves no servidor.

Referências das ferramentas: [AGP/Gradle/JDK](https://developer.android.com/build/releases/agp-8-9-0-release-notes), [Kotlin](https://kotlinlang.org/docs/releases.html), [Compose BOM](https://developer.android.com/develop/ui/compose/bom), [Room 2.7.2 e KAPT](https://developer.android.com/jetpack/androidx/releases/room), [Serialization 1.8.0](https://github.com/Kotlin/kotlinx.serialization/releases/tag/v1.8.0).

## Próximos marcos

1. Acompanhar partidas físicas completas dos três novos decks e do BOT Virtual; registrar interações ainda não cobertas pelos cenários automatizados.
2. Validar transferência por compartilhamento entre dois aparelhos físicos e navegação completa com TalkBack.
3. Ampliar handlers Kotlin somente com referências verificadas e testes de regras, BOT, persistência e conservação; preservar partidas e conhecimento existentes.
4. Repetir a inspeção física no S23 quando disponível. Gemma permanece encerrado; o motor Kotlin offline é a implementação vigente.
## Hist?rico t?cnico de desenvolvimento

Os registros abaixo s?o hist?ricos. Evid?ncias em artifacts/ s?o locais; n?o representam downloads do reposit?rio.

# Pokémon TCG Solo Trainer

## Android 0.20.29 / código 60 e Windows 0.2.19 — decks e adversário surpresa (27/11/2026)

Incluídos **Hydrapple**, **Zoroark ex do N — LAIC2026** e **Greninja ex**, com efeitos no motor único `:shared` e referências/imagens PT no pacote offline. Lucario Hariyama foi retirado da seleção, mantendo arquivo anterior, handlers, registros e partidas salvas. A biblioteca distribuída contém **19 decks de 60 cartas e 253 referências/imagens**. A lista LAIC2026 permanece distinta da lista anterior de Zoroark.

**Aleatório**, no seletor Deck do BOT, sorteia e prepara um deck compatível no BOT Virtual sem mostrar nome, lista ou campo inicial na preparação. Ao iniciar, a mesa aparece; o nome permanece “Adversário surpresa”. Retomada e desfazer mantêm o deck sorteado. Não se aplica ao Solo Guiado, que usa dois decks físicos conhecidos.

**Três casos selecionados aprovados**, zero falhas: dois de regras compartilhadas e um de integração/persistência Windows. Verificações offline confirmaram todos os 19 decks sem pendências; compilação final aprovada em 6 min 13 s. APK com assinatura anterior, instalador e ZIP completo com Piper/Faber publicados. Room 3 e SQLite Desktop 2 preservados; nenhum banco real foi usado nos testes e nenhum dispositivo recebeu instalação. Pesos estratégicos, áudio e melhorias de layout anteriores preservados. O motor não é universal; cartas fora da cobertura continuam pendentes. Não foi executada a suíte completa nem homologação física nesta entrega.

Arquivos: `artifacts/releases/solo-trainer-0.20.29.apk`, `artifacts/releases/desktop-0.2.19/solo-trainer-desktop-0.2.19-installer.exe` e `artifacts/releases/desktop-0.2.19/solo-trainer-desktop-0.2.19-windows.zip`. Relatório: [DECKS_ALEATORIO_02029.md](docs/DECKS_ALEATORIO_02029.md). Preservação, testes e hashes: `artifacts/validation/new-decks-random/release.json`. Os blocos abaixo são históricos.

## Android 0.20.28 / código 59 — carta ampliada com dados à direita

Popup do Pokémon: carta grande na coluna esquerda e somente nome, dano, Energias ligadas, Ferramenta em miniatura e estado na direita. Miniatura amplia a Ferramenta ao tocar. Sem recuo, evolução, posição, referências ou descrição de Ferramenta. Fechar fixo, dados roláveis e imagem com toda a altura útil. Demais melhorias0.20.27 preservadas; Windows0.2.18 intacto. Três testes aprovados, build5min03s e APK completo artifacts/releases/solo-trainer-0.20.28.apk. Mesma assinatura,17 decks e255 assets/áudio preservados. Sem instalação/homologação física. Ver docs/ANDROID_02028_POPUP_LATERAL.md e artifacts/validation/android-popup-side-release.json. Registros anteriores são históricos.



## Android 0.20.27 / código 58 — narração com foco de áudio externo

Inclui as melhorias de mesa/popup/layout/filtros da0.20.26 e solicita foco temporário MAY_DUCK durante o TTS para baixar música de outros apps que respeitem o foco Android. Libera no fim da fila, Ciente/saída/desligar/cancelamento/erro e interrompe leitura ao perder foco. Não altera volume global/STREAM_MUSIC ou a voz padrão. Windows0.2.18, shared, corpus e bancos intactos. Três testes combinados aprovados, zero falhas; build3min29s. APK completo artifacts/releases/solo-trainer-0.20.27.apk, mesma assinatura, 17 decks e255 assets/áudio preservados. Sem instalação ou teste com app de música real. Ver docs/ANDROID_02027_FOCO_AUDIO.md e artifacts/validation/android-external-ducking-release.json. Registros anteriores são históricos.



## Android 0.20.26 / código 57 — anexos, estados e mesa adaptável

Celular e tablet mostram Ferramenta, condições e restrições de cada Pokémon na mesa. A ampliação recebe a instância em jogo e lista Energias por carta, Ferramenta, condições, restrições/proteções e evolução. Barra medida fora da mesa, limite de altura e viewport recortado; controles/fonte/padding compactos e cartas/posições dimensionados pela área útil e fonte do sistema. Treinador subdividido à direita em Item, Apoiador, Estádios e Ferramentas, preservando execução direta. Somente Android; Windows 0.2.18, shared, bancos, corpus e voz preservados. Três testes aprovados; APK completo compilado em 2min16s: artifacts/releases/solo-trainer-0.20.26.apk. Mesma assinatura e 17 decks, 255 assets/áudio preservados. Sem instalação ou testes físicos. Ver docs/ANDROID_02026_MESA_STATUS.md e artifacts/validation/android-pokemon-status-release.json. Registros anteriores são históricos.



## Android 0.20.25 / código 56 — ações da mesa no primeiro toque

O painel Minha jogada executa o botão de ação sem a janela intermediária Confirmar jogada. Detalhes é consulta opcional, sem executar. Alvos e continuações legais, distribuição agrupada, Ciente, validações do motor e Desfazer preservados. Somente interface Android; Windows 0.2.18, shared, cartas, banco e voz intactos. Três testes Robolectric/Compose aprovados e APK completo compilado em 4min59s: artifacts/releases/solo-trainer-0.20.25.apk, mesma assinatura da 0.20.24. Os 17 decks e 255 entradas de assets/áudio preservados. Nenhuma instalação ou teste em aparelho nesta entrega. Relatório docs/ANDROID_02025_ACOES_DIRETAS.md e manifesto artifacts/validation/android-direct-actions-release.json. Blocos anteriores são históricos.



## Windows 0.2.18 — Banco com posições fixas

Posições visuais por instância, persistidas separadamente no Windows. Promoção deixa vaga; trocas usam a vaga exata do promovido; novos Pokémon ocupam a primeira vaga livre. Mesa, ações, marcadores e relato usam as mesmas posições. Desfazer restaura o mapa e a atualização é atômica com a partida. Android, motor compartilhado, BOT, corpus e Piper preservados. Três testes direcionados aprovados; compilação final em 5min31s. Instalador e portátil completos em artifacts/releases/desktop-0.2.18/. Android 0.20.24/55 e pacotes anteriores preservados por SHA-256. Ver docs/WINDOWS_0218_BANCO_FIXO.md e artifacts/validation/windows-fixed-bench-release.json. Sem instalação ou homologação visual manual. Registros anteriores são históricos.



## Windows 0.2.17 — distribuição com confirmação única

Lista de Pokémon com nome/posição e controles −/+ para ajustar marcadores, sem executar ações durante a escolha. Um único botão Confirmar distribuição aplica o conjunto em gravação atômica e com um único desfazer; Limpar distribuição zera somente o rascunho. Distribuição comum exige todo o saldo; Munkidori preserva as quantidades legais e um único alvo. Conclusão sem marcadores somente quando finish for permitido pelo motor.

Três testes selecionados aprovados, zero falhas/erros/ignorados. Build final concluído em 6min58s. Android 0.20.24/55, motor, BOT, corpus, bancos e Piper inalterados; APK e releases anteriores conferidos por SHA-256. Instalador e portátil completos em artifacts/releases/desktop-0.2.17/. Manifesto artifacts/validation/windows-counter-distribution-release.json e relatório docs/WINDOWS_0217_DISTRIBUICAO.md. Sem instalação ou homologação visual manual. Blocos anteriores são históricos.


## Windows0.2.16 — Energias especiais e marcadores — concluído em15/11/2026

**Somente Windows.** Energias especiais têm ícones distintos: R vermelho para Equipe Rocket e estrela roxa para outras especiais, com identificação ao passar o mouse e detalhes ao clicar. Básicas continuam por tipo; metadados desconhecidos não são inventados. Quantidades são cartas anexadas, sem confundir com unidades fornecidas.

Ações de marcadores mostram quantidade e equivalência em dano, com +/− por alvo. Munkidori reúne as escolhas legais1/2/3 em um seletor por Pokémon. Distribuição comum permite aplicar uma parte do saldo a cada alvo em lote atômico, com desfazer único e auditoria preservada. Estratégia do BOT e regras não mudaram.

**Três testes específicos aprovados**, sem falhas/erros/ignorados. Incluem energia especial, Munkidori/quantidades/execução e distribuição/rejeição/desfazer/conservação60.619 arquivos anteriores preservados; app, shared, schemas, catálogo e Piper intactos. Android continua0.20.24/código55, APK idêntico ao backup, sem compilação ou instalação.

Instalador e portátil em `artifacts/releases/desktop-0.2.16/`. Hashes e resultados em `artifacts/validation/windows-energy-counters-release.json`; [relatório](docs/WINDOWS_0216_ENERGIAS_MARCADORES.md). Backups e releases anteriores mantidos. Registros abaixo são históricos.

## Windows0.2.15 · Android0.20.24/55 — concluído em15/11/2026

**Windows:** Piper/Faber prepara o resumo inteiro em uma única síntese e um único WAV antes de reproduzir. Eliminada a alternância entre blocos65/150 caracteres. Ciente, modelo persistente, volumes e atenuação musical preservados. Reprodução longa usa duração do WAV; texto excedente é rejeitado com aviso, sem truncar silenciosamente.

**Ambos:** nomes/posições deixam de repetir do BOT; interações com a outra mesa recebem do Jogador. Exemplo: Spidops no Banco2 e Mewtwo ex no Ativo do Jogador. Android conserva seu serviço padrão e sua rotina de síntese; somente as frases mudaram nele.

**Validação final limitada a três testes, por pedido do usuário:** síntese nativa única de resumo acima de1.024 caracteres com cancelamento Ciente; regressão do ganho de vitória/derrota; identificação compartilhada das mesas. Três aprovados, zero falhas/erros/ignorados. Suíte Android explicitamente excluída da compilação; sem testes/probes extras na publicação. A bateria ampla anterior ao novo limite está registrada separadamente e não é apresentada como validação integral aprovada desta versão.

APK `artifacts/releases/solo-trainer-0.20.24.apk`; instalador/portátil em `artifacts/releases/desktop-0.2.15/`. Assinatura Android mantida;613 arquivos anteriores preservados, incluindo motor/decks/schemas. Modelos/runtime Piper iguais; alterados somente worker/protocolo e sua integridade. Sem migrações, instalação ou alteração de dados reais. [Relatório](docs/PIPER_RESUMO_INTEGRAL.md); hashes e resultados em `artifacts/validation/whole-summary-release.json`. Releases anteriores preservados; registros abaixo são históricos.

## Relato natural do BOT — Android0.20.23/54 · Windows0.2.14 — concluído em15/11/2026

Tela e TTS agora compartilham um apresentador de fatos públicos em português: buscas, cartas jogadas, trocas, dano/cura, nocautes e Prêmios. Contagens técnicas de mão/baralho e identificadores de etapas saem do resumo; o registro completo continua acessível em **Detalhes do registro**, além do histórico existente. Resumos anteriores também são apresentados pelo novo formatador, sem regravar partidas antigas. Android descreve resultados confirmados em vez de repetir instruções de escolha.

**682 testes aprovados**:608 Android,53 Windows e21 shared, incluindo13 regressões novas. Zero falhas/erros/ignorados; lint zero erros/17 avisos. Runtime Faber extraído do ZIP gerou áudio real do exemplo do usuário:22.050Hz,12,78s, síntese1.845ms nessa medição. Não é garantia de latência em outros PCs. Voz padrão Android, Piper/Faber Windows, Ciente, volumes e atenuação preservados.

Motor63 arquivos,251 arquivos de dados/imagens e três schemas byte a byte preservados. Sem mudanças de regras, estratégia, Room3/SQLite2 ou decks.611 arquivos anteriores comparados, backup ZIP verificado e releases0.20.22/0.2.13 mantidos. Nenhuma instalação ou teste com dados reais nesta entrega; aparelho conectado apareceu sem autorização ADB. Instrumentação Android compilada, não executada fisicamente.

Arquivos finais: `artifacts/releases/solo-trainer-0.20.23.apk` e instalador/ZIP em `artifacts/releases/desktop-0.2.14/`. Assinatura Android igual à anterior. Manifesto e hashes em `artifacts/validation/natural-summary-release.json`. [Relatório](docs/RELATO_NATURAL_BOT.md). Blocos abaixo são históricos.

## Android 0.20.22 — S23 e voz padrão — concluído em 15/11/2026

Atualização exclusiva Android, código53, instalada no S23 Ultra sobre0.20.21 sem desinstalação. Narração usa o serviço padrão configurado no aparelho, com consulta TTS no manifesto, filas limitadas e interrupção por Ciente. Mesa do telefone em paisagem mostra BOT/jogador lado a lado; em pé, mesas empilhadas com largura inteira. Barra compacta e faixa de Estádio/Itens sem coluna fixa no celular. Caminho visual do tablet preservado; Tab S7 FE não estava conectado para homologação física.

**608 testes unitários Android e7 testes no S23 aprovados**, sem falhas/erros/ignorados. Lint sem erros,17 avisos (14 de atualização de dependências e3 já existentes) e uma informação. Fonte ampliada1,5×, retrato/paisagem, síntese real em português e Ciente verificados com mesas sintéticas. Banco e preferências reais comparados ao backup: conteúdo idêntico,17 decks e duas partidas preservados.93 arquivos Windows/motor conferidos por hash, sem alterações. Windows continua0.2.13.

APK: `artifacts/releases/solo-trainer-0.20.22.apk`, assinatura anterior mantida. SHA-256: `4cf400988a72fbc874c697929d5c287d4a30140a8d6d3835d849d9b3dc4f07d8`. Evidências em `artifacts/validation/android-02022-release.json` e [relatório](docs/ANDROID_02022_S23.md). Releases e backups anteriores preservados. Blocos abaixo são históricos.

## Entrega concluída —15/11/2026 — Windows0.2.13/Piper Faber · Android0.20.21/52

**662 testes aprovados** (601Android +53Desktop +8shared), zero falhas/erros/ignorados; lint zero erros/três avisos. Piper oficial1.8.0/Faber brasileiro incluído no instalador e portátil, sem Kokoro, Python global ou vozWindows. Conjunto de107arquivos críticos verificado na abertura e1971arquivos na distribuição. ZIP final extraído com acentos/PATH restrito executou Faber22050Hz; inicialização completa+primeira fala11272ms (antes34586ms), síntese1137ms nessa medição. Tempos variam por computador.

Véu Repelente protege Básicos Rocket, inclusive Articuno, contra efeitos de ataques; funciona no Banco/Ativo e não impede dano direto. Corrigida a troca forçada do Metagross que ignorava essa proteção, incluindo continuação salva. Estratégia do BOT, bancos Room3/SQLite2 e corpus17decks/230referências/artes preservados.

Instalador/ZIP em `artifacts/releases/desktop-0.2.13/`, APK em `artifacts/releases/solo-trainer-0.20.21.apk`, mesma assinatura anterior. Hashes em `SHA256SUMS.txt` e `artifacts/validation/piper-release.json`. Backups e versões anteriores mantidos. Nenhuma instalação ou alteração de dados reais. [Relatório completo](docs/PIPER_WINDOWS_0213.md). Registros abaixo incluem etapas intermediárias/histórico.


## Windows0.2.13 — Piper TTS com voz Faber (em validação)

Narração Windows migrada para **Piper oficial1.8.0/OHF-Voice**, voz brasileira **pt_BR-faber-medium**. Kokoro/Sherpa e seus modelos não integram mais a compilação/distribuição; estão preservados em `artifacts/legacy/kokoro-0.2.12`, além dos backups e releases anteriores. Runtime autossuficiente inclui CPython isolado e dependências; não exige Python instalado, voz Windows ou rede.

Mantidos preparo silencioso, primeiro trecho menor, um trecho reproduzindo e outro preparado, cancelamento por Ciente, música em sessão separada e resultado/voz100. Processo Piper persistente mantém a Faber carregada; inferência CPU limitada a duas threads. Modelo Faber63.221.984 bytes; áudio22.050Hz. Medição inicial: carga564ms, primeira frase2.178ms, repetição781ms (não é garantia em outros PCs).

Testes e empacotamento em andamento. A dispensa de testes da0.2.12 foi específica daquela entrega; nesta migração a suíte volta a ser executada. Android0.20.21/52 inclui a correção do Véu;17 decks/230 referências/artes e bancos preservados. Backup `artifacts/validation/piper-backup.json`. Ver `docs/PIPER_WINDOWS_0213.md`.


Revisão adicional solicitada em15/11/2026: Véu Repelente também protege o próprio Articuno e funciona no Banco, apenas contra efeitos de ataques sobre Básicos Rocket. Dano direto passa. Corrigido o efeito de troca forçada do Metagross que ignorava essa proteção, incluindo continuação salva. Novos testes cobrem ambos os jogadores.

## Windows0.2.12 — narração com preparo antecipado

Kokoro pf_dora agora pré-carrega o modelo e aquece a inferência silenciosamente em worker ao abrir o programa (quando narração habilitada). Primeiro trecho de até65 caracteres; demais até150. Geração e reprodução usam workers separados: no máximo um trecho tocando e outro preparado, sem acumular áudio ilimitado. Ciente e troca de narração mantêm cancelamento por geração e descarte de resultados antigos. Modelo/runtime/voz continuam incluídos tanto no instalador quanto no portátil.

Compilação concluída (`kokoro-pipeline-build.stdout.log`,7m43s). Instalador e ZIP portátil completos em `artifacts/releases/desktop-0.2.12/`; hashes em `SHA256SUMS.txt` e manifesto `artifacts/validation/kokoro-pipeline-release.json`. **Testes não executados nesta atualização por solicitação explícita do usuário**, inclusive sem teste de síntese/GUI/portátil. Os655 testes documentados abaixo pertencem à0.2.11, não validam esta alteração. Android0.20.20/51, motor,17 decks/230 referências/artes e bancos permanecem sem alterações. Backup em `artifacts/validation/kokoro-pipeline-backup.json`;0.2.11 preservada. Ver `docs/KOKORO_PIPELINE_0212.md`.


## Entrega vigente — Windows 0.2.11 · Kokoro pf_dora

Kokoro offline incorporado ao Windows, incluindo modelo FP32, runtime CPU e voz brasileira pf_dora no instalador e no ZIP portátil. SAPI removido da narração. Ciente cancela fala/geração pendente, música mantém volume independente e abaixa durante leitura. Status do preparo no resumo; correção para pastas com acento. Android0.20.20/51, 17 decks/230 referências/artes, motor e bancos preservados.

**655 testes aprovados** (597 Android +50 Desktop +8 shared), zero falhas/erros/ignorados; lint zero erros/três avisos. ZIP final extraído em pasta com acento executou síntese real com o próprio modelo e runtime. Backup verificado de823 arquivos;500 arquivos críticos/assinatura comparados. APK Android0.20.20 permanece idêntico.

[Detalhes e limitações](docs/KOKORO_WINDOWS_0211.md). Instalador e ZIP portátil completos em `artifacts/releases/desktop-0.2.11/`, hashes em `SHA256SUMS.txt` e `artifacts/validation/kokoro-release.json`. Não houve instalação ou alteração de dados reais. Registros anteriores abaixo são históricos.


## Entrega vigente — 14/11/2026 — Android 0.20.20/51 · Windows 0.2.10

Incluída **Mewtwo da Equipe Rocket — Gustavo**, variante separada de 60 cartas/24 referências (14 Pokémon, 34 Treinadores, 12 Energias), sem substituir os decks Rocket existentes. Quatro impressões adicionadas ao catálogo nativo (PRE102, MEG173, PRE117, MEE1), reutilizando handlers revisados e preservando códigos/quantidades. Corpus agora **17 decks de60, 230 referências PT/EN e 230 imagens PT exatas**; MEE1 utiliza PNG original do Limitless.

Motor único shared com63 fontes; estratégia e handlers anteriores inalterados. Android mantém instalador aditivo, edições/exclusões e lista importada; Windows deduplica composição preservando nome/ID personalizado na biblioteca e preparação. Sem migração de schema (Room3/SQLite2). Corrigida falha de IO Desktop encontrada na regressão: erro no control.json não descarta mais evento de áudio/Ciente; teste nativo injeta essa falha.

**648 testes aprovados** (597 Android +43 Desktop +8 shared), zero falhas/erros/ignorados. Lint zero erros/3 avisos reportados. Novos testes de equivalência, Kit, recuperação, ACE SPEC/bônus antes de Fraqueza, BOT em3 níveis, conservação, snapshots, retomada/desfazer e atualização Room sem duplicar ou alterar dados. Testes antigos com números fixos foram alinhados ao novo corpus; logs das falhas e correções preservados.

Pacotes: `artifacts/releases/solo-trainer-0.20.20.apk` (assinatura preservada), instalador/ZIP em `artifacts/releases/desktop-0.2.10/`. [Relatório completo](docs/DECK_GUSTAVO.md), manifesto `artifacts/validation/gustavo-release.json` com SHA-256 e verificações de preservação. Backup verificado de791 arquivos e versões anteriores mantidos. Instrumentação compilada, não executada; nenhuma instalação automática/homologação física nesta entrega. Conteúdo seguinte registra histórico.

## Entrega vigente — 14/11/2026 — Windows 0.2.9 · Android 0.20.19/50

Ciente interrompe a leitura do BOT antes de confirmar o resumo. Evento stopSpeech ordenado purga fala atual e anteriores pendentes, sem desativar narração de próximos turnos nem cancelar sons de resultado. Música volta ao volume escolhido e continua tocando. Sessões independentes e inicialização musical40/voz100 da 0.2.8 preservadas.

**639 testes aprovados** (590 Android + 41 Desktop + 8 shared), zero falhas/erros/ignorados; lint zero erros/17 avisos anteriores. Seis testes nativos de áudio aprovados, incluindo interrupção/fila e restauração da música. Motor, estratégia, schemas, partidas, APK Android e 16 decks/226 referências/artes preservados.

Instalador/ZIP em `artifacts/releases/desktop-0.2.9/`. [Relatório](docs/ATUALIZACAO_DESKTOP_029.md), hashes/verificações em `artifacts/validation/desktop-029-release.json`. Backup e versões anteriores preservados. Nenhuma instalação nesta entrega. Conteúdo seguinte registra histórico.

## Entrega vigente — 14/11/2026 — Windows 0.2.8 · Android 0.20.19/50

Resolvida a causa real do volume baixo: WMPlayer ajustava o ganho da sessão compartilhada, apesar de SAPI.Volume mostrar 100. Música e voz/resultado agora usam dois processos e sessões independentes. Core Audio mede o ganho real e restaura ganho herdado baixo somente na própria sessão foreground; volume geral/mute e sessões de terceiros não são modificados.

Primeira abertura da nova arquitetura ajusta música40 uma única vez; voz/resultado iniciam100. Escolhas musicais posteriores persistem. Durante fala só a sessão musical é reduzida (40 => 5), voz mantém sessão1. Diagnósticos e testes confirmaram música0/40/100 com foreground1 e PIDs distintos.

**638 testes aprovados** (590 Android + 40 Desktop + 8 shared), zero falhas/erros/ignorados; lint zero erros/17 avisos anteriores. Cinco testes de áudio aprovados com leitura nativa de sessão, reprodução/duck, resultados e preferências. As duas baterias anteriores desta etapa falharam na leitura/publicação de telemetria; correções de atomicidade e PowerShell5 concluídas antes do release.

Instalador/ZIP em `artifacts/releases/desktop-0.2.8/`. [Relatório de causa raiz](docs/ATUALIZACAO_DESKTOP_028.md), manifesto com hashes/evidências `artifacts/validation/desktop-028-release.json`. Motor, estratégia, schemas, partidas, APK Android, 16 decks/226 referências/artes preservados; somente preferência musical recebe migração de chave. Backups anteriores mantidos. Nenhuma instalação nesta entrega. Conteúdo seguinte registra histórico e correções antigas substituídas por esta.

## Entrega vigente — 14/11/2026 — Windows 0.2.7 · Android 0.20.19/50

Vitória e derrota agora usam ganho 100 do aplicativo, como a voz, respeitando saída/mixer Windows sem modificá-los. O slider “Volume da música” ajusta somente a trilha; sons de resultado funcionam mesmo com música desligada/em zero. Atenuação musical durante fala preservada.

**637 testes aprovados** (590 Android + 39 Desktop + 8 shared), zero falhas/erros/ignorados; lint zero erros/17 avisos anteriores. Novo teste de reprodução real de vitória/derrota com volume 100, faixa correta e avanço temporal. Motor, estratégia, bancos, APK Android, 16 decks/226 referências e artes preservados.

Instalador/ZIP em `artifacts/releases/desktop-0.2.7/`. [Relatório](docs/ATUALIZACAO_DESKTOP_027.md), hashes/verificações em `artifacts/validation/desktop-027-release.json`. Backups e releases anteriores preservados; nenhuma instalação nesta entrega. Seções seguintes são histórico.

## Entrega vigente — 14/11/2026 — Windows 0.2.6 · Android 0.20.19/50

Botões de Minha jogada executam no clique, sem a confirmação intermediária. Ferramentas abrem automaticamente os alvos legais e executam ao escolher o Pokémon. Detalhes permanece separado; Desfazer preservado. Confirmações de registros físicos do BOT/Solo Guiado e Ciente continuam com seu significado existente.

**636 testes aprovados** (590 Android + 38 Desktop + 8 shared), zero falhas/erros/ignorados; lint zero erros/17 avisos anteriores. Motor, estratégia, bancos, APK Android e biblioteca 16 decks/226 referências/artes inalterados. Backup e releases anteriores preservados.

Instalador/ZIP em `artifacts/releases/desktop-0.2.6/`. [Relatório](docs/ATUALIZACAO_DESKTOP_026.md), hashes/verificações em `artifacts/validation/desktop-026-release.json`. Sem instalação ou nova homologação visual manual nesta entrega. Seções seguintes registram histórico.

## Entrega vigente — 14/11/2026 — Windows 0.2.5 · Android 0.20.19/50

Windows exibe símbolos, cores e quantidades por tipo de Energia no Ativo e Banco de ambas as mesas, seguindo a apresentação Android. Conta cartas anexadas, não unidades fornecidas por Energias especiais. Ausência de anexos indica Sem Energia; tipos desconhecidos permanecem ?. Banco reserva altura para a nova linha, mantendo mesas/imagens adaptáveis.

**636 testes aprovados** (590 Android + 38 Desktop + 8 shared), zero falhas/erros/ignorados; lint zero erros/17 avisos anteriores. Novos testes de tipos, contagem de cartas especiais e ausência de anexos. Motor, estratégia, bancos, 16 decks/226 referências e artes preservados; APK Android inalterado.

Instalador/ZIP em `artifacts/releases/desktop-0.2.5/`. [Relatório](docs/ATUALIZACAO_DESKTOP_025.md), hashes/verificações em `artifacts/validation/desktop-025-release.json`. Backup incremental e releases anteriores preservados; sem instalação ou nova homologação visual manual nesta entrega. Seções seguintes são histórico.

## Entrega vigente — 14/11/2026 — Windows 0.2.4 · Android 0.20.19/50

Corrigido volume baixo da voz Windows: ganho SAPI em 100, independente do volume da música. Volume final respeita saída/mixer do Windows, sem alterar os controles do sistema. Música continua reduzida a 12% do volume escolhido durante a fala e volta depois. Controle identificado como “Volume da música e efeitos”.

**633 testes aprovados** (590 Android + 35 Desktop + 8 shared), zero falhas/erros/ignorados. Teste real Windows verificou voz 100 com música em zero, atenuação/restauração e independência após alterar música. Lint zero erros/17 avisos anteriores. Motor, estratégia, bancos, 16 decks e 226 referências/artes preservados. Android e seu APK não foram alterados.

Instalador/ZIP em `artifacts/releases/desktop-0.2.4/`. [Relatório](docs/ATUALIZACAO_DESKTOP_024.md), hashes e verificações em `artifacts/validation/desktop-024-release.json`. Backups e releases anteriores preservados. Nenhuma instalação nesta entrega. Seções seguintes registram histórico.

## Entrega vigente — 14/11/2026 — Android 0.20.19/50 · Windows 0.2.3

Corrigida a altura excessiva da barra da mesa no celular em paisagem: para altura útil inferior a 480 dp, cabeçalho reduzido e controles em faixa única com rolagem horizontal quando necessário. Mesa medida acima da barra; Desfazer continua em Mais. Resumo completo abre em painel, com Ciente primeiro na faixa compacta e narração preservada. Retrato mantém duas linhas de controles principais. Solo Guiado não foi alterado.

**633 testes aprovados**: 590 Android + 35 Desktop + 8 shared, zero falhas/erros/ignorados. Três testes novos de geometria, toque, encerramento bloqueado, paisagem/fonte 160% e retrato. Lint zero erros/17 avisos. Instrumentação compilada, não executada; nenhum aparelho listado no ADB, sem instalação nesta entrega.

APK completo: `artifacts/releases/solo-trainer-0.20.19.apk`. Mesma assinatura, mesmos 16 decks/226 referências/artes; 250 recursos APK preservados byte a byte. Motor compartilhado idêntico ao JAR Windows 0.2.3, estratégia e bancos inalterados. Backup incremental verificado e versões anteriores preservados.

[Relatório Android 0.20.19](docs/ATUALIZACAO_0219.md), manifesto `artifacts/validation/android-02019-release.json`. Seções seguintes são histórico, não substituem este estado vigente.

## Entrega vigente — 14/11/2026 — Windows 0.2.3

Ferramentas agora exigem selecionar explicitamente o Pokémon antes da confirmação, a partir dos alvos legais. Energia/Ferramenta mostram `nome - Ativo` ou `nome - Banco n`, sem “Jogador” para alvos próprios. Painel esquerdo identifica `Seu deck` e `Deck do BOT` separadamente.

**630 testes aprovados** (587 Android + 35 Desktop + 8 shared), sem falhas/erros/ignorados; lint zero erros/17 avisos anteriores. Instalador e ZIP em `artifacts/releases/desktop-0.2.3/`; manifesto/hashes `artifacts/validation/desktop-023-release.json`. Android permanece 0.20.18/código 49, sem alteração. Nenhuma instalação ou teste físico nesta entrega.

Motor, estratégia, bancos e 16 decks/226 artes preservados; backup incremental verificado e versões anteriores mantidas. [Relatório](docs/ATUALIZACAO_DESKTOP_023.md). Seções seguintes registram entregas anteriores.

## Entrega vigente — 14/11/2026 — Windows 0.2.2 / Android 0.20.18 (49)

Concluídas as melhorias de interface e condução Windows solicitadas, incluindo cartas maiores com dimensionamento adaptável para manter as duas mesas na tela principal. Tradução visual dos tipos de Pokémon aplicada depois no código compartilhado Android/Windows. **628 testes aprovados: 587 Android + 33 Desktop + 8 shared**, sem falhas, erros ou ignorados. Lint: zero erros, 17 avisos. Instrumentação Android compilada, não executada nesta entrega.

- Contadores incluem mão; mesas dividem a altura disponível, sem rolagem vertical central. Ativo pode chegar a 300 dp com espaço disponível; Banco e anexos ajustam os limites. Arte original com filtragem de alta qualidade; ampliação permanece necessária para ler letras pequenas.
- Itens/Apoiadores e Estádio aparecem na faixa à direita, entre as mesas e ações. Cartas do turno anterior do BOT permanecem durante o resumo; Estádio persiste conforme o estado real.
- Ações curtas com categorias visíveis e detalhes opcionais; janela ampliada com arte central de 580 dp. Meus Decks reorganizado em painéis com títulos e contagens.
- Turno fluido do BOT usa as mesmas ações legais/estratégia: pausa nas interações humanas e apresenta resumo público com Ciente. Narração inclui Checape, protege escolhas privadas e reduz música durante a fala. Condução passo a passo continua disponível.
- Música corrigida com worker Windows STA e fila de eventos; controles de teste/volume e estado real de reprodução. Exclusão de partidas exige confirmação e não apaga decks ou outras partidas.
- Tipos como `{D}` e “tipo Darkness” são apresentados como Escuridão em português, sem alterar texto canônico, digests, programas ou custos.
- 16 decks de 60 cartas, 226 referências PT/EN e 226 imagens PT preservados. Motor único `:shared` (62 arquivos); estratégia do BOT inalterada. Room 3 e SQLite Desktop 2 sem migração.
- Pacotes: `artifacts/releases/desktop-0.2.2/solo-trainer-desktop-0.2.2-installer.exe`, ZIP portátil no mesmo diretório e `artifacts/releases/solo-trainer-0.20.18.apk` com assinatura anterior.
- Backup de 762 arquivos e banco preservados/verificados. Nenhuma instalação/desinstalação/limpeza de dados em dispositivo nesta entrega. Inspeção Windows com banco sintético; instalação em outro PC e partida física manual completa ainda não homologadas.

[Relatório técnico](docs/ATUALIZACAO_DESKTOP_022.md). Manifesto com hashes: `artifacts/validation/desktop-022-release.json`. O conteúdo posterior registra etapas anteriores, inclusive metas intermediárias 0.2.1, e não substitui este estado vigente.

## Entrega Android + Windows — 14/11/2026

Windows **0.2.0** com mesa e ações simultâneas, persistência SQLite, transferência de partidas/conhecimento e áudio offline. Android **0.20.17/código 48**, com importação/exportação de partidas no Histórico e Room 3 preservado. **607 testes aprovados**, 16 decks e 226 artes PT. [Relatório completo e limites](docs/DESKTOP_ETAPAS_4_7.md).

- Windows: `artifacts/releases/desktop-0.2.0/solo-trainer-desktop-0.2.0-installer.exe` ou extraia **todo** o ZIP `solo-trainer-desktop-0.2.0-windows.zip` e abra `PokemonTCGSoloTrainerDesktop.exe`. Java já incluído.
- Android: `artifacts/releases/solo-trainer-0.20.17.apk` (mesma assinatura anterior, sem instalação automática).
- Partidas: `.stsession`, importação com prévia/confirmação e rejeição de conflitos. Inclui zonas privadas do BOT; não consulte o arquivo durante o treino.
- Efeitos: Meus Decks → Central de Efeitos; `.stknowledge`, referências locais verificadas e prioridade nativa.
- Windows salva em `%LOCALAPPDATA%/PokemonTCGSoloTrainer/trainer-desktop.db`. Nenhum banco Android é compartilhado diretamente.


## Versão 0.20.16 — painel de ações unificado

Em BOT Virtual e BOT Autônomo, todas as ações e resoluções são exibidas no painel moderno, com categorias fixas à esquerda e ações roláveis à direita. Habilidades ativadas ao baixar Pokémon, como Captura de Última Hora de Meowth ex, não abrem o seletor antigo; busca e revelação de cartas são pesquisáveis diretamente na lista. O título não se sobrepõe aos botões. Jogadas normais mantêm o painel aberto e o encerramento do turno o fecha automaticamente antes das ações do BOT. O botão de encerrar turno fica fixo dentro do próprio painel.

A versão **0.20.16 (código 47)** foi compilada e instalada no Galaxy Tab S7 FE com 585 testes unitários e 2 instrumentados aprovados, mantendo 16 decks/226 imagens PT, assinatura e dados. [APK](artifacts/releases/solo-trainer-0.20.16.apk). [Relatório detalhado](docs/ATUALIZACAO_0216.md).



Aplicativo Android nativo, em português brasileiro, para acompanhar partidas **com cartas físicas**. App de fã não oficial, sem afiliação ou endosso da The Pokémon Company. Exibe imagens de cartas em português para apoio ao treino; não utiliza câmera, scanner ou OCR.

## Atualização 0.20.6 — Itens nas duas mesas

Corrigida a ausência dos Itens jogados pelo usuário: o registro visual anterior dependia exclusivamente das decisões do BOT. Autônomo e Virtual agora mostram o Item na mesa correta após a jogada aceita. No Solo Guiado, o jogador tem **Item jogado por você → Registrar Item jogado na mesa**; as contagens físicas continuam sendo informadas como antes.

Registros públicos acompanham salvar, retomar e desfazer; não alteram descarte, legalidade, contagem ou estratégia. Compatibilidade com registros anteriores do BOT preservada sem duplicar usos. Itens humanos antigos sem registro tipado não são reconstruídos; a correção vale para novas jogadas após atualizar.

[APK completo 0.20.6](artifacts/releases/solo-trainer-0.20.6.apk), código 37, pronto para instalar manualmente. **546 testes locais aprovados**, lint sem erros. Instrumentação compilada, não executada; esta versão não foi instalada em aparelho. Mesmos 12 decks/192 referências/imagens PT. [Relatório](docs/ATUALIZACAO_0206.md). SHA-256 `0172B3F001F7F775F37D5D0547F8BAAB12EE65E787A2D44594537C5C63A129FD`.

## Atualização 0.20.5 — Preparação e moeda virtual

Modos e opções de quem começa lado a lado; decks do jogador e BOT em listas suspensas com rolagem. Durante a partida, a moeda virtual fica ao lado do D6, com resultado registrado no histórico. Continuações e ações da partida permanecem separadas dos sorteios livres.

A lista Dragapult Dudunsparce do arquivo é igual à já embarcada. Ao abrir esta atualização, o aplicativo inclui esse preset somente se estiver ausente, verificando ID e impressão/quantidades para evitar repetição. Preserva listas editadas e as demais exclusões.

[APK final 0.20.5](artifacts/releases/solo-trainer-0.20.5.apk), código 36, pronto para instalação manual. **537 testes locais aprovados**, lint sem erros. A versão preliminar de interface foi instalada no tablet; o APK final com inclusão única do deck não foi instalado, conforme a opção do usuário. Biblioteca: 12 decks/192 referências/imagens PT. [Relatório e limites](docs/ATUALIZACAO_0205.md). SHA-256 `15125743947988351AD4F6E850908C838317163FBB1F9CE06F6A1E29BF99D756`.

## Atualização 0.20.4 — Cartas de Treinador na mesa

- Estádio com imagem e nome enquanto estiver em jogo, até remoção ou substituição.
- Itens recentes utilizados pelo BOT visíveis durante o turno.
- Ferramentas anexadas visualmente aos Pokémon, acompanhando Ativo/Banco. Toque nas cartas para ampliar.

[APK completo 0.20.4](artifacts/releases/solo-trainer-0.20.4.apk), código 35, instalado no Tab S7 FE. **531 testes locais e 37 instrumentados aprovados**, lint sem erros. Dez decks locais, partida e preferências do tablet preservados. Motor, estratégia, Room e todos os assets dos 12 decks/192 referências/imagens permanecem iguais aos anteriores. [Relatório e limites](docs/ATUALIZACAO_0204.md). SHA-256 `07F4E79C99E42085D4BB9BB0350CF963B288155EED45C6211CF919E443584F2A`.

## Atualização 0.20.3 — Biblioteca e imagens

As seis listas solicitadas foram incorporadas com seus efeitos nativos. Legião de Ferro reutiliza o preset Dialga equivalente, evitando duplicação. A biblioteca completa passa a ter **12 decks de 60 cartas e 192 referências**.

Ativo e Banco exibem **imagens em português**, com ampliação ao tocar. As 192 artes embarcadas funcionam offline. A consulta de cartas também prepara o cache de imagens PT para novos decks quando a fonte estiver disponível.

Ambiente ajustado à pasta `C:\Users\xovani\Documents\xovani\Projetos VScode\TCG Solo Trainer`: scripts e tarefas do VS Code usam o caminho atual e um alias curto para a compilação Windows. [Configuração e comandos](docs/AMBIENTE_WINDOWS.md).

Versão **0.20.3/código 34/Room 3**. Suíte completa: **527 testes em 45 suítes, sem falhas**; lint sem erros. **35 testes no S23 aprovados**, atualização instalada e dados anteriores preservados. [APK completo 0.20.3](artifacts/releases/solo-trainer-0.20.3.apk), aproximadamente 25,5 MB. SHA-256 `608DB93184429DDB1459E1B943FE6F927DA4EE8304E1FDB4D75F4B21AB8094FB`. [Detalhes, preservação e limites](docs/ATUALIZACAO_0203.md). As seções abaixo documentam versões anteriores.

## Atualização 0.20.2

Na seleção de ações, **Cancelar** e **Confirmar** ficam imediatamente abaixo da opção escolhida, antes dos detalhes da carta. Removido o parágrafo redundante da habilidade de Drakloak fora da caixa; instrução e referência continuam na caixa **Efeito e detalhes da seleção**. A moeda de Confusão permanece obrigatória quando exigida, com confirmação desabilitada até informar o resultado.

Alvos identificados pelo nome e posição, sem repetir nomes já presentes na ação. Energia usa, por exemplo, **Ligar Energia Psíquica • Dreepy • Banco 1**, sem “Jogador”; o Solo Guiado também identifica o alvo. **Anexos e condições** mostra nome e efeito do Estádio em jogo mesmo sem anexos, usando referência local ou resumo nativo, sem inventar textos ausentes.

[APK completo 0.20.2](artifacts/releases/solo-trainer-0.20.2.apk), código 33, instalado no S23: **491 testes locais e 29 instrumentados aprovados**. Todos os sete decks e 140 referências, assinatura compatível e dados preservados. SHA-256 `5E56E37B37408388F698077C393CE773008E427B9B021626F152D2BD5676BEB3`. [Relatório e limites](docs/ATUALIZACAO_0202.md); manifestos de validação ao lado do APK. As seções seguintes registram entregas anteriores.

## Atualização 0.20.1

Recuos e trocas entre Ativo e Banco passam a substituir exatamente a posição escolhida, preservando a ordem dos demais Pokémon. Inclui o ajuste físico do Solo Guiado e simulações do BOT com a mesma organização. Opções da lista de ações usam diretamente **Jogar**, **Evoluir** e **Ligar**, sem “Declaro”.

**Anexos e condições** inclui efeitos contínuos reconhecidos, com fonte, posição e proteção. Novas ações ganham histórico detalhado de nomes, alvos, dano e movimentos públicos, mantendo cartas ocultas privadas. [Relatório e auditoria da partida](docs/ATUALIZACAO_0201.md).

[APK completo 0.20.1](artifacts/releases/solo-trainer-0.20.1.apk), código 32, instalado no S23: **489 testes unitários e 20 instrumentados aprovados**, lint sem erros. Sete decks/140 referências e assinatura compatível; banco inteiro, preferências e partida preservados por hashes. SHA-256 `2B248B587EFF9A3518C0E099AF66715D3DBD1C02F1C4532CB67FF019D78CD22F`. Manifestos de validação ao lado do APK. A referência oficial 0.20.0 continua preservada; versões seguintes são histórico.

## Versão oficial 0.20.0

[APK oficial completo](artifacts/releases/solo-trainer-0.20.0.apk), código Android **31**. Inclui os sete decks e 140 referências PT/EN, a Central de Efeitos, BOT Virtual e a apresentação compacta das ações. A tela inicial lê `BuildConfig.VERSION_NAME`, sem versão fixa no texto. Os artefatos anteriores permanecem preservados; seus resultados de instalação descritos abaixo são históricos.

A partir desta referência, correções incrementam a versão (próxima: 0.20.1) e cada atualização incrementa o `versionCode`. Arquivos entregues usam `solo-trainer-VERSAO.apk`, sem sufixo debug; isso não altera a assinatura nem implica mudança automática da variante de compilação. O nome exibido no Android permanece Pokémon TCG Solo Trainer. Manifesto técnico e SHA-256 da versão oficial ficam ao lado do APK.

## 0.20.0 — Central para Codex, BOT Virtual e sete decks

**Revisão visual de 18/10:** ações do BOT mostram título, separador roxo e efeito; a justificativa estratégica abre em **Por que esta jogada?**. [APK completo com a apresentação compacta](artifacts/releases/solo-trainer-0.20.0-compact-bot-actions-debug.apk). Versão/código e todos os decks mantidos; validação desta revisão no JSON ao lado do APK, sem instalação no dispositivo. Os testes físicos abaixo referem-se à entrega anterior.

Entrega instalada e testada no **Tab S7 FE**; versão/código mantidos em **0.20.0/30**. **473 testes unitários e 17 instrumentados aprovados**, lint sem erros. A Central permanece em **Meus Decks**, com análise, biblioteca, revisão e transferência `.stknowledge`. O fluxo ChatGPT saiu da interface. **Gerar instrução para Codex** prepara somente as pendências do deck, para copiar ou salvar em Markdown.

[APK completo validado](artifacts/releases/solo-trainer-0.20.0-central-codex-decks-debug.apk). SHA-256: `279468ABA6DE66F9C7ACD0733039D76E02B601BA694A02DFA84018BC4CF5EAEE`. Atualização sem desinstalar, com decks anteriores, partida e preferências preservados.

Há três modalidades: BOT Autônomo, BOT Virtual com pausas **Ciente** e Solo Guiado. Diretiva de Reconhecimento exige uma confirmação da instrução física completa; a distribuição de marcadores pode ser confirmada e desfeita em conjunto. Custos e escolhas reais continuam obrigatórios.

O pacote passa a conter **sete decks de 60 cartas e 140 referências PT/EN**: os quatro anteriores, Alakazam Dudunsparce, Zoroark ex do N e Lucario Hariyama. Não depende dos dados previamente instalados. Os handlers novos foram revisados contra referências públicas; cobertura dessas listas não significa motor completo nem validação de torneio. [Relatório desta entrega e limites](docs/ENTREGA_020_CENTRAL_CODEX_DECKS.md) · [Guia atual da Central](docs/GUIA_CENTRAL_EFEITOS.md).

Os resultados, APKs e fluxos descritos a seguir são históricos. Consulte o relatório acima para a validação desta entrega, incluindo atualização do Tab S7 FE e preservação de sua partida.

## Histórico — preparação anterior da Central 0.20.0

**0.20.0/código 30 instalada e testada no S23 Ultra:** Central com cinco áreas, revisão com evidência independente e gestão de revisões; **434 testes unitários e 14 instrumentados aprovados**, build offline, lint sem erros/17 avisos. Migração Room 2→3 e backups verificados; quatro decks, catálogo e preferências preservados. [APK](artifacts/releases/solo-trainer-0.20.0-debug.apk), quatro decks/98 referências, assinatura preservada. SHA-256: `70A242A25145BC6A2AADB09AE3FC55EE99F3E0997509B27F1E3C0BCC62784A96`. [Relatório real e limites](docs/VALIDACAO_020_S23.md) · [Auditoria/validação anterior](docs/VALIDACAO_020_ETAPAS_6_7.md). Tablet físico, partida completa e compartilhamento com segundo aparelho permanecem pendentes; não é homologação geral de distribuição. Resultados das Etapas 4/5 abaixo são históricos.

**Preparação da 0.20.0 — Etapas 4 e 5 concluídas.** Em **Meus Decks → Central de Efeitos**, há análise offline, geração/retomada de lotes, copiar prompt e abrir ChatGPT externo, colar/selecionar JSON, revisar/aprovar e transferir conhecimento `.stknowledge`. O motor continua Kotlin e o ChatGPT é opcional, sem API/token. **424 testes aprovados**, build offline aprovado, lint zero erros/14 avisos anteriores; ciclo completo entre dois bancos Room isolados. [Guia de uso](docs/GUIA_CENTRAL_EFEITOS.md) · [Formato portátil](docs/FORMATO_STKNOWLEDGE.md) · [Auditoria e resultados](docs/CENTRAL_EFEITOS_020.md).

O acesso visual do build anterior é mínimo; a candidata da Etapa 6 o organiza em cinco áreas. Definições só podem ser ativadas após validação e aprovação explícita; transferência exige referências independentes no destino. Cartas parcialmente suportadas continuam bloqueadas e partidas mantêm suas revisões fixadas. APK técnico anterior: [0.20.0-stage45, código 29](artifacts/releases/solo-trainer-0.20.0-stage45-debug.apk), sem instalação em dispositivo. APK estável 0.19.0, builds técnicos anteriores e backups intactos; Room permanece 3, sem migração nova ou mudança de estratégia do BOT. Não fazer downgrade de banco Room 3 com APK Room 2. Trechos antigos sobre Gemma neste README são históricos.

## 0.19.0 — Mesa compacta (referência estável)

Ativo centralizado, cinco posições de Banco em linha e separador roxo. Evoluções mostram o atual em negrito primeiro, seguido dos anteriores menores, cinza e tachados: **Drakloak ← Dreepy**. Análise das contagens no rodapé e somente total da mesa no topo. Status/turno junto do título; ações e ajustes lado a lado quando couber. Histórico e detalhes expansíveis. Troca de turno volta ao topo, e confirmações mantêm o foco nas ações. Backup da 0.18.4 preservado em `artifacts/backups`. APK estável: `artifacts/releases/solo-trainer-0.19.0-debug.apk`.

**Validada e instalada no Tab S7 FE:** 318 testes unitários aprovados, lint sem erros (14 avisos anteriores) e um teste instrumentado de rolagem aprovado. Aparência em paisagem conferida; comparação antes/depois confirmou todos os decks e a partida preservados. [Captura no tablet](artifacts/device/tablet-layout-final-0190.png). Em telas estreitas, Banco tem rolagem horizontal e seções ficam em coluna.

## 0.18.4 — Totais por mesa e correção das contagens

Cada mesa mostra **cartas na mesa** (campo com evoluções/anexos + Prêmios + descarte + Zona Perdida + Estádio) e **total geral**, acrescentando mão e baralho. Cartas sob evoluções aparecem explicitamente. Correções com contagens conhecidas precisam fechar 60 antes de salvar; o editor permite ajustar a quantidade da mão sem expor identidades. Estádio físico transfere carta da mão e anterior ao descarte em conjunto. A partida do Tab S7 FE foi auditada: já somava 60; faltava exibir o Dreepy sob Drakloak. APK atual: `artifacts/releases/solo-trainer-0.18.4-debug.apk`.

Agora é possível **Remover Pokémon desta posição** na correção do Ativo/Banco, escolhendo mão, baralho com embaralhamento ou descarte, com motivo e desfazer. A carta e seus anexos são preservados no destino, sem registrar nocaute ou Prêmio. Para um Pokémon baixado a mais pelo Poffin, devolva ao baralho. APK: `artifacts/releases/solo-trainer-0.18.3-debug.apk`.

Lista com opções curtas (ação + nome da carta e alvo quando necessário), linhas mais espaçadas e divisórias. Instrução completa e texto da carta baixado aparecem após selecionar. **Na 0.18.2, Cancelar/Confirmar ficam diretamente abaixo do efeito, sem botão Revisar nem janela intermediária.** Moeda de Confusão, quando necessária, também é informada no próprio painel. APK atualizado: `artifacts/releases/solo-trainer-0.18.3-debug.apk`.

**Corrigir mesa** permite ajustar Pokémon no Ativo/Banco com motivo, auditoria e desfazer. No autônomo, a correção respeita estágio, linha evolutiva e cópias do deck; a carta correta do BOT precisa estar na mão virtual, sem alterar deck ou Prêmios. No Solo Guiado, o botão abre o editor físico de cada lado, incluindo a mão do BOT.

As ações do jogador usam lista suspensa rolável com busca. **Falar opção** transcreve em português e procura uma opção disponível; a execução exige confirmação. Reconhecimento local depende do suporte do Android; usar o serviço de voz do sistema exige escolha explícita e pode utilizar internet. O Solo Guiado reutiliza o seletor para adicionar possibilidades conferidas, preservando prioridades, D6 e moeda.

[Instruções e limites](docs/ACOES_E_CORRECOES.md). Backup da versão anterior preservado em `artifacts/backups/version-0.17.0-before-voice-corrections-20261016-214817.zip`. Todos os decks e efeitos já implementados continuam no pacote, sem migração ou limpeza de dados e sem remoção do ambiente de compilação.

A versão 0.18.0 permanece em `artifacts/releases`. Ela passou em **303 testes unitários**, compilação e lint sem erros (14 avisos anteriores); os novos fluxos de interface e microfone ainda não foram testados no aparelho. Assinatura mantida para atualização sem desinstalar. A validação e os hashes da entrega atual estão em `PROGRESSO.md`.

**0.18.4 validada:** 318 testes unitários aprovados, compilação e lint sem erros (14 avisos anteriores), quatro decks completos e assinatura conferidos. Instalada e conferida no Tab S7 FE: totais 60/60 e bloqueio de rascunho com 59 verificados; rascunho cancelado. Backup antes/depois confirmou decks e partida idênticos. Detalhes em `PROGRESSO.md`.

## Preservação do ambiente de compilação

Orientação vigente de 16/10/2026: **não apagar arquivos necessários à compilação nem limpar automaticamente após entregas**. Manter distribuição/dependências/caches do Gradle e Kotlin, builds, SDK/JDK, Wrapper e assinatura. O auxiliar de limpeza foi ajustado para não remover builds ou caches. Os registros de limpeza abaixo são históricos e não autorizam repetir a remoção desses arquivos.

Ambiente reposto após essa orientação e verificado com compilação `--offline`: Gradle, dependências, caches, builds e relatórios atuais permanecem no projeto. O auxiliar também rejeita caminhos protegidos de compilação.

## Histórico de limpeza local do projeto

Em 15/10/2026 foram removidos builds, caches locais do Gradle/Kotlin, distribuição baixada do Gradle, arquivos temporários, binários antigos do LiteRT/Gemma, PDFs com textos já extraídos e capturas antigas. Pasta reduzida de aproximadamente **1,60 GiB para 41 MiB**. Fontes, testes, configurações, chave de assinatura, arquivos do Gradle Wrapper, backups `.tar` e entradas usadas pelos geradores foram preservados. Referências a capturas/relatórios de builds anteriores nas seções históricas podem apontar para arquivos removidos nesta limpeza.

APK da limpeza preservado em **`artifacts/releases/solo-trainer-0.14.0-debug.apk`**, com o mesmo SHA-256 daquela entrega. Após compilar/testar a 0.15.0, os novos APKs e relatórios foram guardados em `artifacts/releases` e os caches/builds novamente removidos: pasta com aproximadamente **53 MiB**. JDK e SDK externos permanecem configurados; recompilar exigirá baixar novamente Gradle/dependências.

O auxiliar `scripts/clean_workspace.ps1` mostra uma prévia por padrão; use `-Apply` para limpar novamente após encerrar compilações/daemons do Gradle. Ele valida que os alvos ficam no projeto, rejeita links, guarda o APK atual e confere hashes de fontes, configuração, chave e backups. Não é necessário recompilar apenas para concluir a limpeza.

Após a entrega 0.15.1, pasta novamente limpa: aproximadamente **70 MiB**, mantendo APKs, relatórios e backups das entregas. Recompilar exige recriar os caches.

## Entrega anterior — 0.17.0 · Solo Guiado

Novo modo para jogar com **dois decks físicos cadastrados**: o usuário movimenta cartas e resolve efeitos; o app orienta prioridades e sorteia decisões incertas por **cara/coroa**, com **D6** para alternativas. Resultados e propostas ficam salvos, com retomada e desfazer. Uma opção recusada por Coroa não é sorteada novamente no mesmo turno. Os lançamentos livres de dado e moeda também mostram o resultado e entram no histórico.

Na preparação, escolha primeiro **BOT Autônomo / Solo Guiado**, depois dificuldade. Cada modo tem seus campos e checklist; o autônomo mantém sua lógica e baralho virtual. Solo Guiado aceita efeitos resolvidos fisicamente sem fingir que foram implementados. Tema preto/roxo e os quatro decks completos PT/EN mantidos. [Como usar e limites](docs/SOLO_GUIADO.md).

**290 testes unitários aprovados**, compilação aprovada e lint sem erros (14 avisos anteriores). Quatro novos cenários de interface compilados, ainda não executados no aparelho. APK completo: `artifacts/releases/solo-trainer-0.17.0-debug.apk`. Backup integral anterior e relatório de preservação registrados em `PROGRESSO.md`; nenhuma instalação ou alteração de dados do celular nesta entrega.

## Entrega anterior — 0.16.0 · Tema preto e roxo fixo

Visual inspirado na referência enviada: fundo preto, superfícies escuras, títulos e controles roxos, cartões arredondados com degradê discreto e menus maiores. A tela inicial apresenta instruções mais curtas. O tema é fixo e não acompanha o modo claro/escuro nem as cores do papel de parede. As barras do sistema usam ícones claros.

Preservados os fluxos, dados e os quatro decks completos da 0.15.2, com referências PT/EN e efeitos já implementados. **276 testes unitários aprovados**, compilação aprovada e lint sem erros (14 avisos anteriores). APK de entrega: `artifacts/releases/solo-trainer-0.16.0-debug.apk`. Apenas geração do APK; aparência ainda não conferida no aparelho. Resultados e limites da validação em `PROGRESSO.md`.

## Entrega anterior — 0.15.2 · Biblioteca completa no APK

Toda compilação deve distribuir todos os decks aprovados e seus efeitos implementados. Esta versão inclui **Mega Lucario, Dragapult, Dialga e Mewtwo da Equipe Rocket**, com 60 cartas cada e 98 referências distintas PT/EN. Uma instalação nova já recebe as quatro listas e pode preparar partidas sem baixar cartas. As correções de rolagem, idioma e condução da 0.15.1 foram mantidas.

A instalação da biblioteca é aditiva: preserva partidas, referências existentes, edições e exclusões registradas, evitando duplicar listas idênticas já salvas. O manifesto `app/src/main/assets/presets/deck-library.json` reúne os decks distribuídos. As tarefas de compilação conferem listas/referências e executam os testes unitários, incluindo cobertura offline dos efeitos. Para novos decks, ampliar o pacote e os testes; mecânicas desconhecidas continuam bloqueadas até serem implementadas.

**276 testes unitários aprovados**, compilação aprovada e lint sem erros (14 avisos anteriores). APK: **`artifacts/releases/solo-trainer-0.15.2-debug.apk`**. Nesta entrega, somente geração do APK, conforme solicitado; sem instalação ou testes no aparelho conectado. A orientação permanente também está registrada em `AGENTS.md`.

## Entrega anterior — 0.15.1 · Rolagem e idioma da partida

Ao iniciar ou abrir uma partida, a mesa começa no topo, sem herdar rolagem ou foco da preparação. Nomes de cartas, ataques e habilidades nas opções, confirmações, instruções, justificativas e histórico acompanham o idioma das cartas. As traduções vêm das referências já baixadas, incluindo caches antigos; mudar o idioma não altera a jogada escolhida nem o estado salvo. Também corrigida a condução das escolhas pendentes de ataques antes do Checape, incluindo Mewtwo e Mimikyu.

**0.15.1 instalada no S23 Ultra:** 268 testes unitários e 39 testes de interface aprovados na rodada final completa; build aprovado e lint sem erros (14 avisos anteriores). Três decks anteriores, uma partida, 77 referências e preferências preservados integralmente; acrescentados somente o preset Mewtwo e suas referências. APK: `artifacts/releases/solo-trainer-0.15.1-debug.apk`. Auxiliares Python executados com `python` do Windows (3.13), conforme preferência do usuário; não dependem do Python do QGIS.

## Entrega anterior — 0.15.0 · Mewtwo da Equipe Rocket

Deck enviado incluído na biblioteca: **60 cartas, 24 impressões, com efeitos nativos e referências PT/EN incluídas para uso sem internet**. Implementadas Energia Especial de duas unidades, habilidades de evolução, proteção do Articuno, cópia por Mimikyu, Apoiadores da Equipe Rocket, Fábrica e movimentação de Energias. A inclusão inicial preserva decks e referências existentes e respeita futuras edições/exclusão do preset. Condução automática do BOT mantida. [Uso, efeitos, fontes e limitações](docs/DECK_ROCKET_MEWTWO.md).

**256 testes unitários aprovados**, build aprovado e lint sem erros (14 avisos anteriores). APK de entrega: `artifacts/releases/solo-trainer-0.15.0-debug.apk`. Testes Android compilados, ainda não executados nesta versão: o S23 não foi detectado por USB, portanto a 0.15.0 ainda não está instalada no celular. Efeitos desconhecidos de outras cartas permanecem bloqueados.

## Entrega anterior — 0.14.0 · Condução automática do BOT

O BOT Kotlin prepara a próxima jogada automaticamente após cada movimento físico confirmado. Baralho, mão, compras e Prêmios continuam virtuais; o painel de instruções fica no topo da mesa. Inclui pausa/retomada, justificativa e pausa ao cancelar/desfazer. Novas preparações oferecem a opção ativada; partidas virtuais anteriores permitem ativá-la na mesa. Seu turno e moedas físicas continuam sendo informados. [Como usar e limites](docs/CONDUCAO_AUTOMATICA.md).

**0.14.0 instalada no S23:** 219 testes unitários e 32 cenários instrumentados distintos aprovados entre as rodadas, incluindo os quatro testes novos de condução. Build/lint aprovados, sem erros. Um teste do editor físico antigo teve timeout intermitente e passou na repetição isolada; detalhes no progresso. Decks, cache e preferências preservados. O motor continua sendo a autoridade e cartas desconhecidas permanecem pendentes.

## Entrega anterior — 0.13.0 · Efeitos do deck Dialga

Implementadas as mecânicas pendentes da lista Dialga salva no aplicativo, sem trocar suas cartas: **60/60 cópias, 34 impressões distintas**, utilizando 27 definições revisadas novas e os efeitos já reconhecidos pelo motor. Inclui reduções/proteções de dano, recuo gratuito, restrições temporárias, ataques variáveis, descartes opcionais e consultas limitadas ao topo. [Cobertura, referências e limites](docs/DECK_DIALGA.md).

**0.13.0 instalada no S23 Ultra:** 213 testes unitários e 28 instrumentados aprovados, build aprovado e lint sem erros. Seleção/início de partida Dialga, decisão Waitress, persistência e desfazer verificados. Três decks, 77 referências PT/EN e preferências preservados. Novos decks continuam sujeitos às regras implementadas; nenhuma IA remota foi adicionada.

## Entrega anterior — 0.12.0 · Retorno ao motor Kotlin

Gemma encerrado por solicitação do usuário. O aplicativo volta ao motor de regras com BOT estratégico Kotlin, baralho virtual e três dificuldades. Importação/cache PT/EN, compilador de efeitos reconhecidos e gestão de partidas preservados. Cartas sem efeitos implementados continuam pendentes; ampliaremos as mecânicas por atualizações do APK.

Runtime, telas e dependência LiteRT-LM retirados do APK. Eventuais partidas experimentais permanecem arquivadas, sem conversão para o motor. Fontes do experimento guardadas em docs/archive. [Mudanças, limites e possibilidade futura com ChatGPT](docs/RETORNO_MOTOR_KOTLIN.md).

**0.12.0 instalada no S23 Ultra:** 197 testes unitários e 26 testes instrumentados aprovados, lint sem erros. Backup comparado: três decks, 77 referências PT/EN e preferências preservados, sem partidas temporárias restantes. Tela inicial e preparação conferidas. As seções abaixo são histórico das versões anteriores.

## Experimento encerrado — 0.11.1 · Gemma real testado, automação ainda não aprovada

O modelo importado executa localmente no S23: respondeu `PRONTO` em cerca de cinco segundos e escolheu corretamente `Beam` em uma pergunta focada sobre custo. **Os testes de preparação e turno pelo aplicativo falharam**, por resposta fora do contrato ou tempo esgotado. Não há aprovação de partidas autônomas. O modo anterior permanece disponível. [Resultados e limites do teste real](docs/TESTE_GEMMA_REAL.md).

Corrigidos tratamento de timeout, serialização dos textos e instruções por fase. Modelo e dados existentes são preservados. O teste de inferência simples não deve ser confundido com validação de jogadas.

Versão **0.11.1 instalada no S23**. Build/lint, 213 testes unitários e quatro testes de interface do contrato aprovados. Os três cenários com modelo real tiveram **um aprovado e dois reprovados**; não constituem aprovação da automação. Dados e arquivo do modelo conferidos após os testes.

## Histórico do experimento — 0.11.0

Novo fluxo **Nova partida Gemma** com duas opções: representar o adversário com um segundo deck físico ou acompanhar sua mesa no aplicativo. Usa textos baixados e não exige efeitos implementados no motor anterior. Inclui importação de modelo `.litertlm`, teste de inferência local, relato do turno humano, propostas com explicação, operações de cartas, sequência digital, histórico e desfazer.

Runtime LiteRT-LM Android 0.8.0 integrado; execução real depende da importação de um modelo compatível. Não há modelo simulado no aplicativo nem fallback silencioso. A validação posterior do Gemma 3 1B confirmou inferência, mas não aprovou a automação de partidas. **O modo anterior permanece até essa validação**, conforme solicitado. Decks e sessões antigas são preservados.

Instruções de download e arquitetura: [GEMMA_LOCAL.md](docs/GEMMA_LOCAL.md).

Build, lint e **211 testes unitários aprovados**. No S23: 25 testes de regressão e quatro testes do fluxo Gemma aprovados; estes usam provedor injetado de teste e não comprovam inferência real. **0.11.0 instalada**, dados conferidos por backup. App deixado em Configurações para importar o modelo.

## Entrega anterior — 0.10.0 · Compilador de efeitos e gestão de partidas

O texto reconhecido agora gera um **programa de efeitos tipado**, com etapas ordenadas, requisitos, custos, seletores e versão. O motor valida esse programa e suas escolhas antes de executar. A gramática permite novas composições sem cadastrar cada impressão e alcança habilidades simples por turno e efeitos adicionais de ataques. Textos parcialmente compreendidos continuam pendentes; não é um interpretador universal das regras.

**Finalizar partida** e **Excluir partida e histórico** estão disponíveis nas telas de partida e no histórico. Finalizar permite terminar sem resultado ou informar vitória, mantendo os registros. Excluir pede confirmação e remove somente aquela partida; decks e cartas baixadas permanecem salvos.

Veja a [arquitetura, operações suportadas e limites](docs/ARQUITETURA_COMPILADOR_EFEITOS.md). Resultados de compilação, testes e instalação constam no [progresso](PROGRESSO.md).

**0.10.0 instalada no S23:** 195 testes unitários e 25 instrumentados aprovados, lint sem erros. Três decks, uma partida, 77 referências bilíngues e preferências preservados. Nenhuma partida real foi excluída durante os testes.

## Entrega anterior — 0.9.0 · Reconhecimento automático nativo

Ao baixar as cartas de um deck, o aplicativo conserva os dados estruturados em inglês, reconhece regras inteiramente suportadas e habilita sua execução sem cadastrar cada impressão no código. O reconhecimento é refeito localmente ao carregar o cache; português continua disponível para consulta e não altera a lógica. Não há editor manual, modelo generativo ou serviço de IA.

O interpretador inicial cobre Energias Básicas reconhecidas, Pokémon sem habilidades/regras especiais com ataques de dano fixo, Treinadores com compras/buscas simples e reimpressões de 27 textos completos já revisados. Custos, primeiro turno, Apoiador, evolução, tipos, Prêmios e zonas virtuais continuam sujeitos ao motor. **Uma cláusula desconhecida bloqueia a carta inteira; não há suporte automático a qualquer deck.** O motivo aparece ao consultar a carta.

Para decks já baixados na versão anterior, use **Configurações → Atualizar cartas dos decks salvos** uma vez para obter os campos estruturados. Depois, as regras reconhecidas funcionam offline. Cartas dentro das famílias compreendidas deixam de exigir recompilação; mecânicas novas ainda exigem ampliar o interpretador. [Funcionamento, limites e testes](docs/RECONHECIMENTO_AUTOMATICO.md).

0.9.0 instalada no S23: **178 testes unitários e 22 instrumentados aprovados**, lint sem erros. Três decks e uma partida original preservados, com 77 referências PT/EN atualizadas. Dialga passou de 1/60 para 25/60 cartas executáveis, incluindo 24 reconhecidas automaticamente; continua pendente pelas demais cartas.

## Entrega anterior — 0.8.0 · BOT com baralho virtual

Novas partidas usam um baralho virtual do BOT: o aplicativo embaralha, compra sete cartas, resolve mulligans, escolhe Ativo/Banco e separa seis Prêmios. As 60 cartas físicas do BOT ficam organizadas para retirar somente as cartas indicadas nas jogadas públicas. O jogador mantém seu próprio deck físico e informa apenas informações públicas.

Compras, buscas, consultas ao topo, embaralhamentos, recuperação para o deck, trocas de mão e Prêmios do BOT agora usam zonas virtuais persistidas. A estratégia Kotlin e seus três níveis continuam escolhendo exclusivamente ações legais; **o decisor não recebe a ordem virtual, a semente nem identidades dos Prêmios**. Cada movimento público continua exigindo confirmação física. Decisões propostas são salvas para retomada, e desfazer restaura também a ordem do baralho.

O modo por tabela e os campos de mão inicial do BOT foram retirados da criação de novas partidas. Partidas antigas permanecem acessíveis no fluxo original; não há conversão que invente a ordem de um baralho físico existente. Nenhum deck ou registro do usuário foi removido.

**Cobertura atualizável:** o download salva referências PT/EN; efeitos executáveis chegam por atualizações do aplicativo, com catálogo validado, capacidades explícitas e testes de regressão. Importar outra lista continua permitido. Cartas sem implementação aparecem como pendências e bloqueiam novas partidas automatizadas. Não há suporte genérico a todos os decks. Veja [baralho virtual e ampliação do motor](docs/BOT_BARALHO_VIRTUAL.md).

Validação da 0.8.0: **instalada no S23 Ultra**, **165 testes unitários e 20 instrumentados aprovados**, lint com zero erros e 14 avisos. Backup antes/depois conferido: três decks, uma partida original e 77 referências PT/EN preservados. Corrigido o desfazer de uma decisão para restaurar também o histórico estratégico. Capturas da tela inicial e da preparação verificadas no aparelho.

## Entrega anterior — 0.7.0 · BOT estratégico Kotlin

O adversário do **motor validado** agora usa `BotDecisionProvider` e avaliação estratégica local: prepara Ativo/reserva, escolhe Energias úteis, considera nocautes/Prêmios, recursos e ameaças públicas, e explica a decisão com pontuação. Aprendiz avalia o imediato; Intermediário e Competitivo fazem busca curta e projeções condicionais de até um e dois turnos próprios, respectivamente. O cálculo usa apenas cartas conhecidas e para quando depende de compras, buscas ou outros dados físicos ainda não informados.

Sem Gemma, modelo generativo, backend, assinatura ou serviço externo para decidir. A geração das ações e a avaliação rodam fora da interface, com limite de trabalho. O BOT seleciona somente IDs da lista legal; o app verifica a ação e o estado novamente antes de confirmar. Estratégia por deck e histórico tipado são persistentes; texto livre e informações ocultas humanas não entram no decisor. [Contrato, funcionamento e limitações](docs/BOT_ESTRATEGICO_KOTLIN.md).

O desenvolvimento de **Regras e dados • mesa física** está pausado por solicitação do usuário, com código e registros preservados. A cobertura automática do motor continua nas 51 definições reais existentes; o novo decisor não implementa efeitos de cartas externas apenas por terem sido baixadas. Tablet e provedor generativo opcional seguem para etapas futuras.

**0.7.0 instalada no S23:** `connectedDebugAndroidTest testDebugUnitTest lintDebug assembleDebug` aprovados, **145 testes unitários e 18 instrumentados**, zero erros e 14 avisos de lint. Medição de 20 avaliações de um cenário no S23: mediana 6 ms, p95 11 ms, máximo 12 ms. Três decks, uma partida e 77 referências bilíngues foram preservados; backups antes/depois conferidos. Consulte o [progresso](PROGRESSO.md).

## Entrega anterior — 0.6.0 · BOT Offline por regras e dados

Adaptação dos itens 1 a 11 de **Pokémon TCG — Modo Solo de Treinamento**, no chat indicado pelo usuário. Em **Nova partida → Regras e dados • mesa física**, decks reais de 60 cartas identificadas podem iniciar treino sem exigir uma implementação específica de cada efeito. A lista Dialga importada no S23 é o caso de regressão; o funcionamento é genérico para referências disponíveis, não restrito a ela.

O BOT propõe movimentos usando sua mão informada, campo público, prioridades por dificuldade e D6 nos empates. O usuário confere os requisitos nas cartas, executa fisicamente e registra a resolução nos painéis. Ataques, custos e efeitos desconhecidos não são declarados como automaticamente validados. Propostas impossíveis podem ser descartadas com motivo; compras, resolução e Checape têm confirmação explícita. Atacante principal opcional, guia dos onze itens, histórico e sugestão de progressão estão disponíveis.

**Motor validado • cartas cobertas** preserva o funcionamento anterior para Mega Lucario/Dragapult e o catálogo selecionado. Decks, referências bilíngues, preferências e partidas antigas continuam no mesmo armazenamento. IA e tablet permanecem adiados.

Veja [como jogar e as limitações](docs/MODO_OFFLINE_REGRAS_DADOS.md) e o [progresso](PROGRESSO.md). **0.6.0 instalada no S23:** `connectedDebugAndroidTest testDebugUnitTest lintDebug assembleDebug` aprovados, **122 testes unitários e 15 instrumentados**, zero erros e 14 avisos de lint. Backup antes/depois confirmou os três decks com payloads idênticos, nenhuma sessão anterior e as 77 referências bilíngues preservadas. Nenhuma fixture temporária permaneceu no banco. A partida física completa ainda requer avaliação do usuário.

## Entrega anterior — 0.5.0 · efeitos Mega Lucario/Dragapult · prioridade S23 Ultra

O desenvolvimento prioriza o **S23 Ultra**. As duas listas exatas de Mega Lucario e Dragapult fornecidas pelo usuário agora têm definições de regras implementadas e passam pela validação que habilita a seleção para jogar. Custos, buscas, alvos, moedas e compras são resolvidos por etapas com movimentos físicos confirmados. A criação de decks fictícios foi removida da interface; os registros antigos continuam preservados. Tablet e IA seguem adiados.

Cobertura atual: as **44 impressões das listas do usuário**, além do conjunto inicial, totalizando 51 definições reais após deduplicar as impressões compartilhadas. [Efeitos, limites e testes](docs/EFEITOS_DECKS_USUARIO.md). O [catálogo online/offline](docs/CATALOGO_OFFLINE.md) continua separado: baixar outra carta não habilita automaticamente seus efeitos.

**APK 0.5.0 instalado e validado no S23:** `app/build/outputs/apk/debug/app-debug.apk`. Os dez testes instrumentados passaram no SM-S918B/Android 16 após a reconexão, incluindo seleção dos decks reais e os novos fluxos de efeitos. Os dois decks anteriores e o cache bilíngue foram preservados.

### Consultar suas listas

1. Em **Meus decks**, cole a lista e informe um nome. **Conferir importação** consulta os dados locais, sem rede.
2. Toque **Consultar cartas online e salvar offline** com conexão. O app baixa as identidades distintas nas duas línguas, sem enviar a lista inteira ou estados de partida. Ao salvar o deck, seus identificadores e nomes originais permanecem intactos.
3. Abra **Ver cartas e efeitos** no deck salvo e toque numa carta para ler os textos. Os dados baixados sobrevivem ao fechamento do app e ficam disponíveis offline. Dados ausentes exigem conexão; o app não os inventa.
4. Em **Configurações → Idioma das cartas**, escolha **Português** ou **English**. Português ausente na fonte usa inglês com aviso no detalhe. Nomes baixados também são usados na preparação e nos painéis da mesa; instruções/auditoria do motor mantêm os textos do catálogo implementado.
5. **Atualizar cartas dos decks salvos** faz uma atualização explícita, inclusive de traduções. Falhas de rede preservam o cache existente. Não há download de todas as cartas do jogo nem atualização em segundo plano.

As listas de [Mega Lucario](docs/examples/mega-lucario-usuario.txt) e [Dragapult](docs/examples/dragapult-usuario.txt) agora podem ser selecionadas para treino livre de 60 cartas. Isso não certifica formato/rotação ou todas as possíveis variantes desses arquétipos; outras impressões continuam exigindo suporte próprio.

### Recursos implementados

- Kotlin, Compose, Material 3 e navegação local entre início, decks, preparação, mesa, histórico, configurações e sobre.
- Criar, editar, excluir e importar decks locais com Room; nomes originais e números como `002` e `097` permanecem textuais. Linhas inválidas e conflitos de identificador são informados. Decks incompletos podem ser salvos para edição, mas não iniciam partidas.
- Contagem por categoria conhecida ou não resolvida. Limites não são deduzidos do texto ou de tradução de nomes.
- Resolução por coleção/número contra catálogo revisado e regras automaticamente reconhecidas, preservando número e nome originais. Nomes PT/EN vêm das referências; nomes desconhecidos não são traduzidos automaticamente. Variantes textuais `63`/`063` compartilham identidade sem alterar o identificador importado.
- Criação de decks fictícios removida da interface. O motor legado permanece apenas para compatibilidade com registros e testes anteriores; a preparação oferece decks reais.
- Seleção de dois decks, dificuldade e jogador inicial; checklist físico/virtual, compensações por mulligan e campo público humano. Mão, Ativo e Banco iniciais do BOT são preparados pelo aplicativo.
- Painel de ambos os lados: Ativo, Banco, dano, Energias, condições, Prêmios, contagem conhecida do deck, tamanho do descarte e Zona Perdida.
- Compras físicas humanas informadas e compras virtuais do BOT, Básicos no Banco, uma Energia manual por turno com tipo explícito, evolução, recuo com escolha de pagamento, ataques selecionados e dano no atacante. Nocautes simultâneos descartam a pilha de evolução e resolvem os Prêmios de ambos antes das promoções/vitória.
- Potion cura até 30 de dano de alvo próprio ferido; Switch troca o Ativo sem gastar recuo normal; Nemona respeita Apoiador/primeiro turno e compra até três cartas disponíveis, virtualmente para o BOT e com registro físico para o jogador. Esgotar o deck por efeito não é derrota por compra inicial.
- Condições especiais informadas com motivo/auditoria; Adormecido e Paralisado restringem ataque/recuo, Confusão exige moeda física informada, e o Checape resolve Envenenado, Queimado, Adormecido e Paralisado. Moedas não são escolhidas pelo BOT e uma proposta cancelada exige nova informação.
- BOT Offline com três prioridades de dificuldade, escolha entre ações legais enumeradas e desempates D6 auditados. A proposta exige confirmação após o movimento físico. Semente disponível no domínio para testes reprodutíveis.
- Mão do jogador desconhecida: suas cartas são informadas somente ao serem jogadas publicamente. Cartas compradas e Prêmios do jogador permanecem privados. O sistema administra compras/Prêmios virtuais do BOT e mantém sua ordem inacessível ao decisor.
- Histórico com horário, turno e origem; estados, decks usados e até 30 estados para desfazer são salvos no Room. O desfazer mantém a trilha de auditoria e exige reverter também as cartas físicas.
- Correção assistida do painel do jogador com motivo obrigatório, encerramento assistido, D6 avulso e registro de efeito não suportado. Efeitos pendentes bloqueiam decisões até o usuário registrar a reconciliação física.
- Preferências em DataStore, incluindo idioma de cartas. Modo IA indisponível; a rede serve apenas às consultas públicas de catálogo solicitadas pelo usuário.
- Painéis lado a lado em largura a partir de 700 dp, tema claro/escuro, rolagem, áreas seguras e controles de toque. Validação inicial realizada no S23 Ultra em retrato/paisagem; tablet e acessibilidade completa ainda pendentes.

## Treinar no S23

Novas partidas usam o **BOT com baralho virtual**, com listas integralmente cobertas pelo motor revisado ou pelo reconhecimento automático. O botão **Preencher exemplo real de treino (60)** carrega uma lista auxiliar; o [exemplo em texto](docs/examples/treino-real-60.txt) não é lista competitiva ou sugestão de compra. A mesma lista pode representar dois decks físicos distintos. A 0.9.0 está instalada e passou nos 22 testes instrumentados no S23.

Para jogar:

1. Em **Meus decks**, importe e salve as listas reais. Os decks existentes são resolvidos novamente pelo catálogo de regras ao abrir a versão nova; não é necessário apagá-los e recriá-los.
2. Em **Nova partida**, selecione decks, dificuldade e jogador inicial. Prepare seu próprio deck físico e organize o inventário de 60 cartas do BOT. Toque em **Preparar baralho virtual do BOT**, coloque os Pokémon iniciais indicados na mesa, informe seu campo público/compensações e confirme o checklist.
3. Na mesa, registre suas compras físicas sem informar identidades. Compras e Prêmios do BOT são virtuais e automáticos; não separe uma pilha física embaralhada para ele.
4. Solicite a decisão BOT, execute fisicamente o movimento público indicado e confirme. Retire cartas do organizador quando entrarem em campo/descarte; devolva ao organizador cartas que retornarem à mão ou ao deck virtual.
5. Registre moedas físicas quando solicitadas. Efeitos não suportados usam registro assistido e bloqueio até reconciliação; nenhum efeito ausente recebe funcionamento inventado. Decks com pendências não iniciam a nova automação.
6. Feche e reabra o app; use **Continuar partida** para a partida não encerrada mais recente ou **Histórico** para escolher outra. Partidas guardam os decks usados, mesmo se os cadastros forem excluídos posteriormente.

Nas novas partidas, buscas e habilidades que olham o topo usam somente as cartas efetivamente na zona virtual correspondente. Partidas antigas mantêm o registro físico de compras/buscas/topo e não recebem ordem virtual inventada. Partidas reais anteriores à 0.5.0 pedem apenas a contagem pública da mão humana ao retomar.

## Ambiente configurado neste workspace

| Ferramenta | Versão/caminho |
| --- | --- |
| JDK | Temurin 17.0.20.1+1 — `%USERPROFILE%\AndroidDev\jdk-17` |
| Android SDK | `%USERPROFILE%\AndroidDev` |
| Gradle Wrapper | 8.11.1 |
| Android Gradle Plugin | 8.9.2 |
| Kotlin, plugins Compose/Serialization/KAPT | 2.1.20 |
| Compose BOM estável | 2025.03.00 |
| Activity Compose | 1.10.1 |
| Lifecycle | 2.9.2 |
| Room | 2.7.2 |
| DataStore Preferences | 1.1.7 |
| kotlinx.serialization JSON | 1.8.0 |
| JUnit | 4.13.2 |
| AndroidX Test runner / ext:junit | 1.6.2 / 1.2.1 |
| compileSdk / targetSdk / minSdk | 35 / 35 / 26 |
| Build Tools | 35.0.0 |

O Wrapper é oficial e não requer uma instalação global do Gradle. O checksum do ZIP foi corrigido e comparado com a [publicação oficial](https://services.gradle.org/distributions/gradle-8.11.1-bin.zip.sha256):

```text
ZIP: f397b287023acdba1e9f6fc5ea72d22dd63669d59ed4a289a29b1a76eee151c6
JAR: 2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046
```

`local.properties` aponta para o SDK desta máquina e é ignorado no Git. `.vscode/settings.json` configura os próximos terminais do VS Code. O script `scripts/gradle.ps1` também encontra o JDK/SDK em `AndroidDev`, define caches do Gradle e diretório Android dentro do workspace e chama o Wrapper, preservando seu código de saída. Não altera variáveis permanentes do Windows.

### Build e testes no PowerShell

Na raiz do projeto, mesmo em um terminal antigo que ainda não herdou as variáveis:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/check_environment.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/gradle.ps1 --version
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/gradle.ps1 assembleDebug testDebugUnitTest lintDebug
# Com o S23 conectado, desbloqueado e autorizado no ADB:
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/gradle.ps1 connectedDebugAndroidTest
```

Ou configure o terminal e use diretamente os comandos solicitados no arquivo mestre:

```powershell
$env:JAVA_HOME = Join-Path $env:USERPROFILE 'AndroidDev\jdk-17'
$env:ANDROID_HOME = Join-Path $env:USERPROFILE 'AndroidDev'
$env:ANDROID_USER_HOME = Join-Path (Get-Location) '.android'
$env:GRADLE_USER_HOME = Join-Path (Get-Location) '.gradle-user-home'
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
```

O primeiro build requer internet para ferramentas/dependências. O aplicativo usa `INTERNET` para o catálogo HTTPS; o cache e o treino suportado funcionam offline. No VS Code, `Ctrl+Shift+B` executa a tarefa de build.

- APK de depuração: `app/build/outputs/apk/debug/app-debug.apk`.
- Relatório JUnit: `app/build/reports/tests/testDebugUnitTest/index.html`.
- Relatório lint: `app/build/reports/lint-results-debug.html`.
- Relatório instrumentado: `app/build/reports/androidTests/connected/debug/index.html`.

### Instalação por ADB

Habilite a depuração USB no aparelho, conecte-o e autorize o computador:

```powershell
& "$env:USERPROFILE\AndroidDev\platform-tools\adb.exe" devices
& "$env:USERPROFILE\AndroidDev\platform-tools\adb.exe" install -r .\app\build\outputs\apk\debug\app-debug.apk
& "$env:USERPROFILE\AndroidDev\platform-tools\adb.exe" shell am start -n br.com.solotrainer/.MainActivity
```

Com múltiplos aparelhos, acrescente `-s SERIAL` antes do comando ADB. O APK usa assinatura de depuração; nenhum release foi publicado.

### Recriar as ferramentas em outra máquina

Instale um [JDK Temurin 17 para Windows](https://adoptium.net/temurin/releases/?version=17) e baixe as [Android Command Line Tools oficiais](https://developer.android.com/studio#command-tools). Organize `cmdline-tools/latest/bin/sdkmanager.bat` dentro do SDK. Com `JAVA_HOME` e `ANDROID_HOME` definidos, leia e aceite interativamente as licenças, se concordar, e instale:

```powershell
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat" --sdk_root="$env:ANDROID_HOME" --licenses
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\sdkmanager.bat" --sdk_root="$env:ANDROID_HOME" 'platform-tools' 'platforms;android-35' 'build-tools;35.0.0'
```

Ajuste `local.properties` para o SDK local usando barras normais, por exemplo `sdk.dir=C:/Android/Sdk`. Android Studio não é necessário como editor.

## Validação anterior — 0.5.0

- JDK, SDK 35, Build Tools, licenças e Gradle 8.11.1 encontrados; diagnóstico de ambiente aprovado.
- `scripts/gradle.ps1 assembleDebug testDebugUnitTest lintDebug`: **BUILD SUCCESSFUL**, inclusive após as correções encontradas no teste por USB.
- **103 testes unitários aprovados**, sendo 42 novos cenários das listas do usuário: início de partida, ACE SPEC, custos e buscas, habilidades, ferramentas, efeitos de ataques, devolução, Prêmios, contagem pública, snapshots e opções físicas de busca.
- Lint: **zero erros, 14 avisos**. Onze apontam versões mais novas de dependências, incluindo as de instrumentação; os demais tratam de KAPT/KSP, qualificador de SDK e ícone monocromático opcional. As versões fixadas foram mantidas após build/testes bem-sucedidos; a migração de ferramentas será uma alteração separada.
- APK de depuração assinado. A versão 0.4.0 adiciona somente `INTERNET` às permissões anteriores, sem câmera; tráfego HTTP sem TLS desabilitado.
- S23 Ultra SM-S918B, Android 16, conectado por USB: instalação/atualização, navegação, importação com `002`, persistência de decks/preferências, preparação, compra BOT informada, proposta/confirmação/desfazer, D6, histórico e retomada após encerrar o processo exercitados na interface. Nenhum marcador de crash do app no buffer consultado.
- Corrigidos no aparelho: linha inteira das opções/checklist acionável, rolagem até o formulário ao editar deck e abertura das telas no início da rolagem. APK corrigido instalado preservando os dados.
- [Relatório do teste no S23 Ultra](docs/TESTE_S23_ULTRA.md). Capturas locais e metadados estão em `artifacts/device/`, ignorados no Git. O auxiliar `scripts/device_ui.ps1` restringe os toques a telas visíveis do pacote do app.
- **0.5.0: dez testes instrumentados aprovados no S23**, sem falhas ou erros. Incluem os sete cenários anteriores e três novos: seleção dos dois decks sem criação fictícia, contadores após recriação da Activity e cartas do topo antes da escolha BOT. `connectedDebugAndroidTest`: BUILD SUCCESSFUL. Backup antes/depois confirmou os dois decks existentes com payloads exatamente iguais, nenhuma sessão anterior e 44 referências bilíngues preservadas. Nenhuma fixture temporária ficou no banco.
- Catálogo das listas Mega Lucario/Dragapult: **44/44 identidades distintas baixadas em português e inglês**, sem conflitos de nomes. Backup anterior e comparação após os testes confirmaram que os dois decks existentes foram preservados exatamente na migração; o aparelho não tinha sessões anteriores. `scripts/verify_app_backup.py` permite repetir a comparação local sem restaurar/apagar dados.
- Incidente na validação: o runner Gradle inicialmente desinstalou o app ao terminar e os dados locais anteriores foram removidos. A versão 0.3.0 foi reinstalada. `android.injected.androidTest.leaveApksInstalledAfterRun=true` agora está fixado em `gradle.properties`; a suíte passou novamente e manteve o aplicativo instalado. Um exemplo de 60 cartas foi salvo pela interface antes de nova execução e permaneceu disponível após os quatro testes e reinício do processo. A limpeza dos cenários não usa exclusão geral do banco.
- Sem emulador instalado neste SDK. Testes no Tab FE ficam adiados; TalkBack, tema claro, fontes alternativas e partidas completas com cartas físicas ainda não constituem cobertura integral.

## Arquitetura e arquivos principais

```text
app/src/main/java/br/com/solotrainer/
  MainActivity.kt                 entrada e injeção simples
  ui/TrainerViewModel.kt          StateFlow, eventos, gravação e revalidação de propostas
  ui/SoloTrainerApp.kt            início, decks, preparação, histórico e preferências
  ui/MatchScreen.kt               painel adaptável e confirmação de movimentos físicos
  ui/Theme.kt                     tema Material 3
  data/PreferencesRepository.kt   DataStore
  data/TrainerDatabase.kt         Room, DAOs, decks e snapshots de partidas
  domain/Models.kt                estado canônico, ações, resultados e visão filtrada
  domain/DeckImporter.kt          leitura textual e validação estrutural
  domain/DemoCatalog.kt           catálogo sintético e decks fictícios
  domain/CardCatalog.kt           identidades reais e referências verificadas
  domain/ExpandedCatalog.kt       definições explícitas das 44 impressões das listas
  domain/DeckEffects.kt           custos, buscas, habilidades e continuações persistentes
  domain/EffectDescriptions.kt    instruções físicas por efeito
  domain/SelectedRulesEngine.kt   transições do catálogo real selecionado
  domain/RulesSupport.kt          custos, dano, resoluções e projeção de ator
  domain/TrainingSession.kt       preparação, snapshots e desfazer auditado
  domain/TrainingRulesEngine.kt   transições determinísticas limitadas
  domain/OfflinePolicy.kt         política anterior e desempates D6 compatíveis
  domain/BotDecisionProvider.kt   contrato, estratégia, orçamento e histórico tipado
  domain/KotlinStrategicBot.kt    avaliação estratégica local e projeções limitadas
app/schemas/                     schemas Room v1/v2 e migração explícita 1→2
app/src/test/                    importador, regras sintéticas, informação e snapshots
app/src/androidTest/             cenários Compose + Room no S23
scripts/                         diagnóstico e execução do Wrapper
.vscode/                         tarefas e variáveis do terminal
```

Fluxo unidirecional: Compose emite eventos, ViewModel valida e grava antes de publicar o novo estado, repositório persiste em Room; preferências passam por DataStore. Operações de alteração são serializadas pelo ViewModel. `CardCatalogRepository` coordena cache e resolução; `TcgdexRemote` usa HTTPS GET com limites de tamanho/tempo e sem chaves. Não há cliente IA ou Hilt.

Room guarda tabelas separadas de decks, partidas e cache de catálogo. A migração 1→2 cria apenas a tabela do cache e preserva as anteriores. O payload de partida mantém snapshot, histórico e pilha limitada de desfazer atomicamente. Schemas exportados; nenhuma recriação destrutiva. Texto do editor, checklist ainda não confirmado e proposta BOT sobrevivem à rotação no ViewModel, mas precisam ser refeitos após morte do processo; partidas confirmadas e catálogo baixado já estão persistidos.

`BotViewProjector` permite painéis públicos, turno/ator de resolução, cobertura, mão própria do BOT e os modificadores públicos implementados (Estádio, bônus do turno, habilidades usadas e momento dos nocautes). Histórico livre, observações, justificativas de correção e listas completas dos decks não integram a projeção. O novo histórico estratégico contém somente campos tipados das ações confirmadas do próprio BOT. O motor enumera ações; o provedor escolhe; a confirmação verifica novamente a ação e o estado da proposta. Jogadas de cartas da mão humana não são entradas do BOT.

## Limites do modo anterior e segurança

As regras do motor descritas abaixo se aplicam ao modo anterior. No modo Gemma, os efeitos são interpretados pelo modelo e as operações são verificadas quanto à estrutura, referências e inventário; isso não certifica a legalidade da interpretação. Consulte [os limites do modo Gemma](docs/GEMMA_LOCAL.md).

O motor legado de demonstração é preservado para retomar as partidas 0.2.0. Partidas reais usam `selected-real-v1`; metadados e efeitos vêm do catálogo local, nunca do texto livre importado. Valores de Prêmio são explícitos por definição. O primeiro turno global não permite atacar nem jogar Apoiador; evolução bloqueia o primeiro turno de cada jogador e o turno de entrada/última evolução. A posse de cartas do jogador continua sendo declaração física.

Habilidades, Estádio e Ferramentas **das duas listas fornecidas** têm efeitos explícitos; cartas externas, Energias especiais e outros modificadores continuam bloqueados. Empates por vitórias simultâneas pedem um jogo de desempate separado, sem criá-lo automaticamente. A correção assistida não edita todas as zonas nem cria Energias tipadas a partir de contagens; use desfazer para registros incorretos. A contagem pública da mão humana é mantida sem armazenar suas identidades. Buscas e moedas são declarações físicas verificadas apenas quanto às restrições representadas no motor.

Uma lista de 60 cartas não é automaticamente legal em torneio. O validador confere o catálogo, limites por identidade, exceção de Energias básicas e presença de Básico para treino livre; **não verifica rotação, banimentos ou formato competitivo**. Nomes fora dos aliases conhecidos exigem correção explícita. Decks fictícios seguem verificação própria; nenhum conjunto admite bypass de quantidade ou legalidade por dificuldade.

Referência principal confirmada em 15/10/2026: livro oficial PT-BR **ME05, última atualização julho/2026**, indicado pela [página oficial de como jogar](https://tcg.pokemon.com/en-us/how-to-play/) e [disponível no CDN vinculado por ela](https://d1i787aglh9bmb.cloudfront.net/assets/img/global/tcg-rulebook/ME05_Web_Rulebook_pt-br.pdf). A edição antiga ME02 de novembro/2025 não rege os novos cenários. [Fontes, hash e cobertura por carta](docs/MARCO_2_REGRAS.md).

Sem chave secreta, telemetria ou câmera. Apenas coleção/número e idioma das consultas públicas vão à TCGdex por HTTPS, junto aos metadados normais da conexão; listas completas, mãos, partidas e justificativas não são enviadas. Links de fonte/Limitless abrem no navegador por ação explícita. Backup automático Android desativado. Banco/cache/preferências ficam no armazenamento privado do aplicativo. O BOT Kotlin não exige backend; um futuro provedor remoto opcional deverá proteger suas chaves no servidor.

Referências das ferramentas: [AGP/Gradle/JDK](https://developer.android.com/build/releases/agp-8-9-0-release-notes), [Kotlin](https://kotlinlang.org/docs/releases.html), [Compose BOM](https://developer.android.com/develop/ui/compose/bom), [Room 2.7.2 e KAPT](https://developer.android.com/jetpack/androidx/releases/room), [Serialization 1.8.0](https://github.com/Kotlin/kotlinx.serialization/releases/tag/v1.8.0).

## Próximos marcos

1. Acompanhar partidas físicas completas dos três novos decks e do BOT Virtual; registrar interações ainda não cobertas pelos cenários automatizados.
2. Validar transferência por compartilhamento entre dois aparelhos físicos e navegação completa com TalkBack.
3. Ampliar handlers Kotlin somente com referências verificadas e testes de regras, BOT, persistência e conservação; preservar partidas e conhecimento existentes.
4. Repetir a inspeção física no S23 quando disponível. Gemma permanece encerrado; o motor Kotlin offline é a implementação vigente.

# Mewtwo da Equipe Rocket — Gustavo

Entrega concluída: Android 0.20.20/código 51 e Windows 0.2.10. Data: 14/11/2026.

## Lista e cobertura

Variante adicional `preset-mewtwo-rocket-gustavo-v1`, nome Mewtwo da Equipe Rocket — Gustavo. Mantidas as 60 cartas e 24 referências do arquivo original: 14 Pokémon, 34 Treinadores, 12 Energias. Original preservado em `docs/examples/mewtwo-rocket-gustavo-original.txt`; lista PT distribuída em `app/src/main/assets/presets/mewtwo-rocket-gustavo.txt`.

Não substitui Batalha de Liga ou Rocket Limitless. Mantém separadas Maca Noturna MEG173 e SFA61 e as seis Energias Planta MEE1. Biblioteca passa de 16/226 para 17 decks e 230 referências PT/EN/artes PT.

| Impressão nova | Handler/capacidade existente | Equivalente revisado |
|---|---|---|
| PRE102 Kit Caça-inseto | bug-set / janela privada das sete primeiras / até duas cartas Planta | TWM143 |
| MEG173 Maca Noturna | stretcher / recuperação de Pokémon ou Energia básica | SFA61 |
| PRE117 Cinturão Máximo | maximum-belt / +50 antes de Fraqueza e Resistência contra ex Ativo / ACE SPEC | TEF154 |
| MEE1 Energia Planta | Energia básica GRASS, limite60 | MEE9 |

Os efeitos EN e PT dos três Treinadores foram comparados literalmente com rulesJson dos equivalentes e são idênticos. Native CardDefinitions equivalentes verificadas nos testes. Não foram adicionados executores ou inventadas cláusulas. A cobertura continua limitada ao motor selecionado, sem declarar implementação de todas as regras/cartas ou legalidade competitiva.

## Referências e imagens

Quatro documentos originais PT/EN e metadados de origem em `artifacts/references/gustavo`. Três artes exatas do TCGdex PT; Energia MEE1 sem arte no TCGdex foi obtida da mesma impressão no Limitless, em PNG original PT e número001, visualmente conferida. Nenhuma troca de impressão para compensar falta de arte.

O provedor chama MEE1 de Energia de Grama; o nome de apresentação foi uniformizado para Energia Planta, mantendo payload original/rulesJson e alias do provedor. Tipo mecânico GRASS confirmado pela impressão. Imagens e dados têm uma origem editável nos assets Android e são empacotados pelo game-data no Windows.

Fontes: [PRE102](https://limitlesstcg.com/cards/PRE/102), [MEG173](https://limitlesstcg.com/cards/MEG/173), [PRE117](https://limitlesstcg.com/cards/PRE/117), [MEE1](https://limitlesstcg.com/cards/MEE/1). Payloads TCGdex preservados como evidência.

## Arquitetura e compatibilidade

Novo RocketGustavoCatalog no motor único shared; CardCatalog inclui registros e aliases. Os handlers, pontuações do BOT e regras antigas permanecem inalterados. Sem migração de schema (Room3/SQLite2).

Android usa o instalador aditivo existente: novo manifesto detectado por digest, marcadores anteriores respeitados, sem duplicar composição já importada, substituir edições ou recriar exclusões. Definições de uma lista importada são resolvidas pelo conhecimento nativo disponível sem alterar o registro original.

Windows usa união deduplicada por composição em biblioteca e preparação; mantém ordem dos presets e nome/ID personalizado quando a lista é idêntica. Não apaga registros de usuário. Decks diferentes continuam separados.

## Testes e falhas encontradas

Novos testes cobrem fonte original EN e lista PT, equivalência de quatro impressões, ACE SPEC, Cinturão antes da Fraqueza, recuperação sem Energia especial, Kit restrito às sete primeiras e limite de duas escolhas, salvamento/retomada, dificuldades do BOT, actionId legal, conservação, snapshots, anexação/desfazer e deduplicação.

Teste Room em memória exercita atualização com lista previamente importada e dados não validados, nome editado, cache das novas referências, segunda instalação, exclusão e partida salva intacta. Testes existentes passaram a verificar os 17 decks, 230 imagens e 51 sessões nas três dificuldades (contagem calculada a partir da biblioteca).

Primeira bateria falhou em expectativa antiga de 48 sessões (agora51) e no teste existente de Ciente: ganho e voz estavam corretos, mas evento de parada não era entregue. Inspeção encontrou que falha de substituição do arquivo control.json encerrava a tarefa antes de gravar o evento. Corrigida entrega de áudio com tentativas de IO, evento independente da falha de controle e mensagem de erro visível; teste nativo injeta AccessDenied na gravação do controle e exige interrupção mesmo assim. Esta correção é de IO Desktop, não modifica estratégia/regras. Na segunda bateria, áudio passou (incluindo falha de IO injetada), mas o setup de um teste Compose ainda aguardava exatamente16 decks/226 referências; corrigido para obter as quantidades do manifesto, mantendo os testes de integridade17/230. Terceira bateria completa aprovada.

Logs: `artifacts/validation/gustavo-final.stdout.log` (falhas) e `gustavo-final2.stdout.log` (repetição). Instrumentação compilada, não executada; sem instalação automática ou alteração de dados reais.

## Preservação e arquivos

Backup completo verificado de 791 arquivos, manifesto `artifacts/validation/gustavo-backup.json`, SHA-256 `82513BC3E5C07C441516B753338CC1EF79072D440139C49DA38537057534C176`. Git ausente na raiz; preservação por backup de fontes, assets, documentos e chave. Releases, caches, builds e backups anteriores mantidos.

Arquivos principais: RocketGustavoCatalog.kt/CardCatalog.kt; assets de lista, referências, índice e quatro imagens; DesktopLibrary.kt/Main.kt/DesktopGameData.kt; DesktopAudio.kt e teste de falha de IO; testes de cobertura/partidas/Room/artwork e instrumentação; versões Gradle e instalador; scripts package_gustavo_deck.py e archive_gustavo_release.py. Documentação principal/multiplataforma atualizada com os resultados finais.

Empacotador exige igualdade dos arquivos anteriores de handlers, estratégia, banco e assinatura; 16 entradas de presets anteriores intactas, 226 referências/imagens antigas intactas e quatro novas adicionadas. Dados de usuário não entram no pacote portátil.

## Resultados finais e artefatos

**648 testes aprovados**: 597 Android, 43 Desktop, 8 shared, sem falhas/erros/ignorados. Lint zero erros/3 avisos reportados. Verificação offline: 17 decks/230 referências/artes, zero pendências. Novos testes passaram (seis de domínio, um de atualização Room e dois Desktop), além do teste de áudio reforçado. Log final `artifacts/validation/gustavo-final3.stdout.log`. Manifesto final `artifacts/validation/gustavo-release.json`, com APK, instalador/ZIP e SHA-256. Os testes são locais/sintéticos; nenhuma homologação física manual em dispositivo ou outro PC foi realizada nesta entrega.

Preservação verificada: 391 arquivos críticos anteriores byte a byte, 16 entradas de presets anteriores intactas, 226 referências/imagens anteriores intactas; APK mantém247 recursos antigos byte a byte fora dos três manifestos/índices atualizados. Estratégia e handlers não alterados.

- `artifacts\releases\solo-trainer-0.20.20.apk` — 32967420 bytes; SHA-256 `89811A05D12EBAD271CAF6B9A3B7B56E63A52650535BE913FBDFC764366E8C07`.

- `artifacts\releases\desktop-0.2.10\solo-trainer-desktop-0.2.10-installer.exe` — 93060096 bytes; SHA-256 `F946975B17A98FD8EF113723CC8FC7F1508E060092D385FE4D72185E57CA3056`.

- `artifacts\releases\desktop-0.2.10\solo-trainer-desktop-0.2.10-windows.zip` — 91277052 bytes; SHA-256 `155B09F74370488353918BEB00A24BE43223A924F6CDF62A63363FA9C7CF22F0`.

Assinatura APK SHA-256: `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`. Atualizar ambas as plataformas para usar/transferir a variante com suas novas impressões.

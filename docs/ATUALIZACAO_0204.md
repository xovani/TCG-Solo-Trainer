# Atualização 0.20.4 — Estádio, Itens e Ferramentas visíveis

## Comportamento

O Estádio aparece com nome e imagem na mesa de quem o jogou. Permanece visível enquanto `GameState.stadium` estiver em jogo, inclusive ao mudar de turno. Sai da apresentação ao ser removido ou substituído. Seu efeito continua acessível em Anexos e condições; a imagem abre a ampliação em português.

A mesa do BOT inclui a faixa **Itens recentes do BOT neste turno**, alimentada apenas pelo histórico tipado de jogadas confirmadas. Agrupa usos repetidos da mesma impressão. Continua visível durante escolhas, compras e Ciente, e encerra a faixa quando muda o turno. É um registro visual: não transforma cartas descartadas em permanentes e não indica duração adicional de efeito. Mãos, descarte, textos livres e propostas ainda não confirmadas não são usados para deduzir cartas jogadas. O histórico existente é limitado às últimas 64 decisões; o rótulo “recentes” reflete esse limite.

Ferramentas aparecem em miniatura, com nome, dentro do quadro do Pokémon. No Ativo ficam ao lado da carta; no Banco, abaixo. O anexo acompanha a instância nas trocas/recuos e desaparece quando a Ferramenta deixa de estar ligada. Descrição de acessibilidade identifica o Pokémon e sua posição. Todas as imagens permitem ampliação ao tocar e reutilizam o cache PT/offline existente.

## Arquitetura e compatibilidade

`ui/TableTrainerCards.kt`: seleção pura `botTurnItems`, apresentação do Estádio/Itens e miniatura `AttachedToolArtwork`. `PhysicalTablePanel` integra os componentes aos dois modos de mesa. `CardArtwork` aceita altura de miniatura sem alterar o carregamento ou a ampliação.

`TrainerViewModel.confirmPhysicalDecision` passa a registrar o identificador do Treinador físico confirmado no histórico tipado já existente. Isso permite exibir futuras jogadas de Item no Solo Guiado. Registros físicos antigos sem identidade tipada não são reconstruídos por suposição.

Sem mudanças no motor, custos, duração de efeitos, estratégia do BOT, contagem de cartas, schema Room, JSON da Central ou biblioteca de decks. Os quadros visuais não são novas zonas de cartas. Snapshots e desfazer usam os campos já existentes; a apresentação acompanha o estado restaurado.

Versão 0.20.4, código 35, Room 3. Mantém os 12 decks de 60 cartas, 192 referências e 192 imagens PT da 0.20.3. Não reintroduz decks que o usuário tenha excluído.

## Preservação e ambiente

Backup anterior à alteração: `artifacts/backups/before-0204-table-cards-20261105-003846.zip`, 505 arquivos, CRC verificado, SHA-256 `BC2EB518839126E92DB3ED3D7134F9A12B43F3DAEFD4FDD68C6676CB55B65F7C`. APK 0.20.3 preservado. Git não disponível nesta máquina; preservação feita por backup verificado e APK anterior.

Pasta de trabalho: `C:\Users\xovani\Documents\xovani\Projetos VScode\TCG Solo Trainer`. JDK/SDK e Wrapper existentes, compilação pelo alias curto configurado. Sem limpeza de caches, builds, artefatos ou assinaturas.

Tab S7 FE reconhecido como SM-T735, com 0.20.3/código 34. Backup consistente antes da atualização: `artifacts/backups/DEVICE_SERIAL-before-gameplay-20261105-004532.tar`. Há dez decks locais e uma partida; esses dados, incluindo exclusões anteriores, devem ser preservados. Testes de UI usam mesas sintéticas e bancos isolados.

## Validação

Concluída: build completo, **531 testes locais em 46 suítes**, zero falhas/erros/ignorados. Lint sem erros, três avisos anteriores. **37 testes instrumentados aprovados no Tab S7 FE**, incluindo os três cenários novos de cartas visíveis, as imagens PT offline, Central, modos de jogo, ações e biblioteca em banco isolado.

Testes acrescentados verificam seleção de Itens confirmados, ausência de uso de informações privadas, mudança de turno, agrupamento, persistência/desfazer e ciclo visual de Estádio/Ferramentas. Os testes de UI usam dados sintéticos. O teste que exige todos os presets na instalação real foi omitido para respeitar as exclusões do usuário; os 12 decks foram verificados em banco isolado.

Todos os registros de todas as tabelas do banco, os dez decks, a partida salva e as preferências do tablet ficaram **exatamente iguais** aos do backup anterior. Apenas `files/profileInstalled`, metadado do instalador de perfil Android, mudou durante a atualização; formato conferido. Backup final: `artifacts/backups/DEVICE_SERIAL-final-gameplay-20261105-005451.tar`. Comparação e hashes: `artifacts/audits/0204-tablet-preservation.json`.

Captura da mesa sintética: `artifacts/device/tab-s7fe-0204-trainer-cards.png`. Log: `artifacts/device/tab-s7fe-0204-instrumentation.txt`.

[APK completo 0.20.4](../artifacts/releases/solo-trainer-0.20.4.apk), 24.810.504 bytes, código 35. SHA-256: `07F4E79C99E42085D4BB9BB0350CF963B288155EED45C6211CF919E443584F2A`. Assinatura preservada: `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`. Todos os assets são idênticos aos da 0.20.3; motor, BOT, repositórios, schemas e chave foram comparados byte a byte com o backup.

Manifesto de validação e instrumentação arquivados ao lado do APK. A atualização foi instalada com `adb install -r`, sem desinstalação nem limpeza de dados. O S23 não foi instalado/testado nesta revisão; o aparelho escolhido foi o tablet.


# Atualização 0.20.3 — Decks e imagens na mesa

## Escopo e preservação

Versão Android 0.20.3, código 34, Room 3. Mantém o motor Kotlin e os modos Autônomo, BOT Virtual e Solo Guiado. Não adiciona IA generativa, scanner ou backend. Partidas e preferências não são apagadas. As imagens são apresentação pública; não participam das regras nem entram no estado salvo.

Antes das mudanças: backup `artifacts/backups/before-0203-six-decks-images-20261104-190731.zip`, 282 arquivos, CRC verificado. SHA-256 `08D8FE45B32CE400464FBE3792D2F36BA98A5EC341EC25425CCEB25CA668CAC5`. Inclui fontes, configurações e chave de assinatura. APK 0.20.2 e entregas anteriores preservados.

## Biblioteca distribuída

Seis listas fornecidas pelo usuário foram conferidas por coleção, número e quantidade, sem substituir impressões. Acrescentadas Dragapult Dudunsparce, Fúria Terrestre, Mega Lucario Competitivo, Mewtwo da Equipe Rocket — Limitless e Supremacia Dracônica. Legião de Ferro coincide com o preset Dialga e reutiliza seu ID/marker, sem duplicar a lista nem sobrescrever nomes e edições salvos.

Total: 12 decks distintos de 60 cartas (720 cópias), 192 referências PT/EN. São 52 novas referências nativas. Os originais estão em `docs/examples/novembro-2026`; comparação verificável em `artifacts/audits/0203-six-decks-integrity.json`.

O código do provedor de PBL é `me05`; referências inicialmente encontradas sob outro conjunto foram rejeitadas e preservadas em `artifacts/references/november-decks/rejected`, sem distribuição no APK. MEE 9 e 10 conservam a identidade da impressão e usam referências de Energia básica, sem trocar números para contornar ausência de dados do TCGdex.

## Imagens e português

192 artes em português acompanham o APK, em `assets/card-images/pt`, com índice de identidade, idioma, URL de origem e tamanho. Cerca de 13,2 MB de imagens. Fontes: TCGdex e CDN do Limitless, preservadas individualmente no índice. Não são artes geradas.

`CardArtworkRepository` prioriza assets, usa cache privado persistente para novas cartas e limita downloads a HTTPS e domínios permitidos, imagens PT, 2 MB por arquivo e decodificação com limites de dimensão. Cache de bitmaps de 8 MiB e concorrência limitada. Sem biblioteca adicional de imagens. Download e decodificação ocorrem fora da thread da interface.

Ativo e Banco mostram as imagens, com ampliação ao tocar. Nomes, energias, danos e informações necessárias continuam visíveis. Cartas desconhecidas mostram aviso; não se usa imagem inglesa como fallback. O comando de baixar/consultar cartas também tenta preparar as imagens do deck e informa quantas estão disponíveis offline. Para os presets não é necessário primeiro conectar à internet: suas artes já estão no APK.

A interface usa português para referências e imagens independentemente de uma preferência de idioma antiga. O campo histórico de preferência permanece legível, sem migração destrutiva. Uma referência PT ausente continua sendo uma limitação; o app não inventa tradução nem efeito.

## Motor e integração

`NovemberCatalog` contém os metadados revisados. `NovemberEffects` executa os novos efeitos pelas mesmas ações legais, continuações e validações. `DeckEffects`, `RulesSupport` e `SelectedRulesEngine` integram:

- Busca de Energias de tipos diferentes, divisão mão/anexo e embaralhamento (Plínio/Crispin); busca/evolução sem Habilidade por Salvador.
- Recuperação, compra, consulta ao topo, descarte e revelação de mão apenas quando exigida pelo texto.
- Bloqueio temporário de Itens por Budew; proteção por moeda de Dunsparce; bônus por promoção do Banco e Prêmios públicos do último turno.
- Cópia de ataque por Sudowoodo com resultado de moeda informado, preservando efeitos, custos textuais e restrições do ataque copiado.
- Fóssil como Item fora de jogo e Pokémon de 60 PV em campo; evolução, impossibilidade de recuar/receber condições, descarte voluntário sem Prêmio e retaliação por habilidade, respeitando bloqueio de habilidades.
- Novos Estádios com custos e limite por turno, incluindo encerramento do turno em Cidade de Lumiose e marcadores de Ruínas Perigosas.
- Reduções por Ferramentas, consumo da Fruta Haban e bônus de Faixa Máxima antes de Fraqueza/Resistência.

O BOT recebe apenas os novos índices públicos necessários. Não recebe imagens, ordem do baralho ou Prêmios ocultos. A função de avaliação foi adaptada somente para reconhecer as novas ações de Estádio, evitar descarte suicida do Fóssil e concluir descartes opcionais de Naveen; as prioridades estratégicas gerais são mantidas.

`GameState` guarda mapas com valores padrão para bloqueios, proteção, promoção, Prêmios do turno e origem das reivindicações. São serializados e participam do snapshot/desfazer. Índices temporários expiram; eventos permanecem no histórico. Nenhuma tabela Room foi alterada. O contrato externo da Central de Efeitos não ganhou operações novas: estes handlers são nativos.

## Ambiente movido

Pasta atual: `C:\Users\xovani\Documents\xovani\Projetos VScode\TCG Solo Trainer`.

Scripts e tarefas do VS Code derivam caminhos da localização atual; SDK/JDK permanecem em `AndroidDev`. `project_paths.ps1` permite usar um alias curto, sem mover o projeto. Python do Windows selecionado, sem dependência do QGIS. [Procedimentos e recuperação não destrutiva de cache](AMBIENTE_WINDOWS.md).

## Arquivos principais

Novos: `NovemberCatalog.kt`, `NovemberEffects.kt`, `CardArtworkRepository.kt`, `CardArtwork.kt`, `NovemberRulesTest.kt`, `CardArtworkRepositoryTest.kt`, assets dos cinco presets e 192 imagens, scripts de referências/empacotamento/imagens e de caminho curto.

Alterados: catálogo e aliases, cobertura, descrições, executor, modificadores, modelos públicos, BOT, ViewModel, MainActivity, apresentação de cartas e preferências de idioma na interface, resumo dos efeitos em vigor, biblioteca e testes que verificam quantidades distribuídas. Versão atualizada em `app/build.gradle.kts`. Documentação e auditorias acompanham a entrega.

## Limites e próximos passos

A cobertura é a das cartas e mecânicas implementadas; importar uma lista arbitrária não implementa automaticamente todos os efeitos. Cartas futuras e operações ausentes continuam bloqueadas ou sinalizadas. Imagens de novas cartas exigem fonte PT disponível e conexão para a primeira transferência. A ampliação é visual; não lê cartas por câmera nem interpreta imagens.

A assistência física preserva a privacidade da mão do jogador e solicita resultados físicos/revelações quando uma regra exige. O bônus de Presa Grande por Apoiador Ancestral depende dessa característica verificada na implementação do Apoiador; nenhuma carta desse tipo foi acrescentada às listas desta entrega.

A validação foi executada no S23 SM-S918B. O Tab S7 FE não foi conectado/testado nesta revisão. Não foram utilizados dados reais como massa de testes.

## Validação e entrega concluídas

- Build completo aprovado pelo novo caminho; 527 testes em 45 suítes, zero falhas/erros/ignorados. Lint: zero erros e três avisos anteriores.
- 35 testes instrumentados aprovados no S23, incluindo Central, seleção dos 12 decks, jogabilidade e imagens. Dois testes de imagem repetidos e aprovados após ajustar apenas a fixture sintética de contagem para 60 cartas. Captura: `artifacts/device/s23-0203-images-table-final.png`.
- As 192 imagens foram verificadas com Pillow e decodificadas offline pelo Android real. Ativo/Banco e ampliação confirmados na interface.
- APK instalado por atualização `adb install -r`, sem desinstalar nem apagar dados. Todos os registros anteriores do banco e a partida salva permanecem idênticos. DataStore de preferências preservado. Decks passaram de 7 para 12; referências/markers do catálogo de 168 para 220. A biblioteca não sobrescreveu referências já existentes.
- Alterações privadas esperadas do framework: cache `files/profileInstalled` (versão/timestamp do instalador de perfil) e contador `IDSCount` em `android.app.ActivityThread.IDS.xml`. Seus formatos foram conferidos. Não são as preferências do produto; os demais arquivos e registros foram preservados.
- Backup anterior do S23: `artifacts/backups/DEVICE_SERIAL-before-gameplay-20261104-204139.tar`. Final: `artifacts/backups/DEVICE_SERIAL-final-gameplay-20261104-205544.tar`. Ambos lidos duas vezes e com integridade SQLite verificada; hashes e comparação em `artifacts/audits/0203-s23-preservation.json`.
- [APK completo](../artifacts/releases/solo-trainer-0.20.3.apk), 25.515.659 bytes. Variante debug preservada para atualização compatível, sem sufixo debug no nome entregue.
- SHA-256 do APK: `608DB93184429DDB1459E1B943FE6F927DA4EE8304E1FDB4D75F4B21AB8094FB`.
- Certificado SHA-256: `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`.
- Manifesto final: `artifacts/releases/solo-trainer-0.20.3-validation.json`. Instrumentação arquivada separadamente; APKs anteriores e backup original preservados.


# Decks e adversário surpresa — Android 0.20.29 / Windows 0.2.19

Data: 27/11/2026. Android código60; versões anteriores preservadas. Implementação, validação selecionada e publicação concluídas.

## Biblioteca

A origem compartilhada continua em `app/src/main/assets`; `:game-data` distribui exatamente esse corpus ao Windows. Dezenove listas de60 cartas,253 referências PT/EN e253 imagens PT indexadas. Incluídos Hydrapple, Zoroark ex do N — LAIC2026 e Greninja ex, conforme os três arquivos fornecidos. A lista LAIC2026 é distinta da lista anterior de Zoroark; ambas permanecem disponíveis. O preset `preset-lucario-hariyama-v1` foi retirado do manifesto e das seleções. Seu arquivo antigo, handlers e registros já salvos não são apagados. Outros decks de Lucario permanecem disponíveis.

`LeagueDeckCatalog` acrescenta24 impressões. `LeagueDeckEffects` acrescenta somente continuidades revisadas a partir das referências baixadas, sem execução de texto remoto. A lista permitida de capacidades é explícita: cadastrar uma carta com código de efeito desconhecido não concede cobertura. Reimpressões e efeitos comuns reutilizam handlers anteriores.

## Efeitos novos

- Hydrapple: anexar Energia de Planta e curar30 uma vez por Pokémon por turno; ataque conta unidades de Energia de Planta no próprio campo. Meganium dobra cada Energia básica de Planta sem acumular múltiplos Meganium. Floresta da Vitalidade permite evolução de Planta no turno de entrada, exceto primeiro turno. Celebi procura Planta/Estádio; Ciclone de Recolhimento devolve Pokémon, cadeia evolutiva e todos os anexos à mão. Chikorita reduz dano dos ataques do defensor por um turno. Bayleef reutiliza troca escolhida pelo adversário. Dipplin conta Banco e permite segundo ataque somente sob Festival Grounds.
- N — LAIC2026: reutiliza habilidades, ataques copiados, Energias e Treinadores de N já existentes; Castelo do N concede recuo livre aos Pokémon do N dos dois lados.
- Greninja: primeiro ataque reutiliza busca de qualquer carta; segundo descarta duas unidades de Energia e causa120 de dano a dois alvos distintos. Danos ao Banco respeitam Tera e não aplicam Fraqueza/Resistência. Froakie compra uma carta; Frogadier busca até três Pokémon. Dusclops/Dusknoir colocam5/13 marcadores e provocam seu próprio nocaute, com Prêmios e descarte naturais. Duskull recupera Duskull do descarte ao Banco. Mega Froslass usa quantidade pública da mão e ataque com Sono. Mega Starmie causa dano ao Banco e possui ataque que ignora Fraqueza/Resistência/efeitos no defensor. Árvore Grandiosa evolui Básico→Estágio1→Estágio2 no mesmo uso, respeitando primeiro turno, idade do Básico, escolhas opcionais e uso por turno. Colress busca Estádio e Energia. Energia de Ignição fornece3Incolores em Evolução e é descartada ao final do turno do titular; em Básico fornece1. Energia Água Borbulhante remove/previne Condições Especiais somente quando ligada a Pokémon de Água.

O motor continua parcial para cartas fora da cobertura explicitamente implementada. Festival Grounds não foi incluído nesses decks; a regra de Dipplin é condicional à presença desse Estádio. Cobertura automatizada não equivale a homologação de toda combinação oficial.

## Adversário aleatório

Nova opção no seletor Deck do BOT, em Android e Windows. Sorteio uniforme entre listas distintas por composição, compatíveis, sem decks de demonstração ou preset retirado. Usa o BOT Virtual, prepara baralho/Prêmios com o mecanismo existente e não mostra lista, nome ou campo inicial na preparação. A mesa é revelada ao iniciar; o nome permanece “Adversário surpresa”. Não existe essa opção no Solo Guiado, que requer dois decks físicos conhecidos.

O deck sorteado é fixado na preparação e salvo na sessão; retomada não refaz o sorteio. `botDeckHidden` tem padrão false para sessões antigas e acompanha salvamento/desfazer. É ocultação da interface: um arquivo de transferência de partida continua contendo as zonas completas conforme o formato existente, não se trata de criptografia. O BOT conhece apenas suas próprias zonas e o estado público já permitido.

## Arquitetura e preservação

Motor único `:shared`, sem duplicação por plataforma. Campos públicos `attackReductions` e `repeatAttackPokemon` acompanham snapshots e projeção filtrada do BOT. A função estratégica e os pesos permanecem iguais; somente informações públicas dos novos efeitos são projetadas. Room3 e SQLite Desktop2 permanecem iguais, sem migração. Áudio Android do sistema, foco externo, Piper/Faber Windows, anexos/status/popup, posições fixas do Banco e controles de ação anteriores são preservados.

Backup verificado: `C:\Users\xovani\Documents\xovani\Projetos VScode\TCG Solo Trainer\artifacts\backups\before-new-decks-random-20261127-214440.zip`.
SHA-256: `2c09d1a0f29862404bae413a6a7b318b39ea579111044101f1db93294fb83cfb`.
Arquivo `artifacts/validation/new-decks-random/backup.json` registra os648 arquivos anteriores e hashes das versões estáveis. A versão de cobertura de snapshots foi mantida: ampliam-se apenas novos IDs/handlers, sem invalidar o conhecimento fixado por partidas anteriores. Não há Git nesta cópia; a referência recuperável é o ZIP verificado. Nenhum banco real foi usado para testes e nenhum dispositivo foi instalado nesta entrega.

## Validação e entrega

Os três casos selecionados passaram e o build final terminou com BUILD SUCCESSFUL em 6 min 13 s. Na revisão da tela Windows, a semente passou a sobreviver à recomposição por mudança de deck/modo, para a preparação automática não se perder após o clique em Aleatório. Os mesmos casos foram repetidos após o ajuste. São dois casos agrupados de regras compartilhadas e um caso de integração Windows, conforme o limite de três testes solicitado. Logs persistentes em `artifacts/validation/new-decks-random/`. Verificação de assets, compilação das duas interfaces, APK, runtime portátil e instalador Windows integram a mesma execução. Uma primeira tentativa identificou import ausente na interface Android, corrigido; outra falhou na passagem do argumento Gradle pelo PowerShell, corrigida. Também foi corrigido um alias português da Energia Água Borbulhante, e a fixture de teste passou a usar o conhecimento fixado por sessão para cartas compiladas localmente, como fazem os aplicativos. O cálculo de recuo agora considera unidades efetivas da Energia. A redução de Growl é aplicada depois dos bônus do atacante e antes de Fraqueza/Resistência; caso selecionado verifica ataque de10, bônus50 e redução20 resultando40. Falhas registradas, sem enfraquecer validações.

Arquivos centrais: `LeagueDeckCatalog.kt`, `LeagueDeckEffects.kt`, `RandomOpponent.kt`, `Models.kt`, `RulesSupport.kt`, `RulesCoverage.kt`, `DeckEffects.kt`, `SelectedRulesEngine.kt`, `CardCatalog.kt`, `TrainingSession.kt`, `DeckLibrary.kt`, `EffectDescriptions.kt`; preparação/nomes de sessão Android e Windows; manifesto/listas/referências/imagens; versões Gradle, scripts de coleta/empacotamento/validação e documentação. O manifesto final de preservação lista as alterações verificadas.

Próximo passo: homologar em aparelhos e no Windows com partidas físicas, sem declarar a implementação universal nem usar partidas reais como fixtures destrutivas.

## Artefatos finais e verificação

Foram executados os mesmos três casos selecionados após as correções; não foi executada a suíte completa. Shared:2 casos/zero falhas; Windows:1 caso/zero falhas. Incluem biblioteca inteira, abertura determinística, conservação, Energias/condições, evolução, custos e dano, habilidades e Prêmios, alvos distintos/Tera, serialização, decisões legais nos três níveis, sorteio reproduzível, persistência em banco isolado e desfazer. Isso não substitui testes de interface em aparelhos nem uma partida física completa.

Verificação offline: 19 decks, 253 referências, 253 artes PT, zero decks pendentes. APK contém os assets canônicos, preserva a assinatura e os recursos anteriores fora dos índices atualizados. Windows inclui os mesmos JARs shared/game-data compilados, todos os assets, runtime e Piper/Faber; hashes do pacote de voz conferidos. A verificação do runtime usa o alias curto T: já utilizado pelo build, após conferir que aponta à pasta correta; a tentativa inicial no caminho longo excedeu o limite Windows em um arquivo do runtime e ficou registrada em publish-longpath.stderr.log. Nenhum release anterior foi substituído.

- APK Android 0.20.29 / código60: `artifacts\releases\solo-trainer-0.20.29.apk` — 35080310 bytes. SHA-256: `1830ab01ff0a3a140bc029a052983584c79f2d5eea76cc42d3875276776912aa`.
- Instalador Windows0.2.19: `artifacts\releases\desktop-0.2.19\solo-trainer-desktop-0.2.19-installer.exe` — 273246720 bytes. SHA-256: `98acb1ab0061b6caeb951eec65650278ac58e94ca8290a59cfa53808c99c787a`.
- Windows0.2.19 portátil: `artifacts\releases\desktop-0.2.19\solo-trainer-desktop-0.2.19-windows.zip` — 271507768 bytes. SHA-256: `656c4c259f3b4bf2b659dd561ccadcccb831b68242051eb735b1fea7b10c728a`.


Manifesto técnico e de preservação: `artifacts/validation/new-decks-random/release.json`; log final: `final.stdout.log` na mesma pasta. Assinatura, schemas, executores e pesos estratégicos anteriores foram conferidos; não há arquivos anteriores ausentes. Os arquivos de MEG132/Compaixão do Wally permanecem no APK, mas sua referência saiu do índice dos decks ativos por ser exclusiva do preset retirado; o handler nativo permanece e o cache já existente não é apagado.

Revisão auxiliar de regras de cópia: [Advanced Player’s Rulebook v3.4, seção C-18](https://asia.pokemon-card.com/my/wp-content/uploads/sites/6/2025/10/EN_advanced_manual-2025.pdf). A inclusão não amplia arbitrariamente a lista de ataques copiáveis nem adiciona execução de texto externo.

Limitações: não foram testados manualmente celular/tablet/Windows, instalação sobre banco real, transferência entre máquinas ou todas as combinações possíveis de cartas. Os testes de persistência usam banco isolado. Sem alteração de formato JSON externo, migração de banco ou dependência de rede durante partidas com a biblioteca embarcada. Próxima etapa recomendada: homologação das partidas e da seleção Aleatório nos dispositivos do usuário.

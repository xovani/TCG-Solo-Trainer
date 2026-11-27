# Marco 2 — cartas selecionadas no S23 Ultra

Entrega 0.3.0. A prioridade de desenvolvimento é o S23 Ultra; a integração de IA depende da próxima instrução do usuário e os ajustes de tablet ficam para depois. Este marco implementa um conjunto delimitado de efeitos reais para treino com cartas físicas. Não constitui suporte a todas as cartas nem validação de torneio.

## Catálogo verificado

| Identificador | Carta | Efeitos cobertos |
| --- | --- | --- |
| SVI 063 | Magnemite | Magnetic Switch: troca com Banco; Electro Ball: 10 |
| SVI 064 | Magneton | Evolução de Magnemite; Lightning Ball: 20; Explosion: 90 e 90 no atacante |
| OBF 026 | Charmander | Heat Tackle: 30 e 10 no atacante |
| OBF 027 | Charmeleon | Evolução de Charmander; Heat Tackle: 70 e 20 no atacante |
| SVI 188 | Potion / Poção | Cura até 30 de um Pokémon próprio ferido |
| SVI 194 | Switch / Substituição | Troca do Ativo com um Pokémon do Banco, sem gastar o recuo normal |
| SVI 180 | Nemona / Noêmia | Apoiador; compra até três cartas disponíveis, com identidades BOT informadas fisicamente |
| SVE 002 | Basic Fire Energy | Uma Energia básica Fogo |
| SVE 004 | Basic Lightning Energy | Uma Energia básica Elétrica |

O catálogo fixa também PV, estágio, tipo, custos de ataques/recuo, Fraqueza e valor de Prêmio. A verificação de identificadores aceita zeros opcionais para consulta, preservando o número textual importado. Nomes originais são preservados; aliases não conhecidos exigem correção explícita. As Energias básicas têm exceção ao limite de quatro cópias; Pokémon e Treinadores seguem a identidade canônica.

O [exemplo de 60 cartas](examples/treino-real-60.txt) pode ser preenchido no editor do app e salvo após revisão. É uma lista auxiliar de treino livre. Não foi validada para rotação, banimentos ou desempenho competitivo e não é recomendação de compra. Cartas não resolvidas impedem iniciar o motor real; decks reais e fictícios não podem ser misturados na mesma partida.

## Regras e informação

- Evolução exige o estágio anterior correto, turno elegível e Pokémon que já estava em jogo. Preserva dano/Energias, remove condições e mantém a pilha para descarte no nocaute.
- Ligação manual e pagamento de ataques/recuo usam Energias tipadas. Recuo permite selecionar quais Energias descartar.
- Apenas um Apoiador por turno; o primeiro jogador não pode jogar Apoiador nem atacar em seu primeiro turno. Compras por efeito são resolvidas antes de novas decisões; não são tratadas como a compra obrigatória do início do turno.
- Adormecido/Paralisado restringem ataque e recuo; Confusão exige resultado da moeda física antes de confirmar o ataque. Cancelar a proposta elimina esse resultado da proposta.
- Condições são declarações públicas com motivo. O catálogo inicial não possui ataques que causem essas condições automaticamente. Checape aplica Envenenado/Queimado, exige as moedas pertinentes de Queimado/Adormecido e respeita a duração da Paralisia.
- Dano considera Fraqueza/Resistência do alvo e dano próprio explícito. Nocautes simultâneos resolvem os Prêmios de ambos antes da vitória e da promoção; o dono do próximo turno promove primeiro. Empates de condições de vitória pedem um jogo de desempate separado, sem criá-lo automaticamente.
- O BOT recebe somente os painéis públicos, turno, mão própria e ações legais. Mão humana, ordem de deck, Prêmios desconhecidos e texto livre de auditoria não integram sua projeção.

Habilidades, Estádios, Ferramentas, Energias especiais, efeitos sobre Banco/Zona Perdida e cartas externas permanecem fora da execução automática. Há registro assistido com bloqueio enquanto um efeito estiver pendente. Partidas fictícias antigas continuam no motor legado; novos campos serializados têm valores padrão para preservar os snapshots existentes. Nenhuma migração destrutiva foi introduzida.

## Referências consultadas em 15/10/2026

Referência principal: livro oficial PT-BR **ME05, última atualização julho/2026**, vinculado pela [página oficial de como jogar](https://tcg.pokemon.com/en-us/how-to-play/): [PDF oficial](https://d1i787aglh9bmb.cloudfront.net/assets/img/global/tcg-rulebook/ME05_Web_Rulebook_pt-br.pdf).

SHA-256 do PDF consultado: `6ED493F83F3D382DAD478DD483DA79A710E36E547677306BEF714D7D0D7FF5C9`.

Detalhes de resolução simultânea foram conferidos no [manual avançado oficial, versão 3.4, 01/08/2025](https://asia.pokemon-card.com/sg/wp-content/uploads/sites/6/2025/10/EN_advanced_manual-2025.pdf). A edição anterior ME02 de novembro/2025 não é a referência principal desta entrega.

Textos, custos e atributos foram conferidos nas imagens oficiais: [Magnemite](https://assets.pokemon.com/assets/cms2/img/cards/web/SV01/SV01_EN_63.png), [Magneton](https://assets.pokemon.com/assets/cms2/img/cards/web/SV01/SV01_EN_64.png), [Charmander](https://assets.pokemon.com/assets/cms2/img/cards/web/SV03/SV03_EN_26.png), [Charmeleon](https://assets.pokemon.com/assets/cms2/img/cards/web/SV03/SV03_EN_27.png), [Potion](https://assets.pokemon.com/assets/cms2/img/cards/web/SV01/SV01_EN_188.png), [Switch](https://assets.pokemon.com/assets/cms2/img/cards/web/SV01/SV01_EN_194.png) e [Nemona](https://assets.pokemon.com/assets/cms2/img/cards/web/SV01/SV01_EN_180.png).

Aliases PT-BR conferidos na base oficial: [Poção](https://www.pokemon.com/br/pokemon-estampas-ilustradas/cartas-de-pokemon/series/sv01/188), [Substituição](https://www.pokemon.com/br/pokemon-estampas-ilustradas/cartas-de-pokemon/series/sv01/194) e [Noêmia](https://www.pokemon.com/br/pokemon-estampas-ilustradas/cartas-de-pokemon/series/sv01/180). Identificadores de Energias conferidos na [lista oficial Prize Pack Series 5](https://www.pokemon.com/static-assets/content-assets/cms2/pdf/trading-card-game/checklist/prize_pack_series_5_web_cardlist_en.pdf).

Referências baixadas ficam em `artifacts/references/`, ignorado no Git. O APK não incorpora essas artes ou PDFs e não solicita internet/câmera.

## Validação

Os testes unitários cobrem o catálogo, quantidades/aliases, custos, evolução, Treinadores, condições, moedas, nocautes simultâneos, projeção de informação e persistência. A suíte instrumentada usa Compose, ViewModel e Room reais no S23 Ultra SM-S918B com Android 16, com quatro cenários:

1. Evolução confirmada fisicamente, Apoiador, três compras informadas e persistência após recriar a Activity.
2. Checape com moeda informada: remove Adormecido e conserva Envenenado com o dano correspondente.
3. Importação e gravação do exemplo real de 60 cartas pela interface.
4. Confusão exige informar novamente a moeda após cancelar a proposta; coroa causa dano próprio.

As partidas são cenários hipotéticos explicitamente identificados. A limpeza dos cenários remove somente IDs/nomes temporários exclusivos. A Energia inicial do primeiro cenário já foi ligada no turno corrente, para isolar evolução/Apoiador sem depender da prioridade de ligação de Energia do BOT. Resultado: **52 testes unitários e quatro testes instrumentados aprovados**, build aprovado e lint sem erros (14 avisos).

O runner Gradle inicialmente desinstalou o aplicativo após os testes e removeu os dados locais anteriores. O APK foi reinstalado e `android.injected.androidTest.leaveApksInstalledAfterRun=true` foi fixado em `gradle.properties`. Após a correção, foi salvo um deck de exemplo pela interface, executada novamente a suíte completa e reiniciado o processo: o aplicativo e o deck permaneceram disponíveis. Não há cópia recuperável dos dados anteriores. Resultados consolidados e caminhos dos relatórios ficam no [README](../README.md).

Esse conjunto não substitui partidas completas com cartas físicas nem testes no tablet, TalkBack e outras configurações visuais.

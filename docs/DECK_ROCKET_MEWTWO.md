# Mewtwo da Equipe Rocket — versão 0.15.0

A lista enviada pelo usuário contém 60 cartas e 24 impressões distintas. Ela é instalada uma vez na biblioteca, com o nome **Batalha de Liga — Mewtwo da Equipe Rocket**, e pode ser editada ou excluída normalmente. O aplicativo não recria um deck que o usuário excluiu nem sobrescreve suas edições. Decks, partidas e referências existentes são preservados.

## Funcionamento

Selecione o deck na preparação para o BOT ou para o jogador. As referências das 24 cartas, em português e inglês, acompanham o APK; esta lista não depende de download inicial. A escolha do idioma continua nas configurações. A condução automática, suas confirmações físicas, pausa, histórico e desfazer permanecem disponíveis.

O BOT utiliza apenas ações fornecidas pelo motor. Baralho, mão, compras e Prêmios virtuais continuam separados da visão entregue ao decisor; ele não conhece a mão, os Prêmios ou a ordem do deck adversário.

## Efeitos implementados

| Cartas | Cobertura |
| --- | --- |
| Mewtwo ex DRI 81 | Exige quatro Pokémon da Equipe Rocket no próprio campo para atacar; dano adicional por zero a dois descartes de cartas de Energia do próprio Banco. |
| Spidops DRI 20 | Recupera uma Energia Básica do descarte para si, uma vez por Pokémon por turno; dano conforme a quantidade de Pokémon da Equipe Rocket no próprio campo. |
| Tarountula DRI 19 | Ataque com dano no próprio atacante. |
| Golbat DRI 121 / Crobat ex DRI 122 | Habilidades opcionais ao evoluir da mão, com dois contadores por alvo; Crobat escolhe alvos distintos. Evoluir a partir do deck não dispara essas habilidades; Rare Candy da mão dispara. |
| Crobat ex DRI 122 | Após atacar, pode retornar junto com sua pilha de evolução para a mão, descartando as cartas ligadas. Promoção do novo Ativo ocorre antes de prosseguir. |
| Zubat DRI 120 / Golbat DRI 121 | Envenenamento e Confusão, com Checape e proteções aplicáveis. |
| Articuno DRI 51 | Protege os próprios Básicos da Equipe Rocket contra efeitos de ataques adversários, incluindo contadores; não evita dano, habilidades ou Treinadores. Bônus de ataque pela Energia Especial. |
| Mimikyu DRI 87 | Escolhe um ataque implementado do Pokémon Tera Ativo adversário, pagando o custo de Mimetismo; usa o tipo do próprio atacante para Fraqueza e Resistência. Inclui os ataques de Dragapult ex TWM 130. |
| Ariana DRI 171 | Compra até cinco cartas na mão, ou oito com campo inteiramente da Equipe Rocket. |
| Proton DRI 177 | Busca até três Básicos da Equipe Rocket para a mão; inclui a exceção de uso no primeiro turno de quem começa. |
| Archer DRI 170 | Exige nocaute de Pokémon da Equipe Rocket no turno adversário anterior; embaralha as mãos, compra cinco e concede três ao adversário. |
| Giovanni DRI 174 | Troca entre os próprios Pokémon da Equipe Rocket e depois troca o Ativo adversário. |
| Petrel DRI 176 / Transceiver DRI 178 | Buscas de Treinador ou de Apoiador da Equipe Rocket, respectivamente, com embaralhamento. |
| Factory DRI 173 | Ativação opcional do Estádio após um Apoiador da Equipe Rocket naquele turno, uma vez por turno, para comprar duas cartas. Pode entrar depois do Apoiador; funciona para ambos os jogadores. |
| Energy Switch SVI 173 | Move uma Energia Básica entre dois Pokémon próprios distintos. |
| Scramble Switch SSP 186 | Troca Ativo/Banco e permite mover Energias do antigo Ativo para o novo, conservando cada carta. Limite ACE SPEC na construção do deck. |
| Rocket's Energy DRI 182 | Duas Energias em qualquer combinação Psíquica/Escuridão; ligações manuais restritas à Equipe Rocket. Se movida por efeito para Pokémon incompatível, é descartada. |
| Ultra Ball SVI 196, Night Stretcher SFA 61, Switch SVI 194 | Reutilizam os efeitos existentes. Night Stretcher e Super Rod não recuperam Energia Especial. |
| Básicas SVE 9, 13, 15 | Planta, Psíquica e Escuridão, com identificadores originais e nomes de importação PT/EN. |

Uma carta de Energia da Equipe Rocket fornece duas Energias para custos, mas vale uma carta descartada para o bônus do Mewtwo. O recuo considera unidades de Energia e descarta apenas combinações de cartas necessárias. A mesa mostra a distinção entre quantidade de cartas e Energias fornecidas.

O BOT desenvolve o campo para liberar Mewtwo, considera as duas Energias da carta especial, usa a Fábrica e evita descartar mais recursos quando o dano já basta. Também evita devolver seu último Crobat para a mão e perder por ausência de Pokémon. São heurísticas limitadas, sem garantia de estratégia perfeita.

## Limites importantes

- O Articuno continua exigindo Água para atacar. Esta lista não contém uma Energia que forneça Água; sua habilidade de proteção funciona normalmente. Nenhuma Energia foi acrescentada à lista.
- Mimikyu não copia Pokémon que não sejam Tera ou ataques desconhecidos do motor. Novos decks continuam sujeitos à implementação dos respectivos efeitos.
- Cobertura desta lista não significa motor completo nem validação do formato competitivo. A expansão permanece por código, testes e novo APK.
- A instalação do preset, seleção e ataques conduzidos de Mewtwo/Mimikyu foram validados no S23 na entrega 0.15.1. A condução das escolhas de ataque foi corrigida nessa versão; consulte `PROGRESSO.md` para os resultados completos.

## Referências e manutenção

Textos públicos bilíngues: `app/src/main/assets/presets/rocket-references.json`, obtidos do [TCGdex](https://api.tcgdex.net/v2/en/cards/sv10-081). O arquivo não contém imagens de cartas. Cada definição em `RocketCatalog.kt` também registra a página da impressão no Limitless, por exemplo [Mewtwo](https://limitlesstcg.com/cards/DRI/81), [Crobat](https://limitlesstcg.com/cards/DRI/122), [Articuno](https://limitlesstcg.com/cards/DRI/51) e [Mimikyu](https://limitlesstcg.com/cards/DRI/87).

Consultado o [manual avançado oficial, versão 3.4](https://asia.pokemon-card.com/sg/wp-content/uploads/sites/6/2025/10/EN_advanced_manual-2025.pdf), especialmente C-01, C-07, C-10 e D-04: descarte de Energia que fornece múltiplas unidades, contadores em alvo protegido, movimentação de Energia Especial para alvo incompatível e escolha de menos alvos quando não há a quantidade solicitada. Proteções impedem a aplicação de contadores de ataques, mas não tornam o alvo proibido. A [Fábrica na referência oficial](https://asia.pokemon-card.com/ph/card-search/detail/19704/) confirma sua condição e ativação por turno.

`scripts/fetch_rocket_references.py` atualiza o snapshot mediante acesso à internet; `scripts/generate_rocket_catalog.py` gera definições com associações de efeitos revisadas explicitamente. Não são interpretadores automáticos de texto. Mudanças na fonte exigem revisão dos handlers e dos testes antes de regenerar uma entrega.

O instalador usa transação Room, marcador persistente e inserção somente de referências ausentes. Não altera o esquema existente. A inclusão desta lista não exige recompilar os decks já salvos pelo usuário.

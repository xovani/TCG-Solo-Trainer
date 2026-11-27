# Efeitos do deck Dialga — 0.13.0

A lista efetivamente salva no S23 foi conferida antes das alterações: 60 cartas, 34 impressões distintas, coincidente com `docs/examples/dialga-usuario.txt`. Backup anterior: `artifacts/backups/s23-pre-dialga-effects.tar`. Nenhuma carta foi substituída para facilitar a implementação.

## Implementação

O catálogo revisado acrescenta 27 impressões. Outras sete já são compreendidas pelo catálogo/compilador existente: Dialga MEG 95, Ferroseed CRI 62, Bisharp ASC 147, Ultra Ball MEG 131, Potion POR 83, Philippe CRI 79 e Energia Metal SVE 8. A cobertura é verificada sobre as 60 cópias da lista, incluindo suas identidades e limites.

| Mecânica | Cartas da lista |
| --- | --- |
| Retorno opcional de Energias ao deck para aumentar dano | Dialga |
| Dano por Energias ligadas e escolha de alvo no Banco | Ferrothorn WHT |
| Bônus por Energia Especial; reação a descarte do deck por efeito adversário | Ferrothorn CRI |
| Busca por ataque; compras por ataque | Togedemaru, Bisharp, Bronzong PFL |
| Descarte opcional de Energias da mão antes de calcular dano | Skarmory |
| Bloqueio de ataque escolhido; bloqueio de recuo; bloqueio do próprio próximo ataque | Klefki, Pawniard, Archaludon PRE |
| Recuo gratuito com Energia Metal; redução de dano no campo | Archaludon PRE, Bronzong PRE |
| Proteção contra dano de ataques de Básicos | Archaludon PFL |
| Descarte de Energia do Defensor; dano por contadores no atacante | Duraludon |
| Bônus pelos Prêmios tomados pelo adversário e dano no próprio atacante | Kingambit |
| Dano por Ferramentas no campo; bônus contra Metal | Bronzong PFL, Bronzor |
| Consulta limitada ao topo para ligar Energia, obter Pokémon/Treinador ou reordenar | Waitress, Drayton, Deduction Kit |
| Embaralhar ambas as mãos e comprar quatro; troca seguida de compra | Judge, Surfer |
| Troca com cura apenas do Pokémon ex retirado do Ativo | AZ's Tranquility |
| Descartar Pokémon sem Caixa de Regras e comprar por descarte | Gwynn |
| Busca alternativa de Básicos ou Evolução; buscas com filtros/custos | Brock's Scouting, Energy Search, Poffin, Ultra Ball |
| Evolução saltando Estágio 1; cura e ligação do descarte | Rare Candy, Potion, Philippe |
| Reduções após Fraqueza/Resistência, nos dois lados ou por prazo | Full Metal Lab, Iron Defender |

As reduções também protegem o Banco quando o texto assim determina; não reduzem contadores de dano nem dano no próprio atacante. Defensor Férreo é aplicado ao lado do campo, incluindo novos Pokémon, e expira pelo número do turno. Restrições ligadas ao Pokémon saem quando ele evolui ou deixa a posição Ativa. Troca por efeito não equivale a recuo.

Consultas virtuais usam somente a janela permitida. Drayton não escolhe dois Pokémon nem dois Treinadores. Kit de Investigação reordena somente as três cartas olhadas, ou embaralha apenas esse grupo para o fundo. O relato humano registra somente cartas reveladas; a mão e as demais cartas do topo continuam desconhecidas. Zonas e conservação das cópias são validadas após cada transição.

Queda Desconcertante não é botão de habilidade livre: reage à etapa de descarte do deck `dialga-mill` com origem de ataque, habilidade, Item ou Apoiador adversário durante o turno adversário. Não reage a descarte da mão, custos próprios ou descarte durante o próprio turno. A etapa exige o topo virtual para o BOT ou a revelação física de cada carta humana descartada. Isso não implementa automaticamente outros ataques/cartas de descarte ainda desconhecidos.

## Referências e manutenção

Snapshot bilíngue do cache real: `app/src/test/resources/rules/dialga-deck-references.json`. Os testes Android usam o mesmo snapshot. `scripts/generate_dialga_catalog.py` gera definições com códigos de efeito explicitamente atribuídos, sem interpretar texto em execução. Novas mecânicas continuam exigindo código, teste e recompilação.

Conferidas também as referências impressas no Limitless: [Ferrothorn CRI](https://limitlesstcg.com/cards/CRI/63), [Ferrothorn WHT](https://limitlesstcg.com/cards/WHT/69), [Pawniard](https://limitlesstcg.com/cards/BLK/64), [Skarmory](https://limitlesstcg.com/cards/PBL/60), [Gwynn](https://limitlesstcg.com/cards/PBL/78), [Archaludon PRE](https://limitlesstcg.com/cards/PRE/70), [Archaludon PFL](https://limitlesstcg.com/cards/PFL/75), [Klefki](https://limitlesstcg.com/cards/POR/59), [Kingambit](https://limitlesstcg.com/cards/ASC/148), [Waitress](https://limitlesstcg.com/cards/ASC/215), [AZ](https://limitlesstcg.com/cards/CRI/76), [Deduction Kit](https://limitlesstcg.com/cards/SSP/171). Fraqueza Fogo e Resistência Planta de Ferrothorn WHT/Pawniard BLK estavam ausentes no TCGdex e foram incluídas no catálogo revisado; o cache original foi preservado.

## Limites

Cobertura desta lista não significa cobertura de qualquer deck ou do formato competitivo. Não há validação de rotação; efeitos de cartas desconhecidas continuam bloqueados. Não foram adicionados Gemini, ChatGPT, Gemma ou chamadas remotas de IA. O reconhecimento e o motor funcionam offline com o cache já baixado. Testes de regras e interface não equivalem a certificação oficial nem a uma partida física completa com todas as combinações possíveis.

Resultados finais da compilação, testes e instalação: consultar `PROGRESSO.md`.

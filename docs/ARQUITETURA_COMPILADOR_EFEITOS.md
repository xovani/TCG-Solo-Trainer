# Compilação de textos em efeitos — 0.10.0

## Problema e alteração

A 0.9 convertia somente expressões isoladas em um pequeno conjunto de parâmetros e reutilizava modelos completos conhecidos. A nova arquitetura separa reconhecimento da linguagem, representação intermediária, validação de capacidades, pré-condições de partida e transições. O decisor estratégico continua recebendo somente ações legais.

```mermaid
flowchart LR
    A[Dados e texto original em inglês] --> B[Identidade e campos estruturados]
    B --> C[CardTextCompiler: cláusulas completas]
    C --> D[EffectProgram: operações tipadas]
    D --> E[Validação semântica e requisitos]
    E --> F[Ações legais e escolhas do BOT]
    F --> G[Confirmação física]
    G --> H[Continuações e zonas virtuais]
    C --> I[Cláusula desconhecida: carta pendente]
    E --> I
```

## O que é um programa

`EffectProgram` é uma estrutura de dados serializável: lista ordenada de `EffectInstruction`, custo de descarte, requisitos e limite de uso. `EffectOpcode`, `SelectorKind`, `EffectDestination` e `ProgramRequirement` são enums; nenhum texto é executado como código.

O programa retém o texto de origem para diagnóstico. O compilador automático está na versão 2; a representação intermediária está na versão 1. `AutomaticRuleMetadata` associa o resultado ao digest dos dados de origem. Os novos programas são guardados nas definições usadas pela partida, junto com sua versão.

## Gramática composicional

O parser consome cláusulas em ordem, inclusive o conector sequencial `Then,`. Cada produção exige sujeito, quantidade, origem, destino e qualificadores reconhecidos. Não habilita uma carta porque encontrou uma palavra no meio do texto. Todas as cláusulas precisam ser consumidas e o programa inteiro precisa passar na validação de capacidades e combinações.

Por exemplo, o texto integral `Heal 40 damage from 1 of your Pokémon. Then, draw 2 cards.` gera cura de 40 em um alvo próprio e compra de duas cartas, nessa ordem, independentemente de nome, coleção e número da carta. A confirmação do alvo vem antes das compras virtuais. Uma cláusula posterior desconhecida invalida todo o resultado.

Os 27 modelos revisados anteriores permanecem como fallback de texto completo para efeitos específicos ainda fora da gramática. O compilador composicional tem prioridade quando compreende integralmente a carta.

## Operações executáveis

| Operação | Dados e restrições preservados |
| --- | --- |
| Comprar/comprar até quantidade | Quantidade, mão própria, cartas disponíveis, compra por efeito distinta da compra obrigatória |
| Buscar no deck | Pokémon, Energias Básicas, tipo de Energia, Básico com limite de PV, mão ou Banco; cláusula de embaralhamento obrigatória reconhecida |
| Recuperar do descarte | Pokémon/Energias Básicas, mão ou deck, quantidade e opcionalidade |
| Trocar Ativo/trazer adversário | Alvos públicos válidos e requisitos disponíveis |
| Curar | Quantidade e Pokémon próprio ferido; sem converter cura em remoção de condições |
| Ligar Energia do descarte | Tipo da Energia, tipo do Pokémon receptor e manutenção do mesmo alvo nas ligações repetidas |
| Custos e condições | Descartar outras cartas antes do benefício; nocaute próprio no turno anterior; mais Prêmios restantes que o adversário |
| Habilidade simples por turno | Gatilho de uso no próprio turno, compra própria, uma utilização por Pokémon e persistência do limite |
| Ataque com compra/dano próprio | Dano base fixo, custo impresso, compra própria e dano no atacante após resolver o ataque |
| Ataque com devolução opcional de Energias | Duas ações legais: dano base ou devolver todas as Energias ao deck para o bônus; escolha e confirmação explícitas |

O último caso é reconhecido por gramática parametrizada, e não pelo nome Dialga: `You may shuffle all Energy attached to this Pokémon into your deck and have this attack do 80 more damage.` A declaração de dano `80+` só é aceita quando esse programa opcional explica integralmente o `+`. O motor oferece base 80 e bônus 160. Confusão que impede o ataque não devolve as Energias nem aplica o bônus.

## Validação e execução

`EffectProgram.valid`, `trainerValid`, `abilityValid` e `attackValid` conferem versões, limites, seletores, destinos e fases. Combinações cujo custo depende de uma escolha ainda não validada são recusadas. `EffectProgramRuntime.allowed` consulta somente estado permitido e exige que as condições de ativação sejam satisfeitas.

Os programas são traduzidos para `EffectStep` e executados por `DeckEffects`/`SelectedRulesEngine`. Cura possui uma continuação própria; ligações repetidas mantêm filtro de tipo e alvo. A devolução de Energias do ataque atualiza contagem e ordem virtual atomicamente, ou exige o movimento físico correspondente no lado humano. A conservação das 60 cópias continua obrigatória.

O provedor Kotlin avalia o dano da opção efetivamente disponível e o risco de dano no atacante; ele não escolhe uma opção fora dos IDs legais. Busca futura continua limitada e não recebe ordem virtual ou Prêmios ocultos.

## Compatibilidade e limites

Definições revisadas do catálogo continuam tendo precedência. Identificadores textuais, cache PT/EN, Room versão 2 e fluxo físico legado permanecem preservados.

Evidências antigas sem campo `compiler` continuam decodificando como versão 1. Uma partida que usou regras automáticas incompatíveis com o compilador atual pode continuar bloqueada para execução; seus dados e painéis permanecem legíveis e os controles de finalizar/excluir estão disponíveis. Não há conversão silenciosa de regras no meio de uma partida.

Esta arquitetura ainda não compreende qualquer texto natural. Faltam, entre outros, gatilhos/passivas complexos, dano variável por contagem, várias moedas, redução temporária de dano, Energias especiais, regras especiais de Pokémon e muitas dependências condicionais. Essas cláusulas permanecem pendentes. Uma composição nova das operações já compreendidas dispensa cadastrar a impressão; uma operação inédita ainda exige ampliar o compilador e o executor com testes.

## Finalizar e excluir partidas

`SessionActions` está na parte superior das telas de partida e em cada registro do histórico:

- **Finalizar partida:** permite informar vitória ou terminar sem resultado; observação opcional. Preserva histórico, cartas e decks, remove proposta pendente e marca a sessão como encerrada. Finalizações sem resultado são separadas de empates e não entram na progressão de dificuldade.
- **Excluir partida e histórico:** pede confirmação para aquela sessão. Remove somente o registro da partida, seus eventos e estados para desfazer; mantém decks, catálogo e demais sessões. A operação não tem desfazer.

`SessionLifecycle` concentra a finalização auditada. A exclusão usa `LocalTrainerRepository.deleteSession(id)` e uma consulta SQL restrita ao identificador. Os testes de exclusão usam somente sessões temporárias com UUID; nenhuma partida real é excluída automaticamente na entrega.

## Validação

195 testes unitários e 25 instrumentados aprovados no S23. Cobrem composição, ordem, cláusulas desconhecidas, requisitos, limites, filtros, efeitos reais de referência, opções de ataque, Confusão, conservação, habilidades, serialização, estratégia e finalização. Testes instrumentados incluem finalizar/cancelar/excluir e um cenário sintético com o texto real de Chrono Burst para verificar proposta, confirmação, devolução de Energias, Prêmios e retomada. Lint sem erros e 14 avisos. A 0.10.0 está instalada; três decks e uma partida real foram preservados. Resultados e backups estão em `PROGRESSO.md`.

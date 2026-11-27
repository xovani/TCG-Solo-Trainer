# Reconhecimento automático nativo — 0.9.0

## Fluxo

Importe a lista, baixe as cartas e confira o resultado no próprio deck. O app reconhece os dados suportados sem editor, JSON fornecido pelo usuário, seleção de modelo ou recompilação para cada impressão. A primeira consulta exige rede; o cache com metadados estruturados é suficiente para executar o reconhecimento e jogar offline depois.

Referências antigas continuam legíveis. Na primeira consulta após atualizar o aplicativo, um cache sem campos estruturados é complementado pela consulta em inglês. O botão de atualização dos decks salvos permite preparar todo o catálogo existente. Falha de rede mantém o cache anterior; ausência dos campos necessários não habilita automação.

Os campos disponíveis na fonte são documentados em [TCGdex — Card object](https://tcgdex.dev/reference/card). A fonte fornece dados e texto, não um motor executável. O app implementa sua própria tradução restrita para operações do motor.

## Cobertura da primeira versão

| Família | Reconhecimento |
| --- | --- |
| Energias Básicas | Tipo Normal/Basic, nome reconhecido, ausência de efeito adicional; limite de cópias básico |
| Pokémon simples | Básico/Estágio 1/2, um tipo, PV e recuo explícitos, evolução coerente, ataques de dano numérico fixo sem efeitos adicionais |
| Modificadores do Pokémon simples | Uma Fraqueza ×2 e/ou uma Resistência -30; outros valores ficam pendentes |
| Treinadores simples | Comprar de 1 a 9 cartas, comprar até atingir quantidade de 1 a 9 na mão, buscar um Pokémon, buscar até 1–3 Energias Básicas |
| Custos de descarte | Prefixo integral reconhecido de descarte de 1–3 outras cartas, seguido de compra/busca compreendida |
| Troca/cura simples | Texto completo reconhecido de troca de Ativo ou cura de 30 em um Pokémon próprio |
| Reimpressões | 27 modelos de texto completo revisado, com nome/subtipo/regras especiais correspondentes, reutilizando os handlers existentes |

Não basta encontrar uma palavra como “comprar”, nem reconhecer apenas parte de um ataque. Um ataque variável, habilidade, condição, alvo adicional, regra especial, tipo desconhecido ou campo mecânico novo bloqueia a carta inteira. Pokémon ex/V/GX e outras regras especiais não são tratados como Pokémon simples. O catálogo revisado existente continua tendo precedência, sem ser substituído por download.

O resultado é **regra reconhecida automaticamente**, distinto de uma implementação revisada por impressão. Não certifica correção da fonte, formato/rotação ou todas as interações oficiais. Uma nova família de regras continua exigindo trabalho no interpretador; esta entrega elimina o cadastro de cada nova carta somente dentro das famílias suportadas.

## Arquitetura e integridade

- `CardText.rulesJson` conserva campos mecânicos e campos desconhecidos. Preços, artes, variantes cosméticas e datas de atualização não são usados para executar regras.
- `AutomaticRules` verifica identidade, campos permitidos e texto integral antes de criar `CardDefinition` e `AutomaticRuleMetadata`.
- A evidência inclui versão do interpretador e digest SHA-256 dos dados estruturados. Não há execução de scripts, código baixado ou instruções arbitrárias.
- `AutomaticTrainerTemplates` contém textos completos revisados e handlers correspondentes. Mudança de cláusula não herda um efeito por nome.
- `CardCatalog` publica uma visão imutável das definições derivadas. O carregamento ocorre em `Dispatchers.Default`, com memoização das entradas inglesas que não mudaram.
- A lista de decks é novamente resolvida quando o cache muda; não é necessário apagar ou importar novamente um deck já salvo.
- `DeckEffects` traduz o programa genérico de compra/busca/custo para as mesmas continuações tipadas do motor e do baralho virtual. BOT e humano respeitam as restrições existentes.
- Informações ocultas continuam fora de `BotView`. A decisão estratégica seleciona somente IDs legais; o interpretador não decide compras, ordem do deck ou identidades dos Prêmios.

Partidas salvas guardam as definições e evidências usadas. Se o cache/interpretador atual deixar de corresponder a uma regra automática usada pela partida, a execução bloqueia com aviso; não troca a regra no meio da jogada. Aguardar o carregamento e reabrir resolve a indisponibilidade transitória. Uma mudança efetiva na fonte exige começar outra partida com os dados atuais. Os painéis ainda conseguem mostrar PV/recuo a partir do snapshot salvo.

Room permanece na versão 2; campos novos da serialização têm padrão para ler registros antigos. Não há migração destrutiva.

## Testes

O conjunto novo verifica quantidades, custos, todos os 27 modelos completos, cláusulas adicionais/negações, ataques variáveis, custos ausentes, habilidades/sufixos, identidade divergente, Energias especiais, campos desconhecidos, aliases PT/EN, precedência do catálogo revisado, execução de um deck sem cadastro estático e reconstrução offline do cache. Alteração da fonte é bloqueada sem quebrar a leitura pública do snapshot.

Dois testes de interface usam somente registros sintéticos temporários com UUID: efeito integral conhecido habilita o deck; cláusula adicional desconhecida mantém o deck bloqueado. Esses registros são removidos ao final, sem substituir cartas/decks do usuário.

Validação final: 178 testes unitários e 22 instrumentados aprovados no S23 Ultra, APK 0.9.0 instalado, lint sem erros e 14 avisos. Três decks e uma partida preservados; 77 referências bilíngues com metadados estruturados. Dialga passou de 1/60 para 25/60 cartas com execução, incluindo 24 reconhecidas automaticamente; as demais continuam pendentes. O relatório e os hashes de APK/backups estão em `PROGRESSO.md`.

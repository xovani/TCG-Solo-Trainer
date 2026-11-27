# Solo Guiado — dois decks físicos

Modo inspirado na transcrição “Jogar Sozinho”, fornecida pelo usuário, adaptado para listas já cadastradas. Não há seleção aleatória de tipos nem montagem de deck a partir de bulk. O BOT Autônomo continua separado e mantém seu motor, condução e baralho virtual.

## Preparação

Em **Nova partida**, escolha primeiro **BOT Autônomo** ou **Solo Guiado**, depois a dificuldade. Trocar o modo descarta somente a preparação ainda não iniciada, limpando campos e checklist incompatíveis; partidas salvas não são convertidas.

No Solo Guiado:

1. Escolha dois decks cadastrados de 60 cartas, identificados no catálogo offline. Use as listas físicas completas.
2. Embaralhe, compre sete por lado e resolva mulligans. Informe as compensações realmente compradas; o app confere os limites de compensação.
3. Informe Ativos e Banco inicial dos dois lados. A mão humana não é informada.
4. Registre a mão física restante do BOT: seis cartas menos o Banco, mais compensações. A preparação confere quantidades e cópias conhecidas da lista.
5. Separe seis Prêmios físicos por lado e confirme o checklist próprio deste modo. Não informe suas identidades ou a ordem dos decks.

O botão de baralho virtual e as confirmações de Prêmios virtuais aparecem somente no modo autônomo. “Condução automática do BOT” continua sendo uma preferência do autônomo, não um seletor de modalidade.

## Turnos e decisões

Faça a compra inicial fisicamente. Na vez do BOT, registre a carta comprada. Na sua vez, informe apenas que comprou, mantendo sua mão privada.

O app apresenta **possibilidades para conferência**, não uma lista certificada de ações legais. Abra uma categoria e marque somente opções que podem ser executadas e valem consideração. Confira tipos/custos de Energia, restrições, condições especiais, limites e efeitos contínuos. As opções não marcadas ficam fora da próxima decisão.

Ao conferir as opções, use somente a mão do BOT e as informações públicas; não leve sua própria mão em conta para favorecer ou prejudicar a decisão do adversário.

- **Vantagem clara:** marque quando a ação for evidentemente favorável. Não há moeda. Entre alternativas, as dificuldades intermediária/competitiva usam as prioridades já disponíveis de desenvolvimento, dano impresso e Prêmios. Isso não simula todos os efeitos físicos.
- **Energia necessária:** marque apenas alvos permitidos que ainda precisam dela. O Ativo tem prioridade; depois, o Banco. Não há moeda para desperdiçar ou recusar uma ligação necessária conferida. O app não deduz sozinho que os tipos/custos de uma carta não implementada foram atendidos.
- **Opção incerta:** Cara significa executar; Coroa significa guardar/passar. O resultado fica no motivo da proposta e no histórico. Coroa bloqueia aquela opção até o próximo turno, inclusive após atualizar a mesa ou reconsiderar. Para Treinadores/evoluções/Básicos, o bloqueio reúne a impressão e seus alvos; para ataque/recuo, não se tenta outro alvo apenas para repetir a moeda.
- **Várias alternativas:** o D6 escolhe primeiro a carta e depois seu alvo. Ter vários alvos não aumenta a chance de uma carta ser sorteada. Quando há mais de seis possibilidades, múltiplas rolagens e rejeição evitam viés.
- **Sem opção restante:** orientar encerrar sem atacar. Se falta Ativo e existe Banco, é preciso conferir uma promoção, em vez de inventar um encerramento.

Confirme o movimento, execute todos os custos e efeitos nas cartas, atualize os painéis e registre a resolução. O app não movimenta a mão, o deck, os Prêmios ou as cartas do campo em resposta a uma proposta. A compra informada atualiza as contagens; os demais resultados são informados por você. Ataque/fim passa ao Checape; confirme dano, nocautes, Prêmios, condições e promoções antes do próximo turno. Registre vitória ou encerramento usando os controles existentes.

Notas livres são opcionais nos passos rotineiros do Solo Guiado: confirmações geram uma descrição padrão no histórico. Correções/exclusão de proposta continuam pedindo motivo. Os editores completos existentes foram reutilizados para campo, anexos, descarte, Zona Perdida, Estádio e mão do BOT.

## D6 e cara/coroa livres

Os dois botões mostram o resultado mais recente e registram cada lançamento. Não alteram cartas ou aplicam efeitos. Podem ser usados conforme o texto de uma carta, respeitando o número e a ordem exatos de lançamentos; não é permitido substituir moedas de carta por D6. A moeda tem duas faces equiprováveis e é independente da dificuldade.

O sorteio livre não substitui a moeda vinculada à decisão do app. Retomar mantém a proposta, o histórico e as opções recusadas. Desfazer restaura o estado anterior do registro; reverta as cartas físicas e não use desfazer para procurar um resultado melhor.

O histórico mantém a auditoria: desfazer não apaga os lançamentos anteriores, mas acrescenta o registro de reversão e restaura os dados da mesa.

## Integridade e limites

- Novo identificador de regras `solo-guided-v1`; partidas antigas por tabela continuam no fluxo legado, sem conversão. Campos novos têm valores padrão para ler snapshots antigos. Sem alteração de schema Room.
- Efeitos ausentes no motor não bloqueiam este modo se a identidade e a preparação forem válidas. Eles são resolvidos fisicamente e permanecem ausentes no motor autônomo.
- O gerador de possibilidades reaproveita metadados e filtros básicos do fluxo físico. Ele pode omitir exceções, como permissões especiais no primeiro turno, e não calcula todos os custos/regras. Quando necessário, execute a exceção conforme a carta, atualize a mesa e registre o motivo; não suponha automação.
- A dificuldade muda somente prioridades entre opções claras. Não muda regras, sorteios, cartas compradas ou Prêmios. “Competitivo” não é uma simulação completa do adversário.
- Política recebe somente mão própria, campo público e referências pertinentes. Não recebe ordem de decks, identidades de Prêmios ou mão humana. No Solo Guiado, o usuário vê fisicamente a mão do BOT para operá-la, como na referência.
- Não há internet durante partidas com referências já baixadas, modelos generativos, backend ou biblioteca nova.

O tema preto/roxo e os quatro decks aprovados com seus efeitos implementados continuam em toda compilação. Próximos refinamentos devem partir de testes físicos, sem alterar o comportamento do BOT Autônomo.

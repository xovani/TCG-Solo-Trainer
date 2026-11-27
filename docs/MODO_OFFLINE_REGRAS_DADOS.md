# BOT Offline — regras e dados, mesa física

Adaptação dos itens **1. Material necessário a 11. Próximo passo: criar o adversário físico ideal** de [Pokémon TCG — Modo Solo de Treinamento](https://chatgpt.com/share/6ad10aab-3a54-83e9-bb52-a0e1bfca8e38), consultado em 15/10/2026. É o modo de treino com dois decks físicos, prioridades e dados. Não é a proposta separada de simulador digital. Mantidos o Android nativo e a ausência de câmera/scanner da especificação local. IA e tablet continuam adiados.

## Como usar

1. Importe e baixe as referências do deck em **Meus decks**. Sessenta cartas identificadas, com pelo menos um Básico, permitem selecionar a lista no novo modo. Nenhum efeito desconhecido é marcado como implementado.
2. Em **Nova partida**, escolha **Regras e dados • mesa física**. Selecionar um deck fora do motor validado também ativa esse modo. **Motor validado • cartas cobertas** mantém o funcionamento anterior.
3. Selecione dificuldade e, opcionalmente, o atacante principal do BOT. Prepare sete cartas, mulligans e compensações, Ativos/Banco e seis Prêmios fisicamente. Informe somente a mão do BOT, jamais a mão humana ou as faces dos Prêmios.
4. Confirme a compra inicial; para o BOT, informe a carta realmente comprada. Nenhuma carta é sorteada pelo aplicativo.
5. Solicite **Decisão BOT • prioridades**. O app usa a mão do BOT e as cartas públicas para propor Banco, evolução, Energia, Treinador, habilidade, recuo ou ataque. Prioridades variam pelo nível; empates usam D6 sem viés, com registro.
6. Leia a referência da carta e confira os requisitos reais. Se não puder executar, informe o motivo e descarte a proposta. O app exclui essa alternativa até a próxima reconciliação física.
7. Execute a proposta fisicamente e confirme. **Atualizar mesa • Jogador/BOT** registra os resultados: Ativo, Banco, dano, Energias identificadas, ferramenta, pilha de evolução, condições, descarte, Zona Perdida, Prêmios e contagens. A mão humana tem apenas quantidade; a do BOT tem as identidades efetivas.
8. Descreva a resolução e confirme a conferência dos painéis. Propostas ficam bloqueadas durante a resolução. Não há aplicação automática do texto das cartas nesse modo.
9. Após ataque ou encerramento sem ataque, confira Checape, nocautes, Prêmios e promoções. Registre vitória física quando aplicável; caso contrário, confirme o próximo turno.

O registro usa os mesmos Room, histórico e desfazer já existentes. Proposta, opção descartada e resolução pendente sobrevivem à retomada. Atualizar a mesa cancela a proposta anterior. Ao desfazer, reverta também as cartas físicas.

## Relação com os onze itens

| Item | Adaptação no app |
|---|---|
| 1. Material | Dois decks reais; D6 virtual auditado; moeda, marcadores e embaralhamento físicos. |
| 2. Níveis | Aprendiz, Intermediário e Competitivo; a dificuldade altera prioridades, sem alterar compras ou regras. |
| 3. Preparação | Checklist e quantidades por cópia; Ativo e Banco iniciais Básicos; seis Prêmios desconhecidos. Ativo inicial escolhido pelo usuário conforme atacante/PV/D6 do guia. |
| 4. Turno | Compra → consulta flexível de possibilidades → movimento físico → reconciliação → nova consulta → Checape. |
| 5. Prioridades | Banco útil, evolução do atacante, Energia no Ativo/reserva, compra/busca e recuo com propósito. |
| 6. D6 | Desempates registrados com amostragem sem viés; rolagem avulsa disponível. Não substitui moeda de efeito. |
| 7. Tipos de carta | Sugestões genéricas e referências dos tipos de carta da mão. Custos, buscas, alvos específicos e modificadores são conferidos fisicamente. |
| 8. Competitivo | Referência de dano fixo sugere nocautes e disputa de Prêmios; preservação e desenvolvimento do atacante. Dano variável não é convertido em valor fixo. Estratégia caseira, sem certificação de cálculo oficial. |
| 9. Regras | Turno inicial, uma Energia manual, um Apoiador, um Estádio e um recuo normal bloqueiam propostas incompatíveis. Evoluções ordinárias respeitam turno/entrada; exceções exigem registro físico. |
| 10. Treinos | Resultado e dificuldade persistentes; vitórias/derrotas/empates por nível e sugestão após cinco resultados, sem mudança automática de nível. |
| 11. Perfil | Atacante principal configurável; fichas e combinações específicas podem evoluir depois. |

## O que o modo garante e o que exige conferência

A compatibilidade com novas listas vem de referências e **recomendações condicionais**, não de um interpretador universal de textos. O app não exige uma implementação específica do Dialga para abrir sua mesa física. Também não certifica todos os limites de cópias, ACE SPEC, formato, estágios especiais, habilidades contínuas, modificadores de custo, imunidades, dano variável ou interações dessas cartas.

Propostas de ataque podem exigir descartar a opção por custo não atendido. Habilidades contínuas podem aparecer na referência; não as ative como ações. Use a opção de descarte com motivo. Energias especiais e reduções de custo exigem conferência. A estimativa de nocaute usa dano impresso fixo e PV públicos, sem prometer cálculo completo de Fraqueza, Resistência, ferramentas ou Estádios. A classificação compra/busca de Treinadores é uma heurística estratégica, não uma tradução em regras executáveis.

Após confirmação, as alterações de cartas e dano **não são inferidas**: registre os resultados físicos. Os painéis são registros assistidos; não fazem validação completa de conservação de cartas ou de origem por proprietário. Efeitos excepcionais podem ser executados fisicamente e descritos com auditoria. As propostas convencionais não cobrem automaticamente todas essas exceções.

O motor validado anterior continua separado, com transições específicas das 51 definições de cartas reais. Nenhuma carta baixada ganha `validated=true` por causa do novo modo. `BotDecisionPolicy`, `SelectedRulesEngine`, as listas anteriores, preferências e registros existentes permanecem disponíveis.

## Implementação e validação

- `PhysicalBotState` é um campo opcional em `GameState`; snapshots antigos não o possuem e mantêm seu modo anterior. Não há mudança destrutiva do esquema Room.
- `PhysicalBotView` contém mesa pública, mão do BOT e referências públicas necessárias. Não inclui a lista humana completa, histórico livre, mão humana ou ordem/prêmios ocultos.
- `PhysicalBotPolicy` pontua propostas; `PhysicalTraining` controla compra, confirmação, exclusão, resolução, edição pública e passagem de turno.
- Os dados já baixados na 0.5.0 são reutilizados. Não há nova chamada de rede para decidir, retomar ou editar a mesa.
- Fixtures públicas do Dialga e 34 referências bilíngues ficam somente nos fontes de testes e documentação, sem imagens. Não são um catálogo embarcado no APK principal.

Validação em 15/10/2026: **122 testes unitários e 15 instrumentados aprovados no S23**, build concluído e zero erros de lint. Inclui os dez testes de interface anteriores e cinco do novo fluxo. Atualização 0.6.0 instalada, três decks com payloads exatamente preservados e 77 referências bilíngues mantidas; backups locais em `artifacts/backups/s23-pre-06.tar` e `s23-post-06.tar`. Assinatura do APK verificada. Uma partida física completa permanece como avaliação do usuário. Detalhes no README e em `PROGRESSO.md`.

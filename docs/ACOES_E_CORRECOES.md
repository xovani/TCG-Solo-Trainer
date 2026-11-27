# Ações, voz e correções — 0.18.4

## Conferir as 60 cartas

Cada painel mostra **Cartas na mesa**, somando campo, cartas sob evoluções, Energias, ferramentas, Prêmios, descarte, Zona Perdida e Estádio do respectivo proprietário. O **Total geral** acrescenta mão e baralho. Uma carta de Energia que fornece duas Energias continua contando como uma carta; cartas sob evoluções contam individualmente.

Os editores mostram o total antes de salvar e rejeitam uma correção conhecida que não some 60. Confira todas as zonas no mesmo editor; não transfira apenas metade de um movimento. O painel do jogador permite corrigir a quantidade da mão sem revelar seus nomes. Se baralho/mão forem desconhecidos, o total é mostrado como desconhecido e não é certificado. Não há ajuste automático de uma zona para esconder diferença.

Ao alterar o Estádio físico, o app retira o novo da mão do proprietário e envia o anterior ao descarte de seu dono. Não faça esses descontos novamente no editor da mesa. Sem Estádio envia o anterior ao descarte; confirmar a mesma carta/dono não altera contagens. Regras e demais efeitos físicos continuam sob conferência do jogador.

## Escolher uma ação

No seu turno do BOT Autônomo, o campo **Buscar • Ação disponível** filtra as opções fornecidas pelo motor. Digite uma frase ou parte do nome, abra **selecionar ▾** e role a lista. Após escolher, confira o efeito abaixo, realize o movimento físico e pressione **Confirmar** nesse mesmo painel. **Cancelar** limpa seleção, busca e descrição sem executar nada. Selecionar, pesquisar ou falar não movimenta cartas. Não há janela intermediária para ações da lista. Se o ataque exigir moeda por Confusão, informe Cara/Coroa no próprio painel antes de confirmar.

Desde a 0.18.1, a lista mostra somente ação curta e carta, com alvo/posição quando necessários. As linhas têm altura mínima de 72 dp, espaçamento interno e divisórias. Após escolher, o painel **Efeito e detalhes da seleção** mostra a instrução completa e o texto de referência já baixado da carta no idioma selecionado. Desde a 0.18.2, Cancelar/Confirmar ficam logo abaixo desse painel. Sem referência disponível, a instrução do motor continua visível. Nenhum efeito é inferido pelo painel; Confirmar continua validando pelo motor e custos/escolhas de resolução permanecem quando exigidos pela carta.

No Solo Guiado, use **Possibilidade física** para encontrar uma opção, confira seus requisitos na carta e pressione **Adicionar possibilidade conferida**. Adicione as demais opções possíveis; a política do Solo Guiado continua escolhendo entre elas por prioridades, moeda e D6. A fala não comprova legalidade e não substitui a conferência física.

## Falar uma opção

**Falar opção** solicita microfone somente quando utilizado. Por exemplo: “usei o Poffin de Colega”. A transcrição fica visível, a busca considera nomes/termos das opções disponíveis e sugere uma seleção somente quando há correspondência suficientemente clara. Se houver vários alvos parecidos, escolha na lista. Nenhum identificador de ação é criado pela fala. Nomes em português seguem a preferência das cartas e referências já disponíveis.

Em **Opções de voz**, o reconhecimento local depende de serviço e idioma português instalados no Android. Quando indisponível, use a busca digitada ou escolha explicitamente **Usar serviço do sistema**. Esse serviço pode usar internet e enviar áudio ao provedor configurado no aparelho. O aplicativo não grava arquivos de áudio nem integra API generativa para essa função. A disponibilidade local não garante que o pacote de idioma esteja instalado; falhas apresentam alternativa por texto.

A escuta é cancelada quando a mesa muda, os controles ficam ocupados, a tela deixa de estar ativa ou o aplicativo vai para segundo plano. Resultados atrasados não são usados na mesa seguinte. Negar microfone mantém a lista e a busca digitada disponíveis. Uma transcrição que contenha negação ou cancelamento não seleciona uma ação automaticamente.

## Corrigir a mesa

**Corrigir mesa** fica disponível durante a partida. No autônomo, escolha Jogador/BOT, Ativo ou posição do Banco, a carta correta, o dano e um motivo. A correção é auditada e pode ser desfeita; o BOT automático fica pausado para permitir conferir o resultado.

Somente Pokémon do deck cadastrado e do mesmo estágio são aceitos. Energias, ferramentas, posição, condições e pilha de evolução são preservadas; a linha evolutiva e o limite de cópias precisam continuar válidos. A carta correta do BOT deve já estar na mão virtual: ela troca de lugar com a carta registrada na mesa, conservando as 60 cartas, a ordem do deck e os Prêmios. A correção não procura cartas em zonas ocultas.

Compras por efeito, distribuição de Prêmios e outras resoluções pendentes devem terminar antes da correção. Para corrigir uma escolha dentro de um efeito ou refazer uma evolução incompatível, use **Desfazer última ação confirmada**, reverta o movimento físico e registre novamente. Dano de nocaute segue o fluxo da partida.

No Solo Guiado, **Corrigir mesa** abre o editor físico do lado escolhido. Ele permite ajustar Ativo/Banco e demais registros; para uma compra informada errada, corrija a mão física do BOT nesse editor. Confira também as contagens e informe o motivo. Nenhuma carta física se move automaticamente.

### Remover um Pokémon registrado a mais

No autônomo, abra **Corrigir mesa**, escolha o lado e a posição, marque **Remover Pokémon desta posição** e escolha **Mão**, **Baralho • embaralhar** ou **Descarte**. Informe o motivo e pressione **Confirmar remoção**. Para corrigir um segundo Pokémon baixado a mais por uma busca de Poffin, escolha Baralho e devolva a carta física ao baralho. No BOT virtual, devolva a carta ao organizador: o aplicativo move a identidade para o deck virtual e embaralha, mantendo os Prêmios.

A operação move o Pokémon, toda a pilha de evolução e todos os anexos para o mesmo destino escolhido; isso é reconciliação do registro, sem aplicar efeito de carta. Não há nocaute, compra de Prêmios, reembolso de Treinador ou de custos. Para destinos diferentes entre anexos e Pokémon, prefira desfazer a jogada e registrá-la corretamente. Contagens são atualizadas; nenhuma identidade da mão do jogador é registrada. Se o Ativo for removido, escolha outro do Banco pelo fluxo de promoção. A remoção do último Pokémon do campo é bloqueada: refaça a preparação com Desfazer ou registre o encerramento adequado.

Resoluções, Prêmios e efeitos assistidos pendentes precisam ser concluídos ou desfeitos antes da remoção. A correção exige motivo, cancela proposta anterior, pausa o BOT automático e pode ser desfeita, inclusive restaurando o baralho anterior ao embaralhamento. No Solo Guiado, os controles **Remover Ativo/Banco • registrar destino abaixo** já estão no editor físico; registre também o destino, contagens e movimento das cartas reais.

O painel antigo de contagens e dano do jogador continua acessível. Nenhum desses controles implementa efeitos ausentes nem transforma o motor em suporte universal a cartas.

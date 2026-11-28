# Verificação das resoluções pendentes no Windows 0.2.23

28/11/2026. Inspeção estática; nenhuma alteração de código, compilação, instalação ou interação com partidas reais nesta verificação. Android0.20.39/70 e Windows0.2.23 permanecem nas versões entregues.

O defeito específico Android era um filtro persistente de Pokémon/vaga excluindo ResolveEffect. DesktopActions não recebe esse filtro; o painel é lateral permanente em Main.kt. DesktopMatch.actions/humanReports consultam o estado atual e as ações legais. A categoria volta para Todas quando deixa de existir no conjunto disponível. Sair da página e voltar recria o painel e seu estado local; abrir/fechar detalhes de uma carta mantém o painel subjacente.

Existe um risco distinto: query é remember sem chave de etapa/partida. A lista exige actionTitle.contains(query), inclusive durante efeitos pendentes. Se o usuário buscar o nome de um Treinador e jogar essa carta, o texto pode continuar filtrando os comandos de descarte, escolha de alvo, compra ou promoção, deixando a lista vazia. A troca automática de categoria não limpa query. Limpar Buscar ação ou carta remove esse filtro. Os controles próprios de distribuição agrupada de marcadores e Checape retornam antes desse filtro e não dependem dele.

Essa é uma conclusão da leitura do fluxo, não uma reprodução na GUI Windows. Nenhuma correção ou novo pacote Windows foi produzido nesta verificação. Caso seja corrigido, preservar a busca normal, fazer pendências terem prioridade sobre filtros de apresentação e testar a transição de Treinador para resolução, compra e promoção, usando dados isolados; sem alterar legalidade, BOT ou persistência.

Referências: desktop/src/main/kotlin/br/com/solotrainer/desktop/DesktopActions.kt (DesktopActions, query, available e LazyColumn), DesktopMatch.kt (actions/humanReports) e Main.kt (painel lateral). O motor continua a autoridade final; nenhuma pendência foi cancelada ou executada.

## Correção posterior

Risco tratado no Windows0.2.24. Ver WINDOWS_0224_RESOLUCOES.md e artifacts/validation/windows-pending-actions/release.json. O diagnóstico acima descreve somente a inspeção histórica da0.2.23.

# Diagnóstico do deck Alakazam no S23 — 17/10/2026

**Registro histórico:** o diagnóstico abaixo antecede a implementação atual. A importação e os handlers da lista solicitada foram tratados na [entrega Central/Codex e decks](ENTREGA_020_CENTRAL_CODEX_DECKS.md), validada no Tab S7 FE. Não interpretar as pendências deste diagnóstico como estado vigente.

Análise somente; nenhum efeito aprovado, biblioteca alterada ou aplicativo recompilado nesta atividade.

## Importação da lista

O editor recebeu uma lista de 60 cartas com cabeçalho `Treinador: 34`. `DeckImporter.headingPattern` reconhece `Treinadores`, mas não `Treinador`; o cabeçalho gerou erro na linha 11 e bloqueou `syncPreview`/`saveDeck`. Efeitos pendentes não impedem salvar uma lista sintaticamente válida. Defeito do reconhecimento do cabeçalho ainda não corrigido no código.

## Resposta do ChatGPT

Solicitação `498341c0-6316-4378-9c94-8796a7bd1521`, `lote-0001`, dez componentes. Capturas: `artifacts/device/s23-effect-response-validation-diagnostic.*` e `s23-effect-response-validation-error.*`. Cópia recebida: `artifacts/audits/alakazam-response-received.txt`.

- Reproduzido no aplicativo: `Revisão: Inválido`, `INVALID_JSON: JSON inválido na posição 79`.
- Parser JSON independente confirmou linha 1, coluna 80: `requiredCapabilities` contém `\(\)` em vez de uma lista JSON. Outras listas também têm marcação LaTeX/escapes incompatíveis.
- Dez campos `source` foram convertidos em links Markdown, em lugar das URLs literais exigidas pelas referências. Essa modificação também impede correspondência exata dos textos/metadados e dos digests, mesmo depois de corrigir a sintaxe.
- As dez definições têm `program: null` e diagnósticos `UNRESOLVED`. Portanto, não são programas executáveis; corrigir apenas a sintaxe não habilita esse lote.

Os diagnósticos mencionam, entre outros, recuperação de cinco cartas, troca após ataque, gatilho de habilidade ao evoluir, seleção por Estágio 1/2 ou ausência de Rule Box, alvo exclusivamente no Banco, restrição passiva de ACE SPEC e revelação/descarte da mão adversária. O registro declarativo atual possui limites/contextos/seletores que não representam integralmente essas cláusulas. Exemplos confirmados no código: `RECOVER` limitado a 1–3 por instrução; `SWITCH` declarativo apenas para Treinador; habilidade externa sem gatilho específico de evolução. Não confundir a cobertura de handlers nativos específicos com as capacidades externas importáveis.

O prompt atual já pede JSON puro, referência exata e `program=null` para cláusulas não representáveis. A resposta recebida descumpre o formato e declara pendências; não prova falha na execução de um programa válido. A origem da transformação visual (geração ou cópia/colagem) não foi determinada. Não houve normalização silenciosa, substituição de digests ou remoção de restrições para forçar aprovação.

Próximos trabalhos possíveis: corrigir o cabeçalho singular; melhorar mensagens de JSON/links formatados; ampliar capacidades declarativas com testes de equivalência e segurança para as mecânicas efetivamente ausentes. Não marcar o deck como suportado integralmente antes disso.

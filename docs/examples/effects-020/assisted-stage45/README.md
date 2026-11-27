# Exemplos sintéticos — Etapas 4 e 5

Emitidos por `AssistedKnowledgeContractTest` a partir dos serviços reais:

- `prompt-example.txt`: solicitação `fixed-request`, lote `lote-0001`, uma pendência de Treinador sintético.
- `response-synthetic.json`: interpretação simulada de compra de duas cartas, com operação realmente disponível, validada contra a evidência sintética independente.
- `response-invalid-batch.json`: resposta associada ao lote errado; deve ser rejeitada nesse contexto.
- `valid-synthetic.stknowledge`: pacote portátil íntegro e tecnicamente consistente, com a mesma capacidade.
- `invalid-integrity.stknowledge`: conteúdo com digest portátil incorreto; deve ser recusado.

Não são cartas oficiais nem um pacote pronto para ativar em instalações reais. Os IDs NEW e os metadados são fixtures. Mesmo o arquivo portátil íntegro precisa de evidência independente no destino e revisão explícita. Os testes fazem o ciclo completo em bancos isolados, sem dados ou aparelhos reais. O formato de resposta difere do formato portátil; selecione a operação correspondente na Central.

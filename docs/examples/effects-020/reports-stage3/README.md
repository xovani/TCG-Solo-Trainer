# Exemplos de relatórios — Etapa 3

Os quatro arquivos `preset-*.json` foram gerados por `DeckEffectAnalyzerTest` a partir das listas e referências públicas distribuídas no APK. `pending-synthetic.json` usa uma fixture de teste não oficial com redação desconhecida; não é pacote de efeitos para instalar.

Este é o formato interno `DeckEffectReport` versão 1, não `SoloEffectPackage` nem `.stknowledge`. Nenhum arquivo contém partida, mão, Prêmio oculto, ação ou aprovação de efeito. `coverageComplete` trata da cobertura, não substitui a legalidade de deck validada por `DeckValidator`. Campos de capacidades vazios em componente pendente significam que as operações necessárias ainda não foram determinadas.

Os testes geram os relatórios atuais em `app/build/reports/effects-stage3/`. As cópias aqui documentam a entrega; o arquivo de validação inclui os relatórios executados e os hashes de preservação. Não editar os JSONs para marcar suporte artificialmente.

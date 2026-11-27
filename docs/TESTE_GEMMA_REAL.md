# Teste real do Gemma no S23 — 15/10/2026

**Resultado: execução local confirmada; automação de partidas ainda não aprovada.** Os resultados abaixo usam o modelo importado, sem respostas pré-definidas e sem inferência remota.

## Ambiente e modelo

- Galaxy S23 Ultra SM-S918B, Android 16, conectado por ADB.
- Arquivo importado: `gemma3-1b-it-int4.litertlm`, aproximadamente 557 MB.
- SHA-256 registrado na importação: `1325ae366d31950f137c9c357b9fa89448b176d76998180c08ceaca78bba98be`.
- LiteRT-LM Android 0.8.0, CPU, contexto configurado em 8192 tokens, limite de geração de dois minutos.
- Modelo permanece no armazenamento privado; atualização do APK preserva a importação.

## Resultados observados

| Cenário | Resultado |
| --- | --- |
| Botão **Testar modelo local**, solicitando apenas `PRONTO` | Resposta correta em **5036 ms**, incluindo carregamento. |
| Preparação física com a lista real de Mega Lucario, protocolo original | Geração excedeu o prazo. O teste também revelou que o timeout era tratado como cancelamento sem mensagem de erro. |
| Ataque de Dialga com uma Energia Metal, protocolo original | **18949 ms**, mas copiou o exemplo do contrato com `ID_VISIVEL` e produziu JSON inválido. Nenhuma ação aplicada. |
| Preparação com contexto menor e instruções específicas da fase | **9430 ms**, entrada de **3447 caracteres**. Devolveu nomes de ataques dentro de `commands`, em vez de objetos de operação. Resposta rejeitada. |
| Turno de Dialga com contexto revisado | Excedeu dois minutos. Agora o aplicativo informa o motivo corretamente; nenhuma resposta parcial é aplicada. |
| Pergunta isolada sobre qual ataque Dialga pode usar com uma Energia Metal | Entrada de **770 caracteres**, resposta **Beam** em **1886 ms**, correta. Esse teste não executa uma partida. |

`GemmaRealDeviceTest` contém três testes reais: preparação pela interface, ataque pela interface e pergunta focada sobre custo. **Os dois testes de integração de partida falharam; a pergunta focada passou.** Os testes com provedor injetado em `GemmaDeviceTest` são diferentes e não substituem essa validação.

Durante uma geração foi observada PSS do processo de aproximadamente **1,2 GiB**, incluindo aplicativo e instrumentação. É uma amostra, não um levantamento de pico ou garantia para outros modelos/aparelhos. Não foi feito benchmark de bateria nem comprovado desempenho de um turno completo.

## Correções realizadas durante os testes

- Contexto passa os dados mecânicos das cartas como objetos JSON, evitando um JSON escapado dentro de outro.
- Na preparação, são enviados os textos necessários para escolher Pokémon; textos de Treinadores e Energias não utilizados nessa fase são reduzidos a identificação/categoria.
- Instruções específicas por fase, com formato direto e sem exemplo contendo referência fictícia copiável.
- Timeout de inferência convertido em erro explícito. Cancelamento solicitado pelo usuário continua distinto.
- Novos testes unitários preservam o formato estruturado e rejeitam o tipo de resposta inválida realmente observado.

Essas alterações corrigem problemas de integração, mas **não fizeram a automação passar nos testes reais**. Não foi criado fallback disfarçado para o BOT Kotlin, preenchimento de jogadas ausentes ou reparação que invente comandos.

## Como repetir

Com o modelo importado e as cartas dos decks baixadas:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/gradle.ps1 connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=br.com.solotrainer.GemmaRealDeviceTest'
```

São esperadas falhas nos dois cenários de partida enquanto a combinação modelo/protocolo continuar sem correção. O teste depende de modelo local e referências; condições ausentes são sinalizadas por `assumeTrue`. Sem o modelo, testes pulados não contam como aprovação.

Logs de respostas pertencem a cenários temporários controlados e ficam em `cache/gemma-real-*.jsonl` no aparelho. Resultados desta execução foram preservados em `artifacts/references/gemma-validation`. Não incluem a mão de uma partida do usuário. Somente sessões `ui-m11-real-<UUID>` criadas pelo teste são apagadas na limpeza.

## Consequência para o desenvolvimento

O modo anterior deve permanecer. O resultado favorável da pergunta curta sugere testar decisões menores e contratos mais simples; também será necessário avaliar capacidade do modelo para interpretar os efeitos. Isso é uma direção de investigação, não uma correção comprovada. Não há evidência para declarar suporte a qualquer deck, partida completa ou jogo autônomo confiável com a configuração atual.

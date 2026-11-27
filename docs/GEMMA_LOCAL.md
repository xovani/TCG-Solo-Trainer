# Gemma local: duas formas de acompanhar a mesa

**Atualização 0.11.1:** modelo real importado e testado no S23. Inferência simples e pergunta focada sobre custo passaram; preparação e turno no aplicativo falharam. **Automação não aprovada.** Veja [TESTE_GEMMA_REAL.md](TESTE_GEMMA_REAL.md). O modo anterior continua disponível.

## Direção aprovada

O adversário generativo interpreta as cartas e escolhe suas próprias jogadas. O jogador possui seu deck físico e pode representar o campo adversário com um segundo deck físico ou acompanhar esse campo na tela. O relato ao final do turno informa alterações públicas, Treinadores, habilidades, ataque, dano, nocautes e restrições duradouras.

A implementação 0.11.0 acrescenta esse fluxo sem depender de `CardCatalog.supports`, `AutomaticRules`, `SelectedRulesEngine` ou de ações legais enumeradas pelo motor anterior. Importação, cache, interface Compose, Room e gestão de partidas são reaproveitados. **O modo anterior somente será retirado da criação depois de validar inferência real e uma partida no aparelho**, conforme a condição estabelecida pelo usuário. Os dados antigos não serão convertidos em estados inventados.

## Instalar o modelo

1. Acessar [a distribuição oficial Gemma 3 1B](https://huggingface.co/litert-community/Gemma3-1B-IT).
2. Entrar em uma conta Hugging Face, ler a licença e aceitar se concordar. A consulta sem autenticação retornou HTTP 401; o aplicativo não contorna esse controle.
3. Em **Files and versions**, baixar `gemma3-1b-it-int4.litertlm`. Esse modelo pequeno é candidato para o primeiro teste; a qualidade para Pokémon TCG ainda precisa ser medida.
4. No aplicativo, abrir **Configurações → Importar modelo Gemma .litertlm** e escolher o arquivo. Arquivos `.task`, `.gguf` e `.safetensors` não são aceitos por este fluxo.
5. Executar **Testar modelo local**. O teste solicita uma resposta simples e mede a duração; não certifica a habilidade de jogar.
6. Baixar as cartas dos decks e abrir **Nova partida Gemma**.

Não fornecer senha ou token ao aplicativo. O modelo fica em `noBackupFilesDir/gemma`, fora do APK e dos backups de dados de partidas. Importação usa arquivo temporário, SHA-256 e substituição atômica. Arquivo existente é preservado se a cópia falhar. Importar não comprova compatibilidade: inicialização/inferência pode rejeitar um modelo incorreto.

## Arquitetura

```mermaid
flowchart TD
    D[Decks importados e textos baixados] --> S[Partida Gemma persistida]
    U[Relato público do jogador] --> S
    S --> P[Projeção com campo público e mão do Gemma]
    P --> G[Gemma local via LiteRT-LM]
    G --> J[Proposta JSON com explicação e operações]
    J --> V[Validar estrutura, referências e inventário]
    V --> C[Conferência física ou execução digital]
    C --> S
    S --> H[Histórico e desfazer]
```

- `GemmaGame`: cópias individuais das 60 cartas, zonas, ordem privada do deck e Prêmios, mão, campo humano público, fase, notas, resultados e registro.
- `GemmaContext`: constrói contexto novo por decisão. Não serializa a partida completa nem mantém conversa nativa entre decisões. Deck/Prêmios fechados, semente e mão humana não entram no payload.
- `AndroidGemmaRuntime`: integração real com `com.google.ai.edge.litertlm:litertlm-android:0.8.0`, CPU, tarefas fora da interface, limite de resposta e timeout de geração. O carregamento nativo pode demorar. Runtime liberado ao final de cada solicitação para reduzir memória retida; isso acrescenta tempo de carregamento.
- `TrainerViewModel`: prepara, solicita, valida antes de salvar proposta, confirma, registra relato, executa sequência digital e desfaz.
- `GemmaScreens`: importação/teste, escolha de mesa, preparação, campo, propostas, relato, esclarecimentos e histórico.

A versão do runtime está fixa e compila com o Kotlin 2.1.20/SDK existente. A 0.18.0 consultada publica dependências Kotlin 2.4.0; não foi incorporada uma atualização geral da ferramenta durante essa mudança. Documentação atual pode descrever APIs diferentes das existentes na 0.8.0; a implementação foi conferida contra o artefato utilizado.

Referências: [LiteRT-LM Kotlin](https://github.com/google-ai-edge/LiteRT-LM/blob/main/docs/api/kotlin/getting_started.md), [metadados oficiais Maven](https://dl.google.com/dl/android/maven2/com/google/ai/edge/litertlm/litertlm-android/maven-metadata.xml). Não há API remota, backend, scanner, assinatura ou chave para executar decisões.

## Execução

O modelo escolhe operações genéricas: mover uma cópia conhecida, comprar, embaralhar, buscar, consultar topo, lançar moeda, alterar dano/condições, registrar nocaute, atualizar campo público, manter efeitos em andamento e encerrar preparação/turno. Evoluções e ligações usam referências individuais; todos os movimentos de uma proposta são aplicados atomicamente.

Compras e Prêmios vêm das posições persistidas, nunca de uma identidade inventada pelo modelo. Uma busca autoriza consultar o conteúdo do deck sem sua ordem; consulta ao topo revela somente a quantidade solicitada. Compras, buscas, consultas e moedas encerram a proposta: a decisão seguinte recebe o resultado real. Propostas que tentam continuar antes desse resultado são rejeitadas.

Na mesa física, confirmar cada jogada lógica e executar as instruções. Na digital, pode-se solicitar uma ação para conferir ou executar uma sequência de até 24 decisões, interrompível. A sequência para ao devolver o turno, encontrar pergunta, repetição, erro ou alteração proposta da mesa humana que exige conferência. Cada decisão aplicada é salva. Decisões envolvendo uma escolha humana precisam de esclarecimento; não podem ser adivinhadas apenas a partir da mesa final.

Textos dos dois decks ficam congelados no snapshot da partida. A atualização do catálogo não os substitui silenciosamente. Proposta pendente, histórico, resultado e até 12 estados de desfazer são persistidos no JSON da sessão, sem migração destrutiva ou alteração da versão 2 do Room.

## Limites e condição para substituir o modo anterior

O executor valida estrutura e conservação das cartas. **Ele não prova que a interpretação do Gemma respeita todos os efeitos, custos, escolhas obrigatórias e exceções.** O modelo pode devolver JSON inválido, pedir operação ausente ou interpretar uma carta incorretamente. Não há fallback disfarçado para o BOT Kotlin. Ação inválida não é aplicada; esclarecimentos e desfazer permitem revisão.

Operações não disponíveis, como manipulações específicas de posições do fundo do deck ou certas interações com informações ocultas do jogador, precisam ser sinalizadas. Não há garantia de cobertura universal, nível competitivo ou desempenho adequado em todo Android. O texto livre do relato deve conter somente informação pública; o usuário ainda pode revelar algo indevidamente se escrever sua mão nesse campo.

Antes de retirar o modo antigo: importar modelo autorizado, testar carregamento e protocolo real, jogar turnos completos nos dois modos, medir duração/RAM/aquecimento, testar retomada e revisar interpretação de custos/efeitos com decks reais. Se a qualidade do modelo pequeno não bastar, avaliar outro modelo compatível antes de prometer substituição.

Testes unitários verificam estados, privacidade, operações, determinismo e persistência. `GemmaDeviceTest` injeta um provedor **explicitamente fictício apenas nos testes** para verificar a interface e o contrato. Esses testes não constituem evidência de que o Gemma real jogou uma partida.

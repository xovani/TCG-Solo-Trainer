# Solo Trainer Knowledge Package — formato 1

Pacote portátil de conhecimento adicional, extensão `.stknowledge`, **um JSON UTF-8, sem ZIP**. Implementação normativa: `domain/effects/KnowledgePackageCodec.kt`. O arquivo não é um backup de decks, banco ou partidas.

## Estrutura

Todos os campos externos listados são obrigatórios; campos desconhecidos são recusados.

| Campo | Conteúdo |
|---|---|
| `knowledgeFormatVersion` | Inteiro 1. |
| `manifest.kind` | Texto exato `Solo Trainer Knowledge Package`. |
| `manifest.effectSchemaVersion` | Inteiro 1. |
| `manifest.createdAt` | Data ISO-8601 UTC da exportação. |
| `manifest.definitionCount` | Inteiro entre 1 e 200, igual ao tamanho da lista. |
| `manifest.requiredCapabilities` | IDs reais do registro `EffectCapabilities`, sem repetição. Capacidades utilizadas precisam estar declaradas. |
| `definitions` | Lista de `PortableEffect`, uma revisão por identidade de efeito. |
| `contentDigest` | SHA-256 do conteúdo canônico tipado, com prefixo `sha256-json-v1:`. |

Cada `PortableEffect` contém:

| Campo | Conteúdo |
|---|---|
| `definition` | `ExternalEffectDefinition` completa, conforme o contrato da Etapa 1. |
| `definitionDigest` | SHA-256 hexadecimal da serialização estrita da definição usada no repositório, com defaults incluídos. |
| `effectKey` | Identidade estável calculada por `EffectIdentity`, compartilhada com o repositório. |
| `revisionId` | `effectKey:definitionVersion`. |
| `provenance` | `origin` e `createdAt` originais; não contém observações pessoais da revisão. |

A identidade do efeito usa coleção/número normalizados, provedor, ID do provedor, variante, tipo e chave do componente. Texto/digest não substituem identidade: mudar o texto exige uma revisão, sem sobrescrever a anterior. Índices de componentes e variante seguem as restrições do contrato; variante arbitrária ainda não é inferida a partir de `CardId`.

## Canonicalização e integridade

O codec primeiro verifica tipos, campos, limites e contrato declarativo, materializa os defaults permitidos dos DTOs e reserializa com `encodeDefaults=true`. Para o digest do conteúdo:

1. Remover somente `contentDigest` do objeto superior reserializado.
2. Ordenar recursivamente as chaves dos objetos pelo comparador de strings Kotlin/Java; preservar ordem das listas.
3. Preservar texto Unicode exato, sem normalização; usar inteiros do contrato e a serialização JSON do projeto.
4. Calcular SHA-256 dos bytes UTF-8 desse JSON e acrescentar o prefixo `sha256-json-v1:`.

Não se trata de promessa de implementação de RFC 8785. O algoritmo é o mesmo helper de canonicalização da Etapa 1; defaults omitidos mas semanticamente equivalentes são materializados antes do cálculo. `definitionDigest` segue a serialização de `ExternalEffectDefinition` do repositório, enquanto `referenceDigest` segue o algoritmo canônico de referência já documentado. Exemplos emitidos pelos testes demonstram os valores reais.

O hash detecta divergência do conteúdo canônico, **não autentica o autor e não comprova correção semântica**. Um terceiro pode recalcular um hash para uma interpretação errada; referências independentes e aprovação humana continuam obrigatórias.

## Exportação

Exporta somente as revisões adicionais **atualmente ativas e aprovadas**, revalidadas pelo repositório. Revisões antigas/inativas e histórico permanecem no dispositivo de origem; não são copiados integralmente. A biblioteca nativa já acompanha o APK e não é duplicada. A operação não depende de existir um deck ou partida.

São excluídos decks completos, solicitações/prompts, nomes de decks, observações de aprovação, histórico pessoal, preferências, snapshots, ações, mãos, Prêmios e chaves. Procedência pública da definição é preservada inclusive numa reexportação após transferência. Origem é metadado, nunca instrução de carregamento.

Uma biblioteca vazia ou acima de 200 efeitos ativos não é exportada parcialmente: a operação retorna erro claro. O limite total de 2 MiB também vale para a saída. Salvar usa `CreateDocument`; compartilhar usa `FileProvider` restrito a `cache/knowledge-share/`, com permissão temporária de leitura. Nenhuma permissão ampla de armazenamento foi adicionada.

## Importação e mesclagem

`KnowledgeTransferService.preview(bytes)` verifica estrutura, SHA, versões, capacidades, revisão/digests e compatibilidade declarativa. A validação autocontida do codec prova apenas consistência técnica do arquivo: não cria `ApprovedEffectRevision`.

O serviço compara **todas** as referências com o catálogo local obtido independentemente no destino. Se faltarem metadados, o arquivo pode ser mostrado para revisão, mas a ativação é rejeitada com diagnóstico; não se usa o próprio arquivo para fabricar evidência. Baixe/confira as cartas pelos fluxos existentes antes de tentar novamente.

Uma solicitação de transferência recebe ID determinístico `transfer-<hash do conteúdo>`. As referências independentes ficam na linha normal de `effect_requests`; procedências ficam numa linha reservada `@transfer:<requestKey>`, sem alteração do schema 3. Essa procedência nunca autoriza execução. A mesclagem usa o repositório existente, com confirmação vinculada ao digest portátil e aos digests exatos das definições, seguida de revalidação do cache e das gerações da biblioteca.

- Revisão nova compatível: pode ser aprovada explicitamente.
- Revisão idêntica: duplicata, sem nova ativação; repetir o arquivo não duplica definições.
- Mesma revisão com conteúdo diferente: conflito.
- Revisão antiga desconhecida abaixo da ativa: conflito, sem downgrade automático.
- Efeito desativado localmente: a mesma revisão continua duplicada/inativa; outra revisão recebida não contorna a desativação e produz conflito.
- Conhecimento nativo: não pode ser sobrescrito.
- Conhecimento local ausente no arquivo: permanece intacto.

Aplicação é transacional; falhas não deixam revisões, ponteiros ou importações parcialmente aplicados. Histórico e reversão usam `effect_imports`/`effect_changes`; a reversão não apaga revisões nem altera snapshots de partidas. Alteração local posterior bloqueia reversão automática. Resolver conflitos por sobrescrita forçada não foi implementado nesta entrega.

## Limites e segurança

Teto de 2 MiB, 200 definições, profundidade 16 e demais limites lexicais da Etapa 1. Rejeita chaves duplicadas inclusive escapadas, UTF-8 inválido, tipos coercíveis, campos extras, arquivo truncado, versões futuras, operações desconhecidas, cláusulas não resolvidas e digests divergentes. A estrutura é apenas dados: não existe execução de scripts, reflexão por nome ou busca de código remoto. URLs de referência são comparadas como texto; não são acessadas pelo importador.

O processamento ocorre fora da thread principal, com suspensão/cancelamento e transações Room. Leitura SAF é limitada enquanto consome o stream, sem confiar no tamanho informado pelo provedor. Um arquivo inválido deixa a biblioteca intacta; metadados de uma prévia tecnicamente válida podem ficar persistidos para rastreabilidade, sem ativação.

## Exemplos

Em `docs/examples/effects-020/assisted-stage45/`: `valid-synthetic.stknowledge` e `invalid-integrity.stknowledge`, gerados pelos testes do codec. São fixtures não oficiais, não uma biblioteca pronta de cartas reais. Mesmo o exemplo válido não pode ativar no destino sem a referência independente sintética correspondente.

Compatibilidade atual: formato portátil 1, contrato de efeitos 1, IR 1 e capacidades efetivamente registradas pelo executor. Compartilhar um arquivo não instala capacidades novas no outro aparelho; uma versão incompatível será recusada.

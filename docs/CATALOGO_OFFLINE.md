# Catálogo de cartas — 0.4.0

> Atualização 0.5.0: as duas listas abaixo receberam implementações determinísticas em `ExpandedCatalog`/`DeckEffects` e agora passam na seleção de partidas. Os bloqueios de efeitos descritos neste relatório se referem à entrega 0.4.0 e continuam valendo para outras cartas sem implementação. Veja [a entrega de efeitos](EFEITOS_DECKS_USUARIO.md).

O problema anterior era a dependência de nove definições locais: cartas como Dragapult ex TWM 130 e Mega Lucario ex MEG 77 não eram reconhecidas. Esta entrega acrescenta uma base persistente de referência, separada do motor de regras.

## Fontes e identificadores

A [API pública documentada do Limitless](https://docs.limitlesstcg.com/developer) é voltada a torneios, participantes, partidas e listas. Não foi encontrada nessa documentação uma API geral de textos de cartas bilíngues. O app aceita as listas exportadas no padrão Limitless/TCG Live e oferece o link da impressão para conferência no Limitless, mas não depende de raspagem do HTML do site.

A consulta usa a [API REST TCGdex](https://tcgdex.dev/rest), sem chave, para dados de referência. Trata-se de uma fonte comunitária; identificação não equivale a validação oficial de todos os efeitos ou de formato competitivo. A [cobertura varia por idioma](https://tcgdex.dev/status).

Resolução: código da lista → pesquisa exata `abbreviation.official` da coleção em inglês → confirmação da abreviação no detalhe da coleção → número local → detalhe da carta nas línguas `en` e `pt`. Exemplos confirmados: TWM→sv06, MEG→me01, BLK→sv10.5b e SVE→sve. Não há associação por semelhança de nome ou escolha entre coleções ambíguas.

O número importado continua textual: `6`, `006` ou `0006` compartilham chave de consulta, preservando a impressão original na lista. IDs alfanuméricos não são convertidos em números. Nomes importados são comparados com os nomes das línguas disponíveis, aceitando apóstrofos tipográficos e as notações explícitas de Energias `Basic {F}/{P}/{R} Energy` usadas nas listas fornecidas. Nomes arbitrários não são traduzidos automaticamente.

## Cache e falhas

- Room v2 cria `card_catalog` por migração aditiva 1→2; decks e partidas existentes são preservados.
- O cache mantém o mapeamento da coleção, a referência em inglês, a tradução disponível e data da consulta. Português ausente usa inglês com aviso no detalhe.
- A referência em inglês é gravada antes da tentativa de tradução: uma falha posterior não descarta os dados já obtidos. Falhas não substituem cache existente por vazio.
- **Conferir importação**, abrir cartas e mudar idioma não fazem consultas. Downloads são explícitos, por lista/deck ou atualização dos decks salvos.
- Downloads normais reutilizam as referências concluídas. **Atualizar cartas dos decks salvos** consulta novamente coleções/cartas/traduções. Um 404 de tradução não significa que a carta não existe; pode ser tentado novamente na atualização.
- Após fechar/reabrir o app, cartas baixadas continuam acessíveis. Cartas nunca baixadas exigem conexão. Não é um espelho de todas as coleções e não garante que qualquer carta já esteja disponível sem rede.
- HTTPS GET com host fixo, redirecionamentos desativados, conexão de 8 s, leitura de 12 s e resposta limitada a 2 MB. HTTP 429/interrupções são informados e o lote para; dados obtidos permanecem. Até 600 identidades distintas por solicitação.
- Não são enviados nomes de decks, listas completas, mãos, eventos ou sessões. A fonte recebe os códigos públicos consultados, idioma e metadados normais de uma conexão de internet. Não há IA nesta integração.

## Interface e limites

Configurações permitem Português/English, exibem a quantidade de identidades baixadas e oferecem atualização explícita. A preferência persiste no DataStore. Na lista e no detalhe da carta, nomes/textos seguem a preferência; preparação, seleção de compras e painéis da mesa usam os nomes baixados. Instruções de ações e auditoria preservam o texto do motor implementado.

Cada deck informa quantas cartas estão **identificadas** e quantas possuem **efeitos suportados**. A API não alimenta `AttackDefinition`, política BOT ou validadores de ações. `CardIdentity` e `CardText` são referências de leitura; `CardDefinition.validated` continua reservado ao catálogo de regras implementadas. Exceções de limite, formato/rotação e efeitos externos não são certificados pelo download.

Portanto, as listas do usuário podem ser importadas, identificadas e consultadas offline, mas ainda não iniciam treino automático completo. As ações de Mega Lucario/Dragapult e seus Treinadores exigem novas transições e testes próprios: busca e revelação, descarte como custo, anexação por efeito, distribuição de contadores, ferramentas, habilidades, ACE SPEC e outras exceções. Texto baixado ou uma futura IA não substituem essas regras.

## Validação

Listas exatas fornecidas pelo usuário: [Mega Lucario](examples/mega-lucario-usuario.txt) e [Dragapult](examples/dragapult-usuario.txt), ambas com 60 cartas. Os títulos de categorias podem indicar número de identidades ou de cópias; a soma efetiva das linhas é a quantidade usada pelo app.

- Nove testes unitários novos: ambas as listas, cache bilíngue após recriação do repositório sem requisições, português ausente, atualização offline falha, timeout de tradução, impressão incorreta, separação referência/motor, notação de Energia e apóstrofos. Total: **61 testes unitários**.
- Três instrumentados novos no S23 Ultra Android 16: migração v1 com deck/partida preservados, idioma após recriar a Activity, e download real das duas listas seguido de resolução de nomes, importação pela UI e releitura com cliente que falha se qualquer requisição ocorrer. Total: **sete testes instrumentados aprovados**, incluindo os quatro do marco 2. As duas listas correspondem a **44 identidades distintas; 44/44 baixadas em inglês e português**, sem conflitos de nome nas entradas fornecidas.
- Os testes usam nomes/IDs temporários próprios e removem somente seus decks/sessões; o cache público útil é mantido. A propriedade que impede a desinstalação ao fim dos testes permanece ativa.
- Antes da instalação, foi criado backup local do banco/preferências do aparelho em `artifacts/backups/`, ignorado pelo Git. Comparação posterior pelo `scripts/verify_app_backup.py`: schema 1→2, dois decks anteriores preservados com payloads exatamente iguais; nenhuma sessão anterior existia no aparelho. O teste de migração isolado também preservou um registro de sessão. As referências e relatórios de teste não são publicados.

Resultados de build, lint e caminhos dos relatórios estão no [README](../README.md). Uma consulta bem-sucedida não comprova ausência de erros ou completude da base externa.

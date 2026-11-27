# Retorno ao motor Kotlin — 0.12.0

Direção definida em 15/10/2026: encerrar o experimento Gemma e voltar ao motor de regras e ao BOT estratégico Kotlin. Novas mecânicas serão implementadas, testadas e entregues por atualização do APK com o usuário.

O fluxo principal volta a ser **Nova partida → preparar baralho virtual do BOT → jogar com decisões explicadas**. Mantidos os níveis Aprendiz, Intermediário e Competitivo, importação de listas, consulta de cartas, cache PT/EN, compilador de efeitos reconhecidos, histórico, desfazer, finalizar e excluir partida com confirmação. O motor continua sendo a autoridade; baixar texto não garante que seu efeito esteja implementado.

Removidos do código compilado as telas, runtime LiteRT-LM, prompts e executor experimental Gemma. Fontes anteriores estão em `archive/gemma-2026-10-15.zip`, fora do APK. O modelo já importado permanece inativo no armazenamento privado para evitar exclusão de dados; não é carregado pelo aplicativo restaurado. Documentos Gemma permanecem somente como histórico.

Não há migração destrutiva de banco. Os quatro campos JSON de eventuais sessões experimentais são preservados de forma opaca, sem dependência das classes Gemma. Essas sessões abrem como arquivos, com possibilidade de finalizar ou excluir por decisão do usuário; não são convertidas em partidas do motor.

## Ampliação de decks

1. Importar a lista e baixar as identidades/textos.
2. Consultar as cartas e os motivos de efeitos pendentes.
3. Implementar as mecânicas ausentes no motor/compilador com referências e testes.
4. Recompilar e instalar por atualização, preservando os decks e o cache.

## Possibilidade futura: adversário generativo OpenAI

É viável estudar o fluxo de dois decks físicos ou adversário digital com relato público do turno humano. Ainda não implementado nesta entrega. A troca do decisor não garante a correção das regras de todas as cartas: o app precisa controlar zonas, sorteios, conservação de cartas, visibilidade e aplicação das operações. Respostas incorretas ou efeitos ausentes precisam ser rejeitados/sinalizados.

Há dois caminhos documentados a avaliar antes da implementação:

- **API OpenAI com chave de servidor:** internet, backend autenticado, orçamento e cobrança por uso. A chave nunca deve integrar o APK. A cobrança da API é separada do uso da assinatura ChatGPT. [Autenticação](https://developers.openai.com/api/reference/overview) e [preços da API](https://developers.openai.com/api/docs/pricing).
- **Sign in with ChatGPT:** a documentação atual prevê autorização de uso de planos elegíveis em aplicativos abertos/hospedados localmente, com registro OAuth, escopos próprios e limitações de prévia. A elegibilidade concreta deste projeto e a implantação Android ainda precisam ser verificadas; não é uma integração já disponível no app. [Visão geral](https://developers.openai.com/siwc/token-sharing-open-source) e [limitações](https://developers.openai.com/siwc/token-sharing-open-source/preview-limitations).

Nenhuma conta, serviço, credencial ou chamada paga foi criada. O BOT Kotlin permanece independente de internet após baixar as cartas suportadas.

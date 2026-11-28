# Publicação — 28/11/2026

Versões Android **0.20.29/código 60** e Windows **0.2.19**. Os fontes e os pacotes foram preparados no desenvolvimento e publicados sem modificar regras ou dados para esta distribuição.

## Conferência desta publicação

- Invocação Gradle com os mesmos três casos selecionados da entrega: `LeagueDeckEngineTest` (dois casos shared) e `RandomDeckReleaseTest` (um caso Windows), além dos verificadores de corpus/desktop e `:app:assembleDebug`. Os testes Android foram excluídos dessa bateria, conforme a seleção da entrega.
- Resultado: **BUILD SUCCESSFUL em 38 segundos**, 57 tarefas, 4 executadas e 53 atualizadas. Não significa execução da suíte completa; tarefas consideradas atualizadas reutilizam seus resultados.
- Biblioteca embarcada: **19 decks de 60 cartas, 253 referências PT/EN e 253 artes PT-BR indexadas**. Arquivos antigos necessários a registros existentes permanecem preservados.
- APK Android, instalador Windows e ZIP portátil conferidos pelo SHA-256 registrado no manifesto `new-decks-random/release.json` local. A integridade do APK/ZIP foi verificada e o certificado Android permanece o das entregas anteriores.
- ZIP Windows contém o runtime Python isolado, o modelo Piper/Faber e as fontes/licenças Piper/eSpeak. Sem bancos pessoais ou chaves na distribuição. Os recursos de voz completos acompanham os binários do release; o clone de fontes continua com a dependência documentada separadamente.

Não houve nova instalação em aparelho, homologação em um Windows limpo ou uso de bancos reais para testar a publicação. Os limites do motor e a validação funcional estão em [DECKS_ALEATORIO_02029.md](DECKS_ALEATORIO_02029.md). Partidas, backups, releases anteriores, caches e assinatura locais foram preservados.

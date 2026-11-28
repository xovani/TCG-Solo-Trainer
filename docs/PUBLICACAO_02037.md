# Publicação Android 0.20.37 / Windows 0.2.22 — 28/11/2026

Conferência dos fontes e dos pacotes já validados na entrega da mesa e do cronômetro. Não houve alteração das regras, estratégia, dados do usuário ou assinatura para publicar no GitHub.

- Invocação Gradle com `MatchLayoutClockTest` (os mesmos três casos selecionados da entrega), verificadores da biblioteca/corpus/desktop e montagem Android. **BUILD SUCCESSFUL em 27 segundos**, 60 tarefas: 4 executadas e 56 atualizadas. Os relatórios registram três casos, sem falhas/erros/ignorados; tarefas atualizadas reutilizam seus resultados. Não foi executada suíte completa.
- Verificador offline: **19 decks completos, 253 referências e 253 artes PT-BR**, sem decks pendentes de validação.
- APK **0.20.37/código 68**, instalador e portátil **0.2.22** conferidos contra o SHA-256 do manifesto `layout-clock/release.json` local. APK/ZIP passaram na integridade; certificado Android permanece o das entregas anteriores.
- Windows mantém o pacote completo Piper/Faber, runtime e fontes/licenças de terceiros. A publicação de fontes continua sem o runtime/modelo pré-compilado, conforme [RECURSOS_PIPER.md](RECURSOS_PIPER.md).
- A entrega original foi instalada e conferida no Tab S7 FE conforme [MESA_CRONOMETRO_02035.md](MESA_CRONOMETRO_02035.md). Essa homologação não foi repetida ao publicar. Não houve instalação ou GUI Windows nova, teste físico de celular ou uso de bancos reais nesta conferência.

Os releases anteriores permanecem disponíveis. Bancos, backups, caches, SDK/JDK e chaves de assinatura locais não foram publicados ou removidos. Identificadores locais de aparelho foram omitidos da cópia pública dos documentos.

**Compatibilidade:** exportações `.stsession` contendo `matchClock` exigem versões atualizadas no destino. Room Android 3 e SQLite Desktop 2 foram mantidos; não copie bancos diretamente entre plataformas.

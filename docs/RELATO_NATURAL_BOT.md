# Relato natural do BOT — Android0.20.23/54 e Windows0.2.14

Estado: concluído em15/11/2026. Entregas0.20.22 e0.2.13 preservadas.

## Arquitetura

Novo `br.com.solotrainer.presentation.BotTurnNarrative` no módulo shared; observador textual de fatos já públicos, sem estado, modelo generativo, serviço remoto ou consulta a mãos/decks. Não pertence ao pacote domain do executor. Regras, legalidade, decisões e estratégia permanecem iguais.

O formatador elimina contagens técnicas de mão/baralho, numeração de etapas, justificativas estratégicas e identificadores de handlers da apresentação resumida. Converte fatos públicos conhecidos em frases de busca, troca, dano/cura, nocaute e Prêmios. Agrupa incrementos consecutivos de dano ao mesmo alvo. Distingue troca de recuo: não afirma pagamento de custo por Giovanni. Conserva avisos, pendências e instruções de intervenção não reconhecidas. Não promete compreensão arbitrária de todo texto futuro.

Mesmo formatador para tela e voz nos dois aplicativos, inclusive resumos já salvos, sem regravar partidas antigas. Detalhes do registro alterna a visualização para texto completo; leitura continua usando a versão resumida. Histórico público completo preservado. Android adiciona observações do PublicActionHistory às descrições de movimentos confirmados para que resultados públicos possam ser narrados; não modifica estado/regras.

## Exemplo

> O BOT buscou e revelou Giovanni da Equipe Rocket.
>
> Em seguida, jogou Giovanni da Equipe Rocket.
>
> Depois, colocou Spidops da Equipe Rocket no Ativo e moveu Mewtwo ex da Equipe Rocket para o Banco2.

Contagem de cartas, metadados de etapa e descarte redundante da própria carta jogada permanecem no registro detalhado. Custos de descarte de outras cartas, dano, cura, Prêmios e limitações continuam no relato.

## Integrações

Android: BotTurnNarrator, BotSummarySheet, BotConductionControls, MatchWorkspace e publicBotMove em TrainerViewModel. TTS padrão do aparelho, cancelamento e atenuação preservados. Windows: DesktopActions, DesktopAudio.speak e localização em Main; Piper/Faber permanece o sintetizador, sem mudar velocidade/voz/volume. Versões avançadas nos respectivos Gradle e título Windows.

## Preservação e validação

Backup ZIP verificado,625 arquivos, hashes em artifacts/validation/bot-natural-summary/backup.json. Sem diretório .git e sem Git no caminho atual; preservação por ZIP e releases anteriores. Não limpar caches ou desinstalar aplicativo.

Treze novas regressões compartilhadas verificam o exemplo fornecido, idempotência, dano/cura/nocautes/Prêmios, custos, ações repetidas, avisos, informações ocultas, alvos, agrupamento de marcadores, movimentos de donos diferentes, texto vazio e leitura Android.

## Resultados finais

- 682 testes aprovados:608 Android+53 Desktop+21 shared; zero falhas, erros ou ignorados. Treze novos testes do apresentador. Testes anteriores de ações legais, privacidade, conservação, persistência e BOT permanecem aprovados.
- `build2.stdout.log`: BUILD SUCCESSFUL. Inclui assembleDebug/AndroidTest, lint, suíte completa, verifyDesktopOffline, createDistributable e packageExe. Lint zero erros/17 avisos já conhecidos de dependências/ícone/KAPT/recurso v26.
- 17 decks,230 referências e230 imagens PT-BR; zero pendências na biblioteca embarcada verificada. Isso não significa suporte a qualquer carta externa.
- 611 arquivos anteriores comparados por hash, incluindo63 do motor,251 dos assets e três schemas Room. Sem alteração no motor, estratégia, persistência, preferências, corpora ou áudio nativo. Arquivos de apresentação/versão/documentação são os únicos anteriores alterados. Sem migração.
- ZIP portátil extraído em diretório separado; classes do pacote produziram o texto de exemplo via `NarrativePreview.java`, sem abrir o aplicativo ou banco real. Worker/modelo/Python extraídos do ZIP executaram Faber com PATH restrito, gerando áudio mono22.050Hz,281.856 amostras/12,78s. Carga547ms e síntese1.845ms nesta execução; tempos variam conforme hardware. Integridade completa dos1971 arquivos Piper conferida antes da publicação, incluindo licenças.
- Mesma assinatura do APK0.20.22; código54 superior ao53. Instalador mantém upgradeUuid existente. Versões anteriores e backup preservados.
- Nenhuma instalação ou abertura de partida real. Dispositivo ADB presente sem autorização; instrumentação foi compilada, sem homologação física desta entrega. Não atribuir os sete testes físicos da0.20.22 a esta atualização.

## Ocorrências e reprodução

Empacotamento inicial falhou no WiX/light103 devido ao caminho temporário longo, situação já descrita no relatório Piper0.2.13. Construção final usa TEMP/TMP=`T:/jp`, sem limpar caches. Verificação de arquivos profundos também utiliza o alias T do projeto; usar o caminho físico longo impede acesso a alguns arquivos NumPy do runtime. Logs iniciais preservados; nenhuma falha ignorada.

Antes de empacotar Windows, carregar `scripts/project_paths.ps1` e chamar Get-TrainerBuildRoot para criar/conferir T. Criar jp se ausente, sem limpar seu conteúdo, e definir TEMP/TMP para esse diretório apenas no processo de compilação. Executar as tarefas da validação registradas em build2.stdout.log; publicar com `scripts/archive_natural_summary_release.py`. Não repetir o publicador sobre uma release diferente já existente: ele recusa sobrescrita.

## Artefatos

- apk: `artifacts\releases\solo-trainer-0.20.23.apk`, 33000286 bytes, SHA-256 `9cc6e784dba5406f4d94eccfd9da86b91d1d0981d05aea484e79ec0cae07902a`.
- installer: `artifacts\releases\desktop-0.2.14\solo-trainer-desktop-0.2.14-installer.exe`, 271092224 bytes, SHA-256 `bb29b9ea2564dc6a55ea6c3d93b4b90e9e504ab9e8fdbca361e82848652db91a`.
- portable: `artifacts\releases\desktop-0.2.14\solo-trainer-desktop-0.2.14-windows.zip`, 269354299 bytes, SHA-256 `3edf76f83163c4dfa05cd09e7eb3f5f7c322c0638a6582fcc2a0064546c0b26f`.

Exemplo textual: `artifacts/validation/bot-natural-summary/summary-example-natural.txt`. Amostra Faber: `artifacts/validation/bot-natural-summary/audio-example/synthesis-1.wav`. Manifesto: `artifacts/validation/natural-summary-release.json`. Hashes ao lado dos pacotes.

## Limitações

Conversão determinística dos formatos públicos reconhecidos; textos desconhecidos permanecem para não ocultar avisos. A melhoria é de apresentação, sem IA generativa ou novo entendimento de regras. A amostra verifica o texto/síntese nativa, não substitui homologação manual da experiência completa.

Voz natural depende também da voz selecionada no Android e da síntese Faber no Windows. Esta entrega melhora o texto e a fluência do relato; não substitui os sintetizadores nem adiciona modelo de linguagem.

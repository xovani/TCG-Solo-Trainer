# Resumo integral Windows e identificação das mesas

Estado: concluído em15/11/2026. Windows0.2.15; Android0.20.24/código55.

## Escopo autorizado

Primeiro pedido: somente Windows, preparar o resumo inteiro sem alternar pequenos trechos entre síntese e reprodução. Pedido adicional: melhorar as frases nos dois aplicativos, omitindo do BOT e nomeando do Jogador nas interações com essa mesa. Não altera regras, estratégia, dados ou sintetizador Android.

## Windows

PiperNarrator passa a uma chamada generate e uma reprodução por resumo. Removida a fila de trechos65/150 caracteres e o executor de reprodução paralelo; um worker assíncrono prepara WAV completo e entrega ao áudio somente após o término. Modelo persistente, pré-aquecimento silencioso, uma tarefa pendente no máximo e cancelamento por geração preservados. Arquivos tardios cancelados são descartados, sem reprodução.

PiperSpeechEngine permite testar preparação/reprodução sem abrir processos reais em testes de concorrência. PiperModel continua sendo a implementação padrão: runtime/voz Faber locais incluídos.

Limite120.000 caracteres, sem cortar texto excedente: informar indisponibilidade de voz e manter resumo escrito. Kotlin e worker Python negociam esse limite no início. Linha JSON limitada a1.048.576 caracteres. Síntese aguarda90s+comprimento/40, até1.800s, com cancelamento consultado enquanto espera. WAV preparado em arquivo temporário e concluído antes da entrega. Piper pode processar frases internamente; não há reprodução parcial do resumo.

Prazo de reprodução deriva da duração do WAV+30s, mínimo90s e máximo24h; elimina o corte anterior de um resumo legítimo com mais de90s. Só o cabeçalho é consultado, sem carregar PCM inteiro no Kotlin. Ciente continua interrompendo o reprodutor imediatamente; o worker para sua própria síntese cancelada. Música/ganhos/voz Faber preservados.

A preparação acontece toda antes de começar a fala. Não prometer início instantâneo para resumos longos; a mudança elimina novas preparações entre trechos durante a reprodução.

## Frases nos dois aplicativos

BotTurnNarrative remove somente metadados de posse do BOT dos sujeitos/posições: Spidops no Banco2. Sujeitos da outra mesa recebem do Jogador, por exemplo Mewtwo ex no Ativo do Jogador. Trocas na outra mesa usam Na mesa do Jogador. Ator do resumo e títulos permanecem identificados; nomes de cartas não são alterados por substituição global. Reconhecimento de papel usa padrão de parênteses sem capturar prefixo arbitrário, evitando busca quadrática em textos longos.

Mesma apresentação para tela e TTS, registro detalhado preservado. Android permanece no serviço padrão do aparelho e na divisão exigida pela API Android; só o Windows passa a WAV único.

## Preservação e testes

Backup verificado631 arquivos em artifacts/validation/piper-whole-summary/backup.json, incluindo worker e manifestos anteriores. Recursos Piper mantêm integridade: regenerar files.sha256/package-files.sha256 ao mudar worker. Modelos/runtime/licenças não são substituídos.

Novas regressões cobrem uma síntese e uma reprodução completas, espera até preparação concluída, cancelamento no preparo e na reprodução, substituição por nova geração sem áudio antigo, limites sem truncar, timeout baseado em WAV longo, papel das mesas e texto longo sem perda. Teste nativo existente passa a sintetizar mais de1.024 caracteres numa requisição, acima do limite antigo. ## Limite posterior solicitado pelo usuário

Depois de iniciada a primeira bateria ampla, o usuário limitou a validação a três testes. Essa orientação prevaleceu sobre o fluxo de suíte completa. A execução ampla já tinha terminado:24 shared aprovados e60 Desktop com duas falhas de teste. Android ainda não tinha sido testado nessa rodada. Resultados arquivados em `broad-before-limit`.

Falhas identificadas: fixture do novo teste comparava texto com espaço final à entrada corretamente normalizada; teste antigo de vitória/derrota aguardava reprodução sem esperar a ponte PowerShell/C# iniciar, resultando em telemetria nula. Teste do resumo foi fortalecido para usar o Piper real com texto acima de1.024 caracteres, verificar uma chamada/WAV completo e cancelar na reprodução. Teste de resultado agora espera a inicialização antes de iniciar sua janela de reprodução, mantendo todas as asserções de ganho100/sessão1,0. Uma referência de compilação a helper local de outro teste foi corrigida com espera explícita. Nenhuma alteração de ganho em produção foi feita para acomodar testes.

## Validação final — somente três casos

1. `PiperWholeSummaryTest.wholeSummaryIsSynthesizedExactlyOnceAndPlayedOnlyAfterItIsComplete`: um resumo longo, uma chamada nativa, um WAV completo e cancelamento Ciente.
2. `DesktopAudioTest.victoryAndDefeatUseSystemGainEvenWhenMusicIsDisabledAtZero`: reprodução/ganho de resultado preservados.
3. `BotTurnNarrativeTest.botOwnershipIsImplicitButPlayerInteractionAlwaysNamesThePlayer`: posse do BOT implícita e Jogador explícito.

Dois testes Desktop+um shared aprovados, zero falhas/erros/ignorados. Demais testes novos permanecem no código, mas não foram reexecutados na rodada final. Não atribuir sucesso de suíte integral ou dos608 testes Android a esta entrega. Compilação Android usa `-x :app:testDebugUnitTest` para impedir o finalizador automático de assembleDebug. Nenhum probe/síntese adicional executado ao publicar.

`final-limited.stdout.log`: BUILD SUCCESSFUL em3min9s, compilação incremental e pacotes completos. Instalador já produzido foi reaproveitado, sem repetir compressão. Roteiro `scripts/build_whole_summary_limited.ps1` espera qualquer compilação anterior encerrar e seleciona exclusivamente os três casos.

## Preservação e entrega

Publicador `scripts/archive_whole_summary_release.py` verifica assinatura, hashes, cópia do JAR e integridade dos recursos/pacotes, sem executar casos adicionais.613 arquivos anteriores preservados; motor63 fontes, assets e schemas intactos. Todos os1.970 recursos Piper anteriores exceto worker mantêm o mesmo digest; manifestos atualizados. Mesmo modelo Faber e runtime, sem Android TTS novo ou dependência generativa. Room3/SQLite2, dados e preferências preservados. Nenhuma instalação, banco real ou aparelho utilizado.

Mesma assinatura do APK0.20.23 e código55 superior ao54. Instalador mantém upgradeUuid existente. Aliases T e TEMP/TMP=T:/jp preservam compatibilidade com caminhos profundos. Releases0.20.23/0.2.14 e backup verificado continuam disponíveis.

- apk: `artifacts\releases\solo-trainer-0.20.24.apk`, 33000286 bytes, SHA-256 `632c8813167b76b877b5e508f7cb2eaec11a3cac8c522521b9b464364fa7ef07`.
- installer: `artifacts\releases\desktop-0.2.15\solo-trainer-desktop-0.2.15-installer.exe`, 271092224 bytes, SHA-256 `7a61846a08744afeb692554099cc9249f97f6c7a5440ad5412e802ed849aef5f`.
- portable: `artifacts\releases\desktop-0.2.15\solo-trainer-desktop-0.2.15-windows.zip`, 269354296 bytes, SHA-256 `9bb02028b4b1dc64c79e7a7460d55010a21ee788156cf38aef86c0bdf491b728`.

Manifesto: `artifacts/validation/whole-summary-release.json`. Hashes ao lado dos arquivos. O preparo completo ocorre antes da fala; resumos longos podem demorar mais para começar, mas não param para preparar novas partes durante a reprodução.

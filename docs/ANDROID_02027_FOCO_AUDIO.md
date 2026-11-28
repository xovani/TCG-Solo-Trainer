# Android 0.20.27/58 — foco temporário de áudio para narração

27/11/2026. Pedido adicional após a geração da0.20.26, que permanece preservada. Esta versão inclui todos os ajustes anteriores de mesa, anexos, popup, layout e filtros Treinador.

BotSpeechAudioFocus usa API26+ AudioFocusRequest com AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK, atributos USAGE_MEDIA/CONTENT_TYPE_SPEECH consistentes com o TTS e sem foco atrasado. Android pode reduzir automaticamente outros apps de música compatíveis; o percentual e a resposta pertencem ao sistema/app de origem. Alguns apps podem pausar ou não obedecer. Não promete controle universal de serviços externos, não altera volume global/stream e não exige permissões novas. Em Android15+ a narração é pedida com o aplicativo em primeiro plano; foco negado produz aviso e não enfileira fala.

BotTurnNarrator mantém voz padrão e fila Unicode existentes. Solicita foco após preparar chunks e antes de speak; usa um foco por fila inteira. Solta no último onDone, parada, erro, desligar voz, Ciente/saída/dispose. Perda de foco interrompe fala e fila; listener de solicitação antiga é ignorado. Erro em um chunk cancela os restantes. Atenuação da música interna continua por MusicDucking, independente da solicitação ao sistema. Não muda Windows/Piper.

Novos: BotSpeechAudioFocus.kt e publicador Android. Alterados: BotTurnNarrator.kt, app/build.gradle.kts e PokemonTablePresentationTest.kt, além da documentação. Não há migração Room3, alteração shared, áudio embarcado ou listas. Três casos existentes de UI reaproveitados com verificações reais da API via Robolectric ShadowAudioManager: pedido MAY_DUCK/atributos/liberação/volume intacto, negativa, perda e callback antigo. As mesmas três regressões de mesa/layout/filtros serão repetidas. Não foram simuladas aplicações de streaming reais ou testado aparelho.

Consulta à documentação online falhou por indisponibilidade da ferramenta. Assinaturas da API e dos shadows conferidas via javap no SDK35/local. Referência pública da plataforma: https://developer.android.com/media/optimize/audio-focus . Essa consulta online não foi atribuída como executada com sucesso.

Backup verificado643 arquivos em artifacts/validation/android-external-ducking/backup.json. Preservadas0.20.25,0.20.26 e Windows0.2.18. Testes e build aprovados; APK completo publicado.


## Resultado final — 27/11/2026

- BUILD SUCCESSFUL em3min29s,53 tarefas (26 executadas,27 atualizadas).
- Três casos PokemonTablePresentationTest aprovados; zero falhas/erros/ignorados. Mesmos cenários de celular/popup por instância, tablet/estados/proteções e frame/fonte/filtros, acrescentando: solicitação real AudioFocusRequest com MAY_DUCK/SPEECH, ausência de foco atrasado, liberação idempotente, volume STREAM_MUSIC intacto, negativa, perda e ignorar listener obsoleto. Nenhuma suíte ampla ou teste físico/streaming real atribuído.
-636 arquivos anteriores preservados; sem mudanças nas implementações de mesa da0.20.26, shared, desktop, corpus, áudio embarcado ou Room3. Assinatura compatível,17 decks e255 entradas de assets/áudio idênticas ao APK0.20.26. APKs0.20.25/26 e pacotes Windows0.2.18 conferidos por hash e intactos. Nenhum dado real alterado ou aplicativo instalado.
- Avisos SDK XML3/4, kapt e criação redundante de Json em teste antigo permanecem; não houve erros de build ou testes. Ducking de um app externo é uma solicitação ao Android, não ajuste direto de volume: pode haver pausa ou ausência de duck conforme o player/política. Testes comprovam o protocolo e ciclo de vida, não a resposta de todos os players.

APK: `artifacts\releases\solo-trainer-0.20.27.apk`, 33016670 bytes; SHA-256 `77fe1ede3cd741ba688de69c01b57dff337067613193450a7944d0975fbdbe23`.

Manifesto artifacts/validation/android-external-ducking-release.json; publicador scripts/archive_android_external_ducking.py; SHA256 também em artifacts/releases/solo-trainer-0.20.27.sha256.

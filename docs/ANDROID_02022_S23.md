# Android 0.20.22 — voz padrão e mesa em celulares

Estado: concluído em15/11/2026. Android0.20.22/código53 instalado no S23 sobre0.20.21/52; Windows0.2.13 preservado.

## Preservação

Somente Android. Motor compartilhado, estratégia, Room 3, corpus de 17 decks/230 referências e distribuições anteriores preservados. Backup verificado de fontes e backup consistente do S23, com caminhos e hashes em `artifacts/validation/s23-android-layout/source-backup.json` e `device-backup.json`. Inventário lógico: 17 decks, duas sessões, 266 referências locais e duas solicitações antigas da Central.

## Layout

`MatchDisplayProfile` usa menor largura e dimensão da janela para distinguir celular de tablet. Telefone deitado não vira tablet por ter mais de 650 dp de largura. No celular: barra e cabeçalho compactos, mesas empilhadas em pé e lado a lado em paisagem. Banco com rolagem independente e separação roxa. Toque no nome/indicadores do Pokémon abre ações; imagem amplia separadamente. Estádio e Itens públicos ficam em faixa abaixo das mesas. No tablet, mantidos `CompactBoard`/`TableSideRail` e controles em duas linhas na altura normal. Solo Guiado conserva sua tela física com rolagem, sem a barra fixa de partidas autônomas/virtuais.

## Voz

`createSystemSpeech` utiliza o construtor sem engine: Android escolhe o serviço padrão do aparelho. Manifesto declara consulta `android.intent.action.TTS_SERVICE`. Não há seleção fixa de fornecedor, alteração de voz do aparelho ou sintetizador embutido no Android. Mantém voz portuguesa selecionada; solicita pt-BR ao mesmo serviço quando necessário. Filas limitadas inclusive para linhas longas, pares Unicode preservados, identificadores por instância, erros no controle expandido. Ciente/desligar/sair interrompem fala; música continua atenuada durante leitura. Disponibilidade offline depende do serviço/voz que o usuário configurou.

Referência: [TextToSpeech Android](https://developer.android.com/reference/android/speech/tts/TextToSpeech).

## Implementação

`app/build.gradle.kts` (0.20.22/código53), manifesto, `MatchDisplayProfile.kt`, `MatchWorkspaceLayout.kt`, `CompactBattleTable.kt`, `PhoneBattleTable.kt`, `BotTurnNarrator.kt`; testes `MatchWorkspaceLayoutTest`, `AndroidPhoneAndSpeechTest`, `VirtualConductionUiTest`, `AndroidPhoneDeviceTest`; roteiro `scripts/validate_android_02022_device.py`.

## Ocorrências corrigidas durante a validação

Primeira compilação identificou ambiguidade de sintaxe corrigida. Suíte inicial executou607 testes com uma falha: expectativa antiga do título exato Estádio, alterado no telefone para Estádio: nome. Corrigida a expectativa. Detectada e corrigida perda de acentos na passagem de scripts por PowerShell5; scripts posteriores fixam UTF-8, incluindo testes Unicode reais.

O S23 está em Android17/API37. Espresso3.5 falhou por reflexão de InputManager removido antes de executar os testes; dependência de teste atualizada para3.7.0, que corrige essa chamada. Somente APK de testes recebe Espresso novo; runtime do aplicativo/Windows inalterados. [Notas oficiais](https://developer.android.com/jetpack/androidx/releases/test).

## Resultados finais

- `build4.stdout.log`: BUILD SUCCESSFUL,13min12s;608 testes unitários, zero falhas/erros/ignorados. Inclui todos os601 anteriores e sete novos (perfil/Unicode/tablet), além das expectativas atualizadas do layout.
- Sete testes no S23/API37: cinco em paisagem (mesas sem sobreposição, fonte1,5×, composição tablet preservada, síntese real do serviço padrão e Ciente) e dois em retrato (mesa e fonte ampliada). Todos aprovados, logs `instrument-landscape.log` e `instrument-portrait.log`.
- Serviço padrão do aparelho: `org.woheller69.ttsengine`, mantido. Síntese para WAV comprovou dados de áudio e retorno de sucesso; Ciente remove o narrador e devolve o estado musical. Nenhuma alteração de volume, idioma ou serviço nas configurações Android.
- Capturas `after-landscape.png` e `after-portrait.png` usam mesas sintéticas da composição de teste; não expõem partidas reais. Nelas, a Activity de teste não contém o Scaffold externo do aplicativo; a aplicação continua usando `WindowInsets.safeDrawing` para as barras do sistema.
- Lint: zero erros,17 avisos (14 de atualização de dependências consultadas na rodada online e três anteriores de ícone/KAPT/recurso v26), uma informação anterior sobre estado inteiro. Não foram atualizadas as dependências de execução somente para eliminar avisos.
- APK `artifacts/releases/solo-trainer-0.20.22.apk`,33.820.892bytes, SHA-256 `4cf400988a72fbc874c697929d5c287d4a30140a8d6d3835d849d9b3dc4f07d8`. Mesmo certificado da0.20.21; instalação por `adb install -r`, sem desinstalação ou limpeza.
- Comparação lógica de todas as tabelas Room e hash das preferências idênticos ao backup:17 decks, duas partidas,266 referências locais e históricos/solicitações preservados. Banco continua Room3. Cópia posterior e hashes no manifesto.
-93 arquivos Windows/motor compartilhado idênticos aos hashes anteriores. APK0.20.21 preservado com hash original. Não houve compilação, alteração ou instalação Windows.
- Rotação automática, orientação e configuração temporária de tela ligada restauradas aos valores originais. App reaberto na tela inicial; nenhuma partida real foi acionada.

Manifesto: `artifacts/validation/android-02022-release.json`. Publicação verificada por `scripts/finalize_android_02022.py`.

## Limitações

Não há Tab S7 FE conectado: preservação verificada por testes e manutenção do ramo visual existente, sem atribuir homologação física no tablet. Fonte ampliada pode exigir rolagem horizontal da barra e do Banco, sem reduzir alvos de toque. Solo Guiado mantém sua tela física. A disponibilidade offline e a qualidade da voz dependem do serviço/voz selecionados pelo usuário no Android. Não houve alteração no conjunto de efeitos suportados pelo motor.

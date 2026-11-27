# Atualização 0.20.5 — Preparação compacta e moeda livre

## Escopo

Versão 0.20.5/código 36/Room 3. Preserva motor Kotlin, estratégia do BOT e biblioteca de conhecimento existentes.

O arquivo `Deck - Dragapult Dundunsparce.txt` foi comparado por coleção, número e quantidade: é idêntico ao preset Dragapult Dudunsparce existente, com 60 cartas e 24 referências distintas. A lista nativa não foi duplicada nem alterada. O tablet não continha essa lista, apenas o Batalha de Liga Dragapult, que é diferente. Para atender à inclusão pedida apenas instalando o APK, o marcador desse único preset foi atualizado: o instalador aditivo o disponibiliza uma vez se estiver ausente. Ele verifica ID e impressão/quantidades para evitar duplicatas e preserva edições existentes e as demais exclusões. A biblioteca distribuída continua com 12 decks, 192 referências e 192 imagens PT. Auditoria: `artifacts/audits/0205-dragapult-list.json`.

## Preparação

`SetupChoices.kt` reúne os três modos em uma linha e Jogador/BOT em outra linha, com botões de largura proporcional e texto adaptável. Os decks do jogador e BOT são selecionados por listas suspensas com rolagem, nos modos Autônomo, Virtual e Solo Guiado.

Cada modo mantém seus critérios de elegibilidade. Opções incompatíveis continuam desabilitadas com indicação para conferir Meus Decks. O deck do BOT continua bloqueado depois de preparar o baralho virtual. Troca de deck conserva as invalidações anteriores de campo inicial, mão e checklist; mudar o modo continua descartando a preparação anterior. Selecionar uma opção não inicia a partida.

## D6 e moeda

`MatchRandomControls.kt` coloca **Rolar D6 virtual e registrar** e **Jogar moeda virtual e registrar** lado a lado durante as partidas. O último resultado aparece abaixo, e cada sorteio entra no histórico.

`TrainerViewModel.flipCoin()` reaproveita o gerador de moeda existente. O antigo `flipGuidedCoin()` permanece como alias. O registro funciona também nos modos autônomo e virtual, é salvo e pode ser desfeito. Não movimenta cartas nem resolve automaticamente ataques ou efeitos; conserva o aviso Ciente pendente. As escolhas de moeda exigidas por uma regra continuam sendo confirmadas nos controles correspondentes.

Sem mudança de schema ou regras. A única alteração no manifesto é o marcador de instalação do Dragapult Dudunsparce; imagens, referências e listas são idênticas às da 0.20.4. `commitEvent` e snapshots existentes mantêm persistência, auditoria e desfazer. Não são enviadas informações privadas a serviços externos.

## Preservação

Backup anterior às alterações: `artifacts/backups/before-0205-setup-20261111-190416.zip`, CRC verificado, 511 arquivos, SHA-256 `27AE46099B2FDD5463BAB8BC6EFF6BEDAC3A43124A2582898D9ECF061F263344`. Versão 0.20.4 e artefatos anteriores preservados. Nenhuma limpeza de caches, builds, SDK, dependências ou chave.

Arquivos principais: `SetupChoices.kt`, `VirtualSetupScreen.kt`, `SoloGuidedSetupScreen.kt`, `MatchRandomControls.kt`, `MatchScreen.kt`, `PhysicalMatchScreen.kt`, `TrainerViewModel.kt` e versão em `app/build.gradle.kts`. Testes de componentes, persistência da moeda e instrumentação de preparação ajustados/adicionados.

## Validação

Build final aprovado: **537 testes locais em 47 suítes**, sem falhas, erros ou ignorados. Lint sem erros, três avisos anteriores. Instrumentação compilada; os novos testes de dispositivo não foram executados nesta revisão.

Uma compilação preliminar da 0.20.5 com os ajustes de tela/moeda foi instalada no tablet por atualização. Backups confirmaram todos os registros do banco e preferências preservados: dez decks locais e uma partida. O tablet não tinha a lista Dragapult Dudunsparce; apenas o Batalha de Liga Dragapult. O APK final acrescenta o marcador de inclusão única desse preset. O usuário desconectou o aparelho e optou por receber o arquivo para instalação manual, portanto **o APK final não foi instalado nem validado no dispositivo**.

A tentativa inicial de preencher o importador não salvou qualquer deck: todos os registros anteriores ficaram idênticos nos backups. A entrega final dispensa essa operação manual. Evidência: `artifacts/audits/0205-tablet-preservation.json`.

[APK completo 0.20.5](../artifacts/releases/solo-trainer-0.20.5.apk), 24.827.486 bytes, código 36. SHA-256 `15125743947988351AD4F6E850908C838317163FBB1F9CE06F6A1E29BF99D756`. Certificado compatível com as versões anteriores: `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`.

Manifesto final: `artifacts/releases/solo-trainer-0.20.5-validation.json`. Motor, estratégia, repositórios, schemas e chave idênticos ao backup; somente o marcador específico mudou nos assets. Listas, referências e imagens são as mesmas. O instalador verifica ID e fingerprint antes de inserir o deck, evitando duplicação; a inclusão ocorre ao abrir o aplicativo atualizado.


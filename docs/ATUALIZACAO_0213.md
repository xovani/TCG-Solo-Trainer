# Atualização 0.20.13 — Basic Box e Mega Rayquaza

## Escopo realizado
- Os dois arquivos de deck anexados foram incluídos na distribuição, mantendo **60 cartas por deck**, quantidades, códigos de edição e números das impressões originais.
- Os dois decks foram adicionados como novos registros à biblioteca nativa **sem substituir, renomear, zerar ou modificar os 12 decks anteriores**. Os marcadores de instalação são aditivos e respeitam edições, exclusões e partidas salvas.
- A biblioteca passa a **14 decks, 211 referências PT/EN e 211 artes de cartas em português incorporadas ao APK**. As 19 impressões adicionais foram consultadas por TCGdex na edição correta; as artes PT verificadas e guardadas em `app/src/main/assets/card-images/pt`.
- Os nomes das cartas no texto dos decks foram convertidos para **português brasileiro** com base na referência `pt`, sem alterar as cartas e suas identidades.
- Catálogo nativo Kotlin: `TwoNewDeckCatalog.kt` reúne os atributos técnicos, estágios, tipo, custo, fraqueza/resistência, nomes e lista de ataques para as 19 novas impressões.
- Alguns efeitos foram efetivamente implementados e integrados ao motor existente: **Moltres** (bônus contra Pokémon ex), **Latias ex** (recuo gratuito de Básicos e limitação de ataque), **Capa de Herói** (+100 PS), **Lanterna de Aventura** (busca sequencial de Energia Fogo e Elétrica básicas), **Juiz** (usa efeito nativo existente) e **Energia de Água**. Outros efeitos têm referências e metadados, mas são identificados como ainda não implementados, sem executar parcialmente uma carta como se estivesse pronta.
- Manteve `Room 3`, todas as funções anteriores, músicas, sons de vitória e derrota, sistema de conhecimento, Central de Efeitos e assinatura original.

## Pendências explícitas — NÃO SIMULAR EFEITOS
Os seguintes **13 componentes/impressões novas** permanecem marcados como pendentes de handler nativo:
`ASC:121` Koraidon ex;
`DLR:84` Mega Rayquaza ex;
`DLR:88` Talonflame ex;
`DLR:94` e `DLR:95` Tubo de Lava Lendário (**Estádio duplo, exige as duas metades**);
`DRI:39` Ho-Oh ex do Ethan;
`MEG:104` Mega Kangaskhan ex;
`SCR:131` Abismo da Área Zero (aumenta Banco com Tera);
`SSP:56` Chien-Pao;
`TEF:145` Decodificação da Criptomaníaca;
`TEF:25` Folhas Férreas ex;
`TWM:25` Ogerpon Máscara Turquesa ex;
`TWM:64` Ogerpon Máscara Nascente ex.

**Consequência importante:** os dois decks estão **disponíveis para consulta na lista e têm imagens/textos PT-BR**, porém a **partida automática completa permanece bloqueada** enquanto os efeitos acima não estiverem totalmente implementados e testados. A biblioteca marca esses dois presets com `pendingEffects=true` exclusivamente para permiti-los como decks consultáveis, sem enfraquecer a exigência de cobertura dos 12 decks estáveis. Não confundir "catálogo adicionado" com "jogabilidade validada".

### Por que não improvisar
A maioria envolve escolhas de cartas ocultas, habilidades ativadas por entrada em Banco, moedas repetidas, movimentação de Energia, manutenção de ordem de deck ou a mecânica nova de Estádio duplo; tratar como ataques só de dano alteraria as regras do Pokémon TCG e as decisões do BOT. A referência da carta pode estar completa sem existir uma implementação equivalente do efeito.

## Procedimento e fontes
- Consultei `# Desenvolvimento App TCG Solo Trai.md`, `CODEX_POKEMON_TCG_SOLO_INSTRUCOES.md`, `docs/ARQUITETURA_COMPILADOR_EFEITOS.md` e os scripts de versões anteriores.
- Referências: `https://api.tcgdex.net/v2/en/cards/<id>`, `https://api.tcgdex.net/v2/pt/cards/<id>`; arte PT vinculada ao identificador exato e `https://limitlesstcg.com/cards/pt/<set>/<number>` para verificação de impressão e texto.
- Arquivos de origem dos decks preservados em `docs/examples/basic-box-usuario.txt` e `docs/examples/mega-rayquaza-usuario.txt`.
- Scripts: `scripts/fetch_two_deck_references.py`, `scripts/package_two_new_decks.py`, `scripts/pt_two_decks.py`, `scripts/generate_two_deck_catalog.py`, `scripts/fetch_portuguese_artwork.py`.
- Relatório por carta: `artifacts/audits/two-deck-native-status.json`.

## Segurança, versão e validação
- Backup anterior: `artifacts/backups/before-two-decks-20261113-204225.zip`, SHA-256 `3F02DF361EC7DF9998E661812D03B90CCB3E8470F29085AFDD9DAEF21B9B63AD`.
- Versão funcional **0.20.13**, código 44.
- Gradle `assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug`: **BUILD SUCCESSFUL**; 560 testes unitários em 51 suítes, zero falhas/erros/ignorados; lint zero erros e 17 avisos.
- APK `artifacts/releases/solo-trainer-0.20.13.apk` (31.986.294 bytes); SHA-256 `F6A0EE46B90CF7644C8BD9B185A19755EFB18254261B176A6440D6A19C55FF65`. Assinatura anterior preservada; todas as 192 artes anteriores e MP3s idênticos à versão 0.20.12.
- Resultado de validação: `artifacts/releases/solo-trainer-0.20.13-validation.json`.
- APK de testes instrumentados compilado, **não executado no dispositivo**. Nenhuma instalação automática. Teste visual de celulares/tablets pendente.

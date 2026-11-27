# Efeitos das listas do usuário — 0.5.0

A seleção dos decks era bloqueada por `CardCatalog.supports`: a identificação online não criava as ações de jogo. Esta entrega adiciona definições explícitas e continuações de efeitos para as 44 impressões das listas [Mega Lucario](examples/mega-lucario-usuario.txt) e [Dragapult](examples/dragapult-usuario.txt), preservando os nomes/números importados. Ambas somam 60 e passam na validação e na criação real de sessão, sem bypass do validador. Há 51 definições reais ao reunir este conjunto com o inicial e remover duplicações.

A criação de decks fictícios foi removida das telas de decks e preparação. Registros antigos não são apagados; o motor legado permanece para compatibilidade. A preparação de novas partidas oferece decks reais.

## Cobertura por carta

| Impressão | Efeitos implementados |
| --- | --- |
| MEG 77 Mega Lucario ex | Aura Jab: dano e até três Energias básicas Lutador do descarte para Banco; Mega Brave: restrição no próximo turno; três Prêmios no nocaute |
| MEG 76 Riolu | Dano e restrição de repetir o ataque no próximo turno |
| MEG 73 Hariyama | Troca adversária opcional ao evoluir da mão; Wild Press com dano próprio de 70 |
| MEG 72 Makuhita | Dois ataques e custos próprios |
| MEG 75 Solrock | Cosmic Beam depende de Lunatone no Banco e ignora Fraqueza/Resistência |
| MEG 74 Lunatone | Lunar Cycle: Solrock em jogo, descarte de Energia Lutador, três compras; limite global por turno |
| SFA 38 Fezandipiti ex | Compra após nocaute no turno adversário anterior, limite global; Cruel Arrow escolhe Ativo/Banco e respeita Tera |
| TWM 141 Bloodmoon Ursaluna ex | Custo de Blood Moon reduzido pelos Prêmios tomados pelo adversário; bloqueio de ataques no turno seguinte |
| TWM 130 Dragapult ex | Proteção Tera no Banco; Phantom Dive com dano e seis contadores distribuídos no Banco adversário |
| TWM 129 Drakloak | Recon Directive: topo físico de até duas cartas, escolha de uma, restante no fundo; limite por Pokémon |
| TWM 128 Dreepy | Ataques e custos próprios |
| PAR 72 Xatu | Energia Psíquica da mão para Banco e duas compras, sem gastar ligação manual; limite por Pokémon |
| PAR 71 Natu | Triple Strike: três moedas físicas, dano por cara |
| TWM 131 Tatsugiri | Attract Customers somente como Ativo: até seis cartas reais do topo, Apoiador revelado, restante embaralhado |
| MEG 116 Fighting Gong | Busca por Energia básica Lutador ou Básico Lutador |
| MEG 119 Lillie's Determination | Mão embaralhada no deck; seis compras ou oito com seis Prêmios |
| JTG 149 Iris's Fighting Spirit | Custo de outra carta descartada; comprar até seis na mão |
| PAL 172 Boss's Orders | Escolha de Pokémon do Banco adversário para Ativo |
| SSP 187 Surfer | Troca própria obrigatória antes de comprar até cinco na mão |
| SSP 177 Gravity Mountain | Estádio único; Estágio 2 dos dois lados com menos 30 PV; nocautes por redução de PV |
| MEG 124 Premium Power Pro | Bônus de 30 cumulativo no turno para ataques de Lutador ao Ativo, antes de Fraqueza/Resistência |
| MEG 131 / SVI 196 Ultra Ball | Dois descartes como custo; busca de Pokémon |
| SFA 61 Night Stretcher | Pokémon ou Energia básica do descarte para a mão |
| TWM 163 Secret Box | ACE SPEC; três descartes como custo; buscas separadas de Item, Ferramenta, Apoiador e Estádio |
| MEG 130 / SVI 194 Switch | Troca própria que remove condições e efeitos de ataque ao ir ao Banco |
| BLK 79 Air Balloon | Uma Ferramenta por Pokémon; recuo reduzido em dois |
| SVI 166 Arven | Busca de Item e Ferramenta; limite de Apoiador |
| PAL 185 Iono | Mãos embaralhadas e colocadas no fundo; compras por Prêmios de cada lado, sem revelar a mão humana |
| PAR 167 Mela | Nocaute no turno adversário anterior; Energia Fogo do descarte e compra até seis |
| PAR 171 Professor Turo's Scenario | Pokémon/pilha para mão, anexos descartados e promoção quando necessária |
| TEF 144 Buddy-Buddy Poffin | Até dois Básicos com até 70 PV, respeitando vagas no Banco |
| PAR 163 Earthen Vessel | Um descarte como custo; até duas Energias básicas do deck |
| SVI 191 Rare Candy | Básico elegível para Estágio 2 da mão; restrições de turno e entrada em jogo |
| PAR 160 Counter Catcher | Troca adversária condicionada a mais Prêmios restantes |
| PAL 188 Super Rod | Até três Pokémon/Energias básicas recuperados do descarte para o deck |
| TWM 165 Unfair Stamp | ACE SPEC; nocaute no turno anterior; mãos embaralhadas e compras de cinco/dois |
| TEF 159 Rescue Board | Recuo reduzido em um; gratuito com até 30 PV restantes |
| PAR 177 Technical Machine: Devolution | Ataque adicional, devolução do maior Estágio de cada adversário, condições/efeitos removidos e nocautes pelo PV menor |
| PAR 178 Technical Machine: Evolution | Ataque adicional; até dois Pokémon distintos do Banco evoluídos do deck, inclusive recém-baixados; sem disparar habilidade de evolução da mão |
| SVE 2 / 5 / 6 | Energias básicas Fogo, Psíquica e Lutador; pagamento tipado e exceção de limite de cópias |

Ambas as Máquinas Técnicas são descartadas no final do turno do dono. A validação permite somente uma ACE SPEC no total do deck. Evoluções normais, Fraqueza/Resistência, recuo, condições e Prêmios do motor anterior continuam aplicáveis. Recuar, trocar, evoluir ou devolver remove as restrições de ataque pertinentes; redução de PV considera Gravity Mountain.

## Resolução física e informação

`EffectStep` é uma continuação serializada do estado, com ator, filtro, quantidade e destino. Custos são pagos antes dos benefícios. Enquanto uma continuação estiver pendente, jogadas normais ficam bloqueadas; há desfazer e persistência junto ao snapshot.

Para uma busca do BOT, o usuário examina o deck físico e informa as cópias elegíveis encontradas, sem informar ordem de deck ou Prêmios. Depois de **Concluir opções da busca**, o BOT só escolhe entre essas cópias, respeitando o filtro e o número de destinos. Uma opção não informada não pode ser confirmada. Buscas sem resultados são concluídas sem inventar cartas. Em buscas múltiplas, embaralhe depois de concluir as buscas da carta.

O topo do deck do BOT é informado apenas quando a habilidade permite olhá-lo; escolher uma carta não cria conhecimento persistente da ordem restante. Para o jogador, Recon registra somente o movimento e a contagem. Tatsugiri pede apenas o Apoiador publicamente revelado. A mão humana nunca é armazenada como lista privada. A contagem pública é atualizada por compras, descartes, jogadas e devoluções, inclusive Iono/Unfair Stamp.

Moedas de Confusão e de Natu são resultados físicos informados, sem escolha por política BOT. Contadores de Phantom Dive são efeitos, distintos de dano de ataque; por isso atravessam proteção Tera. Nocautes no Banco e no Ativo são resolvidos depois de concluir os efeitos do ataque. Checkup ocorre fora do turno e seu nocaute não habilita Fezandipiti/Mela/Stamp como nocaute no turno adversário.

Snapshots anteriores não possuíam contagem de mão humana: ao retomar, a UI pede apenas essa quantidade pública, sem presumir seis cartas ou solicitar identidades. Não há migração destrutiva ou alteração do schema Room v2 nesta entrega.

## Fontes

Referências numéricas e textos foram conferidos nas respostas da [API TCGdex](https://tcgdex.dev/rest/card), já mapeadas para as impressões das listas, e nas páginas por impressão do Limitless, por exemplo [Mega Lucario](https://limitlesstcg.com/cards/MEG/77), [Hariyama](https://limitlesstcg.com/cards/MEG/73), [Dragapult](https://limitlesstcg.com/cards/TWM/130) e [Xatu](https://limitlesstcg.com/cards/PAR/72). Cada definição no catálogo aponta para sua página por coleção/número. Os snapshots de consulta ficam em `artifacts/references/effects/`, fora do APK e ignorados no Git. Não há interpretação de texto da API em tempo de jogo.

Regras gerais: livro oficial PT-BR ME05, julho/2026, já documentado em [Marco 2](MARCO_2_REGRAS.md). Detalhes de evolução por efeito, devolução e restrições seguem o [manual avançado oficial 3.4](https://asia.pokemon-card.com/sg/wp-content/uploads/sites/6/2025/10/EN_advanced_manual-2025.pdf), especialmente C-12/C-13, C-15 e as seções de nocaute/Checkup. Não é validação de formato competitivo, rotação ou todas as variantes de listas Mega Lucario/Dragapult.

## Verificação no S23

- **103 testes unitários aprovados**: 61 anteriores e 42 novos. Incluem validação/criação de sessão com as duas listas, custos e buscas, habilidades, ferramentas, Estádio, ataques, contadores, Prêmios, moedas, retomada e serialização.
- `testDebugUnitTest assembleDebug lintDebug assembleDebugAndroidTest`: **BUILD SUCCESSFUL**. Lint: zero erros e 14 avisos de ferramentas/dependências. Os três novos cenários Compose compilados cobrem seleção dos decks sem criação fictícia, continuidade dos contadores após recriar a Activity e relato do topo antes da decisão BOT.
- **Após a reconexão em 15/10/2026, a versão 0.5.0 foi instalada no S23 Ultra SM-S918B/Android 16 e os dez testes instrumentados passaram**, sem falhas ou erros; Gradle BUILD SUCCESSFUL. Foram exercitados os sete cenários anteriores e os três novos. Isso não constitui validação de partida física completa.
- APK pronto em `app/build/outputs/apk/debug/app-debug.apk`; testes em `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`.
- Assinatura APK v2 verificada por `apksigner`; pacote `br.com.solotrainer`, versionCode 5/versionName 0.5.0. Permissões: internet e receptor interno AndroidX, sem câmera. SHA-256 do APK validado: `E029063A8982B25008E7CF33875D1C27AE582A22B2D574C28686AAD7E110BA43`.

O backup anterior/posterior em `artifacts/backups/s23-pre-05-test.tar` e `s23-post-05-test.tar` foi comparado por `scripts/verify_app_backup.py`: schema v2 preservado, dois decks com payloads exatamente iguais, nenhuma sessão anterior, 44 referências em português e inglês e nenhuma fixture temporária restante. O runner manteve o aplicativo instalado; a configuração de tela ligada foi restaurada ao valor anterior. Relatório: `app/build/reports/androidTests/connected/debug/index.html`.

Próximo uso: abrir Nova partida e preparar o treino com os decks e cartas físicas. Tablet e integração IA permanecem para etapas posteriores.

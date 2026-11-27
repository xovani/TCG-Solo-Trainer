# Atualização Windows 0.2.2 e Android 0.20.18 — 14/11/2026

## Resultado e escopo

Entrega dos onze itens solicitados para Windows; tradução compartilhada concluída depois das verificações Windows, conforme a ordem pedida. A entrega intermediária 0.2.1 foi preservada; 0.2.2 inclui os últimos testes/correções de privacidade e Checape no resumo.

| Pedido | Implementação |
|---|---|
| Cartas na mão | Contadores de ambas as mesas exibem mão sem revelar identidades privadas |
| Cartas maiores sem perder a mesa | Duas mesas com pesos iguais; tamanho calculado por altura/largura, Banco, evolução, condições e Ferramentas. Ativo até 300 dp sem Banco e 260 dp com Banco, limitado pelo espaço; Banco até 168 dp |
| Treinadores à direita | Faixa entre mesas e ações, com Itens, Apoiadores e Estádio. Quantidades públicas agregadas sem duplicação e sem criar outra zona de cartas |
| Música | Worker STA, processamento de eventos COM, sem reiniciar mídia em carregamento; fila durável separada de atualizações de estado |
| Ações curtas | Nome/ação e alvo quando necessário; textos completos em detalhes opcionais; custos e escolhas indispensáveis permanecem explícitos |
| Popup | Arte original centralizada em 580 dp, janela 800×900, conteúdo rolável e fechamento acessível |
| Meus Decks | Painéis, busca, seleção destacada, cabeçalhos, quantidades e categorias alinhadas |
| Categorias | Oito botões visíveis e ações do grupo abaixo; busca mantida |
| Tradução Windows/Android | Localizador apresenta símbolos/tipos em português. Seleção em inglês preservada. Não modifica referências canônicas ou regras |
| Turno fluido | Geração/validação de ações pelo motor existente, pausas nas interações humanas, resumo final/Ciente e repetição de voz. Música atenua a 12% do volume selecionado durante a fala |
| Excluir partidas | Confirmação explícita e exclusão transacional com verificação de snapshot; preserva decks, biblioteca, preferências e outras partidas |

As cartas ampliadas e as da mesa usam a mesma arte. A redução da imagem diminui os pixels disponíveis para as letras; filtragem de alta qualidade melhora a redução, sem prometer nitidez equivalente à ampliação.

## Arquitetura e integridade

`DesktopMatch.runBotSegment` orquestra o motor/BOT existentes, sem alterar pontuações ou handlers. Cada ação aceita mantém persistência e desfazer; limites de execução, cancelamento e pausas evitam repetição sem progresso. Resumo usa descrições públicas, inclui Checape e omite identidades de escolhas privadas; revelações públicas de buscas continuam descritas. Ciente fica disponível antes do painel de resultado.

`PublicTrainerHistory` acrescenta metadados públicos ao snapshot, com valor padrão vazio para leitura de partidas antigas. Nenhum campo é acrescentado ao BotView; contagens ignoram essa apresentação adicional. `PublicItemHistory` legado continua preservado. Estádio segue o estado autoritativo; Item/Apoiador é apresentação temporária e não permanência regulamentar em campo.

Áudio mantém preferências explícitas anteriores. Eventos de voz/resultado têm fila separada do controle substituível; música só toca quando apropriado à mesa, ou durante prévia solicitada. Windows Media Player e voz SAPI precisam estar disponíveis no Windows; não há serviço remoto. Testes de reprodução usam volume zero e conferem telemetria real, não audibilidade humana.

Tipos são traduzidos somente na apresentação: Planta, Fogo, Água, Elétrico, Psíquico, Lutador, Escuridão, Metal, Fada, Incolor e Dragão. Tokens desconhecidos permanecem visíveis. Textos/digests/IDs e custos canônicos não são alterados.

## Arquivos criados/alterados

- `desktop/src/main/kotlin/br/com/solotrainer/desktop/`: Main.kt, DesktopActions.kt, DesktopMatch.kt, DesktopStore.kt, DesktopAudio.kt, DesktopUiSmoke.kt; novos DesktopTable.kt e DesktopLibrary.kt.
- `desktop/src/main/resources/windows-audio.ps1`: worker STA, fila, telemetria e atenuação; mantém BOM para PowerShell 5.
- `shared/src/main/kotlin/br/com/solotrainer/domain/`: Models.kt, SelectedRulesEngine.kt, CardTextLocalizer.kt; novo PublicTrainerHistory.kt. Nenhuma cópia paralela do motor.
- Android: SoloTrainerApp.kt, CardReference.kt e PhysicalTablePanel.kt para apresentação localizada; `app/build.gradle.kts` versão 0.20.18/código 49. Desktop build/versionamento 0.2.2.
- Testes: DesktopImprovementsTest.kt, DesktopAudioTest.kt, PortugueseTypeTextTest.kt.
- Scripts de empacotamento, instalação por usuário e captura exclusiva da janela; documentação principal e multiplataforma atualizada. Artefatos 0.2.1 preservados.

## Preservação

Sem Git disponível/repositório `.git`, foi usado backup verificável de fontes: `artifacts/backups/before-desktop-021-20261114-131850.zip`, 762 arquivos, CRC e SHA-256 conferidos. Backup do banco real foi somente leitura; testes usam bancos isolados. Não foram removidos builds, caches, assinaturas ou backups.

Room permanece 3; SQLite Desktop permanece schema 2. Não houve migração nem alteração de handlers/estratégia. Comparação contra backup comprovou 310 arquivos preservados e 250 recursos APK idênticos, com exceções de apresentação explicitamente registradas no manifesto. Mesma assinatura Android; versões anteriores permanecem recuperáveis. Não é necessário desinstalar para atualizar.

## Testes e evidências

Bateria única Gradle offline: `:shared:test :game-data:verifySharedCardAssets :desktop:test :desktop:verifyDesktopOffline :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug :desktop:createDistributable :desktop:packageExe`, sem clean. **628 aprovados: Android 587, Desktop 33, shared 8**, zero falhas/erros/ignorados. Lint zero erros/17 avisos. Log: `artifacts/validation/desktop-022-final.stdout.log` e stderr correspondente.

Novos cenários cobrem turno fluido, pausa/retomada, passo a passo/desfazer, informações ocultas, buscas com revelação pública, Checape com dano, histórico de Treinadores sem duplicar, exclusão com proteção contra estado desatualizado, tradução sem alterar referência e dimensionamento em 45 combinações. Testes Desktop anteriores incluem 16 partidas sintéticas completas; isso não equivale a 16 partidas físicas homologadas no fluxo fluido.

Áudio: reprodução real de MP3 com posição avançando, SAPI falando, fator 0,12 durante fala e restauração a 1. Instrumentação Android compilada, não executada; nenhum aparelho recebeu instalação nesta entrega.

Janelas reais inspecionadas com banco sintético: `desktop-021-library.png`, `desktop-021-detail.png`, `desktop-021-mesa-adaptavel.png` em `artifacts/validation/`. Evidenciam a interface do candidato 0.2.1; os últimos ajustes de 0.2.2 são resumo/privacidade e foram verificados por testes. Nenhuma captura de outros aplicativos. Manifesto: `artifacts/validation/desktop-022-release.json`.

## Pacotes e SHA-256

- `artifacts\releases\desktop-0.2.2\solo-trainer-desktop-0.2.2-installer.exe` — 92728320 bytes. SHA-256 `357F83453FB50D195DD172F43310518938DFBACF6273E29B4B34821D3EB48C85`.
- `artifacts\releases\desktop-0.2.2\solo-trainer-desktop-0.2.2-windows.zip` — 90951020 bytes. SHA-256 `1D663FE9D0173FD9218B38BC26DF6BFF3C3F2C12E18A2FBC89AC5CDE9C11782C`.
- `artifacts\releases\solo-trainer-0.20.18.apk` — 32660185 bytes. SHA-256 `8E4AD523F6EDBFBE466CDA6762A7F0D9FB184EFB05AF3A1CA1A0FC8D6FF65F24`.

APK mantém assinatura SHA-256 `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`. ZIP validado por CRC, contém runtime Java e não inclui bancos/partidas pessoais. Instalador nativo por usuário e ZIP portátil não foram instalados em outro PC nesta entrega.

## Limitações e próximos passos

Homologar visualmente no dispositivo Android e em outro PC, inclusive fontes ampliadas e uma partida física longa; a mesa adapta as imagens em janelas menores, sem garantir leitura integral de cartas reduzidas. Funcionalidades de regras continuam limitadas ao conjunto implementado, sem inventar efeitos ausentes.

Solo Guiado Desktop mantém a limitação anterior de preparação sem compensações extras por mulligan. Download geral de novos catálogos/imagens no Windows não foi acrescentado. Transferência continua manual, com conflitos recusados, sem sincronização automática. Metadados públicos novos podem não ser aceitos por versões antigas ao importar `.stsession`; atualizar ambos os dispositivos antes de transferir novos arquivos. Bancos permanecem separados.

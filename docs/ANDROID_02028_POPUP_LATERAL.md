# Android0.20.28/59 — popup com carta grande e dados laterais

27/11/2026. Pedido exclusivamente Android, preservando0.20.27 e Windows0.2.18.

Dialog usa até96% de largura (limite1200dp) e94% de altura; a imagem não participa da rolagem dos dados e recebe toda a altura útil da coluna esquerda. Informações ficam na direita com largura própria/rolagem, Fechar fixo. Mantém proporção da carta com ContentScale.Fit e imagem600px. Em telas estreitas a largura física continua limitando a imagem; não distorce nem sobrepõe as colunas.

PokemonInPlayDetails mostra somente: nome, dano, lista de Energias físicas por carta/quantidade, Ferramenta em miniatura e Estado do Pokémon (condições/bloqueios/proteções em rótulos resumidos). Não mostra recuo/PV/evolução/posição/donos/referências/descrições de Ferramenta. Ferramenta é outro CardArtwork simples; tocar abre sua imagem grande e Fechar retorna ao popup do Pokémon, sem executar jogadas.

Alterados CardArtwork.kt, PokemonStatus.kt, app/build.gradle.kts e PokemonTablePresentationTest.kt; demais fontes e dados preservados. Três cenários existentes adaptados para conferir colunas lado a lado, imagem maior que painel, campos removidos, miniatura com ampliação e regressões anteriores de instância/estados/layout/filtros/foco de áudio. Nenhum teste físico ou instalação atribuídos. Backup verificado em artifacts/validation/android-popup-side/backup.json. Build/testes aprovados e APK completo publicado.


## Resultado final

- BUILD SUCCESSFUL em5min03s,53 tarefas (24 executadas,29 atualizadas). Três casos selecionados aprovados, zero falhas/erros/ignorados. Sem suíte ampla, lint, teste físico ou instalação nesta entrega.
- Celular: carta à esquerda sem sobrepor os dados à direita, coluna da imagem maior que a dos dados, remoção de recuo/evolução, miniatura de Ferramenta ampliável e retorno ao popup do Pokémon. Estados/anexos por instância e atualizações continuam corretos. Tablet mantém imagem alta e informações laterais. Demais verificações de frame/fontes/filtros e foco de áudio continuam aprovadas nos mesmos três casos.
-637 arquivos anteriores preservados, incluindo Windows/shared/mesa/áudio/corpus/schemas. APK0.20.27 e pacotes Windows0.2.18 conferidos por SHA-256 e intactos. Mesma assinatura de instalação;17 decks e255 entradas de assets/áudio idênticas ao anterior. Room3, sem migração ou manipulação de dados reais.
- Avisos SDK XML3/4, kapt e Json redundante em teste antigo permanecem; zero erros de compilação. Windows e motor não foram compilados/testados como produto nesta entrega. Sem testes em aparelho atribuídos.

APK `artifacts\releases\solo-trainer-0.20.28.apk`; 33016666 bytes; SHA-256 `5bc457a62bd253049d30b75a5e6cfc64b7a094279e75310f642f1178f169bfba`.

Manifesto artifacts/validation/android-popup-side-release.json; publicador scripts/archive_android_popup_side.py; hash também em artifacts/releases/solo-trainer-0.20.28.sha256.

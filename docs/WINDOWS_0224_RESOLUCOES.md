# Windows 0.2.24 — filtros em resoluções pendentes

28/11/2026. Correção autorizada após a inspeção documentada em VERIFICACAO_WINDOWS_RESOLUCOES_0223.md. Android0.20.39/70 permanece intacto.

## Comportamento

DesktopActions mantinha a busca textual ao jogar uma carta. O título dos novos comandos podia não conter o nome pesquisado, deixando a lista vazia apesar de existirem ações legais. A categoria já tinha fallback, mas não removia a busca.

Agora desktopResolutionPending identifica efeitos, compras, Prêmios, promoção sem Ativo, contagem inicial desconhecida, pendência manual e Checape. desktopVisibleActions é a projeção usada pela lista Compose e ignora categoria/texto enquanto houver pendência. A busca é exibida vazia e fica desabilitada temporariamente, com aviso; categoria Todas selecionada. Ao concluir, a busca normal volta. Não se geram ações novas nem se cancelam efeitos. Controles específicos de marcadores/Checape preservados.

## Escopo e preservação

Alterados somente DesktopActions.kt, versão exibida Main.kt e desktop/build.gradle.kts, além da documentação. Novos DesktopPendingActionsTest.kt e scripts de validação/publicação. Nenhuma mudança em DesktopMatch, DesktopStore, shared, Android, corpus ou áudio. SQLite2 e formatos MD1/MD3 preservados. Saída Windows exclusiva0.2.24; não encerrar programas abertos nem apagar builds. Backup/hashes em artifacts/validation/windows-pending-actions/backup.json.

## Validação

Três casos selecionados com SQLite temporário isolado. Transição real de Ordem da Chefia para gust com busca antiga; persistir/reabrir/desfazer mantendo a pendência; compra e promoção obrigatória com filtros antigos; busca/categoria normais; conservação60cartas. Os testes exercitam a mesma projeção chamada por Compose e o executor existente. Sem dependência nova, sem teste destrutivo sobre banco do usuário. Não confundir testes de projeção/integração com uma reprodução manual da GUI Windows.


## Resultado da entrega

Três casos aprovados em1.894s, zero falhas/erros/ignorados. BUILD SUCCESSFUL em6m 23s. Verificação offline:19decks,253referências/artes, sem pendências no corpus embarcado. Protegidos e verificados por hash 2523arquivos, incluindo Android completo/APK0.20.39, shared, recursos Piper, DesktopMatch/Store/Audio e releases0.2.23. Não houve alteração de estratégia, persistência, clock, MD1/MD3 ou execução de cartas.

Pacotes contêm runtime, Piper/Faber e recursos completos, com manifesto por arquivo. JARs desktop/shared/game-data do pacote conferidos byte a byte com os JARs compilados; recursos de cartas conferidos com sua origem única. Arquivos privados de partidas, biblioteca do usuário e bancos não fazem parte dos pacotes. Testes usaram somente bancos temporários. Sem instalação ou teste manual da GUI Windows; testes de integração/projeção não equivalem a homologação manual de todas as telas. Sem suíte completa. Nenhum APK novo produzido.

| Artefato | SHA-256 | Bytes |
| --- | --- | --- |
| `artifacts/releases/desktop-0.2.24/solo-trainer-desktop-0.2.24-installer.exe` | `54d2a11fa9b457dec0b149ca30661d0d4f5fe496073750eaf5e17b981198c4f8` | 273353216 |
| `artifacts/releases/desktop-0.2.24/solo-trainer-desktop-0.2.24-windows.zip` | `dd119fcb4730bb58232625350b2d29ea2deb5444957e7c8072266aadca017b2f` | 271606807 |

Backup `C:\Users\xovani\Documents\xovani\Projetos VScode\TCG Solo Trainer\artifacts\backups\before-windows-pending-actions-20261128-200236.zip`, SHA-256 `dfd4c01b782b2988a77555a516463b5b13bfddb65d0987d752a03db45e90c08e`. Lista dos arquivos: DesktopActions.kt, Main.kt, desktop/build.gradle.kts, DesktopPendingActionsTest.kt, scripts validate_windows_pending_actions.ps1/archive_windows_pending_actions.py/finalize_windows_pending_actions.py, documentação e esta nota. Nenhuma migração.

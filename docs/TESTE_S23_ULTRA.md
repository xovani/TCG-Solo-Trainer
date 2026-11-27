# Validação inicial no Galaxy S23 Ultra

Data: 15/10/2026. APK de depuração 0.2.0, atualizado no aparelho após corrigir os problemas encontrados. Teste de interface com cenários fictícios: não foi uma partida completa com cartas oficiais.

## Ambiente e procedimento

- Samsung SM-S918B (S23 Ultra), Android 16, tela 1080 × 2316, densidade 450 dpi.
- Conexão USB autorizada pelo usuário. O servidor ADB precisou ser reiniciado fora do sandbox para acessar o aparelho; a nova autorização RSA foi aceita no celular.
- Instalação com `adb install -r`, abertura com `am start -W` e navegação por toques/rolagem via ADB, consultando a hierarquia UIAutomator e inspecionando capturas.
- Encerramento somente do processo `br.com.solotrainer` para verificar persistência. Nenhum dado de outro aplicativo foi alterado.
- A tela entrou em repouso durante a automação. A opção de manter a tela ligada via USB foi ativada temporariamente; ao final, voltou ao valor original `0`. A orientação original `lock 0` também foi restaurada.

## Resultados observados

| Verificação | Resultado |
| --- | --- |
| Instalação e inicialização | APK instalado/atualizado com sucesso; Activity abriu normalmente |
| Tela inicial e navegação | Controles e textos legíveis no tema escuro, com rolagem e áreas de sistema respeitadas |
| Importação | Lista temporária `60 Dreepy TWM 002` manteve o número `002`; a interface mostrou identidades/regras pendentes, sem declarar legalidade competitiva |
| Persistência de deck | Deck `Teste USB` continuou salvo após encerrar/reabrir o app; editor recuperou nome e lista |
| Preferências | Dificuldade Competitivo persistiu após reinício; assistência alterada tocando no texto da linha após a correção |
| Preparação | Dois decks fictícios de 60 cartas, checklist, jogador inicial BOT, Ativos e seis cartas da mão do BOT informados na interface |
| Início/retomada | Partida criada e reaberta por Continuar e pelo Histórico; Ativos, nível e contagens mantidos |
| Compra BOT | Energia fictícia informada explicitamente; deck passou de 47 para 46 e mão de seis para sete |
| Decisão BOT | Proposta de baixar Criatura fictícia 3 no Banco, com prioridade 110 no nível Competitivo; exigiu confirmação |
| Desfazer | Jogada confirmada e desfeita; mão voltou a sete cartas, Banco voltou a vazio e auditoria foi preservada |
| Persistência após ações | Reinício posterior manteve deck BOT com 46 cartas e estado após desfazer |
| D6/histórico | D6 acionado e resultado exibido no histórico, junto do registro de desfazer |
| Paisagem | Dois painéis lado a lado, mantendo o estado da partida; retorno a retrato funcionou |
| Exclusão | Somente o deck temporário `Teste USB` foi excluído, após conferir o título do diálogo |
| Logs | Zero marcadores `Process: br.com.solotrainer` no buffer de crashes consultado ao final |

Os decks fictícios e a partida de demonstração foram mantidos para exploração. O app ficou atualizado e aberto no início. A autorização ADB do computador permanece conforme aceita pelo usuário.

## Correções realizadas

Em `app/src/main/java/br/com/solotrainer/ui/SoloTrainerApp.kt`:

1. A linha das opções e do checklist passou a usar `toggleable` com papel de checkbox; texto e indicador formam uma única área de interação. Antes, tocar apenas no texto não alterava a opção.
2. Editar deck agora leva a rolagem até o formulário preenchido. Antes, o conteúdo mudava fora da área visível e o toque aparentava não ter efeito.
3. A troca de tela agora posiciona explicitamente a rolagem no início. Antes, a mesa podia abrir na parte inferior após uma preparação longa.

As três correções foram reinstaladas e conferidas no aparelho. Abertura pelo Histórico mostrou o título e o início da mesa; o editor exibiu nome/lista persistidos; o toque no texto da assistência alterou o estado do checkbox.

Após a última alteração de código Android:

```text
assembleDebug testDebugUnitTest lintDebug
BUILD SUCCESSFUL
28 testes, 0 falhas, 0 erros
lint: 0 erros, 11 avisos
```

## Artefatos e limites

- APK: `app/build/outputs/apk/debug/app-debug.apk`.
- Capturas/hierarquias locais: `artifacts/device/` (ignoradas no Git).
- Exemplos: `11-toggle-off`, `24-landscape`, `26-editor-fixed`, `28-history`, `29-match-top-final` e `30-audit-final`.
- Auxiliar: `scripts/device_ui.ps1`; ações limitadas ao pacote visível do app, com instalação/reinício feitos separadamente quando necessário. A automação pode precisar de reposicionamento quando uma atualização de estado muda a altura da tela.

Esta é uma validação inicial no aparelho conectado. Ainda faltam testes no Tab FE, tema claro, fontes maiores, TalkBack, interrupções/process death sem fechamento controlado, correções assistidas completas e cenários longos. Não foi criada uma suíte instrumentada de UI nem declarado suporte a efeitos de cartas oficiais.

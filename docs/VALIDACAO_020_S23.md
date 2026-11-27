# Solo Trainer 0.20.0 — instalação e testes reais no S23

Data: **17/10/2026**, America/Sao_Paulo. Autorização específica do usuário: **“Pode instalar e testar.”** Esta execução sucede o ponto de parada documentado em `VALIDACAO_020_ETAPAS_6_7.md`; seus artefatos anteriores permanecem como evidência histórica da fase anterior à instalação.

## Resultado

Instalada como atualização a **0.20.0/código 30**, sobre **0.19.0/código 26**, no **Samsung S23 Ultra SM-S918B**, Android 16/API 36, serial `DEVICE_SERIAL`. Abertura normal, migração Room **2→3** concluída, integridade SQLite `ok` e assinatura compatível. Nenhuma desinstalação, `pm clear`, limpeza de dados, cache/build ou reinicialização do aparelho.

**14 testes instrumentados aprovados, zero falhas**, em **41,859 segundos** na rodada final. Mantidos os **434 testes unitários aprovados** da candidata. A recompilação final do APK permaneceu idêntica e a tarefa unitária ficou `UP-TO-DATE`, pois não houve alteração de código de produção nem dos testes unitários. Novo build da instrumentação e lint passaram; zero erros/17 avisos já documentados.

O teste real cobre os fluxos descritos abaixo no S23. Não equivale a homologação em todos os aparelhos ou à cobertura integral de Pokémon TCG. Permanecem as limitações do executor e as verificações manuais listadas ao final.

## Preservação verificável

O script novo `scripts/stage67_device_backup.py` seleciona somente o serial conhecido, exige um único dispositivo autorizado, fecha o aplicativo, verifica ausência do processo e lê **duas cópias independentes** de `databases`, `files` e `shared_prefs` por `exec-out run-as ... tar`. Confere o conteúdo de cada arquivo entre as cópias, salva TAR/manifesto privados sem sobrescrever backups e abre apenas uma cópia local do banco para `PRAGMA integrity_check`, versão, identidade Room e hashes dos registros. Não cria/apaga arquivo temporário no aparelho nem restaura dados.

| Momento | Backup privado | SHA-256 |
|---|---|---|
| Antes da atualização, Room 2 | `artifacts/backups/s23-before020-20261017-194113.tar` | `79F38CF606C9E217597168B05C950721E662932F0B8348E0A0D3C287ADE9DD2D` |
| Depois da migração, Room 3 | `artifacts/backups/s23-after020-20261017-194159.tar` | `CEF7DD04DAD8697253EF0EC51866C057FFAFF087A22CA0F2EBCAD4CBDE46A62A` |
| Depois dos testes e inspeção | `artifacts/backups/s23-final020-20261017-195918.tar` | `D76C24430E7E59E92E0B1B0B122A2BAAF5704CED03FC0D7A06A8CF3F4FF2E7B4` |

Manifestos privados `.json` e cópias de inspeção estão ao lado. Houve também uma captura intermediária final às 19:52, preservada. Backups contêm dados privados e não acompanham o ZIP público de evidências.

Comparação anterior/final:

- **4 decks:** mesmos identificadores e payloads, byte a byte por SHA-256; nenhuma duplicação ou fixture adicionada.
- **0 partidas:** já não havia partidas salvas no S23 antes da atualização. Não afirmar que foi retomada uma partida real antiga; retomada/desfazer foram exercitados em fixtures isoladas.
- **103 registros de catálogo:** mesmos identificadores e payloads. As 98 referências embarcadas não substituíram nem apagaram as entradas adicionais do usuário.
- **Preferências do aplicativo em DataStore:** conteúdo idêntico. Arquivos de configuração do Android/instalação (`files/profileInstalled` e `shared_prefs/android.app.ActivityThread.IDS.xml`) mudaram como metadados de perfil/atividades; não são as preferências funcionais do Solo Trainer. Não foram restaurados artificialmente.
- **Biblioteca real adicional:** zero registros nas cinco tabelas `effect_requests`, `effect_revisions`, `effect_imports`, `effect_heads` e `effect_changes`. Os testes não ativaram definições sintéticas no banco real.
- Banco final: Room 3, identidade `26744110058e4c3a11b0c04468c5ba8c`, integridade `ok`.

Não foi ensaiada restauração física/downgrade. O APK 0.19.0 e o backup Room 2 permanecem preservados; reinstalar o APK antigo sobre Room 3 não é um procedimento seguro de recuperação por si só.

## Testes no dispositivo

Foram adicionados apenas testes e apoio/documentação, sem alterar o aplicativo instalado:

- `androidTest/.../ui/EffectCenterDeviceTest.kt`: oito testes da Central.
- `androidTest/.../Stage67MatchDeviceTest.kt`: seis testes de modalidades/partidas.
- `androidTest/.../domain/effects/KnowledgeFixtures.kt` e `EffectPackageFixtures.kt`: fixtures sintéticas pareadas, presentes somente no APK de testes.
- `scripts/stage67_device_backup.py`: backup e verificação.

Os testes usam uma `ComponentActivity` de teste, Room em memória e, para reabertura, um banco isolado no cache com nome UUID. Preferências de partidas usam um `ContextWrapper` apontado para um diretório de cache isolado. Não usam `TrainerDatabase.get()` nem a base persistente real. O processo é encerrado antes de voltar à `MainActivity`, evitando reutilizar o singleton de DataStore do fixture.

Comando seleciona **somente as duas classes isoladas**, sem executar a suíte instrumentada legada inteira, que possui testes que inserem fixtures no banco real:

```text
adb -s DEVICE_SERIAL shell am instrument -w -r -e class br.com.solotrainer.ui.EffectCenterDeviceTest,br.com.solotrainer.Stage67MatchDeviceTest br.com.solotrainer.test/androidx.test.runner.AndroidJUnitRunner
```

### Central — oito aprovações

1. Estados de operação/mensagem e repetição de inicialização sem mudança indevida da biblioteca.
2. Navegação/rolagem com fonte Compose ampliada a 160% no S23, sem alterar a escala global do aparelho.
3. Geração de lote, **Copiar prompt** no clipboard real, colagem de resposta controlada, validação, comparação independente, aprovação explícita, gravação e desativação confirmada/cancelada pela interface.
4. Cobertura de efeitos apresentada separadamente dos requisitos locais/legalidade oficial.
5. Exportação `.stknowledge`, importação em outra base isolada, duplicata, reversão, reativação e persistência após fechar/reabrir o banco Android.
6. Cinco áreas e estados vazios sem habilitar aprovação/exportação indevidas.
7. Cancelamento de seleção por registry Android de teste, preservando biblioteca.
8. JSON inválido rejeitado, sem botão de aprovação.

### Modalidades — seis aprovações

1. Modalidade antes da dificuldade e checklists específicos, sem reaproveitar marcações indevidas.
2. **BOT Autônomo:** decisão pertencente às ações legais, confirmação, conservação das 60 cartas, desfazer, retomada, ordem virtual/mão preservadas e digest do snapshot fixado.
3. **Solo Guiado:** só inicia após seu próprio checklist e não cria baralho virtual.
4. Decisão guiada depende da conferência física das opções.
5. Ações ficam na região de ações; fim de turno volta ao topo.
6. D6/moeda, persistência/retomada e desfazer sem movimentar cartas indevidamente.

### Ajustes da preparação dos testes

A adaptação inicial dos testes host usava nomes Kotlin com espaços; D8 recusou esses nomes para o minSdk 26. Convertidos para identificadores convencionais, sem aumentar minSdk ou alterar produção. Na primeira execução real, **13 de 14** passaram; o fixture de Solo Guiado ainda procurava “Conferir as opções...”, enquanto a interface existente usa “Conferi as opções...”. Corrigido apenas o teste novo e repetidas as duas classes: **14/14 aprovados**. A suíte legada original permaneceu intacta.

## Inspeção da aplicação real

- Entrada **Meus Decks → Central de Efeitos**, cinco áreas e paleta preta/roxa conferidas em capturas reais.
- Cada lista mostrou 60 cartas e **100% de cobertura**: Mega Lucario (21 referências), Dragapult (25), Dialga (34: 28 nativas + 6 locais) e Mewtwo da Equipe Rocket (24). São 98 referências embarcadas distintas no conjunto; as contagens por deck se sobrepõem.
- Seletor nativo de importação aberto e cancelado: mensagem de cancelamento e biblioteca preservada.
- Retrato e paisagem conferidos; trava de rotação original `lock 0` restaurada após o teste.
- Aberto `https://chatgpt.com` por intent equivalente ao usado pelo helper: Chrome iniciou e o botão voltar retornou à `MainActivity`, com análise preservada. Nenhum prompt foi enviado, nenhuma conta acessada e nenhuma conversa inspecionada. O contrato do helper foi testado no host; o resolvedor externo foi exercitado separadamente por ADB, sem acionar o botão da Central neste cenário. Isso não comprova resposta de um modelo real.
- Abertura a frio/reabertura normais. Consulta de `AndroidRuntime:E` do processo real não mostrou erro fatal no trecho consultado; não é uma afirmação sobre todo o histórico de logs do aparelho.

## Artefatos

- APK de instalação: `artifacts/releases/solo-trainer-0.20.0-debug.apk`, SHA-256 **`70A242A25145BC6A2AADB09AE3FC55EE99F3E0997509B27F1E3C0BCC62784A96`**. O APK instalado foi novamente copiado/hasheado e é idêntico.
- Certificado: `832fb321dd60b24d3cef1af10f31f11605a1e254cc777fe1d357f03a76d6bbbc`.
- APK instrumentado final: `solo-trainer-0.20.0-device-stage67-r2-androidTest.apk`, SHA-256 **`2E10D819BD8CBA989E09CEC5ED4463C28BC353BFD9F27289EF780E2AAFC6E039`**. APK de testes da primeira rodada preservado separadamente.
- Resultado estruturado: `artifacts/releases/solo-trainer-0.20.0-device-validation.json`.
- Logs: `artifacts/device/s23-020-instrumentation-first.txt` e `s23-020-instrumentation-final.txt`.
- Capturas reais/JSON: `artifacts/device/s23-020-*.png/json`; capturas e árvores dos fixtures em `artifacts/device/s23-020-isolated/`.
- Evidências adicionais congeladas em `artifacts/releases/solo-trainer-0.20.0-device-validation.zip`, sem backups privados ou banco real.

## Limites e próximos passos

O S23 está atualizado e os cenários acima foram aprovados. Ainda não foram concluídos: teste em tablet físico nesta versão, partida física completa, TalkBack, destino real de compartilhamento/Quick Share e transferência para segundo aparelho físico. A transferência executada foi entre bases isoladas no S23; as respostas JSON foram fixtures controladas, não uma interpretação produzida por uma sessão real do ChatGPT. Não tratar isso como garantia de interpretação semântica oficial nem de funcionamento de qualquer carta.

A qualificação geral de distribuição permanece limitada por esses itens; o registro real desta entrega é **instalação preservando dados e testes selecionados aprovados no S23**. Nenhum teste demonstrou necessidade de alterar o motor ou a estratégia do BOT.

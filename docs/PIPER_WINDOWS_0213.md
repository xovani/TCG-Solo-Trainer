# Windows0.2.13 — Piper oficial com voz Faber

## Arquitetura

Substituição exclusiva da narração Windows por Piper1.8.0 do repositório OHF-Voice/piper1-gpl, voz `pt_BR-faber-medium`, datasetCC0 conforme MODEL_CARD original, mono22.050Hz. Modelo63.221.984 bytes. Nenhum modelo Kokoro, Sherpa/JNI ou SAPI no programa novo. Android passa a0.20.21/52 pela correção compartilhada de regras, mantendo seu áudio anterior.

Distribuição autossuficiente em `desktop/piper-resources/common/piper`: CPython3.13.9 embutido (não instalado), Piper1.8.0, ONNX Runtime1.32.0 CPU, NumPy2.5.4 e dependências fixadas. Não exige Python do usuário, pip, internet ou backend. Não importa bibliotecas do Python global; execução `-I -B -X utf8 -u` com `_pth` local e caminhos explícitos. Não inclui Torch ou pacotes de treinamento.

`PiperModel` verifica os recursos por SHA-256, abre caminho nativo compatível e inicia o worker Python interno. Modelo/ONNX ficam carregados entre falas. ONNX sequencial, duas threads de cálculo e uma interop. Protocolo JSON por stdin/stdout com identificador, texto limitado e nome de WAV estrito. Nenhuma interpolação em shell nem execução de código recebido. Arquivos sempre dentro da pasta temporária própria; `worker.py` é código fixo do aplicativo, não uma entrada de usuário. Normalização de áudio do Piper em1.0; o controle musical não atenua o sintetizador.

`PiperNarrator` mantém o pipeline: pré-aquecimento silencioso no início, primeiro trecho até65 caracteres e seguintes150, um trecho tocando e outro preparado, sem fila ilimitada de WAVs. Ciente invalida a geração e para reprodução; o monitor de IPC encerra o processo de síntese quando cancelado, descartando arquivos parciais. A próxima fala recria o worker se necessário. Não cancela sons de vitória/derrota. Processamento e fechamento fora de Compose.

Reprodução WMP continua em worker foreground separado da música. Voz e resultado100 respeitam master/mute Windows. Música preserva preferências, padrão40 na migração única e fator0.12 durante fala. Windows Media Player e PowerShell continuam componentes da ponte de reprodução, não da síntese. Pastas com acento usam caminho curto/junction temporária sem modificar/traversar os arquivos originais.

## Recursos, licenças e preservação

Fontes/licenças Piper e fonemizador eSpeak exato do build (`724808c5a83f9ef95fdd0db886ba7ba537ff224a`) incluídos em `piper/licenses`. Licenças Python/dependências preservadas no runtime. Código anterior, runtimeSherpa e pasta `tts` arquivados em `artifacts/legacy/kokoro-0.2.12`; não usados pelo Gradle. Releases0.2.11/0.2.12 e backups permanecem recuperáveis. Não houve limpeza de caches, SDK, builds, assinatura ou bancos.

Para voltar à0.2.12 use sua distribuição preservada; reconstrução dos fontes antigos também exige restaurar seus arquivos de backup e repor `tts`/JARs a partir do arquivo histórico. Modelo/voz novos não compartilham caminho físico com os antigos.

Backup antes das mudanças: `artifacts/validation/piper-backup.json`. Arquivos alterados: `DesktopAudio.kt`, `Main.kt`, `windows-audio.ps1`, `desktop/build.gradle.kts`, instalador do ZIP e testes de áudio. Novos `PiperModel.kt`, `PiperNarrator.kt`, `PiperNativePath.kt`, helperPS, workerPython, recursos, testesPiper e empacotador. BOT, SQLite2/Room3, decks, preferências e dados reais preservados. Alteração de regras limitada à proteção já existente aplicada ao ataque de troca forçada.

## Medição inicial

Intel Core7 150U, texto “O BOT encerrou o turno. Sua vez de jogar.”: carga do modelo564ms (não inclui toda a abertura do processo), primeira síntese2.178ms/66.816frames; segunda781ms/66.048frames. Saída22.050Hz; variações de duração decorrem do modelo. Registro `artifacts/validation/piper-benchmark.json`. Métrica não garante latência equivalente em outro dispositivo. Pré-aquecimento desloca o custo inicial para a abertura, sem tocar áudio.

## Validação e entrega

Em andamento: suíte completa, áudio nativo, cancelamento/recuperação e ZIP portátil final. Não atribuir resultados da0.2.11/0.2.12 a esta migração. Destino da entrega `artifacts/releases/desktop-0.2.13/`, manifesto/hashes serão registrados ao concluir.

## Fontes

- [Piper oficial](https://github.com/OHF-Voice/piper1-gpl/tree/v1.8.0).
- [Voz Faber e MODEL_CARD](https://huggingface.co/rhasspy/piper-voices/tree/main/pt/pt_BR/faber/medium).
- [Distribuição oficial Piper](https://pypi.org/project/piper-tts/1.8.0/).

Limitações: Windowsx64/CPU; pronúncia de nomes próprios precisa avaliação humana. Não é integração Piper no Android. Falha de runtime/voz é apresentada na interface, sem retornar ao TTS de sistema. Nenhuma instalação em computador/dispositivo do usuário feita por esta entrega.

## Revisão do Véu Repelente —15/11/2026

[Texto oficial Pokémon](https://asia.pokemon-card.com/my/card-search/detail/19600/): protege contra efeitos de ataques sobre os Básicos da Equipe Rocket, inclusive Articuno; pode estar no Ativo ou Banco. Dano direto não é efeito. Efeitos de habilidades/Treinadores e Pokémon evoluídos/nãoRocket não são protegidos por esse Véu. Proteções já existentes não são removidas.

Auditoria encontrou dano direto/marcadores/condições já separados em RulesSupport/DeckEffects e regressões do Mergulho Fantasma existentes. Falha concreta corrigida em `FourDeckEffects.attackSteps` e resolução `four-force-switch`: Ataque Rebote/Metagross CRI61 permitia troca forçada apesar do Véu. Agora usa `RulesSupport.protectedFromAttackEffects`, preserva os60 de dano e também respeita proteção em continuação salva anterior. Sem reescrever estratégia ou ampliar imunidade para dano. Novos quatro testes `ArticunoVeilRegressionTest` incluem ambos os lados, fonte no Banco/Ativo, próprio Articuno, alvos evoluídos/nãoRocket, ausência da habilidade e conservação60.

Android0.20.21/código52; Windows0.2.13; motor compartilhado único. Assinatura e migrações preservadas. O relato de que Articuno seria exceção foi corrigido conforme a carta oficial, sem inventar uma exceção.

Empacotamento inicial falhou no WiX/light103, pois o caminho temporário longo excedia o limite em arquivos do runtime Python. Nova construção usa TEMP/TMP curtos em `T:/jp`, diretório próprio do projeto, sem apagar caches. MicrosoftVC++14.44 app-local incluído a partir de redistribuível oficial extraído (nenhum instalador executado), evitando dependência de MSVCP previamente instalado no PC de destino. Logs da falha preservados.

Falha de teste corrigida antes da entrega: a fixture nova usava SVE8, disponível por referência/compilador mas não instalada no catálogo nativo isolado desse teste. Substituída pela Energia Legado TWM167, já suportada nativamente e capaz de pagar legalmente o custo Metal. A falha NoSuchElementException não foi contornada removendo custos ou validações. Logs `piper-articuno-build2` preservados e nova execução em `piper-articuno-build3`.

Validação de caminhos longos: o Python do empacotador não conseguia ler um arquivo de teste NumPy pelo caminho físico265caracteres, embora existisse pelo aliasT: e prefixoWindows estendido. Empacotamento passou a ler a origem pelo aliasT:. PiperNativePath também limita o caminho do runtime a100caracteres usando caminho curto/junction, e o worker mantém esse alias sem resolver novamente para a pasta física longa. Novo teste cobre pastaASCII profunda além de Unicode. Diagnóstico real em pasta profunda gerou Faber22050Hz sem abrir dados do jogo.

Teste nativo de resultado identificou leitura ocasionalmente nula enquanto a telemetria era substituída atomicamente pelo worker. Teste agora repete somente essa leitura por até2s, preservando todas as asserções de reprodução, ganhoCoreAudio e independência. Nenhum volume/ganho foi alterado para acomodar o teste. Logs `piper-final4` preservados; bateria posterior em `piper-final5`.

Resultado das suítes finais: **662 testes aprovados**,601Android +53Desktop +8shared, zero falhas/erros/ignorados; inclui os quatro casos novos do Véu e dez casosPiper. Log de regressão `artifacts/validation/piper-final5.stdout.log` (10m37s), com resultadosXML correspondentes. O APK Android já está compilado em0.20.21/52. Homologação física Android não executada.

Correção adicional de empacotamento: Compose1.8 marcava `createDistributable` atualizado mesmo após mudanças em recursos externos. `desktop/build.gradle.kts` agora declara `piper-resources` como entrada explícita de `createDistributable` e `packageExe`. O publicador exige igualdade do worker/manifesto com a origem e integridade de todos os arquivos. Reempacotamento sem alterações funcionais em `piper-package-final7`; não é nova implementação nem dispensa de testes.

Portátil: extrair o ZIP inteiro em uma pasta curta (por exemplo `Documentos/TCG`), preservando as subpastas; não mover só oEXE. O alias protege o acesso nativo a arquivos em pastas profundas, mas a ferramenta externa usada para extrair ZIP também pode ter seus próprios limites de caminho. Primeira abertura ainda verifica/carrega recursos; o tempo quente781ms não representa toda a inicialização. O diagnóstico em pasta profunda durante compilação concorrente registrou25.139ms para inicialização/verificação+geração; desempenho do primeiro uso varia e não foi apresentado como garantia de resposta instantânea.

O primeiro ajuste de rastreamento tentou tasks.named antes do registro tardio das tarefas Compose e falhou na configuração (log6). Correção usa tasks.configureEach para aplicar a entrada quando cada tarefa for criada (log7). Não alterou código de jogo ou resultados dos testes. Comparação obrigatória de manifesto/worker impede usar o portátil antigo em cache.

O ZIP inicial passou na síntese real Faber em pasta com acento/PATH restrito, mas a inicialização completa medida34.586ms mostrou custo excessivo da conferência de1.968arquivos do runtime. Modelo carregou449ms e gerou1.266ms nesse diagnóstico. Nova preparação usa dois manifestos: `files.sha256` para pesos, configuração e componentes críticos na abertura; `package-files.sha256` para TODOS os arquivos na validação da distribuição. Checksums completos continuam no manifesto de exportação/instalador. Dependências Python auxiliares são software incluído no aplicativo, validadas integralmente na geração do pacote, sem execução de conteúdo recebido do usuário. Não afirmar autenticação infalível contra alterações locais no próprio programa.

`prepare_piper_manifest.py` documenta/gera o conjunto crítico. Gradle também rastreia o bundle como entrada do testeDesktop para não reutilizar testes em cache após mudanças nos modelos/worker/manifestos. Bateria `piper-startup-final8` repete os testes Desktop; Android601/shared8 já aprovados permanecem inalterados. O pacote/diagnóstico inicial foram arquivados em `artifacts/validation/piper-package-initial-*` e `piper-initial-*`; não foram apagados. APK0.20.21 idêntico é reutilizado sem sobrescrita.

## Resultado final —15/11/2026

662 testes aprovados:601Android +53Desktop +8shared, zero falhas/erros/ignorados; lint zero erros/três avisos. Inclui quatro regressões Articuno e dezPiper. Desktop repetido com manifesto crítico e aprovado em `piper-startup-final8.stdout.log` (9m37s incluindo empacotamento); resultados anteriores válidos em `piper-final5`. Sem nova execução de testes Android desnecessária após ajustes exclusivos de recursos Windows.

ZIP final íntegro, comparado com a origem e1971checksums, extraído em pasta com acento/espaço e executado com PATH somenteWindows/PowerShell. Usa Python/modelo incluídos. Faber/Piper1.8.0:22050Hz,28160frames PCM não silencioso, modelo820ms, síntese1137ms, inicialização completa11272ms. O diagnóstico inicial com verificação de todos os auxiliares levou34586ms. Redução de cerca67% nesse diagnóstico; não é garantia universal nem medição de RAM. Primeira fala ainda precisa inicializar; falas posteriores reutilizam o modelo. Avaliação humana de naturalidade permanece com o usuário.

Painel Áudio inspecionado em banco sintético, captura piper-audio-panel.png (volume0 é somente da fixture silenciosa, não o padrão40). APK0.20.21/código52 conferido por aapt/apksigner, mesma assinatura0.20.20. Motor/estratégia/corpus comparados com backup; única correção compartilhada é a troca forçada respeitar proteção. Room3/SQLite2 preservados. Sem instalação automática/homologação física Android ou testes destrutivos em dados reais.

Instalador271MB/portátil269MB contra464MB/462MB anteriores (aproximadamente42% menores). Modelo Faber63MB contra325MB Kokoro. Arquivo inicial validado e antigos releases preservados. Hashes finais:

- artifacts\releases\desktop-0.2.13\solo-trainer-desktop-0.2.13-windows.zip — 269342940 bytes — SHA-256 `7889F6C442FD165E015A8FE6D84AAB3A6C70461E5755CDA8E84CB9E0EEE30B4B`
- artifacts\releases\desktop-0.2.13\solo-trainer-desktop-0.2.13-installer.exe — 271079936 bytes — SHA-256 `4FD99EAB436314E497228635EEA9DA27A04E890DD8A2E0A34C2AF61AB249694F`
- artifacts\releases\solo-trainer-0.20.21.apk — 32967416 bytes — SHA-256 `4E14861E8E93DF45303DF9334B780F41EA800AFE6CF4EB87B7EEF7E8F85D6062`

# Windows0.2.12 — menor espera na narração Kokoro

Pré-carregamento e aquecimento em background na inicialização com voz habilitada; não produz som. Ao habilitar narração posteriormente, também solicita preparo. Modelo é compartilhado apenas pelo worker de síntese; inferências não são concorrentes. Resultado silencioso de aquecimento não é enviado ao reprodutor.

Primeiro trecho passa de150 para até65 caracteres, preferindo pontuação/espaços. Os seguintes continuam limitados a150. Um worker de reprodução espera a conclusão real do WAV via telemetria; enquanto isso, o worker Kokoro gera o seguinte. Aguarda a reprodução anterior antes de entregar o próximo arquivo. Limite: um áudio reproduzindo e um preparado, sem fila proporcional ao texto completo.

Ciente incrementa geração, cancela tarefas pendentes e para o reprodutor; callback JNI e verificações antes/depois da geração impedem entrega de áudio obsoleto. Arquivos de trechos são removidos somente após uso/cancelamento, sem atravessar aliases de modelo. Encerramento libera JNI no mesmo worker.

Arquivos alterados: `KokoroNarrator.kt`, `DesktopAudio.kt`, `Main.kt` (versão), `desktop/build.gradle.kts` (versão), `scripts/install_desktop_user.ps1` e documentos. Novo empacotador: `scripts/archive_kokoro_pipeline_release.py`. Modelos, voz, bridge, regras, BOT, bancos e Android sem mudanças.

Compilação/empacotamento solicitados: `:desktop:createDistributable :desktop:packageExe --offline --no-daemon -Pkotlin.compiler.execution.strategy=in-process`. Sem tarefas de teste, sem iniciar GUI, síntese de teste ou programa portátil, conforme pedido explícito do usuário nesta entrega. Não afirmar que esta versão passou nos655 testes da0.2.11. Desempenho percebido não foi medido nesta atualização.

Backup incremental dos fontes/documentos antes das alterações registrado em `artifacts/validation/kokoro-pipeline-backup.json`. Distribuições completas anteriores, incluindo0.2.11 e0.2.10, preservadas. Nenhuma instalação, desinstalação ou alteração de dados reais. Android permanece0.20.20/51.

Compilação aprovada em7m43s,17 tarefas (6 executadas/11 atualizadas), log `artifacts/validation/kokoro-pipeline-build.stdout.log`. Nenhuma tarefa de testes executada.

Pacotes gerados em `artifacts/releases/desktop-0.2.12/`: portátil `solo-trainer-desktop-0.2.12-windows.zip` (462.440.608 bytes), instalador `solo-trainer-desktop-0.2.12-installer.exe` (464.523.776 bytes). Hashes em `SHA256SUMS.txt` e manifesto `artifacts/validation/kokoro-pipeline-release.json`. Não executados testes de áudio, interface, extração/portátil ou instalação. Possíveis pausas ainda dependem da CPU e de o próximo trecho terminar a tempo; pré-carregamento pode disputar CPU nos primeiros segundos do programa, sem bloquear Compose. Não exige rede nem voz Windows.


SHA-256 dos arquivos:

- artifacts\releases\desktop-0.2.12\solo-trainer-desktop-0.2.12-windows.zip: `093C9B5CF7F2125E1CF3D4E9F1469C1C47611A68668F22FBC4AE9780D2CB1385`
- artifacts\releases\desktop-0.2.12\solo-trainer-desktop-0.2.12-installer.exe: `AF53E6C309F0EA262D7091B74A449BA899BA811F45D8CD7B64DF945477E3FF76`

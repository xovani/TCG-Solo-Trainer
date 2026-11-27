# Recursos externos da narração Windows

A distribuição Windows validada no desenvolvimento usa **Piper 1.8.0**, voz **pt_BR-faber-medium** e um runtime CPython isolado. Esse bundle tem cerca de **272 MB** e é uma dependência de distribuição, não código Kotlin do aplicativo.

O repositório inclui o worker, a configuração da voz, o MODEL_CARD, os manifestos SHA-256 e as licenças textuais. **Não inclui o runtime Python pré-compilado, o modelo ONNX ou os arquivos-fonte compactados dos terceiros.** Portanto, baixar os fontes não produz sozinho o pacote Windows autossuficiente nem disponibiliza a narração. Essa limitação não afeta o TextToSpeech nativo do Android.

## O que a integração espera

O diretório `desktop/piper-resources/common/piper/` precisa conter:

```text
worker.py
pt_BR-faber-medium.onnx
pt_BR-faber-medium.onnx.json
MODEL_CARD
files.sha256
package-files.sha256
runtime/
  python.exe
  python313._pth
  Lib/site-packages/
licenses/
```

O runtime validado usa CPython **3.13.9 embutido x64**, Piper **1.8.0**, ONNX Runtime **1.32.0 CPU**, NumPy **2.5.4** e as outras dependências registradas em [`piper-provenance.json`](piper-provenance.json). Esse arquivo documenta os nomes e hashes das dependências usadas; não é um instalador. O worker usa entrada/saída JSON e deve permanecer junto ao runtime e ao modelo compatíveis.

Se você já possui uma distribuição Windows completa dessa versão, use o bundle `piper` correspondente, preservando a árvore inteira e suas licenças. Para reconstruir o runtime a partir dos fornecedores, reúna a distribuição embutida do Python, os wheels Windows das versões registradas, o modelo e a configuração Faber, as dependências nativas Microsoft Visual C++ e as fontes/licenças Piper/eSpeak. Os manifestos precisam corresponder aos arquivos efetivamente usados. Não substitua somente o ONNX nem aponte para um Python global arbitrário.

## Fontes e integridade

- [Piper oficial e código-fonte](https://github.com/OHF-Voice/piper1-gpl/tree/v1.8.0).
- [Piper no PyPI](https://pypi.org/project/piper-tts/1.8.0/).
- [Voz Faber e MODEL_CARD](https://huggingface.co/rhasspy/piper-voices/tree/main/pt/pt_BR/faber/medium).
- [Python 3.13.9](https://www.python.org/downloads/release/python-3139/).
- Modelo validado: **63.221.984 bytes**, SHA-256 `75e913eb463db0b6ac7ddf68d3e4c9ac19ace36dc3b710a81039b448352b8ffc`.

O Piper e o fonemizador têm obrigações próprias de licença e fornecimento de fontes. A descrição original do bundle está em [PIPER_WINDOWS_0213.md](PIPER_WINDOWS_0213.md); alterações posteriores da reprodução estão em [PIPER_RESUMO_INTEGRAL.md](PIPER_RESUMO_INTEGRAL.md). Para publicar um instalador, forneça também as fontes correspondentes e os avisos exigidos por essas dependências; os arquivos compactados usados localmente não estão neste clone.

Não há fallback para Kokoro ou SAPI na versão atual. A integração deve informar indisponibilidade de voz quando o pacote não está pronto. Não anuncie um build feito apenas com estes fontes como distribuição completa da narração offline.

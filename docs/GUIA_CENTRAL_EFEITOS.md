# Guia da Central de Efeitos — 0.20.0

O acesso permanece em **Meus Decks → Central de Efeitos**. A interface atual tem quatro áreas. O fluxo ChatGPT foi retirado; tabelas, conhecimento aprovado e leitores históricos foram preservados. Não há API de IA nem execução de scripts externos.

## Analisar um deck

1. Importe/salve a lista em Meus Decks. Baixe suas referências quando necessário; o conhecimento já armazenado pode ser consultado offline.
2. Na Central, selecione o deck e toque **Analisar deck**.
3. Confira separadamente cópias, referências distintas, cobertura, diagnósticos e legalidade. Texto/imagem encontrados não garantem um efeito executável.
4. Consulte os componentes pendentes. Um componente conhecido não libera uma carta parcialmente suportada no modo autônomo.

## Preparar uma implementação com Codex

1. Após a análise, toque **Gerar instrução para Codex**.
2. Confira o Markdown. Ele lista somente cartas/componentes pendentes, quantidades, coleção/número, textos disponíveis e diagnósticos.
3. Use **Copiar conteúdo** ou **Salvar .md** pelo seletor nativo do Android.
4. Forneça a instrução ao Codex quando desejar. Não há abertura obrigatória de serviço, conta, token ou integração com editor.
5. Também é possível enviar diretamente uma lista Pokémon TCG Live ao Codex. O arquivo exportado é opcional.
6. Novas mecânicas exigem implementação Kotlin, testes e compilação de um APK. O documento orienta a reaproveitar handlers e preservar regras já conhecidas; não instala efeitos sozinho.

A geração não consulta partidas, mãos, Prêmios ou histórico pessoal. Quando não houver pendências, informa que não há trabalho a implementar. O limite é 2 MiB; o texto não é truncado silenciosamente. Se a geração for interrompida enquanto escolhe onde salvar, gere novamente.

## Biblioteca e histórico

Em **Minha biblioteca**, consulte revisões, procedência, ativação e histórico. Ativação, desativação e reversão exigem confirmação e podem ser bloqueadas por conflitos. Revisões anteriores continuam armazenadas; partidas existentes usam seu conhecimento fixado e não são convertidas por uma atualização da biblioteca.

## Transferir conhecimento adicional

1. Em **Transferência**, use **Exportar conhecimento** para salvar um `.stknowledge`, ou **Compartilhar** pelo Android.
2. No outro dispositivo, selecione **Importar conhecimento** e escolha o arquivo recebido.
3. A importação abre uma prévia em **Revisão de efeitos**. Não modifica a biblioteca automaticamente.
4. Confira textos e digests contra as referências locais independentes, capacidades, diagnósticos, conflitos e duplicatas.
5. Se tecnicamente compatível, revise a interpretação, marque a aprovação e preencha o registro solicitado antes de **Salvar efeitos aprovados**.
6. Consulte o histórico/reversão em Minha biblioteca. Importar novamente não cria duplicatas nem reativa revisões automaticamente.

Somente definições adicionais exportáveis vão no pacote. Não contém decks, partidas, dados privados ou preferências pessoais. O destino precisa das referências locais e capacidades compatíveis. Uma operação cancelada preserva a biblioteca. Formatos futuros, conteúdo corrompido ou incompatível não devem ser ativados. A validação técnica não garante, sozinha, uma interpretação correta das regras oficiais.

O formato portátil e a precedência nativa continuam documentados em [FORMATO_STKNOWLEDGE.md](FORMATO_STKNOWLEDGE.md). A implementação original do assistente, agora histórica, está nas seções 15–16 de [CENTRAL_EFEITOS_020.md](CENTRAL_EFEITOS_020.md).

## Jogabilidade relacionada

A preparação oferece BOT Autônomo, BOT Virtual e Solo Guiado. No Virtual, use seu deck físico e acompanhe a mesa do BOT na tela, tocando **Ciente** após cada jogada executada. Moedas e revelações que exigem intervenção continuam sendo informadas. A condução pode ser pausada; desfazer preserva as cartas e pausa a automação.

Na distribuição de marcadores, ajuste as quantidades por posição de Banco e confirme o total uma vez. O BOT também apresenta sua distribuição em conjunto. A Diretiva de Reconhecimento pode ser executada fisicamente e confirmada uma vez; alvos, custos e escolhas reais de outras habilidades não foram eliminados.

Confira artefatos, resultados de testes, preservação e limitações em [ENTREGA_020_CENTRAL_CODEX_DECKS.md](ENTREGA_020_CENTRAL_CODEX_DECKS.md).

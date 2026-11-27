# Interface Desktop — design inicial (etapas 1–3)

Cor base fixa preta e roxa, contrastes altos e tipografia legível, conforme o Android.

**Janela inicial já criada:** título `Pokémon TCG Solo Trainer Desktop · 0.1.0`. Layout responsivo simples com três regiões visíveis:

- **Esquerda (~23%):** os 16 decks da biblioteca, clicáveis sem conexão com a internet.
- **Centro (~49%):** espaço reservado à futura mesa do BOT e do jogador; exibe estado da fundação e informações do deck escolhido.
- **Direita (~28%):** lista PT-BR de cartas, quantidades, coleção/número e arte oficial WebP embutida quando uma carta é selecionada.

O Desktop **ainda não executa turnos pela interface**. Ações, BOT interativo e mesa completa serão construídos na etapa 4, evitando inventar um fluxo visual que não foi validado.

Na etapa 4 os painéis serão ajustáveis e a mesa + ações ficarão simultaneamente visíveis, sem abrir uma janela antiga de ações. A preferência por atalhos de teclado e interação por mouse será avaliada então.

**Biblioteca de imagens:** não baixar assets em tempo de execução. A origem é `app/src/main/assets/`, disponibilizada pelo `:game-data` na mesma compilação Windows.
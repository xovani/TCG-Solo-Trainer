# Pokémon TCG Solo Trainer

### Seu próximo treino de Pokémon TCG começa aqui.

**Pratique suas decisões, enfrente o BOT e conheça melhor seus decks — no Android e no Windows.** Escolha entre 19 baralhos prontos, experimente confrontos diferentes e acompanhe cada jogada em uma mesa visual com cartas em português.

**[Baixar para Android](https://github.com/xovani/TCG-Solo-Trainer/releases/download/android-0.20.41-windows-0.2.27/solo-trainer-0.20.41.apk) · [Baixar para Windows](https://github.com/xovani/TCG-Solo-Trainer/releases/download/android-0.20.41-windows-0.2.27/solo-trainer-desktop-0.2.27-installer.exe) · [Windows portátil](https://github.com/xovani/TCG-Solo-Trainer/releases/download/android-0.20.41-windows-0.2.27/solo-trainer-desktop-0.2.27-windows.zip)**

![Mesa do Pokémon TCG Solo Trainer no Windows, com BOT Virtual, cartas e cronômetro](docs/images/windows-mesa-20261128.jpg)


## Antes de jogar: use um deck compatível

**Você não pode usar qualquer baralho no BOT Autônomo.** Tanto o seu deck quanto o do BOT precisam ter todas as cartas cadastradas/reconhecidas e os efeitos implementados no motor.

Comece pelos **19 decks da biblioteca**, já preparados para o treino. Uma lista própria só pode jogar quando passa pela validação completa. **Importar um TXT ou baixar a imagem de uma carta não ensina o aplicativo a executar seus efeitos.** Se uma carta não tiver suporte, a lista fica pendente para o treino automático.

Quer incluir outro baralho? [Veja o passo a passo para adicionar um deck ao motor](DOCUMENTACAO_TECNICA.md#como-adicionar-um-novo-deck-ao-motor). O Solo Guiado é uma modalidade separada, com cartas físicas e resolução humana.

## Novidades da versão atual

**Android 0.20.41 e Windows 0.2.27:** a mesa explica o motivo das ações pendentes, por exemplo: “Compre 4 cartas porque o BOT jogou Juiz.” A quantidade acompanha o que ainda falta resolver. No Windows, o título da janela também passa a mostrar a versão correta do aplicativo.

## Competitivo renovado: planeje seu próximo desafio

**O BOT estratégico V2 está disponível nas novas partidas.** Nas novas partidas, o modo **Competitivo** compara sequências de até oito ações no mesmo turno: preparar Energias, combinar bônus e escolher o ataque para buscar Prêmios ou um fechamento conhecido.

- **Mais atenção ao turno completo:** o BOT considera a preparação, o custo das jogadas e as ameaças públicas que já estão prontas na mesa.
- **Planos ligados às mecânicas do deck:** dano distribuído, Equipe Rocket, Alakazam, Zoroark do N, Lucario e Planta complementam a avaliação geral.
- **Intermediário mais exigente:** passa a usar a avaliação que pertencia ao Competitivo anterior. O Aprendiz mantém seu comportamento.
- **Continuidade do treino:** partidas e séries antigas conservam a política anterior; novas partidas usam V2, e a MD3 mantém a política da série.

As decisões são calculadas localmente a partir das informações públicas da mesa. A busca tem limites de tempo e profundidade; não há promessa de nível profissional ou taxa de vitória medida para todos os decks.

**Para experimentar:** crie uma nova partida, selecione BOT Autônomo e escolha a dificuldade **Competitivo**. [Baixe a versão com o novo BOT](https://github.com/xovani/TCG-Solo-Trainer/releases/tag/android-0.20.41-windows-0.2.27).

## Mais treino, mais possibilidades

- **19 decks prontos para batalhar:** escolha seu baralho e o adversário para praticar diferentes confrontos.
- **BOT Autônomo com baralho virtual:** enfrente o computador usando as cartas e os efeitos suportados pelo aplicativo.
- **Adversário surpresa:** selecione Aleatório e descubra o deck do BOT durante a partida.
- **Solo Guiado com cartas físicas:** organize seu treino com dois decks físicos, prioridades, dado e moeda, com resolução das jogadas pelo jogador.
- **Mesa visual em preto e roxo:** acompanhe Ativo, Banco, Energias, Ferramentas, dano, Prêmios e demais contadores.
- **Cartas e referências em português:** amplie as imagens, consulte detalhes e explore as listas da biblioteca.
- **MD1 e MD3 com placar e tempo:** treine um jogo de 30 minutos ou uma série de até três jogos com 50 minutos compartilhados.
- **Gestão do tempo:** pausas fora da mesa e durante Ciente, com prorrogação exclusiva da MD3.
- **Histórico, Desfazer e partidas salvas:** revise o que aconteceu, corrija decisões e retome seu treino depois.
- **Narração e controles de áudio:** acompanhe os relatos do BOT por voz; o pacote Windows inclui narração offline.

## Novidade: treinos em MD1 e MD3

Escolha o formato na preparação da partida, no Android ou no Windows, e acompanhe **o tempo restante e o placar JOGADOR X BOT** na mesa.

| Formato | Tempo | Como funciona |
| --- | --- | --- |
| **MD1 — melhor de um** | 30 minutos | Uma partida. Ao zerar, vence quem conquistou mais Prêmios; igualdade é empate. Sem prorrogação. |
| **MD3 — melhor de três** | 50 minutos compartilhados | Até três partidas, encerrando antes com duas vitórias. O placar e o tempo acompanham a série. |

**Só na MD3:** quando o tempo principal termina, há o turno atual (turno 0) mais três turnos extras, limitados a dez minutos ativos adicionais, o que ocorrer primeiro. O jogo pode terminar normalmente nesse intervalo; no corte, comparam-se os Prêmios conquistados no jogo atual. Depois de esgotar o tempo principal, não se inicia outro jogo.

Na continuação da MD3, você mantém os decks e a dificuldade, prepara o próximo jogo e escolhe quem começa. Cada jogo conserva seu próprio histórico. O relógio pausa fora da mesa e durante Ciente; Desfazer não devolve tempo. Partidas antigas continuam com seu comportamento anterior.

*São formatos de treino com as regras do aplicativo. [Veja os detalhes de tempo e desempate](docs/MD1_MD3_02038.md).*

## Treine contra arquétipos entre os tops do Limitless

**Dragapult, Basic Box, Zoroark ex do N e Slowking** fazem parte da biblioteca e estão entre os primeiros colocados do [metagame do Limitless TCG](https://limitlesstcg.com/decks), consultado em **28/11/2026**. Você também encontra Hydrapple, Mega Rayquaza, Alakazam, Dhelmise e outras opções para variar seus treinos.

São **19 listas de 60 cartas**, incluindo variantes competitivas e decks de Batalha de Liga:

| Deck disponível | Deck disponível |
| --- | --- |
| Batalha de Liga — Mega Lucario | Batalha de Liga — Dragapult |
| Legião de Ferro | Batalha de Liga — Mewtwo da Equipe Rocket |
| Alakazam Dudunsparce | Zoroark ex do N |
| Dragapult Dudunsparce | Fúria Terrestre |
| Mega Lucario Competitivo | Mewtwo da Equipe Rocket — Limitless |
| Supremacia Dracônica | Basic Box |
| Mega Rayquaza | Dhelmise (Esconde-Some) |
| Slowking | Mewtwo da Equipe Rocket — Gustavo |
| Hydrapple | Zoroark ex do N — LAIC2026 |
| Greninja ex | |

As listas vêm incluídas no aplicativo. O ranking do Limitless muda com os torneios; a biblioteca distribuída corresponde à versão instalada.

![Biblioteca Windows com 19 decks, lista de cartas e Mega Lucario ex em destaque](docs/images/windows-biblioteca-20261128.jpg)

## No tablet, no celular ou no PC

Treine onde for mais confortável. No Android, a mesa se adapta ao espaço da tela e oferece acesso aos detalhes das cartas. No Windows, biblioteca, mesa e painel de ações aproveitam a tela do computador.

![Mesa Android com as duas áreas de jogo, Energias, Ferramentas, cronômetro e controles de jogada](docs/images/android-0.20.37.png)

*Capturas reais de 28/11/2026: Windows 0.2.22 e Android 0.20.37. As duas imagens Windows foram fornecidas pelo autor; a captura Android mostra a interface em tablet na orientação paisagem.*

## Baixe e comece a treinar

| Plataforma | Download | Como começar |
| --- | --- | --- |
| Android 8 ou superior | [Android 0.20.41 — APK](https://github.com/xovani/TCG-Solo-Trainer/releases/download/android-0.20.41-windows-0.2.27/solo-trainer-0.20.41.apk) | Abra o APK no aparelho e autorize a instalação quando solicitado. |
| Windows | [Windows 0.2.27 — instalador](https://github.com/xovani/TCG-Solo-Trainer/releases/download/android-0.20.41-windows-0.2.27/solo-trainer-desktop-0.2.27-installer.exe) | Execute o instalador e abra o aplicativo. |
| Windows portátil | [Windows 0.2.27 — ZIP](https://github.com/xovani/TCG-Solo-Trainer/releases/download/android-0.20.41-windows-0.2.27/solo-trainer-desktop-0.2.27-windows.zip) | Extraia a pasta inteira e abra `PokemonTCGSoloTrainerDesktop.exe`. |

Os pacotes Windows já incluem o ambiente necessário para executar o aplicativo e a voz offline. **Você não precisa instalar Python nem configurar Firebase ou usar uma conta do autor.** Ao atualizar, preserve a instalação e seus dados.

1. Abra o aplicativo e conheça os decks na biblioteca.
2. Selecione **Nova partida** e escolha **BOT Autônomo** ou **Solo Guiado**.
3. Escolha MD1 ou MD3, a dificuldade, seu deck e o adversário; use **Aleatório** para um confronto surpresa no BOT Virtual.
4. Complete a preparação indicada na tela e comece seu treino.

O BOT utiliza o motor de regras e os efeitos implementados para as cartas suportadas. Consulte as [notas da versão](https://github.com/xovani/TCG-Solo-Trainer/releases/tag/android-0.20.41-windows-0.2.27) para conhecer a cobertura e as limitações atuais.

---

Desenvolvido por **xovani**. Projeto independente, sem afiliação à Pokémon ou ao Limitless TCG. Cartas, imagens e marcas pertencem aos respectivos titulares.

**Quer conhecer o projeto por dentro? [Abra a documentação técnica: compilação, arquitetura, compatibilidade e histórico de desenvolvimento →](DOCUMENTACAO_TECNICA.md)**

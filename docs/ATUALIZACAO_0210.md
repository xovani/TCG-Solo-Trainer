# Atualização 0.20.10 — Trilha sonora offline e narração com redução de música

Versão 0.20.10 (código 41, Room 3). Adicionou as faixas `Pokémon TCG Trainer Music.mp3` (3.216.980 bytes) e `POKEMON FUNK.mp3` (1.294.772 bytes) dentro dos recursos `res/raw` do aplicativo. Toca as duas alternadamente em loop enquanto a partida está aberta; para/pausa quando a partida fecha ou o app vai para o fundo.

Configurações do usuário em DataStore: música inicialmente desligada, volume **40% por padrão** e ajustável de 0% a 100%. Durante a narração Text-to-Speech, o volume efetivo da música cai a 12% do volume configurado; retorna ao terminar a fala. Sem internet ou custo para reprodução local.

Compilação e validação da entrega: Gradle aprovado; 553 testes locais (50 suítes), zero falhas/erros/ignorados; lint sem erros e 17 avisos. APK `artifacts/releases/solo-trainer-0.20.10.apk` (30.332.251 bytes), SHA-256 `BBA03E2BD4E4E9B2120B5026F4E376CA76B9CEDE16B70369F43E0AB9B8D7C03E`. Certificado original, 12 decks, 192 referências e 192 imagens portuguesas preservados. Manifesto de validação em `artifacts/releases/solo-trainer-0.20.10-validation.json`. Testes instrumentados compilados, não executados; nenhuma instalação automática.

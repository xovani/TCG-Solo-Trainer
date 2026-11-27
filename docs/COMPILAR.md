# Compilar o Solo Trainer

O projeto tem quatro módulos Gradle: `app`, `shared`, `game-data` e `desktop`. O motor é único em `shared`; os assets de cartas têm origem em `app/src/main/assets`. Não copie o motor ou o corpus para criar versões paralelas por plataforma.

## Ferramentas

- JDK **17**, disponível em `JAVA_HOME`.
- Para Android: SDK com plataforma **Android 35**, Build Tools **35.0.0** e Platform Tools. Configure `ANDROID_HOME` ou crie seu próprio `local.properties` com `sdk.dir` apontando para o SDK.
- Internet na primeira compilação para baixar Gradle e dependências. O Wrapper e seu JAR estão no repositório; não é necessário instalar Gradle globalmente.

No Windows, prefira `scripts/gradle.ps1`: ele cria ou reutiliza um alias de caminho curto quando necessário, evitando limitações de ferramentas de empacotamento. O alias aponta para a mesma pasta; não move o projeto. `scripts/check_environment.ps1` ajuda a conferir o ambiente Android.

## Android

Na raiz da pasta extraída:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/gradle.ps1 :app:verifyDeckLibraryAssets :game-data:verifySharedCardAssets
powershell -ExecutionPolicy Bypass -File scripts/gradle.ps1 :app:assembleDebug
```

O APK é gerado em `app/build/outputs/apk/debug/`. A tarefa de montagem também solicita os testes Android configurados no projeto. Consulte o terminal se houver falha; gerar o APK não comprova teste em aparelho físico.

O download não contém a chave do desenvolvedor. Um APK debug criado no seu computador usa sua chave local; isso pode impedir a atualização por cima de uma instalação assinada com outra chave. Não apague a instalação ou os dados para contornar esse conflito. Faça as exportações e os backups previstos pelo aplicativo antes de qualquer migração.

## Windows

```powershell
powershell -ExecutionPolicy Bypass -File scripts/gradle.ps1 :desktop:run
```

O código usa Kotlin/Compose e SQLite. A voz Windows exige o [bundle Piper externo](RECURSOS_PIPER.md); a compilação dos fontes não monta esse runtime automaticamente. O Android usa o TextToSpeech do sistema e não depende desse pacote Windows.

Para gerar a imagem de aplicação após preparar as dependências de voz:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/gradle.ps1 :desktop:createDistributable
```

Não distribua somente o EXE: os recursos, bibliotecas, runtime e licenças devem acompanhar o pacote. A geração de instalador EXE também depende das ferramentas de empacotamento Windows exigidas pelo Compose/WiX. Os relatórios históricos descrevem o ambiente usado pelo desenvolvedor, não uma instalação automática dessas ferramentas.

## Verificações

```powershell
powershell -ExecutionPolicy Bypass -File scripts/gradle.ps1 :shared:test :game-data:verifySharedCardAssets :desktop:verifyDesktopOffline
```

O verificador de corpus confere listas, referências e artes. A verificação desktop usa o motor Kotlin e não substitui jogar em um Windows físico. Testes que exercitam áudio nativo ou Piper precisam do runtime correspondente.

Não execute `clean` ou apague caches, builds e bancos para tentar resolver erros sem antes examinar o diagnóstico. Os scripts de `scripts/` também incluem ferramentas históricas de manutenção e testes de dispositivos; leia cada arquivo antes de usá-lo. Eles não são passos obrigatórios para jogar.

# Motor único — Android e Windows

Este módulo Kotlin/JVM reúne 60 arquivos de `domain` e `domain/effects` que antes estavam dentro de `app`.

Android (`:app`) e Windows (`:desktop`) usam o **mesmo artefato `:shared`** compilado pelo Gradle. Modificações nas cartas, regras e BOT devem ocorrer somente em `src/main/kotlin/br/com/solotrainer/domain/`.

Não adicionar fontes Kotlin em `app/src/main/java/br/com/solotrainer/domain/`. A tarefa `:shared:verifySingleEngineSources` detecta motores duplicados e impede compilação.

Execute `:shared:test`, `:app:testDebugUnitTest` e `:desktop:test` antes de liberar uma mudança no motor. UI, banco de dados e áudio permanecem específicos de cada plataforma.
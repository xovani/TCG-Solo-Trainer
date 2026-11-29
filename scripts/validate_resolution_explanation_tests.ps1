$ErrorActionPreference='Stop'
& ./scripts/gradle.ps1 :shared:test --tests br.com.solotrainer.presentation.PendingResolutionExplanationTest --offline --no-daemon '-Pkotlin.compiler.execution.strategy=in-process'
exit $LASTEXITCODE

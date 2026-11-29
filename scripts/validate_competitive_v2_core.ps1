$ErrorActionPreference='Stop'
& ./scripts/gradle.ps1 :shared:test --tests br.com.solotrainer.domain.CompetitivePolicyV2Test --offline --no-daemon '-Pkotlin.compiler.execution.strategy=in-process'
exit $LASTEXITCODE

$ErrorActionPreference='Stop'
& ./scripts/gradle.ps1 :app:testDebugUnitTest --tests br.com.solotrainer.ui.PendingActionReopenTest --tests br.com.solotrainer.ui.DirectMatchActionsTest.oneTapExecutesEnergyAndUndoRestoresSixtyCardsWithoutConfirmation :game-data:verifySharedCardAssets :desktop:verifyDesktopOffline :app:assembleDebug --offline --no-daemon '-Pkotlin.compiler.execution.strategy=in-process'
exit $LASTEXITCODE

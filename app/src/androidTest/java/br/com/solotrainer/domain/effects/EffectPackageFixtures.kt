package br.com.solotrainer.domain.effects

internal object EffectPackageFixtures {
    fun reference(context: EffectContext = EffectContext.TRAINER, text: String = "Draw 2 cards.") = EffectReference(
        EffectCardKey("TEST", "001", "TCGDEX", "test-001", "default"),
        EffectComponentKey(context.name, "effect-0", "Isolated fixture"), "en", text,
        "https://example.test/cards/test-001", "sha256:" + "a".repeat(64))
    fun pkg(program: ExternalEffectProgram = ExternalEffectProgram(1, "PLAY_TRAINER", listOf(ExternalEffectInstruction("DRAW", 2))),
        reference: EffectReference = reference()) = SoloEffectPackage(1, 1, EffectCapabilities.knownCapabilities.sorted(),
        listOf(ExternalEffectDefinition(reference, EffectPackageCodec.referenceDigest(reference), 1, program)),
        EffectProvenance("isolated-unit-test", "2026-10-17T12:00:00Z"))
    fun validate(pkg: SoloEffectPackage, evidence: EffectValidationEvidence = EffectValidationEvidence(pkg.definitions.map { it.reference })) =
        EffectPackageValidator.validate(EffectPackageCodec.encode(pkg).toByteArray(), evidence)
}

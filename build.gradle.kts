plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.4.10" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}

tasks.register("verifyProjectGuardrails") {
    group = "verification"
    description = "Checks repository files and non-negotiable product policies."

    doLast {
        val requiredFiles = listOf(
            "AGENTS.md",
            "CHANGELOG.md",
            "CONTRIBUTING.md",
            "docs/ARCHITECTURE.md",
            "docs/DEVELOPMENT.md",
            "docs/SIGNING.md",
            "docs/TESTING.md",
            "docs/ROADMAP.md",
            "docs/STATUS.md",
            "scripts/verify-device.ps1",
            "scripts/verify-device.sh",
            "scripts/build-alpha.ps1",
            "scripts/build-alpha.sh",
            "scripts/assert-alpha2-evidence.ps1",
            "scripts/assert-alpha2-evidence.sh",
            "scripts/verify-upgrade-emulator.ps1",
            "scripts/verify-upgrade-emulator.sh",
            "scripts/verify-process-restart-emulator.ps1",
            "scripts/verify-process-restart-emulator.sh",
            "scripts/build-acceptance-candidate.ps1",
            "scripts/build-acceptance-candidate.sh",
            "keystore.properties.example",
            ".agents/skills/uplock-android-qa/SKILL.md"
        )
        val missingFiles = requiredFiles.filterNot { file(it).isFile }
        check(missingFiles.isEmpty()) {
            "Required project guardrail files are missing: ${missingFiles.joinToString()}"
        }

        val manifest = file("app/src/main/AndroidManifest.xml").readText()
        check("android.permission.INTERNET" !in manifest) {
            "UpLock is offline-first. Adding INTERNET permission requires an explicit product decision and ADR."
        }
        check("android.permission.ACCESS_NETWORK_STATE" !in manifest) {
            "UpLock is offline-first. Adding network-state permission requires an explicit product decision and ADR."
        }
        check("android:usesCleartextTraffic=\"true\"" !in manifest) {
            "Cleartext traffic must never be enabled."
        }
    }
}

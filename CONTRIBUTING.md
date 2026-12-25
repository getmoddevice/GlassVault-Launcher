# Contributing to GlassVault Launcher

## Local Environment Setup

- JDK 17 (Temurin or OpenJDK 17+)
- Android SDK with Platform 35 and Build-Tools 35.0.0

Keep machine-specific Gradle overrides out of the repository. Put local memory or worker limits in your user-level `~/.gradle/gradle.properties`:

```properties
org.gradle.parallel=false
org.gradle.workers.max=2
kotlin.compiler.execution.strategy=in-process
```

## Verification Commands

```bash
./gradlew ktlintCheck detekt testDebugUnitTest lintDebug assembleDebug
```

## Rules

- Do not add `android.permission.INTERNET` or network calls.
- Add or update tests with every bug fix or feature change.
- Keep `app/src/main/res/values/strings.xml` and `app/src/main/res/values-bn/strings.xml` keys in sync.
- Every feature claim in documentation must reference the corresponding implementation in code.

# Contributing to Picnexa

Thank you for considering a contribution to Picnexa! Contributions of code, documentation, testing, accessibility improvements, bug reports, and thoughtful feature proposals are welcome.

## Before you start

1. Read the [README](README.md) to understand the project and its current development status.
2. Search existing issues and pull requests to avoid duplicating work.
3. For a substantial change, open an issue first and describe the problem and proposed approach.
4. Be aware that some screens currently use sample data; do not assume a complete persistence or production backend exists.

## Development setup

- Install Android Studio and JDK 17.
- Install Android SDK Platform 36.
- Fork and clone the repository.
- Open the project in Android Studio and let Gradle sync.
- Build with `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`).

## Branches and commits

Create a focused branch from `main`, for example:

- `feature/album-sorting`
- `fix/photo-grid-crash`
- `docs/setup-guide`

Use clear commit messages that explain the change, such as:

- `Fix photo grid selection state`
- `Document local development setup`

## Code guidelines

- Follow the existing Kotlin and Jetpack Compose conventions in nearby files.
- Keep changes focused and avoid unrelated refactoring.
- Prefer clear names and small, maintainable composables/functions.
- Reuse existing design tokens and shared components where appropriate.
- Respect Material 3 theming, accessibility, content descriptions, and light/dark theme behavior.
- Handle runtime permissions and media access carefully; do not broaden permissions without a clear need.
- Do not add dependencies unless they are justified.
- Never commit secrets, signing credentials, private user data, generated build output, or local machine configuration.
- Do not claim a feature is complete when only its UI or sample-data flow exists.

## Tests and verification

Before opening a pull request:

1. Run `./gradlew assembleDebug`.
2. Run `./gradlew testDebugUnitTest`.
3. Run relevant instrumented tests when you have a configured emulator/device.
4. Manually verify the changed flow where practical.
5. Include the commands you ran and their results in your pull request.

If a command cannot be run in your environment, say so clearly rather than reporting it as passed.

## Pull requests

- Use the pull-request template.
- Explain the user problem and the solution.
- Link related issues (for example, `Closes #123`).
- Include screenshots or a short recording for UI changes when practical.
- List tests performed and known limitations.
- Keep each pull request focused and reasonably sized.
- Be prepared to respond to review feedback and update your branch.

By submitting a contribution, you confirm that you have the right to submit it under the repository's MIT license and that you have identified any third-party material and applicable license terms.

## Questions

If you are unsure whether a change fits the project, open an issue for discussion before investing significant time.
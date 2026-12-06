# Contributing to Loadout Studio

## Build and validation

Use JDK 11. From the repository root:

```powershell
.\gradlew.bat test jar shadowJar --no-daemon
.\scripts\Launch-Test.bat
```

On Linux/macOS: `sh gradlew test jar shadowJar --no-daemon`.

The regular JAR contains the plugin; the `*-all.jar` is the separate development client. For Jagex Accounts, follow RuneLite's [development-client login instructions](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts). The Hub uses the standard build; development/test launcher code is not part of its production plugin.

- [Current release evidence and remaining limits](docs/release-readiness.md)
- [Item identity compatibility](docs/item-id-compatibility.md)
- [Validation record](docs/VALIDATION.md)
- [Changelog](CHANGELOG.md)
- [Asset and license credits](docs/ASSETS.md)


Use the exact source commit when reporting validation. Automated checks and UI previews do not replace user-controlled in-game acceptance. Never automate RuneScape input.

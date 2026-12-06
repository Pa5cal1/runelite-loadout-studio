# Validation record — 0.10.0 update candidate

Prepared on 6 December 2026. This is a new update of the already published Loadout Studio plugin. The current Plugin Hub manifest pins `9b50872b7a1a085560d8c26c627b0db92747e418`; the source repository's `main` was `58ff8ef4d6a02aa04b937715e2d4799f42b4cf08` when preparation started.

## Existing evidence

The development record from 6 December reports **468 Java 11 regression tests passed** and a clean RuneLite Checkstyle check before release preparation. The associated development-client JAR has SHA-256 `56c32a278c205be7c80efa0890831bdaedd640d8e16fc8d6c2d1ab43ef95b1da`.

That is historical evidence for the development snapshot, not a new CI result for the release commit. Release preparation does not rerun tests or launch the client. The metadata changes set 0.10.0 consistently in the build, listing and Wiki user agent, and remove an obsolete hardcoded version from the header tooltip. CI for the exact proposed commit remains pending until it is pushed.

## Release build

On 6 December 2026 the regular plugin JAR compiled successfully with JDK 11 and RuneLite client/API 1.13.9 using `gradlew jar -x test --refresh-dependencies --no-daemon`. No test task or client launch ran. Packaged production classes target class-file version 55, and no test/launcher classes are included. This compile result does not replace tests or live acceptance.

## Preview evidence

The updated documentation uses the actual sidebar, calculator, import dialogs and tooltips with example data and real item sprites. The separate preview collection contains 24 routes and 79 UI states. Images were visually checked and all GIF frames decoded. The Actual DPS demonstration uses simulated hits. These are offline UI demonstrations, not gameplay recordings.

## Limits

The updated native Bank handover, placeholder dragging, session transitions and Actual DPS lifecycle have not received a fresh user-controlled client acceptance pass. Earlier user-confirmed withdrawals and Library gestures apply to the earlier version and do not establish acceptance of every new change.

Calculation support is deliberately bounded. Encounter phases, unimplemented set effects, attack downtime and game conditions can affect real damage. See [release readiness](release-readiness.md#dps-limits) and the README.

The repository includes regression tests for maintainers. Their presence does not imply they ran during this preparation.

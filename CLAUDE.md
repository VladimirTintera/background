# Background

Conventions for code and docs are in [docs/architecture.md](docs/architecture.md#conventions); building, testing
and releasing in [docs/development.md](docs/development.md).

## Pull requests

Release notes are generated from merged pull requests (see "Release notes" in docs/development.md), so:

- **Title**: what changes for someone who uses the library, not how it was done.
- **Label**: exactly one of `breaking`, `enhancement`, `bug`, `dependencies`, `internal`, added when the PR is
  opened (`gh pr create --label …`). `internal` is for anything library users do not see: tests, CI, docs,
  refactoring, the demo apps. A PR without one fails the `Release notes label` check.
- **Public API**: a change to it updates the ABI dumps (`./gradlew updateKotlinAbi`, see "Public API" in
  docs/development.md). A PR that removes or changes a line in a dump needs `breaking`, and the check enforces it.

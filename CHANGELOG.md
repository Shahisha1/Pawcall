# Changelog

All notable changes to Pawcall are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project follows [Semantic Versioning](https://semver.org/spec/v2.0.0.html) where practical for mod releases.

## [Unreleased]

### Changed
- The licence file is now MIT, matching the README and mod details.

## [1.1.2] - 2026-12-26

### Fixed
- Pets that were already walking somewhere now answer a call.
- The whistle no longer stays on cooldown after switching worlds.
- Pets keep being guided for up to 30 seconds, so long-range calls can get further.
- The call message counts only pets that found a path.
- A GitHub release can no longer trigger a second CurseForge upload from its tag.

### Changed
- Call messages show above the hotbar and can be translated.

### Removed
- The website, for now.

## [1.1.1] - 2026-11-09

### Added
- Automatic CurseForge publishing from GitHub releases.

### Changed
- Refreshed project metadata and documentation for release readiness.
- Updated the Java package namespace from the placeholder `com.example` layout to `com.shahisha1.pawcall`.
- Aligned Fabric mod dependency metadata with the tested Minecraft 26.3 target.

## [1.0.0] - 2026-11-09

### Added
- Quick pet call bound to `G` with a 12-block range.
- Whistle-assisted call with a 96-block range when holding the Pawcall whistle, plus direct whistle use.
- Pawcall whistle item, crafting recipe, model, texture, and language entries.
- Server-side pet lookup for tamed, player-owned, non-sitting `TamableAnimal` entities in the current dimension.
- Navigation-based pet recall (pets move toward the player; no teleporting).
- One-second cooldown between calls and player feedback messages.

[Unreleased]: https://github.com/Shahisha1/Pawcall/compare/v1.1.2...HEAD
[1.1.2]: https://github.com/Shahisha1/Pawcall/releases/tag/v1.1.2
[1.1.1]: https://github.com/Shahisha1/Pawcall/releases/tag/v1.1.1

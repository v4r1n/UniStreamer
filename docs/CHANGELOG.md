# Changelog

All notable changes to UniStreamer are documented here.

## [0.1.0] - 2026-06-19

### Added

- Initial UniStreamer multi-module Gradle structure.
- Core Twitch creator/session/reward models and services.
- Backend REST API, migrations, token encryption, and reward delivery claim flow.
- Paper plugin with `/unistreamer`, PlaceholderAPI live placeholders, status polling, and delivery guard.

### Changed

- Replaced ChatPointsTTV Maven/Spigot plugin surface with UniCraft Java 25/Paper 26.1.x baseline.

### Removed

- Removed legacy `/cpttv`, `/twitch`, and `/tiktok` public commands.
- Removed legacy TikTok and event-action MVP scope.

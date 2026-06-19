# UniStreamer Memory

## Current State

- ChatPointsTTV Maven/Spigot legacy source has been replaced by a Gradle multi-module UniStreamer skeleton.
- MVP scope is Twitch-only with backend-owned monitoring, reward ledger, and Paper delivery.
- Baseline ChatPointsTTV Maven build passed before refactor on 2026-06-19 after downloading dependencies; total time was about 7 minutes 31 seconds.

## Active Decisions

- Backend is the only owner of Twitch monitor/session/reward truth.
- Paper uses REST polling/cache for live status and REST claim APIs for reward delivery.
- Legacy commands are removed rather than aliased.
- Legacy plaintext token migration is intentionally not supported.

## Next Work

- Keep backend storage and reward transition tests close to every ledger change.
- Add real Twitch EventSub Socket handling after the polling reconciliation MVP compiles and is tested.

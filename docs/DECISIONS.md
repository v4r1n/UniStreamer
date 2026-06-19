# Architecture Decisions

## ADR-001: Backend Owns Streaming Truth

The backend service owns Twitch monitoring, live sessions, reward eligibility, reward ledger, and delivery claims. Paper plugins do not monitor platforms or create rewards.

## ADR-002: Paper Is A Game Adapter

The Paper plugin handles commands, PlaceholderAPI, cached live display, join events, and last-mile command execution only after a backend claim succeeds.

## ADR-003: MariaDB Is Production Storage

MariaDB is the only supported production/network storage backend. H2 and SQLite may exist for local development, but must fail-fast in network mode.

## ADR-004: Legacy Commands Removed

UniStreamer removes `/cpttv`, `/twitch`, and `/tiktok` immediately to avoid maintaining a permanent dual public API.

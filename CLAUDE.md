# UniStreamer Agent Guide

> ตามมาตรฐาน UNICRAFT_STANDARD.md v2.0.0

## Project Overview

UniStreamer is a UniCraft creator streaming system refactored in place from ChatPointsTTV. The Twitch MVP splits ownership cleanly: the backend owns platform monitoring and reward truth, while the Paper plugin only handles Minecraft interaction.

## Tech Stack

- Gradle Kotlin DSL with wrapper target 9.5.0
- Kotlin 2.3.21 and Java toolchain/release 25
- Paper API `26.1.2.build.65-stable`
- Ktor backend, HikariCP, Jdbi, Flyway, MariaDB production storage
- PlaceholderAPI soft hook in the Paper plugin

## Build

```powershell
./gradlew build
./gradlew :paper:shadowJar
./gradlew :backend:shadowJar
```

## Project Structure

- `core/` contains platform-independent models and reward/session services.
- `backend/` contains REST API, database migrations, token encryption, Twitch Device Flow, and delivery claim logic.
- `paper/` contains Paper lifecycle, command handling, PlaceholderAPI expansion, polling cache, and command delivery guard.

## Conventions

- Package prefix is `com.v4r1n.unistreamer`.
- Config keys are `kebab-case`.
- Permission nodes are lowercase dot-separated with `unistreamer` prefix.
- User-facing bundled text uses MiniMessage and `{name}` placeholders.
- Paper scheduling goes through `SchedulerAdapter`; do not call `Bukkit.getScheduler()` directly.
- Platform adapters and backend services must never call Bukkit/Paper APIs.

## Key Design Decisions

- Backend is the sole owner of live sessions, reward eligibility, ledger, and delivery claims.
- Paper talks to the backend through private REST JSON with bearer service token auth.
- Twitch creators must relink; legacy plaintext `accounts` tokens are intentionally not imported.
- MariaDB is the only production/network storage backend. H2/SQLite are dev-only.
- Legacy `/cpttv`, `/twitch`, and `/tiktok` commands are removed in the first UniStreamer release.

## Common Pitfalls

- Do not add secrets to tracked config files.
- Do not execute reward commands unless they were claimed from the backend and pass Paper whitelist checks.
- Do not reintroduce the old ChatPointsTTV event-action engine into the Twitch MVP.
- Do not make Paper or Velocity monitor Twitch directly.

## Session End Protocol

เมื่อจบ session หรือ feature สำเร็จ ให้อัปเดตไฟล์เหล่านี้ที่เสมอ:
- [ ] docs/MEMORY.md   — state ปัจจุบัน, สิ่งที่เปลี่ยน
- [ ] docs/CHANGELOG.md — version + สิ่งที่ทำ
- [ ] docs/DECISIONS.md — ADR ใหม่ (ถ้ามี architectural decision)
- [ ] docs/MIGRATING.md — breaking change (ถ้ามี)
- [ ] CLAUDE.md         — stack/convention ที่เปลี่ยน
- [ ] build → verify compile → git commit + git tag

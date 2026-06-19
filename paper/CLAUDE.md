# UniStreamer Paper Agent Guide

> ตามมาตรฐาน UNICRAFT_STANDARD.md v2.0.0

## Project Overview

This module is the Paper adapter for UniStreamer. It does not monitor Twitch, create live sessions, or create rewards. It only exposes `/unistreamer`, PlaceholderAPI values, live status cache, join handling, and backend-claimed reward delivery.

## Tech Stack

- Kotlin 2.3.21
- Java toolchain/release 25
- Paper API `26.1.2.build.65-stable`
- PlaceholderAPI soft hook
- bStats shaded and relocated

## Build

```powershell
../gradlew.bat :paper:build
../gradlew.bat :paper:shadowJar
```

## Project Structure

- `command/` - BaseCommand and subcommands.
- `config/` - ConfigManager and config version.
- `message/` - MessageService.
- `scheduler/` - SchedulerAdapter.
- `integration/` - PlaceholderAPI and metrics hooks.
- `reward/` - backend-claimed delivery worker.
- `status/` - backend polling cache.

## Conventions

- Do not call `Bukkit.getScheduler()` directly.
- Do not connect directly to MariaDB.
- Do not execute commands unless the backend claim succeeded and the Paper whitelist allows the command root.
- Placeholder keys use `%unistreamer_<key>%` snake_case.

## Key Design Decisions

- Backend owns state and ledger.
- Paper owns only last-mile Minecraft integration.
- Legacy ChatPointsTTV command aliases are intentionally absent.

## Common Pitfalls

- `backend.service-token` in `config.yml` must be set in the runtime copy, never committed.
- `delivery.allowed-command-roots` must stay narrow.
- Keep PlaceholderAPI optional and null-safe.

## Session End Protocol

เมื่อจบ session หรือ feature สำเร็จ ให้อัปเดตไฟล์เหล่านี้ที่เสมอ:
- [ ] ../docs/MEMORY.md
- [ ] ../docs/CHANGELOG.md
- [ ] ../docs/DECISIONS.md
- [ ] ../docs/MIGRATING.md
- [ ] CLAUDE.md
- [ ] build → verify compile

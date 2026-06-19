# Migrating To UniStreamer

## From ChatPointsTTV 3.0 To UniStreamer 0.1.0

This is a breaking refactor.

- Replace `/cpttv`, `/twitch`, and `/tiktok` usage with `/unistreamer`.
- Creators must relink Twitch accounts with `/unistreamer link twitch`.
- Legacy `plugins/ChatPointsTTV/accounts` is not imported because it stores platform tokens without Minecraft UUID ownership.
- Legacy Twitch/TikTok event action config is not part of the Twitch MVP.
- Secrets must move to environment variables or untracked local runtime files.

## Rollback

- Keep the old ChatPointsTTV JAR and data folder backup until UniStreamer has passed staging smoke tests.
- Do not delete old `accounts` files until all creators have relinked and production rewards have been verified.

# REA handoff for Agent C — auth, account and status presentation

Tanggal: 2026-12-15 UTC. Findings are research only; C owns app/UI. No UI implementation or C-owned file changed.

## Authentication flow/state

- TDLib examples and projects expose phone → code → optional password / email → ready, and QR/other-device flows. Telegrive exposes typed auth/connection streams; TeleDrive has an explicit auth-state model; Telegram-Drive has phone-code + QR path. Sources: `telegrive@ff6e448425e2beddd60833458963ae0be01b7d6c:lib/infrastructure/telegram/telegram_client.dart:38-52,438-455`; `TeleDrive@a1717e1d6cdcdb01f2201c44bd64397fbffc10c:shared/src/commonMain/kotlin/com/drdisagree/teledrive/core/telegram/TelegramAuthState.kt:3-40`; `Telegram-Drive@e73f676f09a9e8ad6c406050ecdedb6377057d5:app/src-tauri/src/commands/auth.rs:1001-1055,1537-1603`; official TDLib `tdlib@ba53e6aefe05047ca11c476bfad519c5d580e7d5:example/java/org/drinkless/tdlib/example/Example.java:90-168`.
- These are upstream patterns, not proof that all code delivery or auth errors behave identically on Android. Telegram-Drive issue #253 is a delayed-code user report, not agent reproduction: https://github.com/caamer20/Telegram-Drive/issues/253.
- UI status should separate `auth required`, `waiting code`, `waiting 2FA`, `ready`, `disconnected/waiting network`, `closed`, and failure; do not present a raw TDLib/MTProto payload or credentials. `TeleDrive` uses `StateFlow` auth/connection states (`TeleDrive@a1717e1d6cdcdb01f2201c44bd64397fbffc10c:shared/src/commonMain/kotlin/com/drdisagree/teledrive/core/telegram/TelegramClient.kt:8-17`); Telegrive uses replaying auth and connection streams (`telegrive@ff6e448425e2beddd60833458963ae0be01b7d6c:lib/infrastructure/telegram/telegram_client.dart:90-132`).

## Account/session and bot health UI

- TeleDrive issue #137 requests multi-account switching; current reviewed client surface is an injected single `TelegramClient`, so do not promise multiple accounts until A verifies its manager design: https://github.com/Mahmud0808/TeleDrive/issues/137.
- Teldrive’s bot lifecycle separates pending/provisioning, enabled, 30s backoff and disabled revoked token. It is a server product; use only the state distinctions, not its server behavior or broad admin policy. `teldrive@2e8a57a98a1f87dc9b8501a306a8410b45c3b365:internal/botgateway/runner.go:129-153`; `teldrive@2e8a57a98a1f87dc9b8501a306a8410b45c3b365:db/queries/channels.sql:249-276`.
- `PoolHealth` / `BotStatus` should make disabled reason and cooldown time observable without token/session exposure. Upstream PR #616 says maintainer added reason/disable/backoff logic; PR author statement only: https://github.com/tgdrive/teldrive/pull/616.
- TG-Drive stores a per-account flood deadline and emits a cooldown event; treat countdown as an app-local wait estimate, not Telegram quota. `Telegram-Drive@e73f676f09a9e8ad6c406050ecdedb6377057d5:app/src-tauri/src/commands/flood.rs:116-162`.

## Local security and limitations

- Telegrive stores TDLib database encryption key in secure storage and uses distinct app/worker ownership. The UI should never display the key, token, api_hash or auth code; a locked/unavailable secure store is not equivalent to “no saved session.” `telegrive@ff6e448425e2beddd60833458963ae0be01b7d6c:lib/infrastructure/telegram/secure_store.dart:37-105`; `telegrive@ff6e448425e2beddd60833458963ae0be01b7d6c:lib/infrastructure/telegram/td_ownership.dart:7-17,43-89`.
- CloudGallery’s encrypted preferences and Bot API are reference-only; TG Cloud must follow its own Keystore/security spec and must not adopt Bot API transfer.
- All connection/flood status examples are code policy; no runtime, device, or Telegram auth experiment ran during this REA. Any accessibility wording/Compose API belongs to C; this note makes no UI recommendation beyond state semantics.
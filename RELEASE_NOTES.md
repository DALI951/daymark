## Social Media Detox Screen Time Fix
- **Accurate Per-Activity Usage Tracking**: Fixed a bug where delayed `ACTIVITY_STOPPED` events from previous screens inside Instagram or TikTok stopped tracking the active session, and merged overlapping activity intervals so time is never double-counted.
- **No More Phantom / Yesterday Data**: Removed the rolling `INTERVAL_DAILY` fallback that could pull yesterday's screen time into today when today's usage was `0m`, and closed open sessions on screen-off (`SCREEN_NON_INTERACTIVE`), lock screen (`KEYGUARD_SHOWN`), device shutdown, or app switch.
- **Exact Midnight & Epoch-Day Alignment**: Added a 12-hour pre-midnight lookback clamped strictly to `[00:00, endOfWindow]` and aligned all live and background sync reads to the server's exact `epochDay`.

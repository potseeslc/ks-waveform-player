# KS Stream Player 0.2.0-beta.11

Private release candidate for testing. The minimum version is Kiosk Satellite 2026.12.28 because earlier builds ignore scrolling on clipped groups. [Native scrolling](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/dashboard-cards.md#touch) and [native waveform access](https://github.com/jxlarrea/kiosk-satellite/issues/2038#issuecomment-7893441258) both need a hardware check.

## Install on one test screen

1. Confirm the published Kiosk version and Music Assistant 2.10 or newer. Save the current plugin ZIP and a private dashboard/settings backup. Keep credentials out of screenshots and bug reports.
2. Use a successful Card checks artifact for the intended commit. Verify the inner ZIP with `shasum -a 256 -c ks-stream-player-0.2.0-beta.11.zip.sha256`. Install only the player ZIP in Plugin Manager. Review the new Music Assistant permission.
3. Choose Kiosk Satellite under Connection, confirm Kiosk’s Music Assistant login and speaker, then start music. Existing dashboards can stay in place. On a new installation use Start from template → Plugins → Stream Player.
4. Confirm the status says Kiosk Music Assistant. Do not remove old credentials until the upgrade and rollback paths have been checked.

## Hardware checks before publication

- Check the small layout at 480 × 320 and 320 × 480 logical pixels in full bleed. Simulated layout checks do not establish physical touch accuracy.
- Test compact, landscape and portrait templates on clean installs. Rotate and check artwork, readable labels and controls. Check ordinary and remastered tracks, a missing cover, rapid skips and a radio stream.
- Swipe a long queue. Stop a fling with a tap and confirm the music keeps playing. Tap a stationary row beyond the fourth item and confirm the exact track plays. Try a short queue, an unavailable entry, a queue transfer and a refresh while scrolled.
- Check timed lyrics, plain lyrics and unavailable lyrics. Check seeking and stable waveform edges through a minute change. Verify the screensaver returns after pausing.
- Check missing login, permission denial and reconnect. Confirm no fallback to saved direct credentials in explicit Kiosk mode.
- Verify Automatic blocks previously saved HTTP access. Verify explicit Direct requires HTTP consent. Check rollback before clearing any saved credentials.
- In Kiosk Satellite mode test Clear saved direct login with disposable credentials. Restart, verify the direct fields and HTTP consent are empty and confirm Kiosk still plays music. Check for settings restored by sync.
- Repeat on the second screen only after the first passes. Record app/server versions and test outcomes.

## Rollback

Select the previous connection mode to troubleshoot authentication. For display regressions, reinstall the saved beta.9 ZIP and restore the dashboard backup if needed. To leave the beta, disable Stream Player and restore stock Now Playing preferences.

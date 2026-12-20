# KS Waveform Player 0.2.0-beta.16

Beta.16 renames the player and optional bridge to KS Waveform Player and packages both under MIT. Playback and settings are unchanged from beta.15.

The minimum version is Kiosk Satellite 2026.12.28 because earlier builds ignore scrolling on clipped groups. [Native scrolling](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/dashboard-cards.md#touch) and [native waveform access](https://github.com/jxlarrea/kiosk-satellite/issues/2038#issuecomment-7893441258) both need a hardware check.

## Install on one test screen

1. Confirm the published Kiosk version and Music Assistant 2.10 or newer. Save the current plugin ZIP and a private dashboard/settings backup. Keep credentials out of screenshots and bug reports.
2. Use a successful Card checks artifact for the intended commit. Verify the inner ZIP with `shasum -a 256 -c ks-stream-player-0.2.0-beta.16.zip.sha256`. Install only the player ZIP in Plugin Manager. Review the new Music Assistant permission.
3. Choose Kiosk Satellite under Connection, confirm Kiosk’s Music Assistant login and speaker, then start music. Existing dashboards can stay in place. On a new installation use Start from template → Plugins → KS Waveform Player.
4. Confirm the status says Kiosk Music Assistant. Do not remove old credentials until the upgrade and rollback paths have been checked.

## Floating shortcut in beta.15

Test with the stock player still available. Confirm the plugin shortcut defaults to off. Enable it and verify the cover appears on the dashboard during music. Drag to each edge, restart and rotate. Check the ring after a seek and the image on the next song. Try a live stream without a duration. Check that dragging leaves playback alone and nearby controls still work. Tap it and check the same track continues. Try dismissing twice, pausing, changing profiles and turning the option off. Check the shortcut stays out of the way of the queue, voice UI and camera view.

## First use in beta.13

Start music and wait for the full-screen player. The cover should show a six-second tip once per device. Open the queue or lyrics and make sure the tip stays off the controls. Double-tap the cover to return to the dashboard. Playback should continue. Check the next idle cycle and restart the plugin. The tip should stay gone. An ordinary dashboard card should never show it.

## Regression checks from beta.12

- Point the card at a different room playing a different song. Seek, shuffle and repeat should disappear. Switch back to the right room and verify they return.
- Switch profiles while the queue is loading, then again while lyrics are visible. Both panels should close. A profile without media access should see no player.
- Change connections during a waveform lookup. The old request should stop before asking for waveform data if the switch happened during queue lookup.
- Simulate failed screensaver start and cleanup in the SDK test. On the device, dismiss the player while music continues. A track change should leave it dismissed.
- Open Up next and Lyrics on a live radio station. Each should explain why it’s unavailable.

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

Select the previous connection mode to troubleshoot authentication. For display regressions, reinstall the saved previous ZIP and restore the dashboard backup if needed. To leave the beta, disable KS Waveform Player and restore stock Now Playing preferences.

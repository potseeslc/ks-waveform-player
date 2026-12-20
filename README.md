# KS Stream Player

A native Kiosk Satellite dashboard card for tablets and Echo Show displays running Kiosk Satellite. The card pairs square cover art with an album-colored background, artist, title, album, elapsed and remaining time, transport, mute, and optional shuffle and repeat controls. Tap the cover to open Kiosk's Now Playing view.

## Try the private alpha

1. Use Kiosk Satellite 2026.12.8 or newer on Android 7 or newer. Select a player in **Settings → Media Player → Player**.
2. Download the **ks-stream-player** artifact from a successful [Card checks build](https://github.com/potseeslc/ks-stream-player/actions/workflows/check.yml). Extract the outer artifact. The inner versioned ZIP is the plugin. Check it with the included SHA-256 file.
3. Use [Plugin Manager](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/installing-plugins.md) to install and enable the plugin. It requests dashboard.card and host.read to render the card and sample current artwork.
4. In a native dashboard choose **Add card → Controls → Stream Player**. Try 12 columns and 6 rows first. Use **Compact layout** on a small landscape display. For a dedicated tablet view, set margins to zero and enable Full bleed on a full-width card. The color setting applies when artwork is unavailable.

## Music Assistant waveform

Kiosk controls playback. Its [plugin command list](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/music-assistant.md#run-commands) omits audio_analysis/wave_form. For the recommended connection, install the Home Assistant waveform bridge below and select the same Music Assistant entity in **Home Assistant waveform player**. This takes precedence over direct access. The plugin uses the ha capability for a single response-only action. No Music Assistant token is required on the tablet.

For optional direct access only, leave the waveform entity blank and configure the following:

- **Music Assistant HTTPS base URL** such as `https://music.example.org`. Use the server root with a trusted certificate, without /api. Redirects are refused. HTTP requires the private IPv4 opt-in and sends the token unencrypted. Use the least privileged account available. Guest users cannot create lasting tokens.
- **Music Assistant read token** in the masked secret field. Use a dedicated account or token with queue read access to the target player and permission to read audio analysis. The plugin sends this credential to the configured server. Clear the token before switching servers. Never commit it.
- **Music Assistant player ID** for the speaker the card follows. Leave blank only for local Sendspin auto-detection. A companion tablet may need its speaker's explicit ID.

The plugin reads player_queues/get_active_queue, checks the current track against Kiosk and passes the stream's provider and item ID to [Music Assistant's waveform command](https://github.com/music-assistant/frontend/blob/main/src/composables/useActiveTrackWaveform.ts). It combines adjacent RMS bins into a mirrored envelope. Missing analysis, mismatched metadata, unsupported sources and unavailable connections leave a simple progress line. The played section of the waveform follows the cover palette. The waveform is display-only.

## Development

Use Python 3, JDK 21 and Android SDK with platform and build tools. Check out [the SDK](https://github.com/jxlarrea/kiosk-satellite-plugins/tree/1e72929e13a0d6ba0d0d63f4109077f374ed6939) alongside the project. Run `python3 build.py ../kiosk-satellite-plugins`. See .github/workflows/check.yml for the exact test and build steps.

Hardware checks still needed on both screen sizes include long titles, pause, rapid album changes, live radio, a track with known analysis, and the correct speaker on a companion tablet. No stock screensaver or player is replaced.

### Automatic playback screen
Place the full-bleed card on a dedicated native dashboard and select that view under Native Dashboard screensaver. Enable double tap to dismiss for interactive controls, then restore your usual idle mode. Turn off stock Now Playing on play and in place of the screensaver. Enable **Show native dashboard screensaver during music** in the plugin. This uses screensaver.mode for a temporary override and host.control to start the screensaver when playback begins. Double-tap to leave until idle. After 15 seconds of paused or stopped playback, the previous screensaver takes over. Stopping the plugin releases the override.

### Home Assistant waveform bridge
Copy `custom_components/ks_stream_player` into Home Assistant's `config/custom_components/`, restart Core, and add **KS Stream Player** in Devices & services. The existing Music Assistant integration must be configured. No additional credentials are needed.

The response-only action `ks_stream_player.get_waveform` accepts a Music Assistant media player entity ID in `entity_id`. It checks entity read permission, uses the player's active queue (including a group queue), and returns the current track's title, first artist, duration and normalized RMS bins. Missing analysis returns empty bins. It depends on Home Assistant's Music Assistant runtime client and exposes no generic command proxy. Remove the config entry to unregister the action.

### Echo Show 5
Use **Compact layout** together with **Full bleed** for a short landscape screen. This combination keeps the cover square, reduces the space between rows and leaves touch targets at least 48 logical pixels wide. Start with a single 12-column card, zero margins and 8 rows for a 788 × 394 logical display. Select the Show's Music Assistant entity for both waveform and shuffle/repeat. Keep the kiosk's local Sendspin speaker selected for playback. Use the automatic playback screen settings above to keep the normal clock when idle.

Choose **Stream Player Full Bleed** as the dedicated dashboard’s skin to remove the outer corner mask. Leave the global skin unchanged.

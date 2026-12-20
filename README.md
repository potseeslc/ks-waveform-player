# KS Stream Player

A full-screen music player for Kiosk Satellite. The cover sets the background color and the brighter, played portion of the waveform. Tap anywhere on the waveform to jump to that point, or drag the white marker and release to seek. The same gesture works on the plain timeline before analysis finishes. Seeking requires a known track length and a configured Home Assistant player that supports seeking. Tap the cover to open Kiosk’s standard Now Playing controls.

**Private alpha · 0.2.0-alpha.13** · [Builds and downloads](https://github.com/potseeslc/ks-stream-player/actions/workflows/check.yml)

### Echo Show 5 · compact layout

![Echo Show playing Don’t Follow with an orange waveform and square screen corners](docs/images/echo-show-5.jpg)

### Android tablet · standard layout

![Tablet playing Loss Aversion with a pink waveform matched to the album cover](docs/images/tablet.jpg)

## Install the player

1. Use Kiosk Satellite 2026.12.8 or newer on Android 7 or newer. Both examples above ran on Kiosk Satellite 2026.12.27.
2. Download the **ks-stream-player** artifact from a successful [Card checks run](https://github.com/potseeslc/ks-stream-player/actions/workflows/check.yml). Extract the outer archive. Verify the versioned ZIP against the included SHA-256 file.
3. Install and enable the inner ZIP in [Plugin Manager](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/installing-plugins.md). Select the speaker under **Settings → Media Player → Player**. For a Show playing through its own speaker, keep local Sendspin selected. For a companion tablet, select the speaker it follows.
4. Create a dedicated native dashboard with one column, zero margins and the **Stream Player Full Bleed** skin. Apply the skin only to this dashboard. It removes the outer rounded mask that can leave white corners.
5. Choose **Add card → Controls → Stream Player**. Enable **Full bleed** and start with the matching layout below.

| Tested display | Card columns × rows | Compact layout |
| --- | --- | --- |
| Echo Show 5, 2nd generation, 960 × 480 | 12 × 8 | On |
| Android tablet, 1280 × 800 | 12 × 12 | Off |

Kiosk’s display scaling affects row height. If you see a strip underneath the player, increase the row count by one. Leave **Full bleed** off for an ordinary card embedded alongside other controls.

## Connect the waveform through Home Assistant
Copy `custom_components/ks_stream_player` into Home Assistant's `config/custom_components/`, restart Core, and add **KS Stream Player** in Devices & services. The existing Music Assistant integration must be configured. No additional credentials are needed.

The response-only action `ks_stream_player.get_waveform` accepts a Music Assistant media player entity ID in `entity_id`. It checks entity read permission, uses the player's active queue (including a group queue), and returns the current track's title, first artist, duration and normalized RMS bins. Missing analysis returns empty bins. It depends on Home Assistant's Music Assistant runtime client and exposes no generic command proxy. Remove the config entry to unregister the action.

In the plugin settings, set **Home Assistant waveform player** to the Music Assistant entity for the speaker you selected. In the card settings, use that entity for **Seek, shuffle and repeat source**. The plugin uses Kiosk’s existing Home Assistant connection. Leave the direct server and token fields empty.

The waveform comes from Music Assistant’s track analysis. A plain progress line appears while analysis is missing or the track details disagree. For tracks with a known duration the player retries after 4 seconds, then every 10 seconds for five minutes and every 30 seconds thereafter while playback continues. It stops checking once a matching waveform arrives. To troubleshoot, run the following in Home Assistant’s **Developer tools → Actions**, replacing the example entity with your own.

```yaml
action: ks_stream_player.get_waveform
data:
  entity_id: media_player.example_speaker
```

For an analyzed track, look for a matching title and a nonempty `bins` array. The bridge relies on the Music Assistant integration’s runtime client, so retest this action after upgrades.

## Show the player automatically

1. Under **Native Dashboard** screensaver settings, select the player dashboard and enable **Double tap to dismiss**. This keeps single taps available for playback controls.
2. Restore your preferred idle screensaver, such as Clock or Immich.
3. Turn off both stock Now Playing options that open it when playback starts and in place of the screensaver.
4. Enable **Show native dashboard screensaver during music** in the plugin.

Playback opens the card. Double-tap to leave until the next idle timeout. After 15 seconds of paused or stopped playback, the override clears and the usual screensaver applies. Disabling the plugin also releases its override. To switch back to the stock player, re-enable the two stock options.

## Permissions and alternative connection

The card and skin use `dashboard.card` and `dashboard.skin`. The plugin uses `host.read` for playback and artwork, `ha` for the waveform action, and `screensaver.mode` and `host.control` for automatic display. Kiosk’s [Music Assistant plugin API](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/music-assistant.md#run-commands) does not currently list `audio_analysis/wave_form`.

For optional direct access only, leave the waveform entity blank and configure the following:

- **Music Assistant base URL** such as `https://music.example.org`. Use the server root with a trusted certificate, without /api. Redirects are refused. HTTP requires the private IPv4 opt-in and sends the token unencrypted. Use the least privileged account available. Guest users cannot create lasting tokens.
- **Music Assistant read token** in the masked secret field. Use a dedicated account or token with queue read access to the target player and permission to read audio analysis. The plugin sends this credential to the configured server. Clear the token before switching servers. Never commit it.
- **Music Assistant player ID** for the speaker the card follows. Leave blank only for local Sendspin auto-detection. A companion tablet may need its speaker's explicit ID.

In direct mode the plugin reads `player_queues/get_active_queue`, checks the current track against Kiosk and passes the stream's provider and item ID to [Music Assistant's waveform command](https://github.com/music-assistant/frontend/blob/main/src/composables/useActiveTrackWaveform.ts). It combines adjacent RMS bins into a mirrored envelope. Missing analysis, mismatched metadata, unsupported sources and unavailable connections leave a simple progress line. The played section of the waveform follows the cover palette. The waveform is display-only.

## Development

Use Python 3, JDK 21 and Android SDK with platform and build tools. Check out [the SDK](https://github.com/jxlarrea/kiosk-satellite-plugins/tree/1e72929e13a0d6ba0d0d63f4109077f374ed6939) alongside the project. Run `python3 build.py ../kiosk-satellite-plugins`. See .github/workflows/check.yml for the exact test and build steps.

Remaining hardware checks include long titles, rapid album changes, live radio and grouped playback.

# KS Stream Player

A full-screen music player for Kiosk Satellite. The cover sets the background color and the brighter, played portion of the waveform. Tap anywhere on the waveform to jump to that point, or drag the white marker and release to seek. The same gesture works on the plain timeline before analysis finishes. Seeking requires a known track length and a configured Home Assistant player that supports seeking. Tap the playlist or text bubble icon to replace the cover with Up next or Lyrics while the controls stay in place. Tap the same icon again or close the panel to restore the artwork.

**Private beta · 0.2.0-beta.11 development build** · [Builds and downloads](https://github.com/potseeslc/ks-stream-player/actions/workflows/check.yml)

### Echo Show 5 · compact layout

![Echo Show playing Don’t Follow with an orange waveform and square screen corners](docs/images/echo-show-5.jpg)

### Android tablet · standard layout

![Tablet playing Loss Aversion with a pink waveform matched to the album cover](docs/images/tablet.jpg)

## Installation

Beta.11 targets Kiosk Satellite 2026.12.28 or newer for native queue scrolling. Stay on beta.9 on older kiosks. The screenshots above are from the previous player. See the [upgrade and rollback checklist](docs/BETA.md).

### Community Plugins

This private build is available through Card checks. Manual ZIP installs require manual updates. Store review is pending submission. Install only the player ZIP on Kiosk Satellite. The optional bridge ZIP is for Home Assistant.

### Start from a template

For the beta.11 development build, use the **Card checks** artifact below.

1. Connect Music Assistant under **Settings → Media Player → Music Assistant**. Enable Stream Player. Keep your Kiosk speaker if it already plays the right music. Otherwise choose it under **Settings → Media Player → Player**.
2. Choose **Start from template → Plugins → Stream Player** in the native dashboard editor. Pick small display, landscape tablet or portrait tablet.
3. Apply the skin and start music. Leave the card speaker blank to follow Kiosk automatically.

Kiosk supplies Now Playing, transport controls and mute. Its [player API](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/ks-api.md#now-playing) reports a display name. Stream Player looks for exactly one available Music Assistant entity in Home Assistant with that name. Unavailable and unknown entries are ignored. Seeking, shuffle, repeat and fallback artwork become available when the track title matches and the speaker supports the feature.

If the names differ or overlap, set **Speaker override** on the card to the corresponding Home Assistant player. This pins those controls to that entity, so clear it before changing rooms. Existing dashboards keep their saved selections. The automatic lookup needs Kiosk’s Home Assistant connection and permission to render templates. It does not change your speakers or groups.

Playback controls and the normal timeline work without a Music Assistant token. Kiosk can supply the Music Assistant connection for waveforms, lyrics and Up next. No separate plugin token or Home Assistant helper is required in that mode. The plugin reads logical display dimensions from Kiosk every ten seconds and adjusts the full-bleed card. Kiosk controls the dashboard grid independently. If its row count needs adjustment after rotation, use the manual instructions below. Compact layout caps text and control sizes for small screens.

### Manual

1. Use Kiosk Satellite 2026.12.28 or newer on Android 7 or newer. Both examples above ran on Kiosk Satellite 2026.12.27.
2. Download the **ks-stream-player** artifact from a successful [Card checks run](https://github.com/potseeslc/ks-stream-player/actions/workflows/check.yml). Extract the outer archive. Verify the versioned ZIP against the included SHA-256 file.
3. Install and enable the inner ZIP in [Plugin Manager](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/installing-plugins.md). Select the speaker under **Settings → Media Player → Player**. For a Show playing through its own speaker, keep local Sendspin selected. For a companion tablet, select the speaker it follows.
4. Create a dedicated native dashboard with one column, zero margins and the **Stream Player Full Bleed** skin. Apply the skin only to this dashboard. It removes the outer rounded mask that can leave white corners.
5. Choose **Add card → Controls → Stream Player** and leave **Speaker override** blank for automatic matching. Enable **Full bleed** and start with the matching layout below.

| Tested display | Card columns × rows | Compact layout |
| --- | --- | --- |
| Echo Show 5, 2nd generation, 960 × 480 | 12 × 8 | On |
| Android tablet, 1280 × 800 | 12 × 12 | Off |

Kiosk’s display scaling affects row height. If you see a strip underneath the player, increase the row count by one. Leave **Full bleed** off for an ordinary card embedded alongside other controls.

## Real waveforms

Open **Remote Admin → Plugins → KS Stream Player → Waveforms** or use the on-device plugin settings. To keep a plain seek bar, turn off **Enable waveforms**. This stops new waveform requests and keeps saved credentials.

### Kiosk Satellite (recommended)

On a new install, **Automatic** uses Kiosk’s Music Assistant login. Use Music Assistant 2.10+ for waveform data. If no waveform is available, the card keeps the plain timeline. Kiosk handles authentication and server traffic. The native command API returns results without passing Kiosk’s token to this plugin. Kiosk manages its own transport. Check the host connection separately before assuming it uses encryption. The account must be able to read the library and the selected player. It needs playback permission to jump to a track. If several speakers have the same name, enter the exact Music Assistant **Player ID** in the plugin settings.

**Up next** shows up to 100 upcoming tracks. Swipe vertically to browse, tap a track to play it or tap the close button to restore the cover. The list refreshes every 15 seconds while open. **Lyrics** follows timed lyrics during playback. Plain lyrics retain page arrows. Queue and lyrics also work with waveforms disabled. The optional bridge alone provides neither panel.

**Upgrading** from direct access or the bridge? Choose **Kiosk Satellite** explicitly to ignore saved plugin credentials. Verify playback before removing any old token. Automatic honors a saved bridge speaker first, then a complete direct configuration. Automatic blocks HTTP even with a saved opt-in. To continue using HTTP, explicitly choose Direct Music Assistant and enable the local HTTP setting. Previously saved explicit Direct settings still apply. Partial legacy credentials use the bridge. If your bridge followed the default speaker without an override, select **Home Assistant bridge** to keep using it.

Once native playback, queue, lyrics and waveforms work, use **Clear saved direct login** in Kiosk Satellite mode on each device. This one-time switch clears the plugin URL, token and HTTP consent. It preserves the player selection and Kiosk account. It does not revoke server tokens or erase backups.

### Direct Music Assistant

1. Choose **Direct Music Assistant** under **Connection**. This works without the Home Assistant waveform bridge.
2. Enter the **Music Assistant URL** first. A bare address like `music.example.org:8095` uses HTTPS. Use a trusted certificate. The plugin refuses redirects and never falls back to HTTP after a failed HTTPS request.
3. Enter a **Music Assistant access token** in the masked field. Use a limited account with player, queue and waveform read access. Prefer on-device entry if Remote Admin uses HTTP. If you choose local HTTP, enter an explicit address such as `http://192.168.1.5:8095` and enable **Allow unencrypted HTTP on the local network**. Anyone able to read that traffic can reuse the token. The switch only permits private IPv4 addresses.
4. The plugin checks player access automatically, even when idle. Play a track and check the plugin status for **HTTPS** or **unencrypted HTTP** and **waveform loaded**. If two available players share a name or names differ, enter the **Player ID** from Music Assistant.

Clear the saved token before changing servers. A running plugin clears the old token when the URL changes. Switching modes hides fields without deleting credentials.

## Connect the waveform through Home Assistant
Extract the optional `ha-waveform-bridge.zip` on your computer. Copy `custom_components/ks_stream_player` into Home Assistant's `config/custom_components/`, restart Core, and add **KS Stream Player** in Devices & services. The existing Music Assistant integration must be configured. No additional credentials are needed.

The response-only action `ks_stream_player.get_waveform` accepts a Music Assistant media player entity ID in `entity_id`. It checks entity read permission, uses the player's active queue (including a group queue), and returns the current track's title, first artist, duration and normalized RMS bins. Missing analysis returns empty bins. It depends on Home Assistant's Music Assistant runtime client and exposes no generic command proxy. Remove the config entry to unregister the action.

Install the bridge once per Home Assistant instance. The plugin reads the [card settings](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/dashboard-cards.md#read-what-the-cards-are-set-to) on startup and after edits. Multiple cards can share a speaker. When there is no single configured card speaker, automatic waveform lookup follows Kiosk’s uniquely matched Music Assistant speaker. After adding the bridge, restart the plugin to clear its ten-minute missing-service cooldown.

Choose **Home Assistant bridge** to use this connection even when direct credentials are saved. Clear **Bridge speaker** to follow the card automatically.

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

The card, skin and dashboard presets use `dashboard.card`, `dashboard.skin` and `dashboard.template`. The plugin reads display dimensions locally. Playback commands go to Kiosk or the configured Home Assistant player. The card requests matching cover images through Home Assistant. The plugin uses `host.read` for playback and artwork, `ha` for the waveform action, and `screensaver.mode` and `host.control` for automatic display. The [Music Assistant permission](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/music-assistant.md#run-commands) lets the plugin use Kiosk’s login. Native and direct connections use `players/all`, `player_queues/get_active_queue`, `player_queues/items`, `metadata/get_track_lyrics`, `audio_analysis/wave_form` and, only after selection, `player_queues/play_index`. The plugin sends queue and track identifiers and track metadata to the configured Music Assistant server. It has no analytics service.

In both modes the plugin reads `player_queues/get_active_queue`, checks the current track against Kiosk and passes the stream's provider and item ID to [Music Assistant's waveform command](https://github.com/music-assistant/frontend/blob/main/src/composables/useActiveTrackWaveform.ts). It combines adjacent RMS bins into a mirrored envelope. Missing analysis, mismatched metadata, unsupported sources and unavailable connections leave a simple progress line. The played section of the waveform follows the cover palette. Tap or drag to seek on supported players.

## Development

Edit `src/layout.json` and run `python3 layout.py` to update both orientations. See [Community release checks](docs/RELEASE.md). Use Python 3, JDK 21 and Android SDK with platform and build tools. Check out [the SDK](https://github.com/jxlarrea/kiosk-satellite-plugins/tree/d084a5a013e8b636f05da0dec7ee5a90fa87952e) alongside the project. Run `python3 build.py ../kiosk-satellite-plugins`. See .github/workflows/check.yml for the exact test and build steps.

Remaining hardware checks include long titles, rapid album changes, live radio and grouped playback.

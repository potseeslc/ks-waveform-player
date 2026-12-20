# KS Stream Player

I built this so I could see what was playing and pick the next song without getting my phone out. Stream Player puts the album cover, waveform and playback controls on a Kiosk Satellite dashboard. Open the queue or lyrics and they take the cover’s place. The controls stay put.

![Landscape tablet showing the cover and a pink waveform for Loss Aversion](docs/images/tablet.jpg)

**Private beta · 0.2.0-beta.15**

This build needs [Kiosk Satellite 2026.12.28](https://github.com/jxlarrea/kiosk-satellite/releases/tag/2026.12.28) or later on Android 7 or newer. If you’re running an older version of Kiosk, stay on beta.9. Both photos show the previous build. Queue scrolling and waveform access through Kiosk still need testing on hardware.

## Installation

### Manual

1. Download the **ks-stream-player** artifact from a successful [Card checks run](https://github.com/potseeslc/ks-stream-player/actions/workflows/check.yml) for beta.15. Unzip the download once. [Check the ZIP’s checksum](docs/BETA.md#install-on-one-test-screen) before installing.
2. In Kiosk Satellite, open **Settings → Plugin Manager** and turn on **Enable Plugins**. Install `ks-stream-player-0.2.0-beta.15.zip`, review the permissions and enable the plugin. Leave `ha-waveform-bridge.zip` alone for this setup.
3. Connect Music Assistant under **Settings → Media Player → Music Assistant**. Under **Player**, pick the speaker this screen should follow. On an Echo Show playing through its own speaker, keep local Sendspin selected.
4. In the native dashboard editor, choose **Start from template → Plugins → Stream Player**. Pick **Small display**, **Landscape tablet** or **Portrait tablet**. Apply the included skin and leave **Speaker override** blank.
5. Play a song on that speaker. Check that the title matches, then open **Up next**. If you’re upgrading from a direct connection, [check your saved settings](docs/SETUP.md#choose-a-connection) before removing a token.

If you use the player as a screensaver, turn on **Double tap to dismiss** under **Native Dashboard** in Kiosk’s screensaver settings. This leaves single taps free for the controls.

Manual installs need manual updates. You can also [add the card to an existing dashboard](docs/SETUP.md#fit-the-card-to-an-existing-dashboard) or [show it only while music plays](docs/SETUP.md#show-the-player-automatically).

### Community Plugins

The plugin is still private. The button below will work once a public release is available. For now, use the ZIP above.

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=potseeslc/ks-stream-player)

## Using the player

![Small display layout on an Echo Show 5 playing Don’t Follow](docs/images/echo-show-5.jpg)

**Back to the dashboard.** Double-tap the cover. The music keeps playing. To bring it back while music plays, swipe right to **Quick Controls** and tap **Screensaver** (the moon icon). For one-tap access, [set up the floating cover](docs/SETUP.md#floating-shortcut). If one tap closes the player, turn on **Double tap to dismiss** under **Native Dashboard** in Kiosk’s screensaver settings.

**Seek.** Tap the waveform or drag the marker and release. The brighter section shows how much you’ve heard. You can do the same on the plain line if the track has a duration and the player supports seeking.

**Up next.** Swipe through up to 100 upcoming tracks. Tapping a song plays it immediately. The list refreshes every 15 seconds while it’s open.

**Lyrics.** Timed lyrics follow the song. Use the arrows for plain text. Tap the panel icon again or close the panel to bring back the cover.

## If something looks wrong

| What you see | What to check |
| --- | --- |
| A line instead of a waveform | Check **Enable waveforms** and Music Assistant 2.10 or later. The shape comes from Music Assistant’s audio analysis. If the track hasn’t been analyzed or the metadata doesn’t match, the player keeps the line and checks again during playback. |
| The right song, but no seek, shuffle or repeat | Check that Home Assistant has one available Music Assistant player with the same name as Kiosk’s speaker. If there’s a tie, set **Speaker override** to the correct `media_player` entity. Even with an override, the card checks the title, artist when available and player capabilities. If two rooms are playing the same song, double-check the override before switching rooms. |
| Empty queue or lyrics | Check **Connection** and the selected Music Assistant player. The optional Home Assistant bridge only supplies waveforms. Turning off waveforms still leaves both panels available with a Kiosk or direct connection. |
| White corners or a gap below the card | Apply **Stream Player Full Bleed** to the player dashboard and check the [grid sizes](docs/SETUP.md#fit-the-card-to-an-existing-dashboard). |

## Connections and permissions

Switching Kiosk profiles closes the queue and lyrics. The card stays hidden if the new profile lacks media access. A direct login belongs to the device. Use **Kiosk Satellite** for individual Music Assistant accounts on a shared screen.

On a fresh install, **Automatic** uses Kiosk’s Music Assistant login. Kiosk handles the token. The plugin requests player and queue information, track metadata, lyrics and waveform data from your Music Assistant server. Tapping a queue row sends a command to play that item.

Kiosk supplies playback status, artwork, transport controls and mute. The card uses Home Assistant to match speakers, fetch missing artwork and send supported controls. Automatic speaker matching needs permission to render templates. The plugin reads the display size locally to fit the card. The optional screensaver setting lets it switch dashboards during playback. The overlay permission lets the optional shortcut draw a movable album cover over the dashboard. There’s no analytics service.

If you use **Direct Music Assistant**, the plugin stores a separate token. Use HTTPS. Local HTTP sends that token in clear text. The [connection guide](docs/SETUP.md#choose-a-connection) covers saved logins, HTTP consent and the optional bridge.

## Testing and development

[Beta test and rollback guide](docs/BETA.md) · [Build and release instructions](docs/RELEASE.md#development) · [License](LICENSE)

If you report a problem, include the Kiosk and plugin versions, screen size, connection mode and what happened when you tapped the control. Please leave out tokens, server addresses and private dashboard backups.

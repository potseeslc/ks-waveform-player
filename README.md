# <img src="assets/icon.png" width="52" height="52" align="middle" alt=""> KS Waveform Player

**A now-playing screen for Kiosk Satellite that lets you see the song and jump straight to the good part.**

![Alice in Chains playing Don’t Follow on an Echo Show 5. The orange waveform swells near the end.](docs/images/echo-show-5.jpg)

See that big swell near the end of “Don’t Follow”? That’s where the band kicks in. Tap there to hear it again, or drag back a few seconds and let it build. Your phone can stay in your pocket.

The waveform comes from **Music Assistant’s analysis of the recording**. The bright part is what you’ve heard. If the analysis is still running, you’ll see a simple progress line until the waveform arrives. You can seek on either one when the speaker supports it and the track has a known length.

## Same screen, different record

The player takes its colors from the album cover. Put on another record and the background and waveform change together. The buttons stay right where your fingers expect them.

| **John Lennon/Plastic Ono Band** · Look at Me | **Alice in Chains** · Nutshell |
| --- | --- |
| ![Cream waveform over olive green at 1 minute 19 seconds](docs/images/look-at-me.jpg) | ![Coral waveform against the red of Jar of Flies](docs/images/nutshell.jpg) |
| **Carbon Based Lifeforms** · Loss Aversion | **David Gray** · Disappearing World |
| ![Pink waveform against the deep red of Derelicts](docs/images/tablet.jpg) | ![Ice blue waveform beside the cover of Life in Slow Motion](docs/images/disappearing-world.jpg) |

## While the music plays

**Someone asks what’s next.** Open *Up next* and scroll through up to 100 upcoming tracks. Tap a song to play it now. The queue takes the cover’s place, so you can still pause or skip without closing it.

**You’re sure you know the words.** Tap the lyrics button to check. Timed lyrics follow the song when available. You can page through plain lyrics, too.

**You need the lights.** Double-tap the album cover to get back to your dashboard. The music keeps going. With the [floating shortcut](docs/SETUP.md#floating-shortcut) enabled, a tiny copy of the cover stays on screen with a progress ring around it. Drag it out of the way once and the screen remembers the spot. Tap it to bring the player back.

## What you need

**Beta · 0.2.0-beta.16** · [Beta checks and rollback](docs/BETA.md)

- An Android 7+ screen running [Kiosk Satellite 2026.12.28](https://github.com/jxlarrea/kiosk-satellite/releases/tag/2026.12.28) or later. The Echo Show pictured above runs Kiosk Satellite on Android.
- A speaker selected in Kiosk. For the waveform, use Music Assistant 2.10 or later with analyzed tracks. For speaker matching and extra controls, connect Home Assistant’s Music Assistant integration.
- A few minutes to choose a layout. You can keep the card on a dashboard or [let it take over during playback](docs/SETUP.md#show-the-player-automatically) and return to your clock or photos when the music stops.

The screenshots are from real devices across several beta builds. The current build uses a lyrics icon in place of the microphone shown in older shots. The tablet and small display have been tested with a direct Music Assistant login. Fresh installs using Kiosk’s own login and the portrait layout still need a full hardware test.

## Installation

### Manual

Upgrading from KS Stream Player? Install over the existing plugin. The plugin ID and settings are unchanged. The ZIP still uses the original name.

1. Download the **ks-stream-player** artifact from a successful [Card checks run](https://github.com/potseeslc/ks-stream-player/actions/workflows/check.yml) for beta.16. Unzip the download once. [Check the ZIP’s checksum](docs/BETA.md#install-on-one-test-screen) before installing.
2. In Kiosk Satellite, open **Settings → Plugin Manager** and turn on **Enable Plugins**. Install `ks-stream-player-0.2.0-beta.16.zip`, review the permissions and enable the plugin. Leave `ha-waveform-bridge.zip` alone for this setup.
3. Connect Music Assistant under **Settings → Media Player → Music Assistant**. Under **Player**, pick the speaker this screen should follow. On an Echo Show playing through its own speaker, keep local Sendspin selected.
4. In the native dashboard editor, choose **Start from template → Plugins → KS Waveform Player**. Pick **Small display**, **Landscape tablet** or **Portrait tablet**. Apply the included skin and leave **Speaker override** blank.
5. Play a song on that speaker. Check that the title matches, then open **Up next**. If you’re upgrading from a direct connection, [check your saved settings](docs/SETUP.md#choose-a-connection) before removing a token.

If you use the player as a screensaver, turn on **Double tap to dismiss** under **Native Dashboard** in Kiosk’s screensaver settings. This leaves single taps free for the controls.

Manual installs need manual updates. You can also [add the card to an existing dashboard](docs/SETUP.md#fit-the-card-to-an-existing-dashboard) or [show it only while music plays](docs/SETUP.md#show-the-player-automatically).

### Community Plugins

Community listing is pending a stable release. Use the manual ZIP instructions above during the beta. The button below is for the stable release.

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=potseeslc/ks-stream-player)

## Settings

Leave **Connection** on **Automatic** for a fresh install. If the speaker name is ambiguous, use **Player ID** for Music Assistant or **Speaker override** for the Home Assistant entity. The [connection guide](docs/SETUP.md#choose-a-connection) covers upgrades, the direct server URL and token, clearing a saved login, and the optional bridge speaker.

**Enable waveforms** is on by default. Turn it off for a plain seek bar. **Show native dashboard screensaver during music** and **Floating KS Waveform Player shortcut** are both optional. For a full-screen layout, choose **Full bleed**. Use **Compact layout** on shorter screens.

## If something looks wrong

| What you see | What to check |
| --- | --- |
| A line instead of a waveform | Check **Enable waveforms** and Music Assistant 2.10 or later. The shape comes from Music Assistant’s audio analysis. If the track hasn’t been analyzed or the metadata doesn’t match, the player keeps the line and checks again during playback. |
| The right song, but no seek, shuffle or repeat | Check that Home Assistant has one available Music Assistant player with the same name as Kiosk’s speaker. If there’s a tie, set **Speaker override** to the correct `media_player` entity. Even with an override, the card checks the title, artist when available and player capabilities. If two rooms are playing the same song, double-check the override before switching rooms. |
| Empty queue or lyrics | Check **Connection** and the selected Music Assistant player. The optional Home Assistant bridge only supplies waveforms. Turning off waveforms still leaves both panels available with a Kiosk or direct connection. |
| White corners or a gap below the card | Apply **KS Waveform Player Full Bleed** to the player dashboard and check the [grid sizes](docs/SETUP.md#fit-the-card-to-an-existing-dashboard). |

## Connections and permissions

Switching Kiosk profiles closes the queue and lyrics. The card stays hidden if the new profile lacks media access. A direct login belongs to the device. Choose **Kiosk Satellite** to use the login that Kiosk provides.

On a fresh install, **Automatic** uses Kiosk’s Music Assistant login. Kiosk handles the token. The plugin requests player and queue information, track metadata, lyrics and waveform data from your Music Assistant server. Tapping a queue row sends a command to play that item.

Kiosk supplies playback status, artwork, transport controls and mute. The card uses Home Assistant to match speakers, fetch missing artwork and send supported controls. Automatic speaker matching needs permission to render templates. The plugin reads the display size locally to fit the card. The optional screensaver setting lets it switch dashboards during playback. The overlay permission lets the optional shortcut draw a movable album cover over the dashboard. There’s no analytics service.

If you use **Direct Music Assistant**, the plugin stores a separate token. Use HTTPS. Local HTTP sends that token in clear text. The [connection guide](docs/SETUP.md#choose-a-connection) covers saved logins, HTTP consent and the optional bridge.

## Testing and development

[Beta test and rollback guide](docs/BETA.md) · [Build and release instructions](docs/RELEASE.md#development)

If you report a problem, include the Kiosk and plugin versions, screen size, connection mode and what happened when you tapped the control. Please leave out tokens, server addresses and private dashboard backups.

## License

KS Waveform Player and the optional Home Assistant bridge are available under the [MIT License](LICENSE). Album artwork shown in screenshots belongs to its respective owners and is excluded from this license.

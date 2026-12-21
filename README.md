# <img src="assets/icon.png" width="52" height="52" align="middle" alt=""> KS Waveform Player

**[Available in Kiosk Satellite’s Community Plugins](https://kiosksatellite.com/plugins/?q=KS%20Waveform%20Player)** · [How to install](#installation)

**The album cover gives the player its colors. The recording gives it its shape.**

KS Waveform Player brings the artwork and sound of each record together on your Kiosk Satellite display. It uses Music Assistant’s audio analysis to draw the waveform of the entire song, then lights it up as you listen.

![Alice in Chains playing Don’t Follow on an Echo Show 5. The orange waveform swells near the end.](docs/images/echo-show-5.jpg)

Look at the last minute of “Don’t Follow” by Alice in Chains. You can see the change coming while the acoustic guitar is still playing. That thin amber line opens up into a wall of sound, then falls away again at the end.

## Same screen, different record

The pale yellow light in the trees on “Look at Me” carries over into the waveform. Put on “Nutshell” and the whole screen picks up the red of *Jar of Flies*. The colors come straight from the artwork, so there’s no theme to pick or palette to adjust.

| **John Lennon/Plastic Ono Band** · Look at Me | **Alice in Chains** · Nutshell |
| --- | --- |
| ![Cream waveform over olive green at 1 minute 19 seconds](docs/images/look-at-me.jpg) | ![Coral waveform against the red of Jar of Flies](docs/images/nutshell.jpg) |
| **Carbon Based Lifeforms** · Loss Aversion | **David Gray** · Disappearing World |
| ![Pink waveform against the deep red of Derelicts](docs/images/tablet.jpg) | ![Ice blue waveform beside the cover of Life in Slow Motion](docs/images/disappearing-world.jpg) |

## While you listen

The waveform doubles as the seek bar. Tap a peak or drag your finger to a quieter passage. If Music Assistant is still analyzing the track, a plain timeline appears until the waveform is ready. Both support seeking on players that allow it when the track length is known.

Open **Up next** or **Lyrics** and the panel takes the cover’s place. The album colors, waveform and playback controls stay in view. Scroll through up to 100 upcoming songs and tap one to play it, or follow along with timed lyrics when available.

Double-tap the cover to return to your dashboard. With the [floating shortcut](docs/SETUP.md#floating-shortcut) enabled, the album stays with you as a small circle with a progress ring. Drag it wherever you like. Tap it to bring the full player back.

## What you need

**[Stable release 0.2.0](https://github.com/potseeslc/ks-waveform-player/releases/tag/v0.2.0)** · [Setup guide](docs/SETUP.md) · [Rollback](docs/BETA.md#rollback) · [Community support](#community-support)

- An Android 7+ screen running [Kiosk Satellite 2026.12.28](https://github.com/jxlarrea/kiosk-satellite/releases/tag/2026.12.28) or later. The Echo Show pictured above runs Kiosk Satellite on Android.
- A speaker selected in Kiosk. For the waveform, use Music Assistant 2.10 or later with analyzed tracks. For speaker matching and extra controls, connect Home Assistant’s Music Assistant integration.
- A few minutes to choose a layout. You can keep the card on a dashboard or [let it take over during playback](docs/SETUP.md#show-the-player-automatically) and return to your clock or photos when the music stops.

The screenshots are from real devices across several beta builds. The current build uses a lyrics icon in place of the microphone shown in older shots. The tablet and small display have been tested with a direct Music Assistant login. Fresh installs using Kiosk’s own login and the portrait layout still need a full hardware test.

## Installation

### Community Plugins (Recommended)

KS Waveform Player is listed in [Community Plugins](https://kiosksatellite.com/plugins/?q=KS%20Waveform%20Player). On your Kiosk Satellite device, tap the button below, review the permissions and choose **Trust and install**.

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=potseeslc/ks-waveform-player)

To install directly from Kiosk Satellite, follow these steps.

1. Open **Settings → Plugin Manager** and turn on **Enable Plugins**.
2. Tap **Browse plugins** and search for **KS Waveform Player**.
3. Select the player with the pink and orange waveform icon, review the permissions and tap **Trust and install**.

If the player doesn’t appear in search, use the button above or add it manually below.

### Manual

1. In **Settings → Plugin Manager**, turn on **Enable Plugins** and tap **Add plugin**.
2. Paste `https://github.com/potseeslc/ks-waveform-player` and tap **Preview**.
3. Review the permissions and tap **Trust and install**.

**Installing from a ZIP?** Download the [player ZIP](https://github.com/potseeslc/ks-waveform-player/releases/download/v0.2.0/ks-stream-player-0.2.0.zip) and verify its [SHA-256 checksum](https://github.com/potseeslc/ks-waveform-player/releases/download/v0.2.0/ks-stream-player-0.2.0.zip.sha256). Install only the player ZIP in Plugin Manager. ZIP installs need manual updates. The Home Assistant bridge is optional.

### First play

1. Connect Music Assistant under **Settings → Media Player → Music Assistant**. Under **Player**, pick the speaker this screen should follow. On an Echo Show playing through its own speaker, keep local Sendspin selected.
2. In the native dashboard editor, choose **Start from template → Plugins → KS Waveform Player**. Pick **Small display**, **Landscape tablet** or **Portrait tablet**. Apply the included skin and leave **Speaker override** blank.
3. Play a song on that speaker. Check that the title matches, then open **Up next**.

If you use the player as a screensaver, turn on **Double tap to dismiss** under **Native Dashboard** in Kiosk’s screensaver settings. This leaves single taps free for the controls.

You can also [add the card to an existing dashboard](docs/SETUP.md#fit-the-card-to-an-existing-dashboard) or [show it only while music plays](docs/SETUP.md#show-the-player-automatically).

## Settings

Leave **Connection** on **Automatic** for a fresh install. If the speaker name is ambiguous, use **Player ID** for Music Assistant or **Speaker override** for the Home Assistant entity. The [connection guide](docs/SETUP.md#choose-a-connection) explains how to connect directly, clear a saved login or use the optional bridge.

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

## Community support

[Buzz](https://buzz.xyz/) is a community chat app where you can ask questions in channels and follow replies in threads. Join us for ongoing KS Waveform Player support and general Kiosk Satellite discussion. Buzz is optional and runs separately from the player.

1. On your computer, visit [buzz.xyz](https://buzz.xyz/), choose **Get the app**, and download the installer for your system. Open the download and follow the installation prompts.
2. Launch Buzz. Choose **I’m new to Buzz** to create an account or **I’ve used Buzz before** to sign in.
3. Open the community picker, choose **Join a community**, and enter `kswave.communities.buzz.xyz`.
4. Open **#start-here** for the channel guide. Ask setup or playback questions in **#support**, chat about Kiosk Satellite in **#general**, or share your dashboard in **#showcase**.

## Bug reports and suggestions

Found a bug or have an idea for improving the player? We welcome both. Please use [GitHub Issues](https://github.com/potseeslc/ks-waveform-player/issues) for all bug reports and suggestions. If someone has already opened an issue, add your details there. Otherwise, [open a new issue](https://github.com/potseeslc/ks-waveform-player/issues/new).

- **Reporting a bug?** Tell us what you did, what you expected and what happened. Include your Kiosk Satellite and plugin versions, screen size and connection mode. Leave out tokens, server addresses and private dashboard backups.
- **Suggesting an improvement?** Describe what you’d like to do and how it would improve your listening experience.

**Pull requests are reserved for project maintainers** with the GitHub Maintain or Admin role. We automatically close other pull requests without code review. If you have a fix in mind, please describe it in the issue.

## Testing and development

[Beta test and rollback guide](docs/BETA.md) · [Build and release instructions](docs/RELEASE.md#development)

## License

KS Waveform Player and the optional Home Assistant bridge are available under the [MIT License](LICENSE). Album artwork shown in screenshots belongs to its respective owners and is excluded from this license.

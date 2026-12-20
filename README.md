# KS Stream Player

A music card for Kiosk Satellite native dashboards on tablets and Echo Show displays running Kiosk Satellite. This private alpha is ready for device testing.

The card follows the player chosen in **Settings → Media Player → Player**. Select the intended speaker there first, especially on companion tablets. Kiosk handles playback, streaming credentials and audio routing. The plugin declares only `dashboard.card` and has no separate server.

## Try the card

1. Use Kiosk Satellite 2026.12.8 or newer on Android 7 or newer. Run `python3 build.py` from this checkout to generate the ZIP and checksum in `dist/`.
2. Install the ZIP using Kiosk Satellite's [Plugin Manager](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/installing-plugins.md) and enable the plugin.
3. Edit a native dashboard and choose **Add card → Controls → Stream Player**. Start at full width. Enable **Compact layout** for a small landscape display. Choose an accent color in the card settings.
4. Start music on the selected player. Tap the artwork to open Kiosk's full Now Playing view. Use previous, play/pause and next on the card when the source supports them.

## Device checks

- Tablet and Echo Show 5: check clipping and touch targets, including long titles.
- Switch albums, pause and resume. Check that the artwork follows the track.
- Try a live stream with no duration and a track with no artwork.
- Verify the companion tablet controls the intended speaker and voice interruptions still work.

The package passed the upstream manifest and ZIP validators. Rendering and playback have not been tested on hardware. This build leaves the built-in player and screensaver in place.

[Native player bindings](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/dashboard-cards.md#the-kiosks-player) · [SDK changelog](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/CHANGELOG.md)

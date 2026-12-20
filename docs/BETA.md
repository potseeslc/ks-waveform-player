# KS Stream Player 0.2.0-beta.1

Private test release for Kiosk Satellite. Existing alpha users can install over the current plugin. This build packages the alpha.17 player without changing playback behavior.

## Install

1. Download `ks-stream-player-0.2.0-beta.1.zip` and its .sha256 file. On macOS run `shasum -a 256 -c ks-stream-player-0.2.0-beta.1.zip.sha256` in the download directory.
2. In Kiosk Satellite open Plugin Manager, install the verified ZIP and enable it. Choose the speaker under Media Player.
3. For a new dashboard, choose Start from template → Plugins → Stream Player. Pick the small, landscape or portrait preset, confirm the speaker and apply the full-bleed skin. Existing dashboards can stay as they are.
4. For real waveform peaks, follow the [optional waveform setup](https://github.com/potseeslc/ks-stream-player#connect-the-waveform-through-home-assistant). The separate bridge ZIP runs on Home Assistant. A plain seek line works without it for seekable tracks.

## What to test

- Try portrait, landscape and rotation. Check for clipped titles or buttons, extra scroll space and cover distortion. Adjust grid rows if needed.
- Change albums quickly and try a track with no embedded art. The cover and background should follow the track.
- Tap and drag the timeline. Try an internet station without a duration. It should have no seek action.
- Try each transport control on a solo speaker and a group. Open Now Playing from the cover and lower-right button while the screensaver is active.
- Report Kiosk version, display dimensions and density, preset, player type, expected result and actual behavior. Remove access tokens and private server addresses from reports.

To leave the beta, disable Stream Player and re-enable your usual Now Playing preferences. The Home Assistant helper is optional and can be removed separately.

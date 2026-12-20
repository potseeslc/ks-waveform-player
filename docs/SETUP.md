# Setting up KS Waveform Player

[Install the plugin](../README.md#installation) first. If you chose a template, skip the grid settings below.

## Fit the card to an existing dashboard

1. Create a dedicated native dashboard with one column, zero margins and the **KS Waveform Player Full Bleed** skin. Apply the skin only to this dashboard. It removes the outer rounded mask that can leave white corners.
2. Choose **Add card → Controls → KS Waveform Player** and leave **Speaker override** blank for automatic matching. Enable **Full bleed** and start with the matching layout below.

| Tested display | Card columns × rows | Compact layout |
| --- | --- | --- |
| Echo Show 5, 2nd generation, 960 × 480 | 12 × 8 | On |
| Android tablet, 1280 × 800 | 12 × 12 | Off |

Kiosk’s display scaling affects row height. If you see a strip underneath the player, increase the row count by one. Leave **Full bleed** off for an ordinary card embedded alongside other controls.

Set the card’s **Tap action** to **None** if tapping the background brings up speaker details. The player handles its own buttons. Allow about ten seconds after rotating the screen for the card to resize. Kiosk sets the dashboard row count separately.

## Show the player automatically

1. Under **Native Dashboard** screensaver settings, select the player dashboard and enable **Double tap to dismiss**. This keeps single taps available for playback controls.
2. Restore your preferred idle screensaver, such as Clock or Immich.
3. Turn off both stock Now Playing options that open it when playback starts and in place of the screensaver.
4. Enable **Show native dashboard screensaver during music** in the plugin.

Playback opens the card. Double-tap the cover to return to your dashboard until the next idle timeout. Music keeps playing. To return immediately while music plays, open **Quick Controls → Screensaver**. The floating player icon opens Kiosk’s built-in player. A short reminder appears on first use. The plugin saves an empty file on the device to remember that it showed the tip. After 15 seconds of paused or stopped playback, the override clears and the usual screensaver applies. Disabling the plugin also releases its override. To switch back to the stock player, re-enable the two stock options.

## Floating shortcut

1. Set up the music screensaver above. In KS Waveform Player settings, turn on **Floating KS Waveform Player shortcut**.
2. Play a song. Double-tap the cover to return to the dashboard. Tap the small floating cover to reopen KS Waveform Player. Drag it anywhere on the dashboard. Each screen remembers where you left it. The ring shows track progress when the duration is known. A music note stands in for missing artwork.
3. Once that works, turn off **Settings → Media Player → Floating Player → Show the floating player** in Kiosk. That hides the stock player. Turn it back on if you disable the plugin.

The shortcut is off by default. It appears during playback and sits behind Kiosk’s screensaver, menus and voice interface. It opens the music screensaver without sending playback commands.

## Choose a connection

For a fresh install, **Automatic** uses Kiosk’s Music Assistant login. Choose **Kiosk Satellite** to use that login even if the plugin has saved credentials. If two players have the same name, enter the Music Assistant **Player ID**. The **Speaker override** on the card takes a Home Assistant entity instead. Clear both when moving a screen to another room.

### Upgrading from an older version

If you’re keeping your current setup, check **Connection** first.

- **Automatic** checks for a saved bridge speaker first, then a complete direct login. An incomplete direct login sends the player to the bridge.
- **Automatic** blocks HTTP even if you allowed it before. To keep using HTTP, choose **Direct Music Assistant** and allow local HTTP. An existing explicit Direct selection still applies.
- If you used the bridge without setting a speaker, select **Home Assistant bridge** to keep it.

Once native playback, queue, lyrics and waveforms work, use **Clear saved direct login** in Kiosk Satellite mode on each device. This one-time switch clears the plugin URL, token and HTTP consent. It preserves the player selection and Kiosk account. It does not revoke server tokens or erase backups.

## Direct Music Assistant

1. Choose **Direct Music Assistant** under **Connection**. This works without the Home Assistant waveform bridge.
2. Enter the **Music Assistant URL** first. A bare address like `music.example.org:8095` uses HTTPS. Use a trusted certificate. The plugin refuses redirects and never falls back to HTTP after a failed HTTPS request.
3. Enter a **Music Assistant access token** in the masked field. Use a limited account with player, queue and waveform read access. Jumping to a queue item also requires playback permission. Prefer on-device entry if Remote Admin uses HTTP. If you choose local HTTP, enter an explicit address such as `http://192.168.1.5:8095` and enable **Allow unencrypted HTTP on the local network**. Anyone able to read that traffic can reuse the token. The switch only permits private IPv4 addresses.
4. The plugin checks player access automatically, even when idle. Play a track and check the plugin status for **HTTPS** or **unencrypted HTTP** and **waveform loaded**. If two available players share a name or names differ, enter the **Player ID** from Music Assistant.

Clear the saved token before changing servers. A running plugin clears the old token when the URL changes. Switching modes hides fields without deleting credentials.

## Connect the waveform through Home Assistant

Extract the optional `ha-waveform-bridge.zip` on your computer. Copy `custom_components/ks_stream_player` into Home Assistant's `config/custom_components/`, restart Core, and add **KS Waveform Player** in Devices & services. The existing Music Assistant integration must be configured. No additional credentials are needed.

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

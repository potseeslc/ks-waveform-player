# Community release checks

[Community Plugins](https://github.com/jxlarrea/kiosk-satellite-plugins#community-plugins) requires a public single-plugin repository, all source, a GitHub-recognized license and a stable Actions-built release. Stable packages are distributed through [GitHub Releases](https://github.com/potseeslc/ks-waveform-player/releases).

1. Verify the lowest supported published Kiosk version, including the template wizard, touch controls, Home Assistant artwork and optional screensaver. Test the three templates on clean installations. Verify a narrow portrait display, rotation, a queue transfer, missing artwork, radio without a duration and a track change during a failed cover download.
2. Audit source, issue templates, screenshots and history for personal info, server addresses, rights and credentials. Confirm GitHub recognizes the [MIT License](../LICENSE) on the default branch. Confirm the README describes all settings and data flows. Keep the ID stable. Verify assets/icon.png is bundled and regenerate with swift docs/Icon.swift if needed.
3. Set a stable manifest version, check the README against the [official install steps](https://github.com/jxlarrea/kiosk-satellite-plugins#add-an-install-button), update README status and run Card checks. With owner approval, publish a matching stable release tag, for example v1.0.0 for 1.0.0. The release job verifies and attaches the manifest, ZIP and SHA-256 checksum using GitHub Actions. Never upload them by hand.
4. In a current checkout of the official plugin SDK run the command below. Install the result on a clean kiosk before submitting.

```sh
python3 tools/community_plugins.py check https://github.com/potseeslc/ks-waveform-player
```

5. From the repository owner's account, open [Submit a plugin](https://github.com/jxlarrea/kiosk-satellite-plugins/issues/new?template=submit-plugin.yml) and supply the repository URL. Mark the plugin listed in the README only after approval.

Before promotion, record the results of the [hardware and credential migration checks](BETA.md). Verify the host transport separately. Retire old server tokens only after checking for other clients that use them.

Native queue scrolling requires Kiosk Satellite 2026.12.28. The [host release](https://github.com/jxlarrea/kiosk-satellite/releases/tag/2026.12.28) is published. Test on that version before submission. The optional Home Assistant waveform bridge requires a separate installation. Keep the basic timeline available for users without the bridge. Recheck Music Assistant API compatibility before each release.

## Stable 0.2.0

This build keeps the beta.16 plugin and bridge IDs. It retries the cover display once after a successful delayed artwork fetch, including when the image URL stays the same. The supported upgrade path keeps existing dashboards. Use the GitHub release package and its SHA-256 file to verify installed copies. The [beta checklist](BETA.md) retains the earlier test steps for reproducibility.

## Beta.15 evidence

[Build 50695133233](https://github.com/potseeslc/ks-waveform-player/actions/runs/50695133233) produced the tested ZIP from `2574c00`. Its SHA-256 is `5307eab1368b32d5a19b7aa6bfc6295a3aa6759002d962c5df29245feef91edb`. The [community validator](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/1390b311456d2e96a08c08f74800203e17ea0c1d/tools/community_plugins.py) accepted the manifest and ZIP locally. The public repository check still needs a stable release.

| Check | Result |
| --- | --- |
| Upgrade from beta.14 on Android tablet and Echo Show 5 | Both reported the expected checksum and retained plugin settings and dashboard documents. |
| Direct Music Assistant on tablet | Captured [Look at Me](images/look-at-me.jpg) after the line changed to a waveform and [Nutshell](images/nutshell.jpg) after a track change. The shortcut appeared on the dashboard and moved during playback. |
| Echo Show 5 | Verified the idle clock after upgrade. Retest the shortcut and playback on this build. |
| New install with Kiosk login | Pending. Confirm waveform, lyric and queue access with no direct credentials. |
| Portrait, rotation, canceled gestures, restart and rollback | Pending physical checks. The simulated host test covers saved coordinates and corrupt position data. |

Use the same music and speaker for the direct and Kiosk login tests. Check the connection named in plugin status so a saved direct login cannot mask a native connection failure.

## Development

Edit `src/layout.json` and run `python3 layout.py` to update both orientations. Use Python 3, JDK 21 and Android SDK with platform and build tools. Check out [the SDK](https://github.com/jxlarrea/kiosk-satellite-plugins/tree/d084a5a013e8b636f05da0dec7ee5a90fa87952e) alongside the project. Run `python3 build.py ../kiosk-satellite-plugins`. See [Card checks](../.github/workflows/check.yml) for the exact test and build steps.

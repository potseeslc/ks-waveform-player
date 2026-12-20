# Community release checks

[Community Plugins](https://github.com/jxlarrea/kiosk-satellite-plugins#community-plugins) requires a public single-plugin repository, all source, a GitHub-recognized license and a stable Actions-built release. Keep this beta private pending the owner's publication and licensing choices.

1. Verify the lowest supported published Kiosk version, including the template wizard, touch controls, Home Assistant artwork and optional screensaver. Test the three templates on clean installations. Verify a narrow portrait display, rotation, a queue transfer, missing artwork, radio without a duration and a track change during a failed cover download.
2. Audit source, issue templates, screenshots and history for personal info, server addresses, rights and credentials. Resolve the license and update both LICENSE and the manifest. Confirm the README describes all settings and data flows. Keep the ID stable. Verify assets/icon.png is bundled and regenerate with swift docs/Icon.swift if needed.
3. Set a stable manifest version, replace the private ZIP instructions with the [official install steps](https://github.com/jxlarrea/kiosk-satellite-plugins#add-an-install-button), update README status and run Card checks. With owner approval, make the repository public and publish a matching stable release tag, for example v1.0.0 for 1.0.0. The release job verifies and attaches the manifest, ZIP and SHA-256 checksum using GitHub Actions. Never upload them by hand.
4. In a current checkout of the official plugin SDK run the command below. Install the result on a clean kiosk before submitting.

```sh
python3 tools/community_plugins.py check https://github.com/potseeslc/ks-stream-player
```

5. From the repository owner's account, open [Submit a plugin](https://github.com/jxlarrea/kiosk-satellite-plugins/issues/new?template=submit-plugin.yml) and supply the repository URL. Mark the plugin listed in the README only after approval.

Before promoting beta.13, record the results of the [hardware and credential migration checks](BETA.md). Verify the host transport separately. Retire old server tokens only after checking for other clients that use them.

Native queue scrolling requires Kiosk Satellite 2026.12.28. The [host release](https://github.com/jxlarrea/kiosk-satellite/releases/tag/2026.12.28) is published. Test on that version before submission. The optional Home Assistant waveform bridge requires a separate installation. Keep the basic timeline available for users without the bridge. Recheck Music Assistant API compatibility before each release.

## Development

Edit `src/layout.json` and run `python3 layout.py` to update both orientations. Use Python 3, JDK 21 and Android SDK with platform and build tools. Check out [the SDK](https://github.com/jxlarrea/kiosk-satellite-plugins/tree/d084a5a013e8b636f05da0dec7ee5a90fa87952e) alongside the project. Run `python3 build.py ../kiosk-satellite-plugins`. See [Card checks](../.github/workflows/check.yml) for the exact test and build steps.

"""Exercise the bridge without a live server."""
import importlib.util
import json
from pathlib import Path
import unittest
from unittest.mock import AsyncMock

root = Path(__file__).resolve().parents[1] / "custom_components" / "ks_stream_player"
spec = importlib.util.spec_from_file_location("waveform", root / "waveform.py")
waveform = importlib.util.module_from_spec(spec)
spec.loader.exec_module(waveform)


class WaveTest(unittest.IsolatedAsyncioTestCase):
    async def test_results(self):
        for raw in (None, [], [1], [0, 2], [0, float("nan")], [0.123456789, 1] * 900):
            mass = AsyncMock()
            mass.send_command.side_effect = [{"current_item": {
                "media_item": {"media_type": "track", "name": "Song", "artists": [{"name": "Band"}]},
                "streamdetails": {"provider": "local", "item_id": "42"}
            }}, raw]
            result = await waveform.read_waveform(mass, "group")
            self.assertEqual(mass.send_command.await_args_list[0].kwargs, {"queue_id": "group"})
            mass.send_command.assert_awaited_with("audio_analysis/wave_form", item_id="42", provider_instance_id_or_domain="local")
            if raw and len(raw) == 1800:
                self.assertEqual(result["bins"], [0.12346, 1] * 900)
                self.assertEqual(result["artist"], "Band")
                self.assertLess(len(json.dumps(result)), 30000)
            else:
                self.assertEqual(result, {"bins": []})

    async def test_no_track(self):
        for queue in (None, {}, {"current_item": {"media_item": {"media_type": "radio"}}}):
            mass = AsyncMock()
            mass.send_command.return_value = queue
            self.assertEqual(await waveform.read_waveform(mass, "room"), {"bins": []})
            mass.send_command.assert_awaited_once_with("player_queues/get", queue_id="room")

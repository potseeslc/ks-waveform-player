"""Read only the active queue item. Never forward arbitrary client commands."""
import math


async def read_waveform(mass, queue_id):
    queue = await mass.send_command("player_queues/get", queue_id=queue_id)
    item = (queue or {}).get("current_item") or {}
    track = item.get("media_item") or {}
    stream = item.get("streamdetails") or {}
    if (track.get("media_type") != "track" or not track.get("name")
            or not stream.get("provider") or not stream.get("item_id")):
        return {"bins": []}
    raw = await mass.send_command(
        "audio_analysis/wave_form",
        item_id=stream["item_id"],
        provider_instance_id_or_domain=stream["provider"],
    )
    if not isinstance(raw, list) or not 2 <= len(raw) <= 1800:
        return {"bins": []}
    if any(type(x) not in (int, float) or not math.isfinite(x) or not 0 <= x <= 1 for x in raw):
        return {"bins": []}
    # Bound the HA response even when MA returns 1800 full-precision floats.
    return {
        "title": track["name"],
        "version": track.get("version") or "",
        "artist": next((a["name"] for a in track.get("artists") or [] if a.get("name")), ""),
        "duration": item.get("duration") or 0,
        "bins": [round(x, 5) for x in raw],
    }

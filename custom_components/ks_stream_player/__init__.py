"""Share the Music Assistant integration's authenticated client with a single read action."""
import asyncio

import voluptuous as vol
from homeassistant.auth.permissions.const import POLICY_READ
from homeassistant.core import SupportsResponse
from homeassistant.exceptions import HomeAssistantError, ServiceValidationError, Unauthorized
from homeassistant.helpers import config_validation as cv, entity_registry as er

from .waveform import read_waveform

DOMAIN = "ks_stream_player"
SERVICE = "get_waveform"
CONFIG_SCHEMA = cv.config_entry_only_config_schema(DOMAIN)


async def async_setup_entry(hass, entry):
    """Provide a response-only action, restricted to the caller's visible players."""
    async def get_waveform(call):
        entity_id = call.data["entity_id"]
        if call.context.user_id is not None:
            user = await hass.auth.async_get_user(call.context.user_id)
            if not user or not user.permissions.check_entity(entity_id, POLICY_READ):
                raise Unauthorized()
        reg = er.async_get(hass).async_get(entity_id)
        if not reg or reg.platform != "music_assistant" or not reg.config_entry_id or not entity_id.startswith("media_player."):
            raise ServiceValidationError("Choose a Music Assistant player")
        source = hass.config_entries.async_get_entry(reg.config_entry_id)
        mass = getattr(getattr(source, "runtime_data", None), "mass", None)
        if not mass or source.domain != "music_assistant":
            raise HomeAssistantError("Music Assistant is not ready")
        state = hass.states.get(entity_id)
        queue = state and state.attributes.get("active_queue")
        if not queue or state.state not in ("playing", "paused", "buffering"):
            return {"bins": []}
        try:
            async with asyncio.timeout(10):
                result = await read_waveform(mass, queue)
        except Exception as err:
            raise HomeAssistantError("Music Assistant waveform unavailable") from err
        latest = hass.states.get(entity_id)
        for key in ("active_queue", "media_content_id", "media_title", "media_artist"):
            if not latest or latest.attributes.get(key) != state.attributes.get(key):
                return {"bins": []}
        return result

    hass.services.async_register(
        DOMAIN, SERVICE, get_waveform, schema=vol.Schema({vol.Required("entity_id"): cv.entity_id}),
        supports_response=SupportsResponse.ONLY,
    )
    return True


async def async_unload_entry(hass, entry):
    """Leave playback and the Music Assistant integration untouched."""
    hass.services.async_remove(DOMAIN, SERVICE)
    return True

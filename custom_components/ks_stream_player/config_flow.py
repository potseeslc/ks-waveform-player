"""One local waveform action for the installed Music Assistant entries."""
from homeassistant import config_entries

from . import DOMAIN


class StreamFlow(config_entries.ConfigFlow, domain=DOMAIN):
    """No credentials or server addresses are needed."""

    async def async_step_user(self, user_input=None):
        if self._async_current_entries():
            return self.async_abort(reason="single_instance_allowed")
        if not self.hass.config_entries.async_entries("music_assistant"):
            return self.async_abort(reason="missing_music_assistant")
        if user_input is None:
            return self.async_show_form(step_id="user")
        return self.async_create_entry(title="KS Waveform Player", data={})

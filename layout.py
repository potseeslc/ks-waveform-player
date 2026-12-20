"""Build both orientations from one card. KS requires literal block types."""
import copy
import json
from pathlib import Path

root = Path(__file__).resolve().parent
def render():
    card = json.loads((root / "src/layout.json").read_text())
    wide = card["child"]
    tall = copy.deepcopy(wide)
    wide["visible"] = "=!config.bleed || data.layout.portrait != true"
    tall.update(type="column", visible="=config.bleed && data.layout.portrait == true",
                justify="center", align="stretch", gap=12)
    for block in tall["children"]:
        block.pop("flex")
    tall["children"][0]["align"] = "center"
    card["child"] = {"type":"stack", "children":[wide,tall]}
    return json.dumps(card, indent=2) + "\n"

if __name__ == "__main__":
    (root / "assets/cards/stream.json").write_text(render())

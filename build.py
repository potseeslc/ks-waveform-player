"""Build a deterministic, data-only Kiosk Satellite package."""
import hashlib
import json
from pathlib import Path
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

root = Path(__file__).resolve().parent
manifest = "kiosk-satellite-plugin.json"
spec = json.loads((root / manifest).read_bytes())
assert spec["capabilities"] == ["dashboard.card"] and "entryClass" not in spec
out = root / "dist"
out.mkdir(exist_ok=True)
package = out / f"{spec['id']}-{spec['version']}.zip"
files = [manifest, "LICENSE"]
for card in spec["dashboard"]["cards"]:
    name = "assets/" + card["template"]
    content = (root / name).read_bytes()
    assert len(content) <= 65536 and json.loads(content)["type"] == "box"
    files.append(name)
with ZipFile(package, "w") as z:
    for name in files:
        z.writestr(ZipInfo(name), (root / name).read_bytes(), compress_type=ZIP_DEFLATED)
digest = hashlib.sha256(package.read_bytes()).hexdigest()
package.with_suffix(".zip.sha256").write_text(f"{digest}  {package.name}\n")
print(package.name, digest)

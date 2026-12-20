"""Build and check the package against a local Kiosk Satellite SDK checkout."""
import json
from pathlib import Path
import subprocess
import sys

root = Path(__file__).resolve().parent
tools = Path(sys.argv[1] if len(sys.argv) > 1 else "sdk").resolve() / "tools"
sys.path.insert(0, str(tools))
from community_plugins import validate_manifest, validate_package

spec = json.loads((root / "kiosk-satellite-plugin.json").read_bytes())
validate_manifest(spec)
subprocess.run([sys.executable, str(tools / "build.py"), str(root)], check=True)
archive = root / "dist" / f"{spec['id']}-{spec['version']}.zip"
validate_package(archive.read_bytes(), spec)
print("Package validated")

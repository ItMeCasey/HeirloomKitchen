"""Runs the dev camera tour in a hidden client: python scripts/client_tour.py [1|todos|fixes|shapes|cracks|report|holds|gallery|viewers] [jei|bei]. Pictures land in neoforge-26.3/run/screenshots."""
import subprocess
import sys
from pathlib import Path

HOME = Path.home()
MODULE = Path(__file__).resolve().parent.parent / "neoforge-26.3"
TOUR = sys.argv[1] if len(sys.argv) > 1 else "1"
# which recipe viewer is in the client, from our Maven or CurseForge
VIEWER = sys.argv[2] if len(sys.argv) > 2 else {"shapes": "bei", "todos": "bei", "cracks": "", "report": "", "holds": "", "gallery": ""}.get(TOUR, "jei")
viewers = f" -PdevMods={VIEWER}" if VIEWER else ""
gradle = f'"C:\\Program Files\\Git\\usr\\bin\\bash.exe" {HOME.as_posix()}/.claude/tools/gradle-slot.sh ./gradlew runClient --no-daemon -PdevTools{viewers}'
subprocess.run(["powershell", "-NoProfile", "-File", str(HOME / ".claude/tools/launch-isolated.ps1"), "-Run", "-Desktop", "KitchenTour",
                "-WorkDir", str(MODULE.parent), "-RunDir", str(MODULE / "run"),
                "-Command", f'cd /d "{MODULE}" && set "HEIRLOOMKITCHEN_TOUR={TOUR}"&& {gradle}'], check=True)

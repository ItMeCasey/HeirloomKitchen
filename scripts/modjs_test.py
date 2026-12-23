"""Runs scripts/modjs_test/ in a real headless server with ModJS: python scripts/modjs_test.py. Checks every call, event and datapack hook in docs/scripting.md."""
import re
import shutil
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MODULE = ROOT / "neoforge-26.3"
RUN = MODULE / "run"
TARGET = RUN / "modjs"
LOG = RUN / "logs" / "latest.log"
BASH = r"C:\Program Files\Git\usr\bin\bash.exe"
STOP = "Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" | Where-Object { $_.CommandLine -like '*modFolders=heirloomkitchen*' -and $_.CommandLine -like '*server*' } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }"

if TARGET.exists():
    sys.exit(f"{TARGET} is already there; move it away first")
shutil.copytree(ROOT / "scripts" / "modjs_test", TARGET)
# a server with nobody on it stops ticking after a minute
properties = RUN / "server.properties"
before = properties.read_text(encoding="utf-8")
properties.write_text(re.sub(r"(?m)^pause-when-empty-seconds=.*$", "pause-when-empty-seconds=-1", before), encoding="utf-8")
started = time.time()
failed = True
output = text = ""
try:
    process = subprocess.Popen([BASH, (Path.home() / ".claude/tools/gradle-slot.sh").as_posix(), "./gradlew", "runServer", "--no-daemon", "-PdevMods=modjs"],
                               cwd=MODULE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, encoding="utf-8", errors="replace")
    while True:
        try:
            output = process.communicate(timeout=3)[0]
            break
        except subprocess.TimeoutExpired:
            pass
        text = LOG.read_text(encoding="utf-8", errors="replace") if LOG.exists() and LOG.stat().st_mtime > started else ""
        # a file that did not load, or a check that stopped halfway, leaves a server nothing will stop
        if "[SERVER] heirloomkitchen_test.js" in text or " threw " in text:
            time.sleep(5)
            subprocess.run(["powershell", "-NoProfile", "-Command", STOP], check=False)
            break
    # the whole run when it ended by itself; the log starts over on a reload
    text = output or text
    for line in text.splitlines():
        if "SCRIPTTEST" in line or "heirloomkitchen_test.js" in line or "Heirloom Kitchen" in line and "ERROR" in line:
            print(line[:400])
    failed = "SCRIPTTEST DONE failures=0" not in text
    if not text:
        print("the server never started: run gradlew runServer -PdevMods=modjs to see why")
finally:
    for _ in range(20):
        shutil.rmtree(TARGET, ignore_errors=True)
        if not TARGET.exists():
            break
        time.sleep(1)
    properties.write_text(before, encoding="utf-8")
sys.exit(failed)

[Earlier content for /tmp/opencode/add_buildservice.py (1496 chars, already written to disk). The module surface below may not show every signature you need — re-read with read_file before editing this file again, OR before importing/calling anything from it in another file. Do not recreate it from scratch and do not guess a function's parameters from memory.
Module surface:
import base64
import json
import subprocess
REPO = "poky-mods/android-ide"
def api(method, path, payload=None, silent=False):]

#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT HUP INT TERM
# Java source launcher also works in environments without the javac executable.
python3 - "$tmp/AssistantIntentTest.java" <<'PY'
import sys
from pathlib import Path
a=Path("app/src/main/java/com/smartai/call/AssistantIntent.java").read_text()
b=Path("tests/AssistantIntentTest.java").read_text()
a=a.replace("package com.smartai.call;","").replace("public final class AssistantIntent","final class AssistantIntent")
imports, body=a.split("/** Local",1)
b=b.replace("package com.smartai.call;","")
Path(sys.argv[1]).write_text(imports+b+"\n/** Local"+body)
PY
java "$tmp/AssistantIntentTest.java"

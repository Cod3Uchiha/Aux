#!/usr/bin/env python3
"""One-time Aux namespace migration. Keeps upstream/legal attribution intact."""
from pathlib import Path
import subprocess

root = Path(".")
tracked = subprocess.check_output(["git", "ls-files", "-z"]).decode().split("\0")
tracked = [p for p in tracked if p]
skip_names = {"LICENSE", "LICENSE.md", "LICENSE.txt", "COPYING", "NOTICE", "NOTICE.md", "THIRD_PARTY_NOTICES"}
skip_parts = {".git", ".gradle", "build", "node_modules"}
text_ext = {".kt", ".kts", ".java", ".xml", ".properties", ".toml", ".yaml", ".yml", ".json", ".md", ".txt", ".pro", ".gradle", ".sh", ".bat", ".ps1", ".html", ".css", ".js", ".ts", ".tsx", ".svg", ".xml"}
changed = 0
for name in tracked:
    p = Path(name)
    if any(part in skip_parts for part in p.parts) or p.name in skip_names or p.name.startswith("LICENSE"):
        continue
    if p.suffix.lower() not in text_ext and p.name not in {"Makefile", "Dockerfile"}:
        continue
    try:
        data = p.read_bytes()
        text = data.decode("utf-8")
    except (OSError, UnicodeDecodeError):
        continue
    # Protect upstream coordinates, upstream organization identity, and upstream service domain.
    protected = {
        "com.github.MetrolistGroup.innertubex": "__UPSTREAM_INNERTUBEX__",
        "com.github.MetrolistGroup": "__UPSTREAM_GROUP_COORD__",
        "MetrolistGroup": "__UPSTREAM_GROUP__",
        "MetrolistGroup/Metrolist": "__UPSTREAM_REPOSITORY__",
        "MetrolistGroup/Metrolist": "__UPSTREAM_REPOSITORY__",
        "metrolist.cc": "__UPSTREAM_DOMAIN__",
        "METROLIST.CC": "__UPSTREAM_DOMAIN_UPPER__",
    }
    for old, token in protected.items():
        text = text.replace(old, token)
    text = text.replace("com.metrolist", "com.cod3uchiha.aux")
    text = text.replace("com/metrolist", "com/cod3uchiha/aux")
    text = text.replace("Metrolist", "Aux").replace("metrolist", "aux").replace("METROLIST", "AUX")
    for old, token in protected.items():
        text = text.replace(token, old)
    if text != data.decode("utf-8"):
        p.write_text(text, encoding="utf-8")
        changed += 1

# Move source/resource directories and rename files containing the old project name.
moves = []
for p in sorted(root.rglob("*"), key=lambda x: len(x.parts), reverse=True):
    if not p.exists() or any(part in skip_parts for part in p.parts):
        continue
    old = str(p)
    new = old.replace("/com/metrolist/", "/com/cod3uchiha/aux/")
    new = new.replace("/com/metrolist", "/com/cod3uchiha/aux")
    new = new.replace("Metrolist", "Aux").replace("metrolist", "aux")
    if new != old:
        moves.append((p, Path(new)))
for src, dst in moves:
    if not src.exists():
        continue
    dst.parent.mkdir(parents=True, exist_ok=True)
    if dst.exists():
        raise SystemExit(f"Refusing to overwrite during rename: {dst}")
    src.rename(dst)

Path(".aux-namespace-migrated").write_text(
    "Aux namespace migration applied. Upstream dependency coordinates and legal notices remain unchanged.\n",
    encoding="utf-8",
)
print(f"Updated {changed} text files and moved/renamed {len(moves)} paths.")

# Trigger workflow after the workflow definition is present on main.

#!/usr/bin/env python3
"""One-time Aux namespace migration. Keeps upstream/legal attribution intact."""
from pathlib import Path
import subprocess

root = Path(".")
tracked = subprocess.check_output(["git", "ls-files", "-z"]).decode().split("\0")
tracked = [p for p in tracked if p]
skip_names = {"LICENSE", "LICENSE.md", "LICENSE.txt", "COPYING", "NOTICE", "NOTICE.md", "THIRD_PARTY_NOTICES"}
skip_parts = {".git", ".gradle", "build", "node_modules"}
text_ext = {".kt", ".kts", ".java", ".xml", ".properties", ".toml", ".yaml", ".yml", ".json", ".md", ".txt", ".pro", ".gradle", ".sh", ".bat", ".ps1", ".html", ".css", ".js", ".ts", ".tsx", ".svg"}
protected = {
    "com.github.MetrolistGroup.innertubex": "__UPSTREAM_INNERTUBEX__",
    "com.github.MetrolistGroup.quackjs": "__UPSTREAM_QUACKJS__",
    "com.github.MetrolistGroup": "__UPSTREAM_GROUP_COORD__",
    "MetrolistGroup/Metrolist": "__UPSTREAM_REPOSITORY__",
    "metrolist.cc": "__UPSTREAM_DOMAIN__",
    "METROLIST.CC": "__UPSTREAM_DOMAIN_UPPER__",
}

# Rewrite tracked text without touching legal notices or upstream dependency identities.
changed = 0
for name in tracked:
    p = Path(name)
    if any(part in skip_parts for part in p.parts) or p.name in skip_names or p.name.startswith("LICENSE"):
        continue
    if p.suffix.lower() not in text_ext and p.name not in {"Makefile", "Dockerfile"}:
        continue
    try:
        original = p.read_text(encoding="utf-8")
    except (OSError, UnicodeDecodeError):
        continue
    text = original
    for old, token in protected.items():
        text = text.replace(old, token)
    # Explicit application/shared package names; generic application-owned packages follow the same root.
    text = text.replace("com.metrolist.music", "com.cod3uchiha.aux")
    text = text.replace("com.metrolist.android", "com.cod3uchiha.aux.android")
    text = text.replace("com.metrolist.shared", "com.cod3uchiha.aux.shared")
    text = text.replace("com.metrolist", "com.cod3uchiha.aux")
    text = text.replace("com/metrolist", "com/cod3uchiha/aux")
    text = text.replace("Metrolist", "Aux").replace("metrolist", "aux").replace("METROLIST", "AUX")
    for old, token in protected.items():
        text = text.replace(token, old)
    if text != original:
        p.write_text(text, encoding="utf-8")
        changed += 1

# Rename each package root once. Moving nested directories individually after moving their
# parent caused destination collisions in the previous implementation.
package_roots = []
for name in tracked:
    p = Path(name)
    for index, part in enumerate(p.parts):
        if part == "metrolist":
            candidate = Path(*p.parts[: index + 1])
            if candidate.is_dir() and candidate not in package_roots:
                package_roots.append(candidate)
            break
for src in sorted(package_roots, key=lambda item: len(item.parts)):
    if not src.exists():
        continue
    dst = src.parent / "cod3uchiha" / "aux"
    # Each source root lives below a different module/source-set path.
    dst.parent.mkdir(parents=True, exist_ok=True)
    if dst.exists():
        raise SystemExit(f"Refusing to overwrite package root during migration: {dst}")
    src.rename(dst)

# Rename application-owned source files/directories whose basename contains the old project name.
for base in (root / "androidApp", root / "shared", root / "desktopApp"):
    if not base.exists():
        continue
    for src in sorted(base.rglob("*"), key=lambda item: len(item.parts), reverse=True):
        if any(part in skip_parts for part in src.parts):
            continue
        if "Metrolist" not in src.name and "metrolist" not in src.name:
            continue
        dst = src.with_name(src.name.replace("Metrolist", "Aux").replace("metrolist", "aux"))
        if dst.exists():
            raise SystemExit(f"Refusing to overwrite renamed path: {dst}")
        src.rename(dst)

Path(".aux-namespace-migrated").write_text(
    "Aux namespace migration applied. Upstream dependency coordinates and legal notices remain unchanged.\n",
    encoding="utf-8",
)
print(f"Updated {changed} text files and migrated {len(package_roots)} package roots.")

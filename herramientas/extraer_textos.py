#!/usr/bin/env python3
"""Extrae los textos traducibles de un APK de ATAK.

Lee la tabla de recursos con `aapt dump --values resources` y escribe un JSON con,
para cada recurso de tipo string o array, el texto en inglés y la traducción que
trae el propio ATAK (si la hay). Ese JSON es la fuente para traducir; no se
distribuye con el plugin.

Uso:
    python3 herramientas/extraer_textos.py atak.apk traduccion/fuente.json
"""
import json
import os
import re
import subprocess
import sys

RE_CONFIG = re.compile(r"^\s+config (.+):$")
RE_STRING = re.compile(r"^\s+resource 0x\w+ [\w.]+:string/(\S+): t=0x03")
RE_ARRAY = re.compile(r"^\s+resource 0x\w+ [\w.]+:array/(\S+): <bag>")
RE_VALOR = re.compile(r'^\s*(?:#\d+ \(Key=0x\w+\): )?\(string\d*\) "(.*)"$')


def desescapar(s):
    """Deshace el escapado de aapt (\\n, \\t, \\", \\\\)."""
    out, i = [], 0
    while i < len(s):
        c = s[i]
        if c == "\\" and i + 1 < len(s):
            n = s[i + 1]
            out.append({"n": "\n", "t": "\t", '"': '"', "\\": "\\", "'": "'"}.get(n, "\\" + n))
            i += 2
        else:
            out.append(c)
            i += 1
    return "".join(out)


def buscar_aapt():
    sdk = os.environ.get("ANDROID_HOME") or os.path.expanduser("~/Android/Sdk")
    bt = os.path.join(sdk, "build-tools")
    for v in sorted(os.listdir(bt), reverse=True):
        p = os.path.join(bt, v, "aapt")
        if os.path.exists(p):
            return p
    sys.exit("No encuentro aapt; define ANDROID_HOME")


def extraer(apk):
    txt = subprocess.run([buscar_aapt(), "dump", "--values", "resources", apk],
                         capture_output=True, text=True, errors="replace").stdout
    lineas = txt.split("\n")
    strings, arrays = {}, {}
    cfg = None
    i = 0
    while i < len(lineas):
        l = lineas[i]
        m = RE_CONFIG.match(l)
        if m:
            cfg = m.group(1).strip()
            cfg = "en" if cfg == "(default)" else cfg
            i += 1
            continue
        m = RE_STRING.match(l)
        if m and i + 1 < len(lineas):
            mv = RE_VALOR.match(lineas[i + 1])
            if mv:
                strings.setdefault(m.group(1), {})[cfg] = desescapar(mv.group(1))
            i += 2
            continue
        m = RE_ARRAY.match(l)
        if m:
            items, j = [], i + 2
            while j < len(lineas) and lineas[j].lstrip().startswith("#"):
                mv = RE_VALOR.match(lineas[j])
                items.append(desescapar(mv.group(1)) if mv else None)
                j += 1
            if items and all(x is not None for x in items):
                arrays.setdefault(m.group(1), {})[cfg] = items
            i = j
            continue
        i += 1
    return strings, arrays


def main():
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    strings, arrays = extraer(sys.argv[1])
    fuente = {
        "strings": {k: {"en": v["en"], "atak_es": v.get("es")}
                    for k, v in sorted(strings.items()) if "en" in v},
        "arrays": {k: {"en": v["en"], "atak_es": v.get("es")}
                   for k, v in sorted(arrays.items()) if "en" in v},
    }
    with open(sys.argv[2], "w", encoding="utf-8") as f:
        json.dump(fuente, f, ensure_ascii=False, indent=1)
    print(f"{len(fuente['strings'])} strings, {len(fuente['arrays'])} arrays -> {sys.argv[2]}")


if __name__ == "__main__":
    main()

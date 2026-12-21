#!/usr/bin/env python3
"""Comprueba traduccion/it.json y genera el diccionario compacto del plugin.

traduccion/it.json guarda, por nombre de recurso de ATAK, el texto original en
inglés ("en"), la traducción revisada al español de atak-es ("es", solo como
referencia) y la traducción al italiano ("it"). El plugin solo necesita nombre -> it.

Comprobaciones (si alguna falla, no se genera nada):
  - los especificadores de formato (%s, %1$d…) son los mismos en "en" y en "it";
  - las listas traducidas tienen tantos elementos como las originales;
  - un mismo texto en inglés se traduce siempre igual.
La sección "codigo" recoge textos que ATAK escribe en su código y no en sus
recursos, como {"%d Items": "%d elementi"}.
Avisa (sin fallar) si un término del glosario que se mantiene en inglés falta en
la traducción.

Uso:
    python3 herramientas/empaquetar.py traduccion/it.json build/assets/it.json
    python3 herramientas/empaquetar.py traduccion/it.json      # solo comprobar
"""
import json
import os
import re
import sys
from collections import Counter

SPEC = re.compile(r"%(?:(\d+)\$)?[-#+ 0,(]*\d*(?:\.\d+)?([a-zA-Z%])")

# Nombres de herramientas que no se traducen (ver GLOSARIO.md).
SE_MANTIENEN = ["Bloodhound", "Geofence", "GeoChat", "Data Package", "Mission Package",
                "Point Dropper", "Red X", "Quick Pic", "Lasso", "CASEVAC", "MEDEVAC",
                "Jumpmaster", "Spot Map", "Bread Crumb"]


def especificadores(s):
    """Multiconjunto de (argumento, tipo) de un texto con formato."""
    out, sig = [], 0
    for m in SPEC.finditer(s):
        if m.group(2) == "%":
            continue
        if m.group(1):
            arg = int(m.group(1))
        else:
            sig += 1
            arg = sig
        out.append((arg, m.group(2).lower()))
    return Counter(out)


def main():
    if len(sys.argv) not in (2, 3):
        sys.exit(__doc__)
    fuente = json.load(open(sys.argv[1], encoding="utf-8"))
    idioma = os.path.splitext(os.path.basename(sys.argv[1]))[0]   # "it"
    errores, avisos = [], []
    vistos = {}
    salida = {"strings": {}, "arrays": {}}

    for nombre, e in fuente.get("strings", {}).items():
        es = e.get(idioma)
        if not es:
            continue
        if especificadores(e["en"]) != especificadores(es):
            errores.append(f"string/{nombre}: formato distinto\n   en: {e['en']!r}\n   {idioma}: {es!r}")
        for t in SE_MANTIENEN:
            if t.lower() in e["en"].lower() and t.lower() not in es.lower():
                avisos.append(f"string/{nombre}: falta «{t}» → {es!r}")
        salida["strings"][nombre] = es
        # En pantalla solo se ve el texto, no el recurso: un mismo texto en
        # inglés tiene que traducirse siempre igual.
        previo = vistos.setdefault(e["en"], (nombre, es))
        if previo[1] != es:
            errores.append(f"string/{nombre}: «{e['en']}» ya se traduce como {previo[1]!r} "
                           f"en {previo[0]}, aquí como {es!r}")

    for nombre, e in fuente.get("arrays", {}).items():
        es = e.get(idioma)
        if not es:
            continue
        if len(es) != len(e["en"]):
            errores.append(f"array/{nombre}: {len(es)} elementos, el original tiene {len(e['en'])}")
        salida["arrays"][nombre] = es

    # Textos escritos en el código de ATAK (no son recursos): {"en": "it"}.
    for en, es in fuente.get("codigo", {}).items():
        if especificadores(en) != especificadores(es):
            errores.append(f"codigo: formato distinto\n   en: {en!r}\n   {idioma}: {es!r}")
        salida.setdefault("codigo", {})[en] = es

    for a in avisos:
        print("aviso:", a)
    if errores:
        print("\n".join("ERROR: " + x for x in errores))
        sys.exit(1)

    n_s = sum(1 for e in fuente.get("strings", {}).values() if e.get("en"))
    print(f"traducidos: {len(salida['strings'])}/{n_s} textos, {len(salida['arrays'])} listas")
    if len(sys.argv) == 3:
        with open(sys.argv[2], "w", encoding="utf-8") as f:
            json.dump(salida, f, ensure_ascii=False, separators=(",", ":"))


if __name__ == "__main__":
    main()

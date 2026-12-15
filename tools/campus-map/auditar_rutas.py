#!/usr/bin/env python3
"""Audita conectividad real sin agregar tramos ni modificar los datos."""
import argparse
import json
from pathlib import Path

def auditar(datos, evitar_escaleras=False):
    nodos = {f["properties"]["id"] for f in datos["features"] if f["properties"]["clase"] == "nodo"}
    tramos = [f["properties"] for f in datos["features"] if f["properties"]["clase"] == "tramo"]
    dirigido = {n: set() for n in nodos}
    debil = {n: set() for n in nodos}
    for t in tramos:
        if evitar_escaleras and t["escaleras"]:
            continue
        a, b = t["desde"], t["hasta"]
        debil[a].add(b)
        debil[b].add(a)
        if t["direccion"] != "vuelta":
            dirigido[a].add(b)
        if t["direccion"] != "ida":
            dirigido[b].add(a)

    def alcanzar(a, red):
        vistos = {a}
        pila = [a]
        while pila:
            for b in red[pila.pop()] - vistos:
                vistos.add(b)
                pila.append(b)
        return vistos

    pendientes = set(nodos)
    tamanos = []
    while pendientes:
        componente = alcanzar(next(iter(pendientes)), debil)
        tamanos.append(len(componente))
        pendientes -= componente
    return {"nodos": len(nodos), "tramos": len(tramos),
            "escaleras_registradas": sum(bool(t["escaleras"]) for t in tramos),
            "componentes": sorted(tamanos, reverse=True),
            "pares_ordenados_alcanzables": sum(len(alcanzar(n, dirigido))-1 for n in nodos),
            "pares_ordenados_totales": len(nodos)*(len(nodos)-1)}

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("grafo", type=Path)
    args = parser.parse_args()
    datos = json.loads(args.grafo.read_text())
    print(json.dumps({"normal": auditar(datos), "sin_escaleras_registradas": auditar(datos, True)}, indent=2))

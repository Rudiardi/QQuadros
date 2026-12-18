#!/usr/bin/env python3
"""Decodifica arquivos .b64 (ativos binarios armazenados em texto) para o formato original.

Uso:
    python3 decode_b64.py caminho/arquivo.b64 [destino]

Escreve o binario decodificado. Se `destino` for omitido, remove a extensao `.b64`.
"""
import base64
import re
import sys


def main():
    if len(sys.argv) < 2:
        print(__doc__)
        sys.exit(1)
    src = sys.argv[1]
    dst = sys.argv[2] if len(sys.argv) > 2 else re.sub(r"\.b64$", "", src)
    data = base64.b64decode(open(src).read().strip())
    with open(dst, "wb") as f:
        f.write(data)
    print(f"ok: {dst} ({len(data)} bytes)")


if __name__ == "__main__":
    main()

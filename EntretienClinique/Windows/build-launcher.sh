#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/launcher"
python3 - <<'PY'
from pathlib import Path
jar=Path('../EntretienClinique.jar').read_bytes()
Path('jar.h').write_text('static const unsigned char jar_data[] = {\n'+',\n'.join(','.join(str(b) for b in jar[i:i+24]) for i in range(0,len(jar),24))+'\n};\n')
PY
gcc -c -O2 -mabi=ms -mno-red-zone -fshort-wchar -ffreestanding -fno-builtin -fno-stack-protector -fno-asynchronous-unwind-tables -fno-unwind-tables -fpie -fno-jump-tables -o launcher.o launcher.c
python3 build_pe.py
gcc -O2 -Wall -o test_pe test_pe.c
./test_pe

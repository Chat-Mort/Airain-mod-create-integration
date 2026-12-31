#!/usr/bin/env python3
"""Remplace dans les structures .nbt les blocs patinés qui n'existent pas (manomètre et plaque n'ont pas de version
patinée) par leur version normale : sinon le jeu pose de l'air à leur place. Relancer le script ne change plus rien."""
import glob, gzip, os, struct
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources')
def chaine(s): return struct.pack('>H', len(s)) + s.encode()
n = 0
for f in glob.glob(R + '/**/*.nbt', recursive=True):
    brut = open(f, 'rb').read()
    b = a = gzip.decompress(brut) if brut[:2] == b'\x1f\x8b' else brut
    for p in ('exposed', 'weathered', 'oxidized'):
        for k in ('airain_gauge', 'airain_sign_plate'):
            b = b.replace(chaine(f'airain:{p}_{k}'), chaine(f'airain:{k}'))
    if b != a:
        open(f, 'wb').write(gzip.compress(b, mtime=0) if brut[:2] == b'\x1f\x8b' else b); n += 1
print(f'structures corrigées : {n}')

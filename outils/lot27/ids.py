# Revue 1.81 : FTB Quests lit les identifiants avec Long.parseLong(id, 16) ; un identifiant qui commence par 8 à F
# déborde et casse la quête, la tâche ou la récompense (chapitres des ateliers et du réseau ferré, générés avec 0 seul exclu).
# On remplace chacun par un identifiant valide, partout (chapitres et langues), de façon cohérente.
import re, random, glob, sys
Q = (sys.argv[1] if len(sys.argv) > 1 else '/home/claude/empire-airain-pack') + '/config/ftbquests/quests'
random.seed(1811)
fichiers = sorted(glob.glob(Q + '/**/*.snbt', recursive=True))
textes = {f: open(f).read() for f in fichiers}
tous = set(re.findall(r'(?<![0-9A-Fa-f])[0-9A-F]{16}(?![0-9A-Fa-f])', ''.join(textes.values())))
mauvais = sorted(i for i in tous if i[0] in '89ABCDEF')
pris = set(tous)
def nid():
    while True:
        i = '%016X' % random.getrandbits(64)
        if i not in pris and i[0] in '1234567': pris.add(i); return i
neuf = {m: nid() for m in mauvais}
for f, s in textes.items():
    t = re.sub(r'(?<![0-9A-Fa-f])([0-9A-F]{16})(?![0-9A-Fa-f])', lambda m: neuf.get(m.group(1), m.group(1)), s)
    if t != s: open(f, 'w').write(t); print(f.split('/quests/')[1], sum(1 for m in mauvais if m in s))
print(len(mauvais), 'identifiants remplacés')

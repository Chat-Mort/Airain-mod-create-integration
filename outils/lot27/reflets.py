# 1.81 : quête optionnelle « Reflets » dans le chapitre des Arcanes (après l'appareil d'enchantement), textes anglais et français
import re, random, glob, sys
Q = (sys.argv[1] if len(sys.argv) > 1 else '/home/claude/empire-airain-pack') + '/config/ftbquests/quests'
random.seed(1810)
pris = set(re.findall(r'[0-9A-F]{16}', ''.join(open(f).read() for f in glob.glob(Q + '/**/*.snbt', recursive=True))))
def nid():
    while True:
        i = '%016X' % random.getrandbits(64)
        if i not in pris and i[0] in '1234567': pris.add(i); return i   # Long.parseLong : 1 à 7 en tête
APPAREIL = '135B677FDE010CCD'   # « L'appareil d'enchantement »
CH = Q + '/chapters/08_arcanes.snbt'
s = open(CH).read()
if 'airain:purple_glint_crystal' in s: sys.exit('déjà là')
qid = nid()
quete = '''		{
			dependencies: ["%s"]
			id: "%s"
			optional: true
			rewards: [
				{
					item: { count: 1, id: "numismatics:cog" }
					id: "%s"
					type: "item"
				}
				{
					item: { count: 1, id: "airain:purple_glint_crystal" }
					id: "%s"
					type: "item"
				}
			]
			tasks: [
				{
					item: { count: 1, id: "minecraft:smithing_table" }
					id: "%s"
					type: "item"
				}
				{
					id: "%s"
					type: "checkmark"
				}
			]
			x: 2.0d
			y: 1.5d
		}
''' % (APPAREIL, qid, nid(), nid(), nid(), nid())
i = s.rindex('\t]\n}')
s = s[:i] + quete + s[i:]
open(CH, 'w').write(s)

TEXTES = {
 'en_us': ("Glints", [
   "&7Optional.&r The Empire's smiths signed their finest blades with a colour of light.",
   "&8At the enchanting apparatus, an amethyst cluster in the centre: two dyes and a source gem make a &6glint crystal&r of that colour; rarer ingredients make the five special ones (Ember, Abyss, Aurora, Eclipse, Prism).",
   "&8At the smithing table, the crystal goes in the template slot and an enchanted item in the base slot: the glint and the item's name take the crystal's colour. The purple crystal brings back the original glint.&r",
   "Tick the box once one of your items shines in its own colour."]),
 'fr_fr': ("Reflets", [
   "&7Optionnel.&r Les forgerons de l'Empire signaient leurs plus belles lames d'une couleur de lumière.",
   "&8À l'appareil d'enchantement, un amas d'améthyste au centre : deux colorants et une gemme de source donnent un &6cristal de reflet&r de cette couleur ; des ingrédients plus rares donnent les cinq spéciaux (Braise, Abysse, Aurore, Éclipse, Prisme).",
   "&8À la table de forge, le cristal se pose à la place du gabarit et l'objet enchanté au centre : son reflet et son nom prennent la couleur du cristal. Le cristal violet rend le reflet d'origine.&r",
   "Validez quand l'un de vos objets brille de sa propre couleur."]),
}
def esc(t): return t.replace('\\', '\\\\').replace('"', '\\"')
for lang, (titre, desc) in TEXTES.items():
    p = '%s/lang/%s.snbt' % (Q, lang); s = open(p).read()
    d = dict(re.findall(r'\t"([^"]+)": (\[\n(?:\t\t.*\n)*?\t\]|"(?:[^"\\]|\\.)*")', s.strip()[1:-1] + '\n')); n0 = len(d)
    d['quest.%s.title' % qid] = '"%s"' % esc(titre)
    d['quest.%s.quest_desc' % qid] = '[\n' + ''.join('\t\t"%s"\n' % esc(t) for t in desc) + '\t]'
    open(p, 'w').write('{\n' + ''.join('\t"%s": %s\n' % (k, d[k]) for k in sorted(d)) + '}\n'); print(lang, n0, '->', len(d))

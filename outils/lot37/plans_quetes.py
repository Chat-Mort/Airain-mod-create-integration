# Chapitre annexe « Les plans impériaux » (FTB Quests) : trouver chaque plan, puis homologuer sa machine
import random, re, glob, os
Q = os.path.join(os.path.dirname(__file__), '../../pack/config/ftbquests/quests')
random.seed(1910)
pris = set(re.findall(r'[0-9A-F]{16}', ''.join(open(f).read() for f in glob.glob(Q + '/**/*.snbt', recursive=True))))
# les IDs doivent commencer par 1 à 7 (sinon FTB Quests les lit mal)
def nid():
    while True:
        i = '%016X' % random.getrandbits(64)
        if i not in pris and i[0] in '1234567': pris.add(i); return i
S, C = 'numismatics:sprocket', 'numismatics:cog'
M = [  # id, y, (titre plan en, fr), (lieu en, fr), (machine en, fr), (usage en, fr)
 ('washery', -4, ("Washery No. 3", "Lavoir n°3"),
  ("In the great drill, where the Heart project dug for its ore.", "Dans la grande foreuse, là où le projet Cœur creusait son minerai."),
  ("Wash Your Ore", "Laver le minerai"),
  ("Three ingots for every ore, whatever its form. The two fans must turn.", "Trois lingots par minerai, quelle que soit sa forme. Les deux ventilateurs doivent tourner.")),
 ('casting_hall', -2, ("Ferrand's Steam Forge", "La forge à vapeur de Ferrand"),
  ("In the workshop and warehouse chests of the mechanical cities.", "Dans les coffres d'atelier et d'entrepôt des cités mécaniques."),
  ("Steer the Pour", "Diriger la coulée"),
  ("Ingots, blocks or reserve: three valves, no more broken pipes.", "Lingots, blocs ou réserve : trois vannes, plus de tuyaux à casser.")),
 ('mint', 0, ("The Imperial Mint", "La Monnaie impériale"),
  ("In the workshop and warehouse chests of the mechanical cities, where the treasurers kept it.", "Dans les coffres d'atelier et d'entrepôt des cités mécaniques, où les trésoriers l'avaient rangé."),
  ("Strike Coin Again", "Refrapper la monnaie"),
  ("One airain block, one cog, every two minutes. The two presses must turn.", "Un bloc d'airain, un engrenage, toutes les deux minutes. Les deux balanciers doivent tourner.")),
 ('refinery', 2, ("The Sky Refinery", "La raffinerie du ciel"),
  ("In the gondola of the fallen airship.", "Dans la nacelle du dirigeable échoué."),
  ("Oil Without Looting", "De l'huile sans piller"),
  ("Coal blocks and water over a superheated burner: the oil the maintenance bench needs.", "Blocs de charbon et eau sur un brûleur surchauffé : l'huile dont le banc d'entretien a besoin.")),
 ('marshalling_yard', 4, ("The Marshalling Yard", "La gare de triage"),
  ("In a wagon on the great viaduct.", "Dans un wagon du grand viaduc."),
  ("Sort the Trains", "Trier les trains"),
  ("Name your destination stations Ore, Wood, Stone, Food and Misc (Minerai, Bois, Pierre, Vivres, Divers). The yard sends each train to the one that matches its cargo.",
   "Nommez vos gares de destination Minerai, Bois, Pierre, Vivres et Divers (ou Ore, Wood, Stone, Food, Misc). La gare envoie chaque train vers celle de sa cargaison.")),
]
QUETES = []
for mid, y, plan, lieu, mach, usage in M:
    QUETES.append(('P' + mid, 0, y, [], [('item', 'airain:imperial_plan_' + mid, 1)], (S, 2), {},
        (plan[0], "Imperial Plans", ["The Empire's engineers left their plans where they worked.", "&8" + lieu[0] + " Right-click the plan for the schematic, then craft the machine's core with it.&r"]),
        (plan[1], "Plans impériaux", ["Les ingénieurs de l'Empire ont laissé leurs plans là où ils travaillaient.", "&8" + lieu[1] + " Clic droit sur le plan pour le schéma, puis fabriquez le cœur de la machine avec.&r"])))
    QUETES.append(('H' + mid, 3, y, ['P' + mid], [('stage', 'airain_machine_' + mid)], (C, 2), {},
        (mach[0], None, ["Build the machine from the schematic and place its core: it is certified once complete.", "&8" + usage[0] + " Whoever missed the certification completes this quest by right-clicking the core.&r"]),
        (mach[1], None, ["Bâtissez la machine d'après le schéma et posez son cœur : elle est homologuée dès qu'elle est complète.", "&8" + usage[1] + " Celui qui a raté l'homologation valide cette quête par un clic droit sur le cœur.&r"])))
QUETES.append(('F', 6, 0, ['H' + m[0] for m in M], [('check',)], (C, 4), {'shape': 'gear', 'size': 1.5},
    ("The Empire's Workshops", None, ["Five machines the Heart had swallowed, running again by your hands.", "&8Tick the box to close the chapter.&r"]),
    ("Les ateliers de l'Empire", None, ["Cinq machines que le Cœur avait englouties, rendues à la vie par vos mains.", "&8Validez pour clore le chapitre.&r"])))

ids = {k: nid() for k, *_ in QUETES}; chap = nid()
corps = []
for k, x, y, dep, taches, rec, opt, en, fr in QUETES:
    o = ['\t\t{', '\t\t\tdependencies: [' + ', '.join('"%s"' % ids[d] for d in dep) + ']', '\t\t\tid: "%s"' % ids[k]]
    o += ['\t\t\trewards: [', '\t\t\t\t{', '\t\t\t\t\titem: { count: 1, id: "%s" }' % rec[0]] + (['\t\t\t\t\tcount: %d' % rec[1]] if rec[1] > 1 else []) + ['\t\t\t\t\tid: "%s"' % nid(), '\t\t\t\t\ttype: "item"', '\t\t\t\t}', '\t\t\t]']
    if 'shape' in opt: o.append('\t\t\tshape: "%s"' % opt['shape'])
    if 'size' in opt: o.append('\t\t\tsize: %sd' % opt['size'])
    o.append('\t\t\ttasks: [')
    for t in taches:
        o.append('\t\t\t\t{')
        if t[0] == 'item':
            o += ['\t\t\t\t\titem: { count: 1, id: "%s" }' % t[1], '\t\t\t\t\tid: "%s"' % nid(), '\t\t\t\t\ttype: "item"']
        elif t[0] == 'stage':
            o += ['\t\t\t\t\tstage: "%s"' % t[1], '\t\t\t\t\tid: "%s"' % nid(), '\t\t\t\t\ttype: "gamestage"']
        else: o += ['\t\t\t\t\tid: "%s"' % nid(), '\t\t\t\t\ttype: "checkmark"']
        o.append('\t\t\t\t}')
    o += ['\t\t\t]', '\t\t\tx: %.1fd' % x, '\t\t\ty: %.1fd' % y, '\t\t}']
    corps.append('\n'.join(o))
open(Q + '/chapters/19_plans_imperiaux.snbt', 'w').write('''{
	default_hide_dependency_lines: false
	default_quest_shape: ""
	filename: "19_plans_imperiaux"
	group: "2F4EAC3DE90A7B97"
	hide_quest_details_until_startable: true
	icon: { count: 1, id: "airain:imperial_plan_casting_hall" }
	id: "%s"
	order_index: 19
	quests: [
%s
	]
}
''' % (chap, '\n'.join(corps)))
def esc(t): return t.replace('\\', '\\\\').replace('"', '\\"')
TIT = {'en_us': ("&3Side&r · The Imperial Plans", "Five machines of the Empire, to find and rebuild."),
       'fr_fr': ("&3Annexe&r · Les plans impériaux", "Cinq machines de l'Empire à retrouver et rebâtir.")}
for lang, col in (('en_us', 7), ('fr_fr', 8)):
    p = '%s/lang/%s.snbt' % (Q, lang); s = open(p).read()
    d = dict(re.findall(r'\t"([^"]+)": (\[\n(?:\t\t.*\n)*?\t\]|"(?:[^"\\]|\\.)*")', s.strip()[1:-1] + '\n')); n0 = len(d)
    def liste(l): return '[\n' + ''.join('\t\t"%s"\n' % esc(t) for t in l) + '\t]'
    d['chapter.%s.title' % chap] = '"%s"' % esc(TIT[lang][0]); d['chapter.%s.chapter_subtitle' % chap] = liste([TIT[lang][1]])
    for q in QUETES:
        t = q[col]; i = ids[q[0]]
        d['quest.%s.title' % i] = '"%s"' % esc(t[0])
        if t[1]: d['quest.%s.quest_subtitle' % i] = '"%s"' % esc(t[1])
        d['quest.%s.quest_desc' % i] = liste(t[2])
    open(p, 'w').write('{\n' + ''.join('\t"%s": %s\n' % (k, d[k]) for k in sorted(d)) + '}\n'); print(lang, n0, '->', len(d))

# Chapitre annexe « Le réseau ferré de l'Empire » (FTB Quests), textes anglais et français
import json, random, re, glob
Q = '/home/claude/empire-airain-pack/config/ftbquests/quests'
random.seed(1790)
pris = set(re.findall(r'[0-9A-F]{16}', ''.join(open(f).read() for f in glob.glob(Q + '/**/*.snbt', recursive=True))))
def nid():
    while True:
        i = '%016X' % random.getrandbits(64)
        if i not in pris and i[0] != '0': pris.add(i); return i
GARE = '72573259B6EDF8F7'      # « Grand Chantier : la gare impériale » (chapitre IV)
S, C = 'numismatics:sprocket', 'numismatics:cog'
QUETES = [
 ('R', 0, 0, [GARE], [('check',)], (C, 2), {'shape': 'gear', 'size': 1.5},
  ("The Outpost Line", "The Empire's Railway",
   ["The Empire held its land by its rails: wherever a train stopped, the Empire stayed.",
    "&8Link your base to an outpost by rail, with a station at each end. Tick the box when the first train has made the trip.&r"]),
  ("La ligne de l'avant-poste", "Le réseau ferré de l'Empire",
   ["L'Empire tenait ses terres par ses rails : là où un train s'arrêtait, l'Empire restait.",
    "&8Reliez votre base à un avant-poste par le rail, avec une gare à chaque bout. Validez quand le premier train a fait le trajet.&r"])),
 ('A1', 2, -2, ['R'], [('item', 'create:track_signal', 4), ('item', 'create:track_observer', 1)], (S, 3), {},
  ("Points and Signals", None,
   ["Two trains, one track: the signal decides who waits.",
    "&8Signals on both sides of every junction, an observer to know when a train goes by. Chain signals in front of crossings avoid deadlocks.&r"]),
  ("Aiguillages et signaux", None,
   ["Deux trains, une voie : le signal décide qui attend.",
    "&8Des signaux de part et d'autre de chaque embranchement, un observateur pour savoir quand un train passe. Les signaux de chaîne devant les croisements évitent les blocages.&r"])),
 ('A2', 4, -2, ['A1'], [('item', 'create:display_board', 8), ('item', 'create:display_link', 1)], (C, 1), {},
  ("Departure Boards", None,
   ["Every imperial station showed its departures, to the minute.",
    "&8A Display Link on a station shows the next trains and their arrival time on a display board.&r"]),
  ("Le tableau des départs", None,
   ["Chaque gare impériale affichait ses départs, à la minute près.",
    "&8Une liaison d'affichage sur une gare montre les prochains trains et leur heure d'arrivée sur un tableau d'affichage.&r"])),
 ('B1', 2, 0, ['R'], [('item', 'create:portable_storage_interface', 2)], (S, 3), {},
  ("The Freight Train", None,
   ["Ore at one end, ingots at the other: the train never runs empty.",
    "&8A storage interface on the wagon, another on the platform: the schedule waits until the cargo is loaded or unloaded.&r"]),
  ("Le train de fret", None,
   ["Du minerai à un bout, des lingots à l'autre : le train ne roule jamais à vide.",
    "&8Une interface de stockage sur le wagon, une autre sur le quai : l'horaire attend que la cargaison soit chargée ou déchargée.&r"])),
 ('B2', 4, 0, ['B1'], [('item', 'create:portable_fluid_interface', 2), ('item', 'create:fluid_tank', 4)], (C, 1), {},
  ("The Tank Wagon", None,
   ["Oil, lava, liquid Echo: the Empire moved its fluids by the tonne.",
    "&8Same principle with tanks and fluid interfaces.&r"]),
  ("Le wagon-citerne", None,
   ["Huile, lave, Écho liquide : l'Empire déplaçait ses fluides à la tonne.",
    "&8Même principe avec des réservoirs et des interfaces de fluides.&r"])),
 ('B3', 6, 0, ['B2'], [('item', 'airain:cadence_meter', 1), ('item', 'airain:indicator_light', 1)], (C, 1), {},
  ("Measuring the Unloading", None,
   ["The station master knew, at a glance, if the line was keeping pace.",
    "&8A cadence meter between the platform interface and the warehouse; an indicator light that warns when deliveries slow down.&r"]),
  ("Mesurer le déchargement", None,
   ["Le chef de gare savait d'un coup d'œil si la ligne tenait la cadence.",
    "&8Un compteur de cadence entre l'interface du quai et l'entrepôt ; un voyant d'alerte qui prévient quand les livraisons ralentissent.&r"])),
 ('C1', 2, 2, ['R'], [('item', 'airain:imperial_bench', 4), ('check',)], (S, 3), {'optional': True},
  ("The Imperial Carriage", None,
   ["&7Optional.&r The officers travelled seated, on red leather.",
    "&8Build a passenger carriage with imperial benches, then tick the box.&r"]),
  ("La voiture impériale", None,
   ["&7Optionnel.&r Les officiers voyageaient assis, sur du cuir rouge.",
    "&8Construisez une voiture de voyageurs avec des bancs impériaux, puis validez.&r"])),
 ('D1', 8, 0, ['A2', 'B3'], [('check',)], (C, 2), {},
  ("Three Stations", None,
   ["One line is a road; three stations make a network.",
    "&8At least three stations linked on the same network, each served by a schedule. Tick the box when it runs.&r"]),
  ("Trois gares", None,
   ["Une ligne, c'est une route ; trois gares, c'est un réseau.",
    "&8Au moins trois gares reliées sur le même réseau, chacune desservie par un horaire. Validez quand ça roule.&r"])),
 ('F', 10, 0, ['D1'], [('check',)], (C, 4), {'shape': 'gear', 'size': 1.5},
  ("The Imperial Network", None,
   ["From the capital to the farthest outpost, the Empire's trains run again.",
    "&8Every outpost you hold is served by train. Tick the box to close the chapter.&r"]),
  ("Le réseau impérial", None,
   ["De la capitale au plus lointain avant-poste, les trains de l'Empire roulent à nouveau.",
    "&8Chaque avant-poste que vous tenez est desservi par le train. Validez pour clore le chapitre.&r"])),
]
ids = {k: nid() for k, *_ in QUETES}; chap = nid()
corps = []
for k, x, y, dep, taches, rec, opt, en, fr in QUETES:
    o = ['\t\t{', '\t\t\tdependencies: [' + ', '.join('"%s"' % ids.get(d, d) for d in dep) + ']', '\t\t\tid: "%s"' % ids[k]]
    if opt.get('optional'): o.append('\t\t\toptional: true')
    o += ['\t\t\trewards: [', '\t\t\t\t{', '\t\t\t\t\titem: { count: 1, id: "%s" }' % rec[0]] + (['\t\t\t\t\tcount: %d' % rec[1]] if rec[1] > 1 else []) + ['\t\t\t\t\tid: "%s"' % nid(), '\t\t\t\t\ttype: "item"', '\t\t\t\t}', '\t\t\t]']
    if 'shape' in opt: o.append('\t\t\tshape: "%s"' % opt['shape'])
    if 'size' in opt: o.append('\t\t\tsize: %sd' % opt['size'])
    o.append('\t\t\ttasks: [')
    for t in taches:
        o.append('\t\t\t\t{')
        if t[0] == 'item':
            o.append('\t\t\t\t\titem: { count: 1, id: "%s" }' % t[1])
            if t[2] > 1: o.append('\t\t\t\t\tcount: %dL' % t[2])
            o += ['\t\t\t\t\tid: "%s"' % nid(), '\t\t\t\t\ttype: "item"']
        else: o += ['\t\t\t\t\tid: "%s"' % nid(), '\t\t\t\t\ttype: "checkmark"']
        o.append('\t\t\t\t}')
    o += ['\t\t\t]', '\t\t\tx: %.1fd' % x, '\t\t\ty: %.1fd' % y, '\t\t}']
    corps.append('\n'.join(o))
open(Q + '/chapters/18_reseau_ferre.snbt', 'w').write('''{
	default_hide_dependency_lines: false
	default_quest_shape: ""
	filename: "18_reseau_ferre"
	group: "2F4EAC3DE90A7B97"
	hide_quest_details_until_startable: true
	icon: { count: 1, id: "create:track_station" }
	id: "%s"
	order_index: 18
	quests: [
%s
	]
}
''' % (chap, '\n'.join(corps)))
def esc(t): return t.replace('\\', '\\\\').replace('"', '\\"')
TIT = {'en_us': ("&3Side&r · The Empire's Railway", "From the capital to the outposts: a rail network worthy of the Empire."),
       'fr_fr': ("&3Annexe&r · Le réseau ferré de l'Empire", "De la capitale aux avant-postes : un réseau ferré digne de l'Empire.")}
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

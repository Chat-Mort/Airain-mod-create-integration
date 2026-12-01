# 1.75 : chapitre annexe « Les ateliers de l'Empire » (FTB Quests), textes anglais et français
import json, random, re, sys
Q = '/home/claude/empire-airain-pack/config/ftbquests/quests'
L = json.load(open('/home/claude/airain-mod-create-integration/src/main/resources/assets/airain/lang/en_us.json'))
random.seed(1750)
pris = set(re.findall(r'[0-9A-F]{16}', ''.join(open(f).read() for f in __import__('glob').glob(Q + '/**/*.snbt', recursive=True))))
def nid():
    while True:
        i = '%016X' % random.getrandbits(64)
        if i not in pris and i[0] != '0': pris.add(i); return i
def existe(i):
    ns, p = i.split(':')
    if ns != 'airain': return True
    return f'block.airain.{p}' in L or f'item.airain.{p}' in L
RACINE_LAMINOIR = '20BC4E4C508FE3D0'
# clé : (x, y, dépendances, tâches, récompense, options, en, fr)
# tâche : ('item', id, n) | ('adv', chemin, titre_en, titre_fr) | ('check',)
S, C = 'numismatics:sprocket', 'numismatics:cog'
QUETES = [
 ('R', 0, 0, [RACINE_LAMINOIR], [('item', 'airain:airain_wire', 4)], (S, 2), {'shape': 'gear', 'size': 1.5},
  ("Airain Wire", "The Empire's Workshops",
   ["The wire from the rolling mill did not only carry gondolas. The Empire's craftsmen leaded their windows with it, wired their control rooms and hung their lamps from it.",
    "&8Rolling mill: 1 airain ingot gives 2 wires. Wire is now used for leaded glass, the glazier's table, control desks, analog receivers, knife switches, pendant lamps, gauges and call boxes.&r"]),
  ("Le fil d'airain", "Les ateliers de l'Empire",
   ["Le fil du laminoir ne portait pas que des nacelles. Les artisans de l'Empire en plombaient leurs vitraux, en câblaient leurs salles de contrôle et y pendaient leurs lampes.",
    "&8Laminoir : 1 lingot d'airain donne 2 fils. Le fil sert désormais aux vitraux au plomb, à la table du vitrier, aux pupitres, aux récepteurs analogiques, aux interrupteurs à couteau, aux suspensions, aux manomètres et aux boîtes d'appel.&r"])),
 # --- outils
 ('A1', 2, -4, ['R'], [('item', 'airain:airain_wrench', 1)], (C, 1), {},
  ("The Airain Wrench", None,
   ["The Create wrench, revised by the Empire: nothing is laid crooked that cannot be set straight.",
    "&8Does everything the Create wrench does. On any other block: right click turns it, sneak + right click changes its shape (stair corner, slab half, door hinge…).&r"]),
  ("La clé d'airain", None,
   ["La clé de Create, revue par l'Empire : rien n'est posé de travers qui ne puisse être redressé.",
    "&8Fait tout ce que fait la clé de Create. Sur les autres blocs : clic droit pour tourner, accroupi + clic droit pour changer la forme (angle d'escalier, moitié de dalle, charnière de porte…).&r"])),
 ('A2', 4, -4, ['A1'], [('item', 'kubejs:huile_machine', 1)], (S, 2), {},
  ("Machine Oil", None,
   ["The automatons leave oil behind them, and the Empire's machines still drink it.",
    "&8Three machines run on machine oil: the maintenance bench (repairs and sharpening), the disenchanter, and the airain steam hammer in 5 × 5 mode, which takes it straight from you (oil cans, buckets, tanks, backpacks). An item drain turns a can into 500 mB.&r"]),
  ("L'huile de machine", None,
   ["Les automates laissent de l'huile derrière eux, et les machines de l'Empire en boivent encore.",
    "&8Trois machines marchent à l'huile de machine : le banc d'entretien (réparation et affûtage), le désenchanteur, et le marteau-pilon d'airain en mode 5 × 5, qui la prend directement sur vous (burettes, seaux, réservoirs, sacs à dos). Un égouttoir change une burette en 500 mB.&r"])),
 ('A3', 6, -4, ['A2'], [('item', 'airain:airain_steam_hammer', 1)], (C, 2), {},
  ("The Steam Hammer", None,
   ["The Empire's sappers dug their galleries three blocks wide, then five once the oil flowed.",
    "&8Digs 3 × 3 on the aimed face, a single block while sneaking. Ctrl + right click: 5 × 5 mode, 20 mB of machine oil per block broken. Without oil, the strike stays 3 × 3.&r"]),
  ("Le marteau-pilon", None,
   ["Les sapeurs de l'Empire creusaient leurs galeries sur trois blocs de large, puis cinq dès que l'huile coulait.",
    "&8Creuse en 3 × 3 sur la face visée, un seul bloc accroupi. Ctrl + clic droit : mode 5 × 5, 20 mB d'huile de machine par bloc cassé. Sans huile, la frappe reste en 3 × 3.&r"])),
 ('A4', 8, -4, ['A3'], [('item', 'airain:worksite_projector', 1)], (C, 1), {},
  ("The Worksite Projector", None,
   ["The night belongs to the worksite: where it shines, nothing is born.",
    "&8Driven by a shaft from below: light level 15, and no monster spawns within 16 blocks while it turns. The head turns with a wrench.&r"]),
  ("Le projecteur de chantier", None,
   ["La nuit appartient au chantier : là où il éclaire, rien ne naît.",
    "&8Entraîné par un arbre par-dessous : lumière 15, et aucun monstre n'apparaît à 16 blocs tant qu'il tourne. La tête se tourne à la clé.&r"])),
 ('A5', 10, -4, ['A4'], [('item', 'airain:kinetic_relay', 2)], (C, 3), {'shape': 'hexagon'},
  ("The Kinetic Relay", None,
   ["A shaft here, a shaft there, one single motion, even through the portals.",
    "&8Empty-hand right click: emitter or receiver; channel 1 to 99 on the sides. Receivers give back the emitter's rotation at the same speed, even in another dimension. Their load weighs on the emitter's network, plus 10 %.&r"]),
  ("Le relais cinétique", None,
   ["Un arbre ici, un arbre là-bas, un seul mouvement, même à travers les portails.",
    "&8Clic droit main vide : émetteur ou récepteur ; canal de 1 à 99 sur les côtés. Les récepteurs rendent la rotation de l'émetteur à la même vitesse, même dans une autre dimension. Leur charge pèse sur le réseau de l'émetteur, plus 10 %.&r"])),
 # --- carrelage
 ('B1', 2, -2, ['R'], [('item', 'airain:chalk_line', 1)], (S, 2), {},
  ("The Chalk Line", None,
   ["Mark first, lay after: the line never lies.",
    "&8The block to lay in the other hand. Right click: point A, point B, then right click again to lay, in empty cells only. Sneak + right click: fill or outline. Left click: cancel.&r"]),
  ("Le cordeau", None,
   ["Tracer d'abord, poser ensuite : le cordeau ne ment jamais.",
    "&8Le bloc à poser dans l'autre main. Clic droit : point A, point B, puis encore clic droit pour poser, dans les cases vides seulement. Accroupi + clic droit : plein ou contour. Clic gauche : annuler.&r"])),
 ('B2', 4, -2, ['B1'], [('item', 'airain:pattern_card', 1)], (S, 2), {},
  ("The Pattern Card", None,
   ["A sample laid once, repeated over a whole hall.",
    "&8Build a sample, take its two corners with the card, then right click: it saves the pattern. Held in the chalk line's other hand, the pattern repeats over the whole zone.&r"]),
  ("La carte de motif", None,
   ["Un échantillon posé une fois, répété sur toute une salle.",
    "&8Construisez un échantillon, prenez ses deux coins avec la carte, puis clic droit : elle garde le motif. Tenue dans l'autre main du cordeau, la carte répète le motif sur toute la zone.&r"])),
 ('B3', 6, -2, ['B2'], [('item', 'airain:tilers_table', 1)], (C, 1), {},
  ("The Tiler's Table", None,
   ["Imperial floors were drawn before they were laid.",
    "&8Choose a type (floor, wall, ceiling), a ready-made pattern, the blocks of each role, then print it on a blank card. Right click in the air with a printed card: 3D preview.&r"]),
  ("La table du carreleur", None,
   ["Les sols impériaux se dessinaient avant de se poser.",
    "&8Choisissez un type (sol, mur, plafond), un motif prêt, les blocs de chaque rôle, puis imprimez-le sur une carte vierge. Clic droit en l'air avec une carte imprimée : aperçu 3D.&r"])),
 ('B4', 8, -2, ['B3'], [('check',)], (S, 2), {'optional': True},
  ("A Patterned Floor", None,
   ["&7Engineer's record, optional.&r Lay a whole floor with a printed card and the chalk line. Tick the box when done."]),
  ("Un sol à motif", None,
   ["&7Record d'ingénieur, optionnel.&r Posez tout un sol avec une carte imprimée et le cordeau. Validez quand c'est fait."])),
 ('B5', 10, -2, ['B4'], [('item', 'airain:slate_bricks', 16), ('item', 'airain:herringbone_slate', 16), ('item', 'airain:polished_white_marble', 16), ('item', 'airain:polished_black_marble', 16)], (S, 3), {'optional': True},
  ("The Stonecutter's Art", None,
   ["&7Optional.&r Slate and marble go through the stonecutter: bricks, small tiles, herringbone, polished, chiseled, pillars.",
    "&8Slate comes from the press (cobbled deepslate), marble from the mixer.&r"]),
  ("L'art du tailleur", None,
   ["&7Optionnel.&r L'ardoise et le marbre passent au tailleur de pierre : briques, petites dalles, chevrons, poli, ciselé, colonnes.",
    "&8L'ardoise sort de la presse (deepslate pavée), le marbre du mélangeur.&r"])),
 # --- mobilier
 ('C1', 2, 0, ['R'], [('adv', 'airain:quests/imperial_seat', "An imperial chair, armchair or bench", "Une chaise, un fauteuil ou un banc impérial")], (S, 2), {},
  ("Taking a Seat", None,
   ["Walnut, airain and red leather: the council halls.",
    "&8Chair, command armchair (two blocks tall) or bench (joins up): right click to sit.&r"]),
  ("Prendre place", None,
   ["Noyer, airain et cuir rouge : les salles du conseil.",
    "&8Chaise, fauteuil de commandement (deux blocs de haut) ou banc (se raccorde) : clic droit pour s'asseoir.&r"])),
 ('C2', 4, 0, ['C1'], [('item', 'airain:imperial_table', 1), ('item', 'airain:imperial_desk', 1)], (C, 1), {},
  ("Table and Desk", None,
   ["Every officer had his desk, and every desk its secrets.",
    "&8The table joins in every direction. The desk holds 9 slots, 18 when two are placed side by side.&r"]),
  ("Table et bureau", None,
   ["Chaque officier avait son bureau, et chaque bureau ses secrets.",
    "&8La table se raccorde dans tous les sens. Le bureau garde 9 objets, 18 quand deux sont posés côte à côte.&r"])),
 ('C3', 6, 0, ['C2'], [('item', 'airain:imperial_shelf', 1), ('item', 'airain:imperial_wardrobe', 1)], (C, 2), {},
  ("Shelf and Wardrobe", None,
   ["Trophies on show, armour within reach.",
    "&8The shelf shows 6 items: item in hand to place, empty hand to take back. The wardrobe stores 9 armour sets; a button per column swaps it with what you wear.&r"]),
  ("Étagère et armoire", None,
   ["Les trophées en vitrine, les armures à portée de main.",
    "&8L'étagère expose 6 objets : objet en main pour poser, main vide pour reprendre. L'armoire range 9 ensembles d'armure ; un bouton par colonne l'échange avec ce que vous portez.&r"])),
 # --- verrerie
 ('D1', 2, 2, ['R'], [('adv', 'airain:quests/leaded_glass', "8 leaded glass of one kind", "8 vitraux au plomb d'une même sorte")], (S, 2), {},
  ("Leaded Glass", None,
   ["The stained glass of the Empire's halls and chapels.",
    "&8Crafting table: 8 stained glass panes around an airain wire make 8 diamond leaded glass; the stonecutter switches to squares. Neighbouring panes join up.&r"]),
  ("Les vitraux au plomb", None,
   ["Le verre teinté des halles et des chapelles de l'Empire.",
    "&8Établi : 8 vitres teintées autour d'un fil d'airain donnent 8 vitraux à losanges ; le tailleur de pierre passe aux carreaux. Les vitraux voisins se raccordent.&r"])),
 ('D2', 4, 2, ['D1'], [('item', 'airain:glaziers_table', 1)], (C, 1), {},
  ("The Glazier's Table", None,
   ["The great windows were drawn whole, then cut and leaded.",
    "&8Choose a scene or emblems, the colours and the size (up to 6 × 6). Glass panes, one per block, and leading: airain nuggets, or wire (one wire counts for four).&r"]),
  ("La table du vitrier", None,
   ["Les grands vitraux se dessinaient d'un seul tenant, puis se découpaient et se plombaient.",
    "&8Choisissez une scène ou des emblèmes, les couleurs et la taille (jusqu'à 6 × 6). Des vitres, une par bloc, et du plomb : pépites d'airain, ou fil (un fil compte pour quatre).&r"])),
 ('D3', 6, 2, ['D2'], [('item', 'airain:stained_glass_window', 1)], (C, 2), {},
  ("A Great Window", None,
   ["When the sun goes through it, the floor takes its colours.",
    "&8The whole window is placed at once, from its bottom-left corner on the aimed spot. Its colours fall on the floor in daylight.&r"]),
  ("Un grand vitrail", None,
   ["Quand le soleil le traverse, le sol prend ses couleurs.",
    "&8Le vitrail se pose d'un coup, depuis son coin inférieur gauche sur l'endroit visé. Ses couleurs tombent sur le sol en plein jour.&r"])),
 # --- salle de contrôle
 ('E1', 2, 4, ['R'], [('item', 'airain:knife_switch', 1)], (S, 2), {},
  ("The Knife Switch", None,
   ["One lever to cut the whole line.",
    "&8Placed on a wall, it gives a full-strength signal (15) when the blade is closed.&r"]),
  ("L'interrupteur à couteau", None,
   ["Un seul levier pour couper toute la ligne.",
    "&8Posé au mur, il donne un signal de pleine force (15) quand la lame est fermée.&r"])),
 ('E2', 4, 4, ['E1'], [('item', 'airain:control_desk', 1), ('item', 'airain:analog_receiver', 1)], (C, 2), {},
  ("The Control Room", None,
   ["From one desk, the engineers ran a whole factory.",
    "&8The desk spans 3 blocks and holds 6 sliders, from 0 to 15 (click the track, or scroll). A receiver linked to a slider gives back its power, up to 128 blocks away: a slab on the floor, a plate on a wall.&r"]),
  ("La salle de contrôle", None,
   ["Depuis un seul pupitre, les ingénieurs menaient toute une usine.",
    "&8Le pupitre fait 3 blocs et porte 6 curseurs, de 0 à 15 (clic sur la glissière, ou molette). Un récepteur lié à un curseur rend sa puissance, jusqu'à 128 blocs : dalle au sol, plaque au mur.&r"])),
 ('E3', 6, 4, ['E2'], [('item', 'airain:tool_board', 1), ('item', 'airain:workshop_stool', 1)], (S, 3), {},
  ("Board and Stool", None,
   ["Every tool had its place, drawn on the board.",
    "&8The board holds 3 tools; an empty hook keeps its silhouette. The stool: right click to sit.&r"]),
  ("Panneau et tabouret", None,
   ["Chaque outil avait sa place, dessinée sur le panneau.",
    "&8Le panneau tient 3 outils ; un crochet vide garde sa silhouette. Le tabouret : clic droit pour s'asseoir.&r"])),
 # --- fin
 ('F', 12, 0, ['A5', 'B3', 'C3', 'D3', 'E3'], [('check',)], (C, 4), {'shape': 'gear', 'size': 1.5},
  ("Master of the Workshops", None,
   ["Tools, tiles, furniture, windows and controls: the workshops of the Empire breathe again.",
    "Tick the box to close the chapter."]),
  ("Maître des ateliers", None,
   ["Outils, carrelages, mobilier, vitraux et commandes : les ateliers de l'Empire respirent à nouveau.",
    "Validez pour clore le chapitre."])),
]
ids = {k: nid() for k, *_ in QUETES}
chap = nid()
for k, x, y, dep, taches, rec, opt, en, fr in QUETES:
    for t in taches:
        if t[0] == 'item' and not existe(t[1]): sys.exit('inconnu : ' + t[1])
def snbt_q(k, x, y, dep, taches, rec, opt):
    d = [ids.get(i, i) for i in dep]
    o = ['\t\t{']
    o.append('\t\t\tdependencies: [' + ', '.join(f'"{i}"' for i in d) + ']')
    o.append(f'\t\t\tid: "{ids[k]}"')
    if opt.get('optional'): o.append('\t\t\toptional: true')
    o.append('\t\t\trewards: [')
    o += ['\t\t\t\t{', f'\t\t\t\t\titem: {{ count: 1, id: "{rec[0]}" }}'] + ([f'\t\t\t\t\tcount: {rec[1]}'] if rec[1] > 1 else []) + [f'\t\t\t\t\tid: "{nid()}"', '\t\t\t\t\ttype: "item"', '\t\t\t\t}']
    o.append('\t\t\t]')
    if 'shape' in opt: o.append(f'\t\t\tshape: "{opt["shape"]}"')
    if 'size' in opt: o.append(f'\t\t\tsize: {opt["size"]}d')
    o.append('\t\t\ttasks: [')
    tt = []
    for t in taches:
        tid = nid(); o.append('\t\t\t\t{')
        if t[0] == 'item':
            o.append(f'\t\t\t\t\titem: {{ count: 1, id: "{t[1]}" }}')
            if t[2] > 1: o.append(f'\t\t\t\t\tcount: {t[2]}L')
            o += [f'\t\t\t\t\tid: "{tid}"', '\t\t\t\t\ttype: "item"']
        elif t[0] == 'adv':
            o += [f'\t\t\t\t\tadvancement: "{t[1]}"', '\t\t\t\t\tcriterion: ""', f'\t\t\t\t\tid: "{tid}"', '\t\t\t\t\ttype: "advancement"']
            tt.append((tid, t[2], t[3]))
        else:
            o += [f'\t\t\t\t\tid: "{tid}"', '\t\t\t\t\ttype: "checkmark"']
        o.append('\t\t\t\t}')
    o.append('\t\t\t]')
    o += [f'\t\t\tx: {float(x)}d', f'\t\t\ty: {float(y)}d', '\t\t}']
    return '\n'.join(o), tt
corps, taches_titres = [], []
for k, x, y, dep, taches, rec, opt, en, fr in QUETES:
    s, tt = snbt_q(k, x, y, dep, taches, rec, opt); corps.append(s); taches_titres += tt
chapitre = f'''{{
	default_hide_dependency_lines: false
	default_quest_shape: ""
	filename: "17_ateliers"
	group: "2F4EAC3DE90A7B97"
	hide_quest_details_until_startable: true
	icon: {{ count: 1, id: "airain:airain_wrench" }}
	id: "{chap}"
	order_index: 17
	quests: [
{chr(10).join(corps)}
	]
}}
'''
open(Q + '/chapters/17_ateliers.snbt', 'w').write(chapitre)
# langues : on ajoute les clés puis on trie le fichier comme FTB le fait
def esc(t): return t.replace('\\', '\\\\').replace('"', '\\"')
TITRES = {'en_us': ("&3Side&r · The Empire's Workshops", "Tools, tiles, furniture, windows and controls: what the foundry's airain was for."),
          'fr_fr': ("&3Annexe&r · Les ateliers de l'Empire", "Outils, carrelages, mobilier, vitraux et commandes : ce à quoi servait l'airain de la fonderie.")}
for lang, col in (('en_us', 7), ('fr_fr', 8)):
    p = f'{Q}/lang/{lang}.snbt'; s = open(p).read()
    # découpe en entrées « "clé": valeur » (valeur simple ou liste)
    corps_l = s.strip()[1:-1]
    ent = re.findall(r'\t"([^"]+)": (\[\n(?:\t\t.*\n)*?\t\]|"(?:[^"\\]|\\.)*")', corps_l + '\n')
    d = dict(ent)
    def liste(l): return '[\n' + ''.join(f'\t\t"{esc(t)}"\n' for t in l) + '\t]'
    d[f'chapter.{chap}.title'] = '"' + esc(TITRES[lang][0]) + '"'
    d[f'chapter.{chap}.chapter_subtitle'] = liste([TITRES[lang][1]])
    for q in QUETES:
        t = q[col]; i = ids[q[0]]
        d[f'quest.{i}.title'] = '"' + esc(t[0]) + '"'
        if t[1]: d[f'quest.{i}.quest_subtitle'] = '"' + esc(t[1]) + '"'
        d[f'quest.{i}.quest_desc'] = liste(t[2])
    for tid, en, fr in taches_titres:
        d[f'task.{tid}.title'] = '"' + esc(en if lang == 'en_us' else fr) + '"'
    avant = len(ent)
    out = '{\n' + ''.join(f'\t"{k}": {d[k]}\n' for k in sorted(d)) + '}\n'
    open(p, 'w').write(out)
    print(lang, avant, '->', len(d))
print('chapitre', chap)

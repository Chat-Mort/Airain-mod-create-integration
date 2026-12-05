# Notes de version — L'Empire d'Airain

Une entrée par jour, la plus récente en haut. Les numéros sont ceux du mod du pack (`airain-X.jar`).
À chaque mise à jour : supprimer `config/ftbquests/quests` avant de copier le nouveau `config`.

---

## 5 décembre 2026 — version 1.93.0

**La Forge à vapeur devient le magasin d'airain**
- Le plan impérial « Forge à vapeur » est refait en vraie usine : halle à toit en dents de scie, deux cheminées qui fument, chaufferie à moteur à vapeur de Create, château d'eau, quai de chargement, salle de contrôle en mezzanine, passerelles suspendues, et une moitié magasin avec trois allées doubles de racks.
- Seule la machine compte pour l'homologation (122 blocs : répartiteur, deux volants, banc de coulée, presse, réservoir). Le bâtiment autour est libre : modifiez-le à votre goût.
- Volant bleu : remplit le réservoir de Create jusqu'à la consigne (accroupi + clic droit sur le répartiteur, jusqu'à 64 000 mB). Le métal s'y soutire avec une pompe, pour les becs verseurs.
- Volant jaune : la forge coule les 43 pièces tout en airain (lingots, blocs, passerelles, charpente, tuyauterie, serrurerie, et le rouage d'airain pour 2 lingots) qui manquent dans les racks réservés de l'usine, le moins rempli d'abord, au prix exact de leur recette. Chaque pièce part sur le tapis et l'entonnoir la range. La presse doit tourner (vapeur).
- Le tapis ne s'imprime pas au canon : tendez une courroie entre les deux arbres posés par le schéma. Réservez chaque rack à son élément avec la clé de Create.
- Correction : le cœur du plan portait un mauvais identifiant, la forge ne pouvait pas être homologuée.
- Pour voir l'usine en créatif : `/place template airain:plans/forge_usine ~ ~ ~`.

## 4 décembre 2026 — version 1.92.1

**Plans décoratifs (maquettes à essayer)**
- Quatre grands ensembles déjà décorés, intégrés au mod : place impériale (49 × 49), gare impériale (65 × 29), esplanade de la Fondation (25 × 57), jardin d'hiver (33 × 33).
- Pour en faire apparaître un (opérateur, en créatif) : `/place template airain:decor/place_imperiale ~ ~ ~` (ou `gare_imperiale`, `esplanade_fondation`, `jardin_hiver`). Le coin nord-ouest se pose sur ta case ; l'ensemble s'étend vers l'est et le sud.
- Les mêmes ensembles restent disponibles comme schémas Create (`airain_decor_…`).

## 4 décembre 2026 — version 1.92.0

**Plus de KubeJS : tout est dans le mod**
- À la mise à jour : retirer les mods KubeJS et Rhino, supprimer le dossier `kubejs` de l'instance, puis supprimer `config/ftbquests/quests` avant de copier le nouveau `config`.
- Les objets du pack gardent leur identifiant (`kubejs:schema_cuivre`, `kubejs:ferraille`, l'huile…) : les mondes, quêtes, coffres et réservoirs existants restent valides.
- Structures, butins, recettes et textures sont dans le jar ; les données passent par un pack intégré toujours actif, au-dessus des autres mods, comme avant.
- Les scripts sont réécrits en Java : portails et Grands Chantiers, salles scellées, distributeurs protégés, créatures bannies, laboratoire de départ, sons d'ambiance, voie de l'Écho (Chœur, Wither, Cœur brisé), patrouilles, assauts de la balise, équipement par paliers, infobulles et diagnostic.
- Les données de partie gardées par KubeJS (laboratoire posé, réveils, rayon et victoires des balises, Cœur brisé déjà tombé) sont reprises au premier lancement. Les étapes de quête restent valides.
- Le diagnostic prévient en jeu si KubeJS est encore installé.

**Optimisation**
- Les scripts lançaient des commandes chaque seconde pour chaque joueur (sons d'ambiance, journal, balise) : ce travail se fait maintenant directement, sans passer par l'interpréteur JavaScript ni par les commandes.
- Les bannières de fondation ne relisent plus leur zone qu'une fois par seconde au lieu de vingt.
- Les anciennes textures d'interface de KubeJS, cachées par l'interface HD, sont retirées.

## 4 décembre 2026 — version 1.91.0

**Les quêtes des plans impériaux**
- Nouveau chapitre annexe « Les plans impériaux » : pour chaque machine, une quête pour trouver le plan (avec l'endroit où le chercher), puis une quête pour homologuer la machine. Une quête finale quand les cinq tournent.
- L'homologation valide la quête pour les joueurs présents ; celui qui était absent la valide par un clic droit sur le cœur.
- À la mise à jour : supprimer `config/ftbquests/quests` avant de copier le nouveau `config`.

## 4 décembre 2026 — version 1.90.1

**Mode d'emploi des machines**
- Au survol d'un plan impérial ou d'un cœur de machine : deux lignes qui disent comment la machine marche.
- Gare de triage : les noms à donner aux gares de destination (Minerai, Bois, Pierre, Vivres, Divers) sont écrits au survol du plan et du cœur, et rappelés au clic droit sur le cœur tant que la machine est incomplète.

## 4 décembre 2026 — version 1.90.0

**Les plans impériaux : cinq machines de l'Empire à rebâtir**
- Cinq plans à trouver, chacun avec la note de son ingénieur. Clic droit sur un plan : il donne le schéma de la machine pour le canon à schémas (le plan est gardé). Le plan sert ensuite à fabriquer le cœur de la machine.
- Le cœur compare la construction au schéma toutes les 2 secondes : il faut 90 % des blocs et toutes les pièces actives. Clic droit à main nue sur le cœur : état de la machine, ou le bloc qui manque et où. La première fois qu'elle est complète, la machine est homologuée et annonce les noms de l'équipe.
- **Lavoir n°3** (coffre du chauffeur, dans la foreuse) : chaque minerai versé dans le cœur (bloc, brut ou concassé) donne 3 lingots, parfois une pépite d'airain. Les deux ventilateurs du mur doivent tourner ; les lingots vont au tonneau.
- **Forge à vapeur** (coffres d'atelier des cités mécaniques) : la coulée d'airain entre dans le répartiteur et part vers trois sorties, chacune avec sa vanne : rouge pour les lingots, jaune pour les blocs, bleu pour la réserve liquide (soutirée au cœur). Accroupi + clic droit : la consigne de la réserve (0 à 16 000 mB), remplie en priorité.
- **Presse de la Monnaie** (coffres d'entrepôt des cités mécaniques) : un bloc d'airain devient un engrenage de Numismatics toutes les 2 minutes, tant que les deux balanciers tournent.
- **Raffinerie** (coffre de la nacelle du dirigeable) : 1 bloc de charbon + 250 mB d'eau donnent 250 mB d'huile de machine toutes les 15 secondes, brûleur à blaze surchauffé.
- **Gare de triage** (coffre du premier wagon, sur le viaduc) : un train arrêté à une gare de Create à moins de 24 blocs du poste est envoyé vers la gare qui porte le nom de sa cargaison (Minerai, Bois, Pierre, Vivres, Divers, ou en anglais), puis reprend son horaire.
- Les schémas sont dans `schematics/` (airain_plan_*.nbt). L'eau du bassin du lavoir est à verser à la main si le canon ne la pose pas.

---

## 4 décembre 2026 — version 1.89.0

**Lot 2 des retours (maquettes validées)**
- Fontaine d'airain refaite en entier et dessinée en code : socle de marbre noir, margelle de marbre blanc cerclée d'airain, fond fermé, eau qui suit l'octogone, colonne cannelée, vasque et quatre filets d'eau. Plus de textures étirées, manquantes ou superposées, et on ne voit plus le dessous à travers l'eau.
- Grand vitrail : un vrai cadre d'airain en épaisseur sur tout le pourtour, avec moulure et rivets ; de profil, on voit un châssis et plus une feuille. Le dessin ne change pas.
- Repère d'appairage : chaque curseur du pupitre a sa couleur (rouge, jaune, bleu, vert, violet, turquoise). Le récepteur ou le voyant lié porte une pastille émaillée de cette couleur, avec autant de points qu'un dé (1 à 6) ; elle disparaît quand le lien est défait.
- Titan foudroyé : plus aucune sphère. Torse en chaudière à pans coupés, membres en poutres-caissons, charnières aux articulations, épaules en plaques étagées, tête en cabine rivetée à visière. Même pose, même foudre, même salle des machines.
- Foreuse abyssale : la chaufferie est meublée (deux chaudières couchées sous les cheminées, foyers éteints, soute à charbon, conduite de vapeur, passerelle, poste du chauffeur, tonneaux, lampes).
- Dirigeable échoué : l'avant est planté dans le sol (hauteur calée sur le terrain le plus bas sous le nez, sites moins pentus), et plus de colonnes de terre sous la coque.

---

## 4 décembre 2026 — version 1.88.0

**Nouvelle giga-structure : la Roue relevée** (le rouage géant reste tel quel, à part)
- Une roue du Cœur de 260 blocs de diamètre, tombée pendant son transport, que l'Empire avait commencé à relever : déjà soulevée d'un côté, penchée, patinée au pied, cinq dents cassées.
- Au-dessus, le portique de relevage : deux tours en treillis d'airain évasées de 320 blocs, une double poutre-caisson au sommet avec un tablier d'ardoise praticable d'une tour à l'autre, deux chariots (un câble tendu jusqu'à l'œillet de la jante, l'autre rompu qui pend dans le vide).
- Dans une tour, le mât de l'ascenseur à crémaillère avec une échelle et un palier tous les 32 blocs. Au sommet de l'autre, la cabine du grutier (coffre, plaque « GRUE 2 · ARRÊT J.412 »).
- Au pied, le camp de chantier abandonné : quatre baraques (le chef de chantier avec son coffre et l'ordre « JOUR 412 · TOUS AU CŒUR » à côté de la porte, le dortoir, l'atelier, le magasin) et deux treuils à vapeur éteints.
- Le moyeu est creux comme celui du rouage géant : échafaudage jusqu'à la brèche, coffre au fond. Plaque « CŒUR · ROUE 3 ».
- La plus haute structure du monde : environ 330 blocs. Posée en diagonale pour tenir dans la portée d'une structure. Plaines, forêts, taïga, savane, désert et badlands.
- `/locate structure kubejs:roue_relevee`, et `roue_relevee` dans la tournée `/airain visite`.

---

## 3 décembre 2026 — version 1.87.0

**Corrections après le premier test en jeu**
- Blocs du mod bien orientés dans toutes les structures : quand une structure est posée tournée ou en miroir, appliques, garde-corps, horloges, plaques, panneaux, mobilier, tuyaux et poteaux indicateurs tournent maintenant avec elle (même chose pour les schémas de Create).
- Passe d'aplomb sur toutes les structures du pack : les blocs accrochés sans mur (échelles, pancartes, plaques) reçoivent un appui ou se retournent vers le mur, les bandes jaunes et lignes au sol ne sont plus enfoncées d'un bloc, les garde-corps d'airain bordent le vide au lieu de se dresser en travers, plus rien n'est posé devant les affiches (et plus d'affiche contre un rouage), et pas plus de deux boîtes à outils par petite pièce.
- Atelier de quartier : le toit en dents de scie est remis à l'endroit (la pente d'ardoise monte depuis la rue, le vitrage redescend derrière chaque faîtage), pignons pleins.
- Gare hors les murs : le wagon repose sur deux bogies posés sur la voie ; beaucoup moins de valises sur le quai et dans le wagon.
- Quêtes « Prendre place » et « Les vitraux au plomb » : bonne icône.
- Monte-charge : cabine de trois blocs de haut, avec un toit plein (on ne passe plus au travers).
- Pupitre de commande : accroupi + clic sur un curseur le libère (ses récepteurs et voyants se délient). Récepteur posé : clic droit = le curseur auquel il répond (et son nom) ; accroupi = il se délie. Récepteur en main : accroupi + clic droit dans le vide pour l'effacer.
- Cristaux de reflet nettement plus visibles : couleurs saturées et plus fortes, le gris tire vers l'argent (visible sur une armure claire comme sombre), le noir assombrit avec un liseré clair.
- Interrupteur à couteau : plus de déclic de levier, seulement le claquement métallique. Panneau à outils : la silhouette peinte ne se voit plus derrière un outil accroché.
- Grands vitraux : la tache de lumière au sol est retirée.
- Scènes Ponder : plus de « Format error » (pourcentages), les textes longs ne sortent plus de l'écran, et la scène du banc précise qu'on peut aussi l'entraîner par les côtés avec un rouage ou un grand rouage.

---

## 3 décembre 2026 — version 1.86.1

**Nouveautés : viaduc, indices des giga-structures, rues refaites**
- Nouvelle giga-structure : le viaduc ferroviaire de la grande ligne. Le mod cherche autour du point la direction où le terrain se creuse le plus entre deux rives, pose le tablier au ras de la rive la plus basse (tranchée sur l'autre), une pile en treillis tous les 48 blocs environ jusqu'au sol, des culées de pierre aux deux bouts. La travée au-dessus du point le plus bas a cédé : la locomotive pend à son attelage, le tender et deux wagons chargés (caisses, lingots, un coffre) sont restés derrière, un wagon gît au fond. Refusé si le creux fait moins de 18 blocs ou la traversée plus de 224. `/locate structure kubejs:viaduc_ferroviaire`
- Indices visuels sur les giga-structures existantes : trois paratonnerres de fortune câblés aux jambes du titan et une barricade réfractaire en arc devant lui ; œillets de levage, câbles (l'un jusqu'au sol, l'autre rompu) et plaque de matricule « CŒUR / ROUE 7 » sur le moyeu du rouage géant ; nacelle du dirigeable rangée en ordre (postes et sièges, table des cartes, caisses arrimées) ; trois câbles qui filent au fond du puits de la foreuse et un tambour de treuil.
- Rues des avant-postes et des cités refaites : bordure d'airain ciselé, grilles d'égout, réverbères impériaux en quinconce, conduite sur consoles avec vanne et manomètre, poteau indicateur au carrefour, rue barrée (grillage de chantier, feu éteint, bandes jaunes, tuyaux empilés : les travaux se sont arrêtés au Transfert).
- Abords contre la muraille refaits : dépôt de caisses (palettes, marquage de quai, grue à manivelle), ferraille d'automates démontés, appentis de réparation (établi d'airain, panneau à outils, enclume, meule, dépôt Create, suspension).
- Tournée d'inspection : `/airain visite` liste les 39 structures du pack (cliquables) ; `/airain visite <nom>` téléporte au-dessus de la plus proche ; `/airain visite suivante` enchaîne dans l'ordre (avant-postes, cités, stations, ruines, réfractaires, giga-structures, puis l'abri du Nether).
- Coup de neuf (lot 2) : manomètres au relais brisé, garde-corps d'airain au champ de bataille et à l'abri du Nether, appliques murales dans le laboratoire et l'entrepôt de Liam (ajouts seulement, dans les quatre climats).

---

## 3 décembre 2026 — version 1.85.0

**Nouveautés : avant-postes et cités refaits**
- Une gare hors les murs devant la porte nord de chaque avant-poste et de chaque cité : vraie voie Create, voie de garage avec un wagon abandonné, quai bordé de bandes jaunes et noires sous une marquise vitrée, salle des pas perdus avec bancs, valises oubliées et guichet (coffre). L'horloge de gare y est arrêtée à 4 h 12.
- Place de la fontaine refaite, avec le grand étendard et l'ordre général du Conseil affiché : « Jour 412 — Tous au Cœur ».
- Dortoir sur deux étages (lits, tonneaux, coffre) et marché sous verrière ; les distributeurs de pièces, de cartes et de plans restent accrochés sur trois côtés du marché.
- L'horloge de la tour de la cité est arrêtée à 4 h 12 (une horloge de gare figée sous les aiguilles, côté sud) ; un comparateur y lit toujours 4.
- Les cités mécaniques existent maintenant dans les quatre climats (tempéré, désert, froid, savane), comme les avant-postes. Les quêtes de la cité, l'atlas et la charte « Rebâtir » les reconnaissent toutes.
- Avant-postes et cités ne s'installent plus que sur un plateau : sites trop pentus, dans l'eau ou au niveau de la mer refusés.
- Refaits aussi, dans les quatre climats : l'atelier de quartier (toit en dents de scie vitré, forge, établis d'airain, presse, tour), le kiosque d'affichage des ordres, le château d'eau (cuve d'airain rivetée encore à moitié pleine, vanne, manomètre), le stand de tir (cabines, ligne de tir, cibles, sacs de sable), le grand marché (verrière en pavillon, lanternon, horloge arrêtée à 4 h 12, six distributeurs aux mêmes places) et la tour de guet (caillebotis, garde-corps, projecteur éteint).
- Les pièces retouchées par Liam (enceintes, tour d'horloge, entrepôt, salles scellées, laboratoire) sont gardées telles quelles.
- Coup de neuf avec les blocs du mod :
  - station d'observation n°2 : parquet d'ardoise, suspensions d'airain, bureau, chaises et étagères impériales, manomètre, garde-corps sur le ponton, feu de balisage ;
  - station des capsules : vitraux au plomb ambrés, appliques murales, chaise impériale ;
  - dirigeable : rambardes d'airain, hublots en vitrail bleu, suspension, chaise au livre de bord ;
  - laboratoire : appliques, manomètres près des conduites, chaise au pupitre. Ce sont des ajouts seulement : aucun bloc de la retouche de Liam n'est remplacé.
- Commandes de test : `/locate structure kubejs:avant_poste_tempere`, `kubejs:cite_mecanique`, `kubejs:cite_mecanique_desert`, `kubejs:cite_mecanique_froid`, `kubejs:cite_mecanique_savane`.

---

## 3 décembre 2026 — version 1.84.0

**Nouveautés : les ruines isolées refaites**
- Ossature et machines en airain patiné, murs et toits dans les matériaux du climat (tempéré : tuf, cuivre oxydé, sapin ; désert : grès, terre cuite, cuivre brûlé par le soleil ; froid : pierre, sapin, neige sur les toits ; savane : briques de boue, acacia, cuivre doré). Chaque ruine existe dans les quatre climats.
- Atelier en deux tailles : le petit atelier de quartier (fréquent : établi, tour mort, toit à moitié tombé, coffre une fois sur deux) et le grand atelier 12, celui des pages arrachées (plus rare : halle de 33 × 21, cheminée de briques, chaudière froide, grand volant, presse, ouvrier-automate effondré, cave sous une trappe avec le coffre).
- Réservoir : château d'eau de la voie ferrée, cuve de cuivre tombée et éventrée, flaque de boue, voie envahie, quai. Le coffre du chef de gare contient toujours sa carte, qui mène à l'avant-poste ou à la cité la plus proche.
- Conduite rompue : pylônes d'airain, conduite de cuivre rompue, vanne et manomètre figés, campement d'un voyageur. Elle est tournée vers la cité mécanique la plus proche : en la suivant, on y arrive. L'ancienne conduite retouchée par Liam reste en climat tempéré.
- Relais brisé n°9 : pylône de transfert de 24 blocs, bobine éventrée, ligne encore tendue d'un côté et retombée au sol de l'autre, sol froid de calcite et de sculk, poste de contrôle en airain avec le pupitre « Incident » (même livre, la quête « La ligne rompue » le reconnaît) et le coffre. Les cristaux d'Écho qui poussent sur le métal se récoltent : un amas cassé sans toucher de soie donne parfois un fragment de résonance (de quoi aider à apaiser le relais au diapason).
- Toutes les structures du pack (avant-postes, cités, stations, laboratoire, fronts, camps, ruines) passent aux matériaux du mod : le cuivre devient de l'airain au même stade de patine (murs, grilles, barreaux, échelles, portes, trappes, dalles), et les toitures de cuivre (escaliers, bardeaux) deviennent de l'ardoise du mod. Restent en cuivre : les ampoules, le minerai, les boîtiers et vannes de Create.
- Commandes de test : `/locate structure kubejs:ruine_atelier_grand`, `kubejs:ruine_atelier_desert`, `kubejs:ruine_reservoir_froid`, `kubejs:ruine_conduite_savane`, `kubejs:relais_brise`.

---

## 3 décembre 2026 — version 1.83.0

**Nouveautés**
- Trois nouvelles giga-structures, construites bloc par bloc comme le rouage géant, chacune tournée au hasard et patinée (le pied rougit, trous d'usure) :
  - Dirigeable impérial échoué : 190 blocs de long, le nez enfoncé dans le sol, l'enveloppe de toile crevée sur la carcasse d'airain, quatre moteurs (une hélice tordue), empennage dressé ; coffre dans la nacelle de commandement (porte sur le flanc).
  - Foreuse abyssale : derrick en treillis de 110 blocs couronné d'une roue-rouage, puits de 15 blocs de large jusqu'au fond du monde avec escalier en spirale et anneaux de cuvelage ; tête de forage au fond avec un coffre rare (cristal de reflet spécial) ; salle des chaudières avec un coffre, cheminées, réservoirs.
  - Automate titan foudroyé : colosse à genoux de 130 blocs, poing au sol, bras arraché gisant à côté, œil qui luit encore, brûlures de foudre ; salle des machines dans le torse (coffre rare), accès par un pilier avec échelle et une trappe dans le dos.
- Adaptées au relief de Tectonic : site refusé si trop pentu, dans l'eau, ou si le sommet dépasserait la limite de construction (lue dans le monde : 320, ou 640 avec la grande hauteur) ; fondations prolongées jusqu'au sol, terrain dégagé sous les bâtiments, terre amoncelée sous l'épave.
- Placement : les quatre giga-structures partagent une même grille (au plus une par carré d'environ 1 150 blocs de côté, jamais deux voisines, loin des cités). Commandes de test : `/locate structure kubejs:dirigeable_echoue`, `kubejs:foreuse_abyssale`, `kubejs:titan_foudroye`, `kubejs:rouage_geant`.

---

## 3 décembre 2026 — version 1.82.1

**Corrections**
- Rouage géant adapté au relief de Tectonic : il sonde 15 points de son emprise et refuse les pentes de plus de 36 blocs, l'eau, et les sites où son sommet dépasserait la limite de construction. Sous le bord le plus bas, de la terre s'amoncelle là où le terrain se dérobe : il ne flotte plus.

---

## 3 décembre 2026 — version 1.82.0

**Nouveautés**
- Giga-structure « le rouage géant » : un rouage d'airain de 236 blocs de diamètre, planté au tiers dans le sol et penché, dont le sommet monte environ 165 blocs au-dessus du sol. Jante fracturée, 3 à 5 dents brisées, axe cassé en biseau, trous d'usure, patine qui rougit vers le pied, lierre et chaînes qui pendent, mousse, sillon de terre retournée et morceaux de dents à moitié enterrés autour. Chaque rouage est différent (orientation, inclinaison, fracture, dents cassées).
- Le moyeu est creux : une brèche sur une face mène à une salle annulaire avec un coffre ; un échafaudage de pillards (pilier, échelle et passerelle) y monte depuis le sol. Un second coffre attend sur la dent intacte la plus haute, avec un cristal de reflet spécial garanti.
- Rare : au plus un par carré de 1 500 blocs de côté environ (au moins 640 blocs entre deux), en plaines, forêts, taïgas, savanes, déserts, badlands, collines et cerisiers, jamais dans l'eau ni près d'une cité mécanique. Commande pour le trouver en test : `/locate structure kubejs:rouage_geant`.

---

## 3 décembre 2026 — version 1.81.1

**Nouveautés**
- Chapitre des Arcanes : quête optionnelle « Reflets » (après l'appareil d'enchantement) ; récompense : un rouage et un cristal violet.
- EMI : les 20 cristaux de reflet apparaissent dans les recettes de la table de forge (cristal, objet enchanté, résultat).

**Corrections (revue du code)**
- Quêtes : 57 identifiants des chapitres « Les ateliers de l'Empire » et « Le réseau ferré de l'Empire » commençaient par 8 à F, que FTB Quests ne sait pas lire (quêtes, tâches ou récompenses cassées) ; tous remplacés. Pense à supprimer `config/ftbquests/quests` avant de copier le nouveau `config`.
- Compteur de cadence : des compteurs posés en cercle (chaque sortie dans l'entrée du suivant) pouvaient planter le serveur ; ils refusent maintenant l'objet.
- Fontaine : clic droit sur une fontaine abîmée (centre manquant) sans erreur.
- Carton de motif : les blocs sans objet (feu, portail, tête de piston…) ne sont plus enregistrés, pour ne pas être reposés gratuitement.

---

## 3 décembre 2026 — version 1.81.0

**Nouveautés**
- Compteur de hauts faits : armes, outils, pièces d'armure et boucliers se souviennent de ce qu'ils ont vécu. Armes : créatures vaincues et boss abattus (coup direct, trident lancé, flèche de l'arc ou de l'arbalète tenus ; en coopération, chaque joueur qui a frappé un boss le compte sur l'arme qu'il tient). Outils : blocs extraits, dont minerais (le marteau-pilon compte chaque bloc de sa zone). Armures : dégâts arrêtés par l'armure, répartis sur les pièces portées, et boss affrontés (à 48 blocs à sa mort). Boucliers : coups parés et dégâts arrêtés.
- Titres sous le nom de l'objet, en police impériale, à la couleur de leur rang (airain terni, airain neuf, or, cramoisi, pourpre) : Sentinelle, Légionnaire, Centurion, Tribun, Légat (victimes) ; Brise-Colosse, Fléau des Titans, Main de l'Empire (boss) ; Terrassier, Sapeur, Foreur, Tunnelier (blocs) ; Garde, Rempart, Bastion, Citadelle (dégâts amortis) ; Régicide pour l'arme qui abat l'Empereur, en dégradé cramoisi-or animé avec un éclat. Un nouveau titre s'annonce au-dessus de la barre, avec un son (fanfare à partir du rang cramoisi).
- Bulle d'aide : registre « Hauts faits » avec une icône par ligne (épée, crâne, pioche, écrou, bouclier, engrenage, couronne brisée) ; Maj : boss par leur nom et prochain titre avec ce qu'il manque.
- Banc d'entretien : deux objets identiques fondus additionnent leurs hauts faits.
- Livre de l'ingénieur : chapitre « Reflets et hauts faits ».
- Tag `airain:feats/bosses` (inclut `#c:bosses`) : les boss reconnus, que le pack peut compléter.

---

## 2 décembre 2026 — version 1.80.0

**Nouveautés**
- Compteur de cadence : ce qui entre à l'arrière (tapis, goulotte, entonnoir, bras, tuyau) ressort à l'avant, et bloque si la sortie est pleine. Fenêtre avec le total et la cadence par minute, cadran de cadence ; source de liaison d'affichage (par minute, par heure estimée, total) ; accroupi + clic droit : remise à zéro ; comparateur à 15 tant que ça passe.
- Fontaine d'airain (3 × 3, posée d'un coup) : bassin de marbre, colonne, vasque d'airain, rideaux d'eau animés à la couleur de l'eau du biome, éclaboussures et murmure de l'eau ; clic droit : l'eau coule ou s'arrête.
- Livre de l'ingénieur : chapitre « Compteur et fontaine » ; chapitre des ateliers : quête optionnelle « Les halls de l'Empire ».
- Scènes Ponder (touche W) : salle de contrôle (pupitre, récepteur, voyant et ses trois états), compteur de cadence, relais cinétique, surcompresseur et allégeur, banc d'entretien, projecteur de chantier, machines de l'Écho (sourcelink mécanique, turbine, condenseur, diffuseur).
- Nouveau chapitre annexe « Le réseau ferré de l'Empire » (9 quêtes, après la gare impériale du chapitre IV) : ligne de l'avant-poste, aiguillages et signaux, tableau des départs, train de fret, wagon-citerne, mesure du déchargement (compteur et voyant), voiture impériale (optionnelle), trois gares, réseau impérial.
- Cristaux de reflet : à la table de forge (cristal à la place du gabarit, objet enchanté au centre), le cristal colore le reflet d'enchantement de l'objet et se consomme. 15 couleurs de colorant (le noir et le gris assombrissent l'objet au lieu de l'éclairer ; le violet rend le reflet d'origine) et 5 cristaux spéciaux en dégradé qui défile avec le reflet : Braise (jaune, orange, rouge), Abysse (bleus), Aurore (rose, violet), Éclipse (blanc → noir → blanc) et Prisme (toutes les couleurs). Visible dans l'inventaire, en main, au sol, sur l'armure et les élytres portées ; ligne « Reflet » dans la bulle d'aide.
- Fabrication à l'appareil d'enchantement d'Ars Nouveau, amas d'améthyste au centre : 2 colorants + 1 gemme de source pour les classiques ; ingrédients rares pour les spéciaux (Prisme : les 4 autres cristaux spéciaux + une étoile du Nether).
- Icônes des cristaux : gemme ronde à facettes (lumière par facette, une couleur par facette pour le Prisme) ; les cristaux brillent d'un reflet doux de leur propre couleur.
- Nom des objets à reflet coloré (renommés ou non, avant ou après le cristal) : couleur du reflet (dégradé qui défile pour les spéciaux, vague blanc-gris pour l'Éclipse), police impériale et éclat qui balaie le nom ; dans la bulle d'aide et au-dessus de la barre d'objets. Le cristal violet rend le nom normal.

---

## 1er décembre 2026 — version 1.76.0

**Nouveautés**
- Horloge de gare : suspendue sous un bloc, deux cadrans, aiguilles à l'heure du jeu ; un comparateur lit l'heure affichée (1 à 12).
- Voyant d'alerte (au mur ou au sol) : lit une liaison d'affichage de Create, une ligne d'un tableau émaillé (clic droit sur le tableau avec le voyant), un signal de redstone ou un curseur de pupitre. Deux seuils (attention, alarme), sens « trop bas » ou « trop haut », trois états avec chacun sa couleur (16) et son effet (éteint, fixe, lent, rapide, pulsé) ; alarme si aucune valeur n'arrive pendant le délai réglé ; comparateur 0, 7 ou 15 ; son d'alarme au choix ; bouton de test ; valeur et état aux lunettes.
- Plaque de dédicace : au mur, les plaques voisines n'en font qu'une (4 blocs au plus) ; deux lignes gravées, finition (neuve, ternie, vieillie, rouge), lettres nues ou émaillées (noir, rouge), filet double, simple ou aucun, rivets ou non.
- Livre de l'ingénieur : chapitre « Horloges, voyants et plaques » ; chapitre des ateliers : quête optionnelle « Signaux ».

---

## 1er décembre 2026 — version 1.75.0

**Nouveautés**
- Nouveau chapitre annexe « Les ateliers de l'Empire » (21 quêtes, après le laminoir) : fil d'airain, puis cinq branches (outils, carrelage, mobilier, vitraux, salle de contrôle) et une quête de clôture. Il couvre la clé d'airain, l'huile de machine, le marteau-pilon, le projecteur de chantier, le relais cinétique, le cordeau, la carte de motif, la table du carreleur, le mobilier impérial, les vitraux et la table du vitrier, le pupitre, le récepteur, l'interrupteur à couteau, le panneau à outils et le tabouret ; deux records optionnels (un sol à motif, l'art du tailleur).
- Livre de l'ingénieur : deux chapitres, « Les outils de l'Empire » (marteau-pilon et huile, clé d'airain, projecteur, relais cinétique) et « Le carrelage » (cordeau, carte de motif, table du carreleur).

**Changements**
- Le fil d'airain sert désormais ailleurs qu'au téléphérique : vitraux au plomb (fil au lieu de la pépite), récepteur analogique, interrupteur à couteau, pupitre de commande, suspension d'atelier (fil au lieu de la chaîne), manomètre et boîte d'appel.
- Table du vitrier : le plomb se fournit en pépites ou en fil d'airain (un fil vaut quatre pépites) ; l'étiquette devient « Plombs ».
- Livre de l'ingénieur : chapitres rangés dans l'ordre où on les rencontre en jouant, les paires côte à côte (gardien et ses modules, armure et armes de chaque rang…).
- L'huile de machine indique tous ses usages : banc d'entretien, désenchanteur, marteau-pilon.
- Récepteur analogique plus discret : posé au sol, c'est une dalle de la hauteur d'un comparateur (cadran couché, bobine, filament) ; posé contre un mur, une plaque murale fine (cadran rond, bobine dessous, filament au sommet) qui alimente aussi le bloc qui la porte. Les récepteurs déjà posés deviennent des dalles.

---

## 29 novembre 2026 — version 1.74.2

**Changements**
- Monte-charge : mât jusqu'à 128 blocs (32 auparavant) ; les étages au-delà de 32 blocs du treuil n'étaient pas vus.

---

## 29 novembre 2026 — version 1.74.1

**Corrections**
- Monte-charge : un étage est reconnu même quand sa passerelle est posée en haut du bloc juste en dessous (même niveau de sol), et sur toute la largeur de la cabine (au milieu ou sur un côté) ; seul le rez-de-chaussée était trouvé.

---

## 29 novembre 2026 — version 1.74.0

**Ajouts**
- Pupitre de commande (3 blocs) : caisson d'ardoise et pilastres d'airain, plan incliné à six glissières (manettes à poignée rouge, étiquettes émaillées, voyants), fronton de noyer à trois cadrans. Chaque curseur va de 0 à 15 : clic à la hauteur voulue sur la glissière, ou molette en la visant.
- Récepteur analogique : clic droit sur une glissière du pupitre avec le récepteur en main pour l'appairer (sinon le premier curseur libre ; un nom donné à l'enclume s'affiche avec le curseur), puis on le pose où l'on veut : il rend la puissance du curseur, à 128 blocs au plus, dans la même dimension. Cadran à aiguille, filament allumé. Cassé, il garde son appairage.
- Interrupteur à couteau : levier mural (puissance 15), lame d'airain à poignée isolée, isolateurs de porcelaine, bandeau de danger ; claquement et étincelles à la fermeture.
- Panneau à outils : trois places ; clic droit pour accrocher, main vide pour décrocher ; la silhouette de l'outil reste peinte derrière ; les panneaux voisins se raccordent.
- Tabouret d'atelier : assise de cuir capitonné, on s'y assoit.
- Chapitre « Contrôle » dans le livre de l'ingénieur ; recettes à l'établi.

---

## 29 novembre 2026 — version 1.73.1

**Ajouts**
- Grands vitraux : le soleil traverse le verre et dessine le vitrail en couleur sur le sol de la salle, côté ombre ; la tache s'allonge le matin et le soir, raccourcit à midi, glisse avec le soleil, disparaît la nuit et pâlit sous la pluie ; il faut que le ciel soit visible devant le vitrail. Un seul niveau de sol (sous la baie), pas d'ombre des objets. Réglage pour la couper : `stainedGlassLight` dans `config/airain-client.toml`.

---

## 29 novembre 2026 — version 1.73.0

**Ajouts**
- Table du vitrier : plateau de verre éclairé, râtelier de feuilles de verre, noyer et airain. On y compose un grand vitrail de 1 × 1 à 6 × 6 blocs :
  - mode Couches : jusqu'à six couches empilées comme sur une bannière (fond, bordure, croix, sautoir, losange, disque, médaillon, chevron, pals, chef, base, parti, coupé, bande, et les emblèmes rouage, couronne, flamme, marteaux, étoile, double rouage, dirigeable), chacune dans l'une des 16 couleurs ;
  - mode Scènes : sept scènes de l'Empire (rouage impérial, couronne, flamme du fourneau, ingénieur, étoile à huit branches, double rouage, dirigeable), quatre couleurs réglables ;
  - aperçu en direct ; coût : une vitre par bloc et une pépite d'airain pour deux blocs ; le vitrail apparaît dans la sortie dès que les matières suffisent.
- Grand vitrail : un seul objet qui garde son dessin et se pose d'un coup, face au joueur, sur toute la baie (coin bas gauche sur la case visée) ; plombs entre les couleurs, losanges de plomb dans les fonds, bordures en segments, cadre doré sur le pourtour ; casser un bloc retire toute la baie et rend l'objet.
- Recette de la table : trois vitres ; plaque d'airain, lampe à redstone, plaque d'airain ; planches de chêne noir aux pieds.

---

## 29 novembre 2026 — version 1.72.1

**Corrections**
- Petits vitraux : les baguettes du cadre se suivent d'un bloc à l'autre sans marque aux raccords ; plus de faces superposées sur les bords (scintillement sur le dessus du cadre).

---

## 28 novembre 2026 — version 1.72.0

**Ajouts**
- Petits vitraux : 16 couleurs, plombs à losanges ou à carreaux, verre teinté légèrement texturé qui laisse voir au travers. Panneau fin posé face au joueur ; les vitraux voisins dans le même plan se raccordent, de n'importe quelle couleur, et le cadre doré ne reste que sur le pourtour de la baie.
- Recettes : 8 vitres teintées autour d'une pépite d'airain donnent 8 vitraux à losanges ; tailleur de pierre : losanges ↔ carreaux. Chapitre « Vitraux » dans le livre de l'ingénieur.

---

## 28 novembre 2026 — version 1.71.3

**Ajouts**
- Trophée de vitesse : la tige de breeze, posée sur un socle, donne Vitesse à toute l'équipe (Vitesse II sur un socle sacré) ; gravée : nage 50 % plus rapide.

**Changements**
- Trophée de feu gravé : vos coups n'enflamment plus (gênant pour les endermen) ; à la place, dans la lave on y voit clair et on y nage plus vite.
- Livre de l'ingénieur : la tige de breeze dans la liste des trophées.

---

## 28 novembre 2026 — version 1.71.2

**Changements**
- Balise de défense : assaut renforcé pour le chapitre VII, en cinq vagues (à deux : environ 9, 14, 15, 12 et 16 ennemis) ; 4e vague menée par un centurion à vapeur, 5e par deux centurions et leur escorte, tous sous Force I. Un quart d'ennemis en plus à chaque victoire, jusqu'au double. Quête, bulle d'aide et livre de l'ingénieur à jour.

---

## 27 novembre 2026 — version 1.71.1

**Changements**
- Armoire impériale : 9 sets d'armure (rangées casques, plastrons, jambières, bottes, une case n'accepte que sa pièce) ; un bouton sous chaque colonne échange en un clic l'armure portée et celle de la colonne, pièce par pièce (set complet, incomplet ou sans armure). Malédiction du lien respectée.

**Corrections**
- Étagère impériale : les objets posés sont tournés vers l'avant.
- Balise de défense : les ennemis de chaque vague sont suivis dès leur arrivée dans le monde et comptés un par un (la vague comptait comme gagnée alors qu'ils venaient d'apparaître) ; une vague vidée dans les premières secondes n'est plus une victoire : l'assaut s'arrête sans récompense, avec un message, et la raison du retrait de chaque créature est notée dans le journal du serveur.

---

## 27 novembre 2026 — version 1.71.0

**Ajouts**
- Mobilier impérial en noyer sombre, airain, cuir rouge capitonné et marbre veiné d'or (livre de l'ingénieur, « Mobilier ») :
  - Chaise : clic droit pour s'asseoir.
  - Fauteuil de commandement : deux blocs, dossier haut à oreilles, accoudoirs cloutés, couronne d'airain ; on s'y assoit.
  - Banc : se raccorde à gauche et à droite, coussin continu, joues aux bouts et une paire de pieds tous les trois blocs ; on s'y assoit.
  - Table : se raccorde dans les quatre sens (longues tables, grandes tables), incrustation de marbre continue, filet d'airain et pieds seulement sur le pourtour.
  - Bureau : 9 cases ; deux bureaux côte à côte forment un bureau de deux blocs (niche commune, grand tiroir central, sous-main continu, lampe et encrier) qui ouvre 18 cases.
  - Étagère : deux niveaux de trois places ; clic droit avec un objet pour le poser, main vide pour le reprendre ; les objets se voient.
  - Armoire : deux blocs, deux portes à panneaux, 27 cases.
- Recettes à l'établi (planches de chêne noir, laine rouge ou cuir, pépites et plaques d'airain, marbre poli, coffre).

---

## 26 novembre 2026 — version 1.70.3

**Corrections**
- Table du carreleur : le curseur de taille se règle en le faisant glisser, plus seulement au clic.
- Valeurs alignées : la taille du motif est calée à droite du curseur, sans toucher l'intitulé (« Size ») ; le nombre de cases est centré entre « − » et « + » (« Cells »).

---

## 26 novembre 2026 — version 1.70.2

**Ajouts**
- Table du carreleur : quatre nouveaux motifs, en sol et en plafond : Médaillon, Anneau, Cadres, Damier pointé (couleur A, couleur B, accent ; taille des cases 1 à 3).
- Liste des motifs défilante à la molette (huit lignes visibles), avec une barre fine à droite.

**Changements**
- Motifs revus : diagonales et chevrons plus nets, pavés décalés et appareil avec joints, rosace à huit pétales et anneau, cabochons à la place de la vannerie.
- Soubassement et frise ne se répètent plus sur toute la hauteur : ils restent en bas du mur, le reste est en couleur A.

---

## 26 novembre 2026 — version 1.70.1

**Changements**
- Table du carreleur en relief : socle et montants en bande d'airain, caisson d'ardoise en retrait d'un pixel, bordure du plateau un pixel plus bas sous un damier de marbre en relief, équerre d'airain posée dessus ; à l'avant, deux tiroirs qui ressortent, poignées et bords de cartons ; sur les côtés, un échantillon de damier serti.

---

## 26 novembre 2026 — version 1.70.0

**Ajouts**
- Table du carreleur : générateur de motifs pour qui ne veut pas construire d'échantillon. Onglet Création : type (sol, mur, plafond) au bouton, motif tout fait dans la liste, blocs des rôles (couleur A, couleur B, accent selon le motif, bordure si cochée), réglages, nom, aperçu en direct ; « Print » écrit le motif sur un carton vierge.
- Réglages propres à chaque motif : taille des cases (1 à 4) pour les motifs simples, taille du motif pour les complexes (rosace, losanges, caissons…), redessinés à la taille choisie. Bordure à cocher (largeur 1 à 3) : elle fait le tour de la zone tracée au cordeau, quelle que soit sa taille, le motif se répète à l'intérieur (au mur, aussi en haut et en bas).
- Motifs : sols (damier, chevrons, pavés décalés, losanges, bandes, diagonales, rosace, vannerie), murs (appareil, soubassement, pilastres, frise, damier, bandes, diagonales), plafonds (caissons, poutres croisées, grille, damier, rosace, losanges).
- Onglets Sols, Murs, Plafonds : 36 cartons chacun, rangés selon leur type (un carton pris sur un échantillon y va aussi : une couche à plat = sol, une couche debout = mur). Table partagée ; cassée, elle garde son contenu dans l'objet.
- Carton de motif : bulle d'aide avec un aperçu miniature ; clic droit dans le vide avec un carton imprimé : fenêtre d'aperçu en 3D (glisser pour tourner, molette pour zoomer, flèches pour un quart de tour).
- Recette : marbre blanc, marbre noir, marbre blanc ; plaque d'airain, établi, plaque d'airain ; plaque d'airain, carton de motif, plaque d'airain. Page dans « Outils de chantier ».

---

## 26 novembre 2026 — version 1.69.10

**Changements**
- Textures d'objets revues : plaque d'airain (forme des plaques de Create), lingot et pépite (formes d'origine) en airain à patine rouge, ombres et reflets rouge impérial ; câble d'airain en brins verticaux sur son tambour ; rouage brisé (kubejs) avec des dents carrées ; nacelle du téléphérique suspendue à son câble, vitres et contour.
- Portillon de passerelle : objet en 3D comme le reste des passerelles (le portillon seul, recentré).
- Mise à jour : le jar, et le dossier `kubejs` côté joueurs (texture du rouage brisé).

---

## 26 novembre 2026 — version 1.69.9

**Ajouts**
- Carton de motif : on construit un échantillon à la main, on prend ses deux coins au carton (les blocs visés eux-mêmes), accroupi + molette pour régler l'épaisseur, puis un clic droit l'enregistre : jusqu'à 32 × 16 × 32, avec l'état complet de chaque bloc (sens des marches, axe des bûches, dalles…) ; l'air compte comme « ne rien poser ». Clic gauche : effacer la sélection, puis le motif. L'infobulle donne la taille et la liste des blocs à prévoir. Recette sans forme : quatre papiers, une plaque d'airain, un colorant noir (quatre cartons).
- Cordeau + carton dans l'autre main : le motif part du piquet A et se répète dans les trois directions ; aperçu des vrais blocs en transparence (jusqu'à 1 000 cases) ; accroupi + clic droit tourne le motif d'un quart de tour, les états tournent avec. Pose exacte des états enregistrés, cases vides seulement, blocs pris dans l'inventaire ; s'il en manque, la liste s'affiche et les piquets restent.
- Cordeau : accroupi + molette, deux piquets posés, fait avancer ou reculer d'un bloc la face de la zone regardée (hauteur en regardant en haut ou en bas). Volumes jusqu'à 32 de côté (16 384 cases), plein ou en contour (enveloppe) ; au plus 4 096 blocs par clic, un autre clic droit continue.

---

## 25 novembre 2026 — version 1.69.8

**Corrections**
- Marteau-pilon : le seau d'huile est reconnu. Un seau ne se vide que d'un coup : le marteau prend les 1 000 mB, rend le seau vide et garde le surplus dans sa réserve (visible dans l'infobulle), utilisé aux coups suivants.

---

## 25 novembre 2026 — version 1.69.7

**Changements**
- Cordeau de maçon : accroupi + clic droit change le mode (plein ou contour), Ctrl + clic droit aussi ; annuler se fait au clic gauche. Avec l'accroupissement réglé sur Ctrl, les deux gestes se confondaient et le cordeau ne pouvait pas être annulé.

---

## 25 novembre 2026 — version 1.69.6

**Changements**
- Cordeau de maçon : un clic gauche, cordeau en main et piquets plantés, ramasse le cordeau (efface les piquets et l'aperçu) sans frapper ni casser de bloc. Accroupi + clic droit annule toujours aussi. La barre d'action le rappelle pendant le tracé.

---

## 25 novembre 2026 — version 1.69.5

**Changements**
- Marteau-pilon : Ctrl + clic droit fait un petit déclic sec (plus aigu en passant au 5 × 5) au lieu du bruit de piston.
- Renforts de rayonnage : au-delà de 999, les quantités s'écrivent en milliers (256 890 devient 256k, puis 1M au-delà du million) ; le cadenas ne chevauche plus le nombre.

**Ajouts**
- Clé à molette d'airain : accroupi + clic droit sur un muret (tout matériau), une barrière, une vitre ou des barreaux relie ou délie le côté visé (clic sur le dessus : le côté le plus proche du point visé). Le poteau central du muret suit, comme en vanilla.

**Corrections**
- Projecteur de chantier : la clé le fait pivoter d'un quart de tour, quelle que soit la face cliquée (avant, seulement par le dessus).

---

## 25 novembre 2026 — version 1.69.4

**Corrections**
- Surcompresseur : la clé de Create (et la clé d'airain) le tourne et, accroupi, le ramasse comme les machines de Create ; avant, elle n'avait aucun effet dessus.
- Relais cinétique et surcompresseur : un surcompresseur ne prend plus le relais pour cible (ni émetteur ni récepteur). Sa capacité venant de l'émetteur, c'est le vrai générateur, côté émetteur, qu'il faut surcompresser ; l'effet traverse alors le relais.
- Relais cinétique : un réseau récepteur surchargé (arrêté par Create) ne pèse plus sur le réseau de l'émetteur ; seule la partie surchargée s'arrête.

---

## 25 novembre 2026 — version 1.69.3

**Ajouts**
- Relais cinétique d'airain : fait passer la rotation de Create d'une dimension à l'autre. Cage d'arêtes noir netherite à rivets d'airain, cœur d'obsidienne à fentes violettes, œil de l'Ender sur la face avant ; l'arbre entre par l'arrière, dans un creux, sans dépasser du bloc.
- Clic droit à main vide : émetteur (œil vert) ou récepteur (œil violet) ; l'œil se ferme quand rien ne tourne. Canal de 1 à 99 réglé sur les côtés comme sur les machines de Create. Posé contre un arbre, l'arrière se colle à lui.
- Chaque récepteur du canal rend la rotation de l'émetteur à la même vitesse, dans n'importe quelle dimension. Ce que tirent ses machines pèse sur le réseau de l'émetteur, plus 10 % de perte ; un réseau d'émetteur surchargé arrête ses récepteurs. Un émetteur par canal, autant de récepteurs que voulu ; les deux côtés doivent être chargés. Les lunettes de l'ingénieur montrent le mode, le canal et la liaison.
- Recette à l'établi mécanique, sur le schéma du transmetteur d'énergie : obsidienne, deux arbres, quatre perles de l'Ender, deux mécanismes de précision, deux plaques d'airain, un œil de l'Ender. Page dans « Outils de chantier ».

---

## 24 novembre 2026 — version 1.69.2

**Ajouts**
- Cordeau de maçon : le bloc à poser se tient dans l'autre main. Clic droit sur un bloc pour planter le piquet A, puis le piquet B ; les cases prévues s'affichent en fil d'airain (visible seulement par celui qui tient le cordeau), et pendant le choix du piquet B l'aperçu suit la case visée avec le nombre de blocs. Clic droit encore : la pose, uniquement dans les cases vides (air, herbe, eau), avec les blocs de l'autre main puis de l'inventaire. S'il en manque, il pose ce qu'il a, le dit, et garde les piquets pour compléter.
- Ligne droite de 64 blocs ou plan de 16 × 16 au plus, au sol, au plafond ou en mur. Ctrl + clic droit : mode plein ou contour. Accroupi + clic droit : annuler. Recette : une plaque d'airain, deux ficelles et un colorant rouge, un lingot d'airain.
- Projecteur de chantier : tête orientable sur une lyre, entraîné par un arbre de Create par-dessous. Dès qu'il tourne sans surcharge, il s'allume (lumière 15) et aucun monstre n'apparaît naturellement à moins de 16 blocs ; arrêté, la lentille s'éteint. Posé, il éclaire dans la direction où regarde le joueur ; la clé le tourne. Recette : quatre plaques d'airain, une lampe de redstone, deux vitres, une roue dentée, un carter d'andésite.
- Règlement des armes impériales : pages du cordeau et du projecteur dans « Outils de chantier ».

---

## 24 novembre 2026 — version 1.69.1

**Ajouts**
- Clé à molette d'airain : même modèle 3D que la clé de Create, retexturée airain, manche noir et molette rouge impérial. Elle garde toutes les fonctions de la clé de Create (rotation et démontage des machines, ramassage accroupi, réglages des gardiens, fondations et grands étendards) et Create la reconnaît comme sa propre clé.
- Sur les blocs que Create ignore : clic droit pour les faire tourner (bûches et piliers d'axe en axe, blocs orientés dans les six directions, escaliers, coffres simples, panneaux en 16 crans), accroupi + clic droit pour changer leur forme (angles d'escalier, haut ou bas, dalle haute ou basse, charnière de porte, levier ou bouton au sol, au mur ou au plafond). La barre d'action affiche le nouvel état. Les blocs doubles (lits, portes, grandes plantes) ne tournent pas, et un bloc qui ne tiendrait pas dans la nouvelle position reste comme il est.
- Recette à l'établi : une clé de Create au centre, deux plaques d'airain sur les côtés, un lingot d'airain dessus, un mécanisme de précision dessous. Page dans « Outils de chantier ».
- Loupe de la couronne (touche H) : pendant le zoom, une plaque en bas de l'écran donne le nom de la cible, sa distance, sa hauteur par rapport au joueur et sa vie.
- Clic gauche pendant le zoom : la cible (créature ou bloc, jusqu'à 160 blocs) est marquée pendant 8 s, elle brille à travers les murs pour tous les joueurs et une colonne de lumière monte d'elle. Chaque joueur reçoit le message avec la distance et la direction vues depuis sa position (« Liam marked Zombie (34 m, north-east) »). Le clic ne frappe pas pendant le zoom ; une marque par seconde au plus.

---

## 24 novembre 2026 — version 1.69.0

**Ajouts**
- Marteau-pilon d'airain : creuse en 3 × 3 sur la face visée (accroupi : un seul bloc), tout ce que minent la pioche et la pelle, niveau diamant, 2 400 coups. Autour du bloc visé, il ne casse que les blocs aussi durs ou moins durs, jamais les blocs à inventaire ; enchantements de pioche, protections et usure appliqués à chaque bloc.
- Ctrl + clic droit : mode 5 × 5, la tête passe à l'airain rouge impérial. Chaque bloc cassé coûte 20 mB d'huile de machine prise sur le joueur (réserve du marteau, seaux, réservoirs, sacs à dos où qu'ils soient portés, burettes ; le reste d'une burette entamée reste dans la réserve). Sans assez d'huile, le coup se fait en 3 × 3.
- Recette à l'établi : deux plaques et un bloc d'airain, un mécanisme de précision, un arbre de Create. Réparation à l'airain (enclume ou banc d'entretien).
- Règlement des armes impériales : nouvelle section « Outils de chantier », page du marteau-pilon.

---

## 23 novembre 2026 — version 1.68.22

**Changements**
- Briques réfractaires (objet, bloc et haut fourneau) passées de l'anthracite au brun magnésie : l'anthracite se confondait avec l'ardoise. L'airain, l'émail et le feu ne changent pas.

---

## 23 novembre 2026 — version 1.68.21

**Corrections**
- Résonateur du Grand Relais : tant que l'Empereur est vivant, le Cœur d'Airain ne peut plus y être posé (message « Le Cœur bat encore »). Avant, on pouvait choisir la fin Écho sans avoir combattu l'Empereur, et le Cœur repris du résonateur revenait éteint.

---

## 23 novembre 2026 — version 1.68.20

**Corrections**
- Plancher technique, passerelle à portillon et borne à deux flèches poussés par un piston ou une machine de Create : leur contenu (tuyau, câble…), le portillon ou la seconde flèche ne tombent plus en plus du bloc déplacé (ils étaient doublés).
- Pioche de l'Écho : les repères lumineux de l'écholocation ne restent plus pour toujours si l'on quitte la partie (ou s'éloigne) dans les 5 secondes ; ils sont retirés au rechargement.
- Armes : les effets en attente (second coup, zone de résonance, tourbillon, ruée) sont oubliés à l'arrêt du serveur, au lieu de viser l'ancien monde en solo.
- Rayonnage : quand une partie du rayonnage est dans un chunk déchargé, Create ne range plus d'objets dans ces casiers absents (ils étaient perdus) ; seuls les casiers chargés comptent.

---

## 23 novembre 2026 — version 1.68.19

**Changements**
- Briques réfractaires passées en anthracite, pour ne plus les confondre avec les briques de Minecraft : bloc de briques réfractaires et toutes les faces du haut fourneau (socle, trou de coulée, tuyère, trémie, emblème, dessus noirci). L'airain, l'émail de l'emblème et le feu gardent leurs couleurs.
- Brique réfractaire (objet) : vraie brique classique, en anthracite comme le bloc.
- Laitier : scorie poreuse plus grise (on ne la prend plus pour du charbon), bulles en creux, reflets vitreux bleu-violet, fissure encore rougeoyante.

---

## 23 novembre 2026 — version 1.68.18

**Changements**
- Recettes de Create dans EMI aux couleurs des recettes EMI du pack : cases d'ardoise au filet d'or (pointillées pour les sorties à chance, filet vif pour le catalyseur), flèches nettes gravées en sombre, vraie ombre sous les machines, halo ambré sous les recettes chauffées, barre de chaleur des bassins encadrée d'or, point d'interrogation en or.
- Table de décoration de Sophisticated Storage dans le style des écrans d'inventaire du pack : cadre d'or riveté qui suit sa forme en T, ardoise, cases au filet d'or, grande case de sortie sertie, flèche d'or, vitrine sombre pour l'aperçu, engrenages gravés ; titres en airain.

---

## 23 novembre 2026 — version 1.68.17

**Changements**
- Écrans de Numismatics en carter de machine, comme ceux de Create : déposants d'andésite et de laiton, terminal bancaire, liste et fenêtre des sous-comptes, liste de confiance, banquier blaze, réglage et achat du point de vente, distributeur et distributeur créatif.
- Le solde et le prix s'affichent sur un écran de verre fumé serti d'airain, centré sur le texte.
- Décor propre à la banque : cadran de coffre-fort (terminal), fente à pièces (déposant d'andésite), arbre à engrenages (déposant de laiton), lecteur de cartes (liste de confiance, banquier), voyant de flamme (banquier).
- Point de vente : l'objet dans une vitrine, les montants sur une étiquette de prix en papier, jauge d'achat ambre, réservoir et éclairs d'énergie refaits, rubis de l'enseigne sur un cartouche d'airain.
- Les noms modifiables (banquier, sous-compte) s'écrivent sur un ticket clair ; les titres de Numismatics passent en airain sur leur plaque.
- Engrenage séquencé étoffé : crémaillère continue à droite des rangées, un pignon engrené par rangée, boîte de vitesses et grille sur le plateau du bas.

---

## 23 novembre 2026 — version 1.68.16

**Changements**
- Derniers écrans de Create en carter de machine : filtre de colis, assemblage de train et gare (nom de la gare sur un ticket clair, vue du train en creux, bulle d'information en ardoise bordée d'airain), télécommande liée (icônes des touches gardées) et plan (grille sertie, flèche d'airain), catégories du gardien de stock (étiquettes de papier à œillet, flèches d'airain), éditeur d'horaire, façonneur (grille du motif sertie) et baguette de symétrie.
- Les titres de ces écrans passent en airain sur leur plaque.

---

## 23 novembre 2026 — version 1.68.15

**Changements**
- Grenouille-port et boîte aux lettres de Create en carter de machine : le nom du port s'écrit sur une étiquette d'adresse en ticket épinglée dans l'en-tête, crayon de renommage redessiné, drapeau rouge émaillé sur la boîte aux lettres, grille de 2 x 9 cases sertie, engrenages gravés, plateau du bas centré sur les boutons.
- Jauge d'usine : l'adresse s'écrit à l'encre sombre sur son ticket (elle restait gris très clair).

---

## 23 novembre 2026 — version 1.68.14

**Changements**
- Demandeur de redstone de Create en carter de machine : rangée de 9 cases sertie et boulonnée, adresse sur un ticket sorti de l'étiqueteuse (comme la jauge d'usine), grille d'aération et engrenage gravé, plateau du bas centré sur ses trois boutons.
- Choix de l'objet de la jauge d'usine : case sertie entre deux flèches d'airain, engrenages gravés, plateau centré sur le bouton.
- Les titres de ces deux écrans passent en airain.

---

## 23 novembre 2026 — version 1.68.13

**Changements**
- Jauge d'usine de Create en carter de machine (modes recette et réassort) : titre sur plaque nominative, grille 3 x 3 sertie et boulonnée, flèche d'airain vers la sortie sertie, engrenages gravés, grilles d'aération en réassort, plateau du bas centré sur les boutons.
- L'adresse de livraison sort d'une étiqueteuse vue du dessus : bobine de papier couchée, rouleau encreur, rouleau presseur, engrenage d'entraînement, socle d'airain qui passe sous l'étiquette. L'étiquette est un ticket ancien en papier vieilli : double filet, souche détachable après un pointillé, « No. » et numéro imprimés, coins découpés, ombre portée.
- Le titre de la jauge passe en airain.

---

## 23 novembre 2026 — version 1.68.12

**Changements**
- Engrenage séquencé de Create en carter de machine : titre sur plaque nominative, champs à bagues, emplacements inutilisés gravés, grille d'aération, plateau du bas centré sur le bouton. Le tuyau de liaison remplace le rail et montre le type de chaque ligne : chevron (rotation), cadran (attente), voyant rouge (signal de redstone), bride (fin) ; les lignes vides n'ont que sa rainure. Son titre passe en airain.

---

## 23 novembre 2026 — version 1.68.11

**Changements**
- Réglage de valeur : les étiquettes ont des bouts arrondis des deux côtés. Create les coupe à la largeur du texte ; le mod pose désormais un embout arrondi sur leur bout droit.

---

## 23 novembre 2026 — version 1.68.10

**Corrections**
- Réglage de valeur : les index deviennent des brides qui enserrent les deux rails ; aux deux bouts de la règle, elles la ferment.
- Lien d'affichage : tuyau de liaison et colliers des voyants centrés au texel près l'un sur l'autre.
- Contact d'ascenseur : le plateau du bas devient un tiroir entaillé dans le cadre, pour centrer la case et le champ sur sa hauteur.

---

## 23 novembre 2026 — version 1.68.9

**Corrections**
- Réglage de valeur : les index des repères restent dans la piste (ils mordaient sur les rails) ; étiquettes à embout chanfreiné et vissé.
- Lien d'affichage : le tuyau de liaison entre dans une bride à chaque bout ; ses voyants sont montés sur un collier riveté au lieu de chevaucher le tuyau.
- Contact d'ascenseur : plateau du bas centré sur sa case, cadre de la case sans rivets qui chevauchaient le creux.

---

## 23 novembre 2026 — version 1.68.8

**Changements**
- Premiers écrans de Create en carter de machine : lien d'affichage, contact d'ascenseur, interrupteur à seuil. Cadre d'airain exposé boulonné, titre sur une plaque nominative vissée, cases serties, champs à bagues (⇕ sur ceux qui se règlent à la molette), tuyau de liaison à voyants, grilles d'aération, plateau du bas centré sur ses boutons.
- Réglage de valeur de Create (clic droit maintenu sur une vitesse, une quantité…) : piste en règle à calcul graduée, index d'airain aux repères, curseur en chariot à molettes, étiquettes en plaques nominatives, cadre riveté à coins en rosace.
- Les titres de ces écrans s'écrivent en airain sur leur plaque.

---

## 23 novembre 2026 — version 1.68.7

**Changements**
- Boutons des écrans FTB (livre de quêtes, réglages…) : plaque d'ardoise dans un cadre d'airain riveté aux coins ; or au repos, rouge au survol, gris désactivé, comme les autres boutons du pack (ils étaient gris-bleu).
- Icônes de FTB Library, des améliorations de Sophisticated et de Numismatics en haute définition, aux pixels nets.

---

## 23 novembre 2026 — version 1.68.6

**Changements**
- Livre de quêtes :
  - formes des quêtes redessinées d'un même modèle : fond d'ardoise à médaillon gravé, anneau d'airain en biseau, rivets posés sur l'anneau ; l'anneau garde la couleur de l'état de la quête. Le rond (forme par défaut, la plus vue) et le carré étaient restés ceux d'origine ; l'hexagone, l'engrenage (arêtes en marches) et le carré arrondi sont refaits avec eux ;
  - icônes en haute définition : flèches, croix, loupe, engrenage, œil, punaise et maillons retracés nets (même dessin, mêmes couleurs) ; menu et « i » agrandis au pixel ; icônes d'objets (récompenses, cadenas, livre, boutique, crayons…) aux pixels nets.

---

## 23 novembre 2026 — version 1.68.5

**Changements**
- Émail des tableaux et des étiquettes de rayonnage : glaçure presque blanche et sans motif. L'ancien reflet en coin se répétait à chaque bloc et quadrillait les grands tableaux ; l'émail mat garde juste un grain fin.
- Verre d'airain (verrières, puits de lumière) plus clair, à peine ambré, reflets en biseau qui se raccordent d'un bloc à l'autre.
- Verre d'écho aux couleurs de l'Écho : éclats d'améthyste et d'argent à la place des reflets cyan, pourtour en pierre pâle argentée veinée d'améthyste.
- Lignes au sol (blanche, jaune, rouge) : l'objet devient un rouleau de ruban de marquage.
- Renforts de rayonnage : ferrure d'airain neuf à pans coupés ; le niveau se lit au nombre de cabochons d'émail (or, or, bleu, rouge), centrés au pixel près.

---

## 23 novembre 2026 — version 1.68.4

**Changements**
- Interface HD de Waystones :
  - icônes des objets de Minecraft (yeux et perles de l'Ender, rose du Wither, éclats, pierre de partage, bloc d'herbe, outils, boussole, livre, crayon, étoile) en pixels nets de Minecraft, silhouette adoucie, comme les objets dans les cases ; les autres icônes agrandies proprement avec un contour ;
  - quatre icônes à l'univers du pack : avant-poste (à la place des villages), voyageurs, équipes, foyers ;
  - boutons au cadre d'airain (rouge au survol), poignées de déplacement en métal ;
  - menu des modificateurs de la pierre de passage dessiné en HD (il était resté en basse définition) : ardoise du distributeur, cinq cases en croix reliées par des tiges d'airain ;
  - icônes de l'End et du Nether de la liste de sélection, qui manquaient en HD.

---

## 23 novembre 2026 — version 1.68.3

**Changements**
- Interface HD d'Ars Nouveau au style réfractaire (pierre pâle argentée, pierre d'écho violet nuit, cristaux ; rien d'airain ni de mécanique) : 181 textures, dont 150 qui étaient encore en basse définition.
  - Marque-pages du livre de sorts : ruban de pierre pâle à queue d'aronde, cœur violet nuit, cristal au bout (cyan quand il est choisi) ; ceux du bord gauche étaient découpés du mauvais côté, ils suivent maintenant la place que leur donne le jeu. Icônes d'origine agrandies proprement (documentation, Discord, familier, style de sort, vieux livre), les autres redessinées.
  - Onglets de sort et du terminal de rangement en fanions de pierre pâle ; cases de glyphe en alvéoles creusées, cristaux aux coins ; glyphe choisi encadré d'équerres de cristal.
  - Bandes de texte en vélin lavande aux bouts frangés, deux filets gravés, un cristal épinglé à chaque bout.
  - Documentation, icônes de réglages, de tri et d'écoles, pastilles de couleur, curseurs de son : dessins d'origine agrandis, encres beiges passées en violet.
  - Terminal de rangement agrandi dessiné comme le terminal HD ; bille de défilement en perle d'améthyste.
- Fourneaux et alambic (jauges de la 1.68.2) en airain exposé, comme le reste de ces écrans ; ascenseurs du métier à tisser et du tailleur de pierre, cartes et cadenas de la cartographie en airain patiné, comme les outils d'atelier.

---

## 23 novembre 2026 — versions 1.68.1 et 1.68.2

**Changements**
- Interface HD : les 164 derniers éléments encore en basse définition sont redessinés en 3x, au style du pack (cadre d'airain au repos, rouge au survol, gris désactivé ; métal en relief, rivets) :
  - progrès : cadres de tâche (riveté), de but (arrondi) et de défi (roue dentée), onglets, bandeaux ;
  - livre de recettes : fond, bouton, filtres, cases, onglets, flèches de page ;
  - liste des serveurs (barres de signal en or, balayage cyan pendant la mesure), liste des mondes, listes de paquets ;
  - toasts (plaque rivetée) et leurs icônes de tutoriel, pastilles de notification (sceau de cire) ;
  - viseur affiné, indicateurs d'attaque, barre de saut ;
  - boutons verrou et croix, invitations, écrans sociaux, fenêtres surgissantes ;
  - erreurs d'enclume, de meule, de forge et de métier à tisser, établi mécanique, sacoche, cartographie, sélecteur de mode de jeu.
- Interface HD (1.68.2) : sprites génériques redessinés :
  - annuler et valider de la balise : croix et coche en métal ;
  - fourneau, haut fourneau, fumoir : flèche d'airain rivetée au canal de métal en fusion, flamme de chaudière en trois couches ;
  - alambic : tube d'airain où coule la potion, bulles en billes de verre, jauge de poudre en gouttière de braise ;
  - ascenseurs de l'inventaire créatif, du métier à tisser et du tailleur de pierre : poignée d'airain à rainures ;
  - les empreintes gravées dans les fonds de ces écrans prennent la forme des nouvelles jauges.

---

## 23 novembre 2026 — version 1.68.0

**Changements**
- Téléphérique : la nacelle fait le tour complet de la ligne, toujours sur le brin de droite dans le sens de marche (un câble à l'aller, l'autre au retour), avec un demi-tour autour de la poulie de la gare d'arrivée avant de s'arrêter. Elle attend en gare du côté du départ ; dans le demi-tour, la plateforme pivote en douceur.
- Téléphérique : le câble défile avec la nacelle (chaque brin dans son sens) et les poulies tournent exactement à son rythme, freinages compris.
- Téléphérique : vitesse relevée, 18 blocs/s à 256 tr/min (7 auparavant) ; démarrage et freinage adaptés à la vitesse.
- Nacelle : le portillon disparaît quand elle attend en gare, l'ouverture est franche ; il réapparaît au départ.

**Corrections**
- Portail coulissant : un bloc posé sur ou sous un portail en reprend l'axe, le sens de glissement et l'ouverture (il pouvait glisser à contresens du reste du vantail). Sur un portail déjà posé, un coup de clé remet tout le vantail dans le même sens.

- Balise de défense : entre deux vagues, la corne grave des haut-parleurs sonne dès 20 secondes avant la vague suivante (10 auparavant), toutes les 4 secondes ; les battements gardent les 10 dernières secondes.
---

## 23 novembre 2026 — versions 1.67.4 et 1.67.5

**Changements**
- Barre de mana d'Ars Nouveau entièrement redessinée à la finesse du reste de l'interface : fiole d'argent graduée (quarts et huitièmes), embouts à bagues sertis d'une améthyste, reflets sur le verre. Le décor est centré sur le liquide et recouvre entièrement les voiles rouge (manque de mana) et sombre (mana réservé). Le liquide est animé : surface qui ondule, bulles qui montent.
- Archive résonante : le prix des lots s'écrit en un sceau de l'Écho, un seul signe lumineux (numération cistercienne, jusqu'à 9 999) : unités en haut à droite, dizaines en haut à gauche, centaines en bas à droite, milliers en bas à gauche. Au survol du bouton, la valeur en éperons.
- Livre de l'ingénieur, page Archive résonante : mémo pour lire les sceaux de l'Écho, avec les sceaux dessinés dans le texte (les quatre coins, les neuf traits, des exemples) (1.67.5).

---

## 22 novembre 2026 — versions 1.67.1 à 1.67.3

**Corrections**
- Marbre blanc et noir : plus aucune couture entre deux blocs. Les six variantes ont exactement les mêmes bords et ne sont plus tournées au hasard ; la nuance de chaque variante reste au cœur du bloc. Le marbre noir est aussi plus doux.
- Briques de marbre blanc et noir : plus de veines dorées, les briques prennent la même pierre nuancée que le marbre (1.67.2).
- Airain ciselé (toutes les teintes) : vu de biais, on ne voit plus l'herbe ou le ciel à travers les creux du motif ; le regard tombe sur le fond du creux (1.67.3).

---

## 21 novembre 2026 — version 1.67.0

**Changements**
- Marbre blanc et noir : les grandes veines dorées disparaissent, il ne reste qu'un léger nuage de lumière (six variantes posées au hasard). Le marbre poli passe en quatre dalles biseautées, joints au centre exact du bloc.
- Colonnes de marbre : posées les unes contre les autres (debout ou couchées), elles se raccordent ; les bandes d'or ne restent qu'aux deux bouts de la colonne.
- Réverbère : la tête est une vraie lanterne vitrée, plus large, avec un toit à gradins ; la version double porte deux lanternes suspendues plus grandes. La lumière reste au niveau 15.
- Cloison grillagée : un montant d'airain encadre l'ouverture au bord de chaque cloison qui touche un portail coulissant.

**Ajouts**
- Ardoise : briques d'ardoise, petites dalles d'ardoise, ardoise taillée (chacune avec escalier, dalle et muret), ardoise en chevrons, ardoise ciselée et colonne d'ardoise (cannelée, qui se raccorde comme les colonnes de marbre). Toutes au tailleur de pierre, à partir de l'ardoise.

---

## 21 novembre 2026 — versions 1.66.5 et 1.66.6

**Corrections**
- Rayonnage : la clé de Create réserve de nouveau le casier (le clic était pris par le casier lui-même).
- Rayonnage : un casier réservé porte un petit cadenas, qui ne se confond plus avec la barrette du renfort IV.

**Changements**
- Rayonnage : chaque renfort multiplie la capacité par 4 (128, 512, 2 048 piles), le renfort IV monte à 5 120 piles (327 680 objets qui s'empilent par 64). Les casiers déjà renforcés passent aux nouvelles capacités ; la quête, le livre de l'ingénieur et la scène Ponder donnent les nouveaux chiffres.

---

## 19 novembre 2026 — versions 1.66.3 et 1.66.4

**Ajouts (1.66.4)**
- Liaisons d'affichage : le tableau émaillé a toujours le dernier mot. Une liaison choisie dans son onglet Liaisons n'écrit que sur sa ligne, quelle que soit la ligne réglée dans la liaison ; une ligne attribuée refuse les autres liaisons ; une liaison jamais réglée depuis le tableau n'écrit que sur une ligne libre.
- Sources en liste (stock du rayonnage et nouvelles sources) : affichage au choix (nom et quantité, quantité seule, nom seul), nombres abrégés ou entiers, filtre facultatif (nom ou identifiant d'objet : n'affiche que son total, sur une ligne).
- Nouvelles sources, la liaison posée directement sur le bloc :
  - coffre-fort de Create et stockages Sophisticated (coffres, barils, contrôleur…) : contenu et remplissage ;
  - réservoir de fluide de Create : fluides (mB, ou seaux en abrégé) et remplissage ;
  - haut fourneau d'airain (liaison sur le trou de coulée) : état, avancement de la coulée, airain fondu en mB ou en lingots, remplissage de la cuve, charge.
- Le remplissage s'affiche en pourcentage ou en barre.

**Corrections (1.66.3)**
- Socle : le trophée se voit enfin sous la cloche de verre.
- Tableau de service : on ne peut plus écrire plus que ce que la note affiche (4 lignes).

---

## 18 novembre 2026 (soir) — versions 1.66.0 à 1.66.2

**Corrections**
- Menus : le fond d'ardoise ne cache plus le fond d'accueil ni le monde derrière le menu pause (voile translucide).
- Boutons à chaîne : un texte un peu trop long mord sur la couronne des pignons au lieu de défiler.
- Barre de défilement des listes : le chariot manquait (texture refusée par le jeu), il est de retour.
- Onglets des menus (création de monde) : l'onglet choisi garde ses rivets et ses coins arrondis.
- Inventaire créatif : le congé des onglets du haut se raccorde sans ligne visible.
- Livre de recettes vanilla retiré de l'inventaire, de l'établi et des fours (EMI le remplace).
- Effet de verre (Reliure, aperçu de l'étendard, tableau émaillé, socle) : il n'apparaît plus en blanc plein, avec ou sans franges.
- Livres : les flèches passent sous la réglure du bas, le numéro de page avec elles.
- Reliure : les colonnes d'onglets se raccordent en une seule plaque.
- Tableau de service : en écriture de note, plus de compteur par-dessus les boutons ; pastilles de couleur et touches valider / annuler à la taille de la note.
- Tableau émaillé : textes qui débordaient replacés (teintes de l'airain, allumage, alerte, aide de copie) ; une ligne « valeur » suit l'alignement choisi.
- Archive résonante : tringle de cristal en haut du bon de commande.
- Portail : ouvert, il se vise toujours (pour le refermer ou le casser) sans bloquer le passage.
- Téléphérique : on peut descendre de la nacelle à l'arrivée ; le portillon s'ouvre côté extérieur.
- Airain ciselé : le creux de l'engrenage est fermé par un cube intérieur.
- Barre de boss : jauge d'airain à la couleur du boss, crans pour les barres à segments.
- Sophisticated : colonne des améliorations raccordée au panneau ; réglages de cuisson redessinés.
- Numismatics : distributeur redessiné pour la version 1.1.0.
- Waystones : les icônes en couleurs gardent leurs couleurs.
- FTB Quests : chaque chapitre sur sa plaque, titre lisible selon son état, jauge d'avancement.
- Ars Nouveau : barre de mana plus fine et graduée.

**Ajouts (1.66.1 et 1.66.2)**
- Tableau émaillé : onglet « Liaisons » (une liaison d'affichage par ligne, nombre de lignes d'une liste).
- Charpente : nœud riveté sur la poutrelle touchée par une autre, éclisses rivetées au bout qui la touche (plus de platine).
- Jambe de force, chevron, verrière : clic droit sur une pièce posée avec une pièce inclinée en main, la suivante se pose dans la pente (accroupi : vers le bas).
- Jade : logement de l'icône redessiné.

**Changements**
- Marbre noir plus sombre.
- Grand étendard : styles « Encadrée » et « Deux bannières » retirés (un étendard qui les portait reprend la potence ou le vexillum).
- Réglage du flou des menus : Options > Accessibilité (Sodium remplace le menu Vidéo).

---

## 17 et 18 novembre 2026 — versions 1.65.0 à 1.65.7 et interface HD

**Ajouts (interface HD)**
- Nouvelle interface « Airain-Interface-HD » (3x), intégrée au mod depuis la 1.65.5 : toujours active, au-dessus des autres packs, rien à installer ni à activer. Ardoise et airain, stade de patine selon la famille d'écran.
  - Vanilla : inventaire, coffres, Shulker, distributeur, entonnoir, établi, fabricateur, fours, alambic, enclume, forge, meule, tailleur, métier, cartographie, balise, cheval, inventaire créatif ; boutons à chaîne et pignons, curseurs, cases, champs, onglets ; HUD (vie en engrenages, faim en flammes, armure en écrous, air en bulles, expérience en courroie) ; menus.
  - Mod : livres (gouttière, cantonnières), banc d'entretien, tableau de service (tringles, auget), Reliure, panneau de réglages, bornes de commande, Table de l'Empire.
  - Autres mods : Create (filtre de liste, schémas, boîte à outils, gardien de stock, presse-papiers, horaire), Sophisticated, EMI, Jade (thème à choisir dans ses options), Waystones, FTB Quests (formes, chaînes, une épure par chapitre), Ars Nouveau (style réfractaire), Numismatics.
  - Écran titre : logo « THE AIRAIN EMPIRE » ; écran de chargement : même logo.

**Ajouts (1.65.7)**
- Étendards : quatre nouvelles formes du bas (arrondie, dents de scie, créneaux, échancrée), pour tous les étendards et la bannière murale.
- Grand étendard : nouveaux styles (sashimono, trois pans, lestée, à chaînes) ; ils prennent les formes, couleurs, franges, lanternes et la mise en berne ; le petit étendard garde ses trois styles.

**Changements (1.65.0 à 1.65.6)**
- Avec le pack HD, les écrans du mod changent de disposition : panneau de réglages à onglets (socle, étendard en 5 onglets, tableau émaillé en 5 onglets), bornes de commande à onglets et lots à volets, Table de l'Empire en mode sélection (niveaux I à X, bouton « Graver »), vitrine de la Reliure, onglets de livres à 4 par colonne.
- Les titres gris foncé des écrans de conteneur s'écrivent en airain ; le texte des grands boutons reste entre les pignons.
- Flou derrière les menus mis à 0 une seule fois, au premier lancement.

---

## 16 novembre 2026 — versions 1.60.0 à 1.64.1

**Changements (1.64.1)**
- Airain ciselé : nouveau dessin d'après la retouche de Liam (stade vieilli), décliné aux quatre stades ; l'engrenage est creusé d'un pixel dans le bloc, sur les six faces.
- Ardoise : texture retouchée par Liam.

**Ajouts (1.64.0)**
- **Recettes du mod dans EMI** (elles étaient absentes : elles sont dans le code et non dans des fichiers de recette) :
  - haut-fourneau impérial : alliage de l'airain (3 cuivres ou cuivre broyé, 1 zinc ou zinc broyé, 1 fondant : calcite, poudre de cendres ou laitier ; brûleur surchauffé ; 360 mB d'airain en fusion et du laitier une fois sur 0,6), refonte de la ferraille et des rouages brisés (brûleur chauffé) ;
  - laminoir : un lingot d'airain donne 2 fils ;
  - brume d'Écho (diffuseur devant un ventilateur) : éclats d'améthyste, lapis, bloc d'améthyste, sculk.
- **Scènes Ponder** (touche W au survol de l'objet, comme pour Create) : haut-fourneau, laminoir, téléphérique, monte-charge, passages mobiles, conduite d'air, rayonnage, tableau émaillé. Textes en français et en anglais.

**Ajouts (1.63.0)**
- **Cloisons grillagées d'airain** : se raccordent comme des barreaux (lignes, angles, T) et s'empilent, avec un bandeau en haut et en bas de la cloison et une traverse à mi-hauteur.
- **Portail coulissant d'airain** : glisse le long de la cloison au lieu de pivoter.
  - Clic droit main nue pour ouvrir ou fermer, ou un signal de redstone.
  - Les portails voisins (en largeur et en hauteur) forment un seul vantail qui bouge d'un bloc, glissant de toute sa largeur.
  - Clé de Create : changer le côté où il glisse. Ouvert, il ne bloque plus le passage.
- Les deux existent en quatre teintes qui se patinent, et cirées.
- Recettes : 4 pépites et 2 grilles d'airain = 6 cloisons ; 2 cloisons et un lingot d'airain = 1 portail.
- Quête optionnelle « Cloisons et portails » et une page dans le livre de l'ingénieur (onglet Bâtir).

**Ajouts (1.62.0)**
- **Rayonnage impérial** : casiers de stockage d'un bloc.
  - Les casiers voisins se raccordent (montants en I en bout de rang, entretoises, couronnement) et forment un seul inventaire, jusqu'à 512 casiers.
  - Un objet par casier, 32 piles. Ce qui entre (entonnoir, bras, emballeur de Create, sur n'importe quel casier) va dans le casier qui contient déjà cet objet, puis dans un casier réservé à cet objet, puis dans un casier libre.
  - Stock visible : palette de bois, blocs empilés en petits cubes ou objets en caisses à claire-voie, hauteur selon le remplissage ; étiquette émaillée avec l'icône, le nom et la quantité, barrettes des renforts et pastille de réservation.
  - Main : clic droit avec un objet pour déposer, deux clics rapprochés pour déposer tout ce que l'on porte de cet objet, clic gauche pour prendre une pile, accroupi pour un seul exemplaire.
  - Clé de Create : réserver le casier à son objet, même vide.
  - Renforts I à IV (clic droit, dans l'ordre) : 64, 128, 256 et 512 piles.
  - Cassé, le casier garde son contenu et ses renforts (indiqués dans l'infobulle).
  - Source de liaison d'affichage « Stock du rayonnage » : les objets du rayonnage, les plus nombreux d'abord.
- Recettes : 4 poutrelles, 1 planche et 1 grille d'airain = 2 casiers ; renforts à l'établi, chacun à partir du précédent (plaques et fer ; bloc d'airain ; engrenages d'airain et diamant ; lingot de netherite).
- Quête optionnelle « Le rayonnage impérial » et une page dans le livre de l'ingénieur (onglet Bâtir).

**Changements (1.61.0)**
- Patine de l'airain : le rouge impérial devient un rouge cramoisi profond. Les stades terni et vieilli glissent progressivement vers lui ; le stade neuf ne change pas, ni les motifs. Toutes les pièces patinées sont concernées (blocs, passerelles, charpente, mécanismes, atelier, lanternes) ; la flamme des lanternes garde sa couleur.
- Couleurs des stades sur les cartes et dans le menu du tableau émaillé accordées au nouveau rouge.

**Ajouts (1.60.0)**
- **Tableau émaillé** : afficheur d'usine en émail et airain.
  - Posés côte à côte (même orientation), les blocs forment un seul tableau, jusqu'à 16 × 8 ; le coin en haut à gauche garde les réglages.
  - Relief : contre-plaque au mur, cadre en saillie, émail en retrait, rosaces, écusson au fronton, baguettes d'airain sous le titre et entre les colonnes.
  - Clic droit main nue : menu en cinq onglets avec aperçu en direct.
    - Contenu : lignes de type titre, section, texte, valeur, barre de progression, filet, vide, colonne ; texte, taille, alignement et couleur par ligne.
    - Style : 16 émaux, cadre riveté, lisse, en marbre ou absent, teinte de l'airain, brillant ou mat, ornements.
    - Police : Minecraft, impériale (empattements) ou gravée.
    - Lumière : éteint, rétroéclairé ou lettres lumineuses, intensité de 0 à 15, allumage permanent, sur signal de redstone ou en alerte ; alerte quand une ligne dépasse un seuil (clignote ou s'allume, dans la couleur choisie).
    - Pose : au mur, pendu sous un bloc (deux tiges) ou sur pied, ou automatique ; double face avec le même contenu ou un contenu différent.
  - Cible de la liaison d'affichage de Create, une liaison par ligne ; les valeurs et barres lisent les nombres, pourcentages et barres de Create.
  - Les réglages se copient d'un tableau à l'autre avec le presse-papiers de Create.
- Source de liaison d'affichage « Moulage de canon » sur le moule de Create Big Cannons : remplissage, puis refroidissement, en pourcentage.
- Recette : 4 plaques et 4 pépites d'airain autour d'un colorant noir = 4 tableaux.
- Quête optionnelle « Le tableau émaillé » et une page dans le livre de l'ingénieur (onglet Bâtir).

---

## 15 novembre 2026 — versions 1.57.0 à 1.59.0

**Ajouts (1.59.0)**
- **Charpente d'airain** (quatre teintes qui se patinent, et cirées) :
  - poutrelle en I : debout c'est un poteau, couchée une poutre ; platines rivetées posées seules au bout qui bute sur un bloc (pied de poteau, chapiteau, platine d'about) ; la clé de Create tourne le profil d'un quart de tour ;
  - jambe de force et chevron à 45° (le haut part devant soi, la clé les tourne), poutre treillis à diagonales alternées d'un bloc à l'autre (accroupi : en colonne) ;
  - verrière inclinée à poser entre deux chevrons, lanterneau à plat, gouttière (bouts fermés seuls) et descente (sabot au pied, sortie ouverte dans la gouttière au-dessus).
- **Marquages au sol**, une fine couche de peinture sans collision posée sur tout sol plein : lignes jaunes, blanches ou rouges qui se raccordent seules (droite, angle, T, croix), hachures jaune/noir et rouge/blanc à motif continu, flèches jaunes ou blanches, passage piéton.
- Recettes : 7 lingots d'airain = 12 poutrelles, le reste de la charpente au tailleur de pierre ; poutrelle + 3 verres = 4 verrières ; 3 plaques d'airain = 4 gouttières ; colorant + pierre = 16 lignes ; deux colorants + pierre = 16 hachures ; flèches et passage piéton au tailleur de pierre depuis une ligne.
- Deux quêtes optionnelles (« La charpente d'airain », « Les marquages au sol »).

**Changements (1.59.0)**
- Livre de l'ingénieur : nouvel onglet « Bâtir » (style impérial, matériaux, passerelles, atelier, charpente, marquages), retirés des onglets Blocs et Industrie.

**Ajouts (1.58.0)**
- **Laminoir** : machine de Create (arbre sur le côté). Un lingot d'airain passé entre ses rouleaux donne 2 fils d'airain ; entonnoirs et tapis acceptés, ou clic droit (lingots dedans, main nue pour reprendre le fil).
- **Câble d'airain** : 8 fils et une plaque d'airain à l'établi donnent 2 câbles.
- **Téléphérique impérial** :
  - une gare à chaque bout (deux blocs de haut, grande poulie qui tourne quand la nacelle roule), des pylônes à empiler coiffés d'une tête à bras et galets ;
  - le câble se pose nœud par nœud (clic droit sur une gare ou une tête, puis sur la suivante), 32 blocs au plus par travée, 8 pylônes au plus ; les têtes se tournent seules dans l'axe de la ligne ; deux brins avec leur affaissement ;
  - la nacelle (plateforme ouverte 2 × 2 à rambardes et portillon, pendue à son chariot) se pose sur une gare d'une ligne complète ; jusqu'à 4 voyageurs debout ; clic droit dedans : départ deux secondes plus tard ; clic droit sur une gare : elle vient ; démarrage et freinage en douceur ; on ne peut pas descendre en route ;
  - une gare entraînée par un arbre de Create règle la vitesse (256 tr/min : 7 blocs par seconde) ; la nacelle charge elle-même les tronçons qu'elle traverse ;
  - accroupi + frapper la nacelle à l'arrêt : on la reprend.
- Deux quêtes optionnelles (« Le laminoir », « Le téléphérique impérial ») et une page dans le livre de l'ingénieur (onglet Industrie ; le glyphe de l'engrenage passe dans l'onglet Écho).


**Ajouts**
- Nouveaux matériaux de construction, pour varier avec l'airain :
  - marbre blanc et marbre noir veinés d'or : brut (six textures tirées au hasard, pour un rendu naturel), poli, briques, colonne, ciselé, avec escaliers, dalles et murets ;
  - ardoise (polie et en tuiles pour les toits), avec escaliers, dalles et muret ;
  - carrelage de marbre noir et blanc, et sa dalle.
- Recettes : mélangeur de Create (8 calcites, diorites ou calcaires + 1 pépite d'or = 8 marbres blancs ; même chose avec roche noire, deepslate pavée ou basalte pour le marbre noir), presse (deepslate pavée → ardoise, roche noire dorée → marbre noir), établi (2 blancs + 2 noirs = 4 carrelages), variantes au tailleur de pierre.
- Quête « Les matériaux de l'Empire » (annexe de la fonderie) et une page dans le livre de l'ingénieur (onglet Blocs).

**Changements**
- Annexe « La fonderie impériale » : quêtes redisposées, plus aucun croisement de liens.

---

## 14 novembre 2026 — versions 1.56.0 à 1.56.3

**Changements (1.56.3)**
- Pont-levis et passerelle rétractable : plus de carter sous le plancher. La pièce garde le sol des passerelles (caillebotis ou plein) et se reconnaît à un repère posé dessus, tourné vers les segments : une charnière épaisse au bord qui se relève (pont-levis), deux rails dans l'axe (passerelle rétractable).


**Corrections (1.56.2)**
- Lanterne d'airain : sa texture animée s'affiche correctement (flamme rouge visible), au lieu d'être écrasée.
- Pont-levis et passerelle rétractable : plus de rambardes en travers du tablier relevé ou en mouvement ; seules les rambardes de bout restent, dans le mécanisme et dans le bloc d'en face.

**Changements (1.56.2)**
- Échelle d'airain : la crinoline et le tunnel arrêtent le joueur ; on n'en sort que par le haut ou par le bas.


**Corrections (1.56.1)**
- Rambardes : le poteau est désormais au début de chaque travée, plus dans la case voisine ; un poteau d'angle se pose seul quand deux côtés voisins ont une rambarde. Les rambardes ne dépassent plus dans les angles intérieurs, et ne scintillent plus là où elles se croisent.
- Scintillement (z-fighting) supprimé dans les modèles du mod : là où deux pièces se recouvraient dans le même plan, la plus grosse recule d'un rien.
- Échelle d'airain en mode tunnel : poteaux d'angle, ceintures rivetées et panneaux en retrait au lieu de grandes tôles plates.
- Haut-fourneau : un emplacement par ingrédient (cuivre, zinc, fondant, ferraille, rouages brisés). Trop de cuivre ne bloque plus le fondant. La charge d'un fourneau déjà rempli est rangée au chargement ; ce qui ne tient pas tombe devant le trou de coulée.


**Changements**
- Livre de l'ingénieur refait :
  - chaque chapitre tient en général sur une double page : icône et titre, une phrase d'histoire, puis le mode d'emploi en intertitres, puces et lignes avec l'icône de l'objet ;
  - le texte commence sous l'histoire, sur la page de gauche, et continue sur la droite ;
  - tous les textes sont raccourcis (environ 77 pages au lieu de 124) ; l'airain affiche ses ingrédients avec leurs icônes ;
  - nouvel onglet « Industrie » (airain, récupération, haut-fourneau, style impérial, passerelles, conduite d'air, atelier, mécanismes, mécanique, machines d'Écho) à la place de « Fusion » ; les sommaires ne débordent plus de la page.

## 14 novembre 2026 — versions 1.55.1 à 1.55.3

**Corrections (1.55.3)**
- Mémoire : les passerelles occupaient beaucoup trop de RAM (plus de 5 millions d'états de blocs en mémoire). On revient à environ 250 000 :
  - pont-levis et passerelle rétractable : leur sens et leur longueur sont gardés dans le bloc lui-même, plus dans son état ;
  - escalier à palier : il ne garde que ses deux côtés extérieurs ;
  - la clé de Create passe de rambarde à vitrée, puis à rien : un côté vidé reprend sa rambarde si un bloc voisin change.
- Les pièces de pont-levis et de passerelle rétractable déjà posées reviennent à leur sens et leur longueur par défaut : les casser et les reposer. Les côtés des paliers déjà posés se recalculent au prochain changement voisin (ou en les reposant).


**Corrections (1.55.2)**
- Rambardes à côté de la cage du monte-charge (la cabine, ou la case vide contre le mât) : elles restent à l'intérieur de la passerelle et ne gênent plus la cabine ni le joueur dedans.
- Passerelles mobiles relevées ou rentrées : le mécanisme et le bloc d'en face remettent leur rambarde à l'intérieur de leur bloc, au bout du passage, au lieu de la faire dépasser dans le vide.
- Sourcelink mécanique et turbine d'Écho posés contre un arbre de Create : ils se tournent maintenant vers l'arbre et s'y raccordent. Un bloc déjà posé à l'envers se recasse et se repose.


**Changements**
- Haut-fourneau impérial, plus imposant : 5 de haut et 54 briques réfractaires.
  - En bas, le creuset : 5 × 5 aux coins coupés, sur deux rangs. Le trou de coulée est au milieu de la face avant, la grille au centre du sol (brûleur à blaze dessous), et l'intérieur reste vide au deuxième rang.
  - Dessus, la cuve : 3 × 3 sur trois rangs, creuse, avec le gueulard au centre du sommet.
  - L'habillage d'airain suit la nouvelle forme : socle riveté, corniche sur l'épaulement, ceinture rivetée au pied de la cuve, blason, cornières sur tous les angles.
  - Un fourneau 3 × 3 déjà construit n'est plus reconnu : il faut le reconstruire.
- Une à trois tuyères, au milieu des côtés ou de l'arrière du creuset. Chaque ventilateur ajoute son débit.
- Construction du haut-fourneau : clic droit main nue sur le trou de coulée, et les blocs manquants apparaissent en hologramme pendant 30 secondes (les mauvais blocs sont entourés de rouge). Un clic droit avec le bon bloc le pose dans la case visée, même en l'air. Les particules orange et le texte dans le chat disparaissent ; les lunettes d'ingénieur comptent ce qui manque.
- Monte-charge : la cabine fait deux blocs de haut. Elle est fermée sur trois côtés (fenêtres vitrées en haut, toit avec plafonnier) et reste ouverte côté passerelles, avec le portail en bas. Le panneau de sélection d'étage passe en haut, contre la paroi du mât.
- La quête « Les briques réfractaires » demande 54 briques.

---

## 14 novembre 2026 — versions 1.54.0 et 1.54.1

**Corrections (1.54.1)**
- Le dessus de la main courante des rambardes s'affiche de nouveau.
- Plus de taches de couleur étrangères (vertes, bleues) sous les passerelles mobiles, sur le trou de coulée, la tuyère et le gueulard du haut-fourneau, ni sur les autres pièces qui dépassent de leur bloc.
- Passerelles mobiles : quand les segments se relèvent ou rentrent, le mécanisme et le bloc d'en face remettent leurs rambardes ; elles s'effacent de nouveau au redéploiement.

**Changements (1.54.1)**
- Allégeur impérial : flasques lisses sans motif d'engrenage, creusées en retrait, avec une bague qui ressort autour de l'arbre ; les voyants passent dans les coins du cadre.

**Changements**
- Passerelles d'airain : le sol (passerelle, escalier, rampe, palier) prend toute la largeur du bloc et les rambardes se dressent juste à l'extérieur, sur les blocs voisins. Elles n'apparaissent que du côté du vide et s'effacent dès qu'un bloc ou une autre passerelle est posé à côté.
- La clé de Create, sur un côté de passerelle ou de palier, passe de rambarde à garde-corps vitré, puis à côté ouvert (sans rambarde), puis de nouveau à rambarde. Un côté ouvert à la clé le reste.
- Les suspentes, garde-corps vitrés et plaques émaillées suivent la nouvelle position des rambardes.

**Ajouts**
- Pose assistée : clic droit avec une pièce de passerelle sur le bord ou la rambarde d'une passerelle posée, et la pièce se pose de l'autre côté, dans le prolongement et à la bonne hauteur (passerelle, escalier qui monte, rampe, palier). Accroupi, l'escalier et la rampe descendent.

---

## 13 novembre 2026 — versions 1.48.0 à 1.53.1

**Ajouts**
- **L'airain**, l'alliage secret de l'Empire : lingot, pépite, plaque, engrenage d'airain et airain en fusion. Il ne sort que du haut-fourneau.
- **Le haut-fourneau impérial**, une tour de 3 × 3 sur 4 en briques réfractaires, qui prend son habillage d'airain une fois montée (socle riveté, cornières, blason) :
  - le trou de coulée en façade, une grille au centre du sol avec un brûleur à blaze dessous, le gueulard au sommet, une tuyère sur un côté avec un ventilateur de Create ;
  - clic droit main nue sur le trou de coulée : il dit ce qui manque, et les places vides brillent ;
  - brûleur chauffé : refonte de la ferraille et des rouages brisés des automates ; surchauffé : alliage (3 cuivres, 1 zinc, 1 fondant donnent 4 lingots) ;
  - la vitesse du ventilateur règle le débit ; l'airain en fusion sort au tuyau, le laitier à l'entonnoir ; les lunettes d'ingénieur montrent la chaleur, le souffle et la cuve.
- **Le style impérial** : bloc d'airain, airain taillé, riveté, ciselé, pilier, escaliers, dalles, grille, barreaux, porte et trappe ferronnées, chaîne, et une lanterne à flamme rouge. Avec le temps, l'airain vire du doré au rouge impérial en quatre teintes ; la cire fige la teinte, la hache la ramène.
- **Engrenage d'airain** (assemblage séquencé) : il entre dans le Cœur d'Airain (avec des blocs d'airain), la Machine différentielle, le trône impérial et la charte impériale.
- **Passerelles d'airain** (style industriel) : passerelle en caillebotis, à hauteur basse ou à mi-hauteur, avec des rambardes qui se posent seules sur les côtés libres (la clé de Create en retire ou en remet une) ; escalier qui monte d'un bloc ; rampe qui monte d'une demi-hauteur ; portillon à poser sur une rambarde ; poteau de soutien évasé ; échelle d'airain à crinoline. La clé de Create passe le sol d'une passerelle, d'un escalier ou d'une rampe du caillebotis à l'airain plein, et l'entourage de l'échelle de rien à la crinoline puis au tunnel plein. Tout se patine comme l'airain.
- **Escalier à palier** : une marche, un palier à mi-hauteur, puis une marche à 90° qui ressort un bloc plus haut (virage à gauche ou à droite selon la moitié du bloc visée). Les côtés extérieurs du palier se raccordent aux passerelles à mi-hauteur et au haut des rampes, sinon ils portent une rambarde (portillon possible).
- **Suspente d'airain** : pend une passerelle au plafond ; ses deux tirants longent les rambardes et son étrier se cale sous le plancher, bas ou à mi-hauteur.
- **Rambarde d'airain seule** : se pose au bord de n'importe quel bloc ; on ajoute un côté avec une autre rambarde, la clé de Create en retire un.
- **Conduite d'air** : un ventilateur de Create souffle dans un réseau de conduits d'air (raccords automatiques, jusqu'à 64 conduits) ; la bouche d'air au bout rend exactement le même courant (même force, même portée, mêmes traitements). Aspiration comprise. Les lunettes d'ingénieur affichent le courant transmis.
- **L'atelier impérial** :
  - tuyau d'airain décoratif qui se raccorde tout seul, vanne à volant (clic droit), manomètre dont l'aiguille suit la vitesse d'une machine de Create, le courant d'une bouche d'air ou le remplissage d'un réservoir ;
  - plancher technique sur plots : la clé relève la dalle, on y loge un tuyau ou un conduit d'air (le conduit reste dans le réseau d'air) ;
  - suspension d'atelier, applique à flamme rouge, gyrophare qui tourne sur un signal de redstone ;
  - réverbère impérial à empiler, à une ou deux lanternes ;
  - toboggan d'airain (on y glisse) et son bac de réception ;
  - garde-corps vitré : la clé fait passer une rambarde de passerelle ou de palier de pleine à vitrée, puis à rien ;
  - plaques émaillées à huit pictogrammes, contre un mur ou une rambarde ;
  - borne de carrefour à flèches orientables (huit directions), sur lesquelles on écrit avec une étiquette renommée ;
  - établi d'atelier dont la grille garde ses objets.
- **Passerelles mobiles** : deux pièces-mécanismes à glisser dans une ligne de passerelles, qui entraînent les 1 à 4 passerelles suivantes : pont-levis (elles se relèvent) et passerelle rétractable (elles rentrent en télescope). Commandes par arbre de Create (sens et vitesse) ou par redstone ; des rambardes ferment les deux bouts quand le passage est ouvert.
- **Monte-charge** : treuil (rotation de Create), mât à crémaillère jusqu'à 32 blocs, cabine. Les étages sont détectés tout seuls (chaque passerelle en face du mât) ; dans la cabine, clic droit pour monter, accroupi pour descendre, clic maintenu sur le panneau pour choisir l'étage dans le tableau de Create ; boîtier d'appel sur les paliers. Les paliers gardent leur rambarde tant que la cabine n'y est pas.
- **La mécanique impériale**, deux pièces qui s'emboîtent dans Create, au crafteur mécanique (5 × 5) :
  - **allégeur impérial** : dans une ligne d'arbres, son volant d'inertie retire 25 % de la charge de tout le réseau ;
  - **surcompresseur impérial** : contre une roue à eau, un moulin ou un moteur à vapeur, +50 % de capacité de stress pour ce générateur ; pistons, manomètre et vapeur suivent le générateur.
- Nouvelles textures de détail pour ces pièces : panneau à pointe de diamant, frise, bandeau à perles, cannelures, tuyau, tige.
- Nouvelle annexe de quêtes « La fonderie impériale » (17 quêtes) et huit pages dans le livre de l'ingénieur.

**Changements**
- « Forger le Cœur » demande aussi l'engrenage d'airain.
- Le sol des passerelles, escaliers, rampes, paliers et pièces-mécanismes passe en croisillons épais, comme la grille d'airain ; chaque marche d'escalier montre une rangée de croix entières. Plus aucune texture de passerelle n'est tassée.
- Nez des marches d'escalier en bandeau à rivets ; allégeur aux flasques creusés (on voit l'arbre tourner dans son palier) ; carter des pièces-mécanismes affiché seulement s'il a la place dessous ; étau de l'établi recentré.

**Corrections**
- Textures manquantes (touches rouges) sur les pièces ternies et vieillies : volant de l'allégeur, vanne, lampes, monte-charge, mécanismes.

---

## 12 novembre 2026 — versions 1.47.0 à 1.47.7

**Ajouts**
- **Machines d'Écho**, le pont entre Create et Ars Nouveau, en milieu de partie :
  - **Turbine d'Écho** : un moteur de Create qui boit de l'Écho liquide amené par les tuyaux (20 mB par seconde) pour 64 tr/min et 1 024 de force. L'arbre sort d'un logement creusé dans la face avant, et une cheminée à pales, creusée dans le dessus, évacue la vapeur d'Écho ;
  - **Sourcelink mécanique** : l'inverse, la rotation devient de l'Écho liquide, à pomper hors de sa cuve, avec un peu de perte. Son engrenage et sa gemme tournent avec l'axe ;
  - **Diffuseur d'Écho** : posé devant un ventilateur, il donne un nouveau traitement, l'imprégnation. Éclat d'améthyste ou lapis en gemme de source, bloc d'améthyste en bloc de gemme de source, sculk en éclat d'écho ;
  - **Condenseur d'Écho** : la source des jarres devient de l'**Écho liquide**, qui passe dans les tuyaux de Create (socle givré), et l'inverse à 90 % (socle chauffé au rouge, couvercle relevé, vapeur). Le liquide se voit dans la cuve à sa vraie hauteur. Au bec verseur, l'Écho liquide imprègne les objets un par un.
- **Glyphe de l'engrenage** (Ars Nouveau, niveau 2) : il accélère une machine de Create quelques secondes, grippe les automates (Rôdeur, Centurion nain, golems de l'End…) et soigne les gardiens d'airain.
- Les cuves des machines d'Écho ont des vitres en retrait d'un pixel, avec un bord bleu pâle et quelques reflets.
- **Ender Transmission** (mod à ajouter dans `mods/`, clients et serveur) : transmetteurs d'objets, de fluides et de rotation entre dimensions, et chargeur de chunks. Leurs recettes demandent des carapaces de shulker, donc l'accès au-delà de la passerelle ouverte par la mort du dragon. Nouvelle quête « Par-delà les dimensions » dans l'annexe Ingénierie et logistique.
- Livre de l'ingénieur : un cinquième sommaire, **Fusion**, avec une page par machine.
- Annexe Ingénierie : une ligne de cinq quêtes, « Les machines réfractaires », en haut du chapitre.

---

## 6 novembre 2026 — versions 1.44.0 à 1.46.1

**Ajouts**
- **Deux manuels d'armes** :
  - le *Règlement des armes de l'Empire* (livre, lingot de laiton, épée en fer) ;
  - le *Traité des armes de l'Écho* (livre, gemme d'Écho, éclat d'améthyste).

  Une page par arme, couronne, diadème et ensemble d'armure de fin : caractéristiques, pouvoirs, forge et une devise. Une page reste « ?????????? » tant que personne dans l'équipe n'a porté l'objet. Deux nouvelles quêtes dans l'annexe Arsenal.

- **Le choix final se fait dans le monde.**
  - À la mort de l'Empereur, sa machine reste à l'endroit où il est tombé, éteinte, et le Cœur d'Airain s'éteint.
  - Fin Empire : poser le Cœur éteint dans la machine, puis l'allumer avec un cœur du Gardien des enfers.
  - Fin Écho : poser le Cœur éteint sur le résonateur d'un Grand Relais, puis frapper avec le diapason d'Ada, un Écho primordial sur soi.

  La quête « Le choix final » se valide toute seule. Seule la fin choisie apparaît ensuite dans le livre.
- **Le Cœur brisé** : le premier Cœur, volé par Morgana. Le gardien du Vide le laisse une seule fois dans la partie, et il entre dans la recette du Cœur d'Airain. Le Cœur n'existe donc qu'en un seul exemplaire.
- Pages de Morgana III réécrites : le vol du premier Cœur.
- **Table d'enchantement de l'Empire** : un objet qui porte déjà l'enchantement paie moins. Pour un niveau normal, on paie seulement la différence (Protection III → IV : 3 niveaux au lieu de 14). Pour un niveau ouvert par un tome, la réduction est de 50 % au plus, soit 50 % divisés par le niveau maximum, pour chaque niveau déjà présent (Protection III → V : 25 niveaux au lieu de 40). Le prix réduit s'affiche comme chez les villageois : l'ancien prix barré, puis le nouveau.

**Changements**
- La reliure passe à neuf livres, avec les deux manuels.
- Commentaires du code plus clairs.
- Livre de quêtes : les plaques de titre de section sont retirées.

**Corrections**
- Plantage au lancement du jeu et du serveur depuis la 1.44.0 : le Traité des armes de l'Écho était enregistré deux fois.
- Textures retouchées : couronne d'airain sacrée, Chroniques, balise de défense, graisseur, et les trophées Œil du Gardien, Engrenage du Rôdeur, Cœur de magma et Sceau du Centurion.

---

## 5 novembre 2026 — versions 1.41.5 à 1.43.3

**Ajouts**
- **Améliorations de capitale**, après la fin. On pose des plans sur l'étendard de la capitale et on paie en soleils :
  - agrandissement : zone jusqu'à 320 blocs et 9 gardiens ;
  - infirmerie : régénération dans la zone et soin des gardiens ;
  - station météo : beau temps, pluie ou orage à volonté ;
  - forge de garnison : réparation de l'équipement porté.

  Quatre nouvelles quêtes dans l'annexe Bases et capitales, et une page dans le livre de l'ingénieur.
- **Nouveaux écrits**, pour que chaque camp ait son personnage clé, son dirigeant et son personnage secondaire :
  - Carnets d'Elias Vael (I à IV) ;
  - Journal d'Héléna Strass (7 pages déchirées) ;
  - Fragments brûlés d'Auguste Ferrand (I à III) ;
  - Pages de Morgana III, qui explique le gardien du Vide et son « Bientôt » ;
  - Dernière page d'Ada, au Grand Relais.
- **Fins complétées** :
  - Empire : le testament d'Auguste, donné avec la couronne ;
  - Écho : la voix d'Ada répond à Elias.

  Les épilogues passent à 5 pages.
- **Chroniques, archives** : un index complet des 51 écrits, rangé par camp puis par auteur. Les écrits pas encore trouvés apparaissent en « ?????????? », avec un compteur.

- **Musique** :
  - nouveau morceau de surface, Alone, en alternance avec le thème principal ;
  - deux nouveaux morceaux pour l'End, Almost Safe et Echoing Voices ;
  - tous les morceaux commencent par un court fondu d'entrée.
- **Thème d'Ada et d'Elias**, Mechanical Love : il joue la première fois qu'on trouve la lettre jamais ouverte, puis la première fois qu'on trouve la dernière page d'Ada.
- **Thème de la fin**, Epilogue : il joue au choix final, quelle que soit la fin.

**Changements**
- L'apprentie de Morgana a un nom : **Sybille Arden**. Ses carnets s'appellent maintenant « Carnet de Sybille Arden ».
- Balise de défense : les battements et la sirène ne jouent plus qu'au lancement et aux annonces de vague. La corne coupe tout.
- Livre de l'ingénieur à jour : balise, grand étendard, fragments de résonance.

**Corrections**
- Le rapport d'Elias Vael, sur le pupitre de la station de capsules, affichait les relevés d'Octave. Il a retrouvé ses 6 pages.
- Les écrits trouvés dans les coffres n'avaient pas de titre dans les archives des Chroniques.
- Épilogue Écho : il ne parle plus de Réfractaires vivants dans l'End.

---

## 4 novembre 2026 — versions 1.40.0 à 1.41.4

**Ajouts**
- **Bornes de commande**, après la fin : la Machine différentielle (Empire) et l'Archive résonante (Écho). On choisit des matières premières dans un catalogue, on paie en pièces, et la livraison arrive une minute plus tard sur la zone d'arrivage. Recettes à l'établi mécanique de Create et à l'appareil d'enchantement d'Ars Nouveau.
- Grand étendard : la bannière simple peut être placée à gauche ou à droite.
- **La voie de l'Écho étoffée** : nouveau chapitre « La voie de l'Écho », avec les carnets de l'apprentie de Morgana en récompense des quêtes.
- **Musique** : le thème principal au menu et en surface, Hells Guards dans le Nether.

**Changements**
- **Tous les identifiants et fichiers du mod passent en anglais.** Les mondes existants sont convertis automatiquement.
- Livre de quêtes réorganisé :
  - groupes de chapitres (L'Empire, La voie de l'Écho, Annexes) ;
  - chapitres centrés ;
  - titres de section en plaques de laiton.
- Textures retouchées : épées, plaques de fondation (rouage et cristal arcanique), motifs d'étendard (avec leur relief).

**Corrections**
- L'ancienne petite balise a été retirée.
- Faux avertissements du diagnostic au démarrage.

---

## 3 novembre 2026 — versions 1.24.1 à 1.39.0

**Ajouts**
- **Modules de gardien** : 6 modules (tête, épaules, torse), passage au niveau II à la table de forgeron.
- **Netherite sacrée**, qui améliore :
  - la couronne ;
  - la fondation : zone ×1,5 et 6 gardiens ;
  - la balise : elle foudroie les assaillants ;
  - le socle : effet de niveau II.
- **Plaque impériale** (bloc d'étoile du Nether, assemblage au déployeur).
- **Lignée de l'Empire**, réservée à la fin Empire : armures sacrée et impériale, armes (épée, katana, espadon, twinblade), pioche Filon, sceptre impérial.
- **Lignée de l'Écho**, réservée à la fin Écho :
  - diadème, arcanium, bloc d'écho primordial ;
  - armures et armes runiques puis arcaniques ;
  - sceptre arcanique.
- **Coiffes de fin** :
  - Empire : couronne, casque couronné, couronne sacrée, Couronne de l'Empereur ;
  - Écho : casque au diadème, tiare runique, Nimbe.

  Les coiffes finales permettent de voler.
- **Gardiens d'élite** : Capitaine impérial et Gardien d'Écho, un par base.
- **Trône impérial et Solium de la Prêtresse** :
  - Trône : décrets de guerre, de forge et de prospérité ;
  - Solium : chants des âmes, de la croissance et de la résonance.
- **Capitales impériale et arcanique**, avec les couleurs de leur camp.
- **Trophées des boss avancés** : force, résistance, célérité, absorption, satiété.
- **Gravure des trophées** (2 couronnes) : un second effet par trophée.
- Livre de l'ingénieur : quatre sommaires (blocs, objets, Empire, Écho), un chapitre par set.

**Changements**
- Nouvelles icônes d'armes, nouvelles textures des katanas et du lingot d'arcanium.
- Livres : signet de ruban pour revenir au sommaire, et touches Début / Retour arrière.

**Corrections**
- Plantage « Not building! » dans l'aperçu de l'écran du socle.
- Mise en page des livres : sommaire, numéros de page, trophées, Chroniques, atlas.
- Coiffes sans cube, zone de l'espadon, tourbillon de la twinblade, recettes d'Ars Nouveau.

---

## 2 novembre 2026 — versions 1.21.0 à 1.24.0

**Ajouts**
- **Gardiens d'airain** : automates réparés à la clé qui défendent les bases.
- **Choix final** entre la fin Empire et la fin Écho, avec livres d'épilogue, récompenses et bénédiction de l'Écho (sonar, moisson d'âmes).
- **Couronne d'airain** : modèle 3D, loupe d'ingénieur avec zoom, casque couronné.
- **Chroniques oubliées** : le récit, le journal de bord et les archives des écrits.
- **Reliure de l'ingénieur** : huit livres rangés ensemble, ouverts par onglets depuis un sac.
- **Livre de l'ingénieur**, le manuel des machines de l'Empire.
- Tableau de service, atlas impérial, presse à affiches (affiches impériales et réfractaires).
- **Suites de fin** : rebâtir l'Empire (charte impériale) ou apaiser les relais.
- Comptoirs : cartes de l'Empire et plans de construction.

**Changements**
- Touches : la Reliure sur K (B ouvre les sacs), la loupe sur H.

---

## 30 octobre 2026 — versions 1.18.0 à 1.20.0

**Ajouts**
- **Balise de défense** : tour-phare à sirène (3 × 3 × 8), qui déclenche un assaut en vagues.
- **Codex de l'Empire** : une page par créature, notes d'ingénieur, pages de boss.

**Corrections**
- Le registre des fondations s'ouvre dans son propre écran, et sa mise en page ne déborde plus.

---

## 29 octobre 2026 — versions 1.9.0 à 1.17.1

**Ajouts**
- **Grand étendard**, avec une bannière réglable :
  - mât de 5 à 8 blocs ;
  - franges, fleurons, bannière double, lanternes ;
  - mode décoratif.
- **Bannières** :
  - gabarit pour copier et coller une apparence ;
  - partitions, mise en berne, vent selon la météo ;
  - hissage par rotation Create ou selon la présence de joueurs ;
  - bannière murale.
- **Piédestal de l'Empire v2** : matériaux, velours, présentations (cloche, chevalet), plaque gravée, éclairage.
- **Banc d'entretien v2** (modules, affûtage). Le désenchanteur peut purger les malédictions.
- Interfaces au style de l'Empire (laiton, rivets, touches de machine à écrire).

---

## 28 octobre 2026 — versions 1.4.0 à 1.8.3

**Ajouts**
- **Table d'enchantement de l'Empire**, qui lit les bibliothèques sculptées et utilise les tomes anciens avec l'encre runique, et **désenchanteur**.
- **Socle de l'Empire** : un trophée de boss exposé donne son effet à toute l'équipe.
- **Pierres de fondation** et **registre des fondations** : bases nommées, zone réglable, titre à l'entrée.
- **Étendard de fondation** : trois styles de mât, bannière animée, motifs de l'Empire et des Réfractaires.
- Gardien des Cieux translucide, avec des ailes en vitrail.

---

## 27 octobre 2026 — versions 1.0.0 à 1.3.2

**Ajouts**
- **Banc d'entretien** : une machine de Create qui répare l'équipement à l'huile. Le temps dépend de la vitesse de rotation et des enchantements.

---

*Avant le 27 octobre : quêtes, structures, textes et réglages du pack (KubeJS), sans le mod. Ces changements n'ont pas été notés au jour le jour.*

# Sauvegarde du pack « L'Empire d'Airain »

Branche à part du dépôt du mod : rien ici n'est compilé par la CI (elle ne tourne que sur `main`).
Dernière sauvegarde : 3 décembre 2026, mod 1.83.0.

## Contenu

| Dossier | Ce que c'est |
|---|---|
| `pack/` | Le pack complet tel qu'il est livré : `config` (quêtes FTB), `defaultconfigs`, `mods` (jar du mod), `schematics`, `README.md`, `CHANGELOG.md` (notes de version, à compléter à chaque livraison ; README et CHANGELOG restent sur GitHub, hors des zips livrés). |
| `outils/` | Les scripts qui fabriquent le pack (générateurs de quêtes, structures, textures, modèles, aperçus) et leurs données. |

Le mod lui-même (code Java, ressources) est sur la branche `main`.

## Restaurer dans une nouvelle session

1. Cloner le dépôt, puis la branche : `git clone -b sauvegarde https://github.com/Chat-Mort/Airain-mod-create-integration sauvegarde`
2. Copier `pack/` vers `/home/claude/empire-airain-pack` et `outils/` vers le dossier de travail de la session.
3. Les scripts contiennent le chemin de l'ancien dossier de travail
   (`/tmp/claude-0/-home-claude/c0fedc50-c1fd-5e3d-b135-6ac1b8100b13/scratchpad`) : le remplacer par le nouveau
   dans tous les `*.py` (`grep -rl` puis `sed -i`).
4. Le mod : cloner `main` dans `/home/claude/airain-mod-create-integration`.

## Les outils principaux

| Script | Rôle |
|---|---|
| `gen_v2.py <pack>` | Génère tout le livre de quêtes (`config/ftbquests/quests`). Lit aussi `descriptions_revue.py`, `descriptions_revue2.py`, `passe_corrections.py` (corrections de la passe complète) et `mise_en_page.py` (positions, groupes de chapitres, titres de section). |
| `snbt_check.py <pack>/config/ftbquests/quests` | Vérifie les fichiers de quêtes générés. |
| `diag_gen.py <pack>` | Met à jour la liste d'identifiants du diagnostic au démarrage (`airain_diagnostic.js`). |
| `livre_audit/carte.py` | Dessine la carte de chaque chapitre (croisements, traits sur une quête). |
| `titres/plaques.py` | Plaques des titres de section (police du jeu). |
| `ecrits.py <pack>` | Écrits ajoutés le 5 novembre (Elias, Héléna, Ferrand, Morgana III, Ada) : textes dans `ecrits_textes.py`, quêtes dans `ecrits_quetes.py`. |
| `carnet.py <pack>` | Pages du carnet de l'apprentie (butins + textes). |
| `musique.py <pack>` | Musiques du pack (`assets/minecraft/sounds.json` du mod). |
| `musique_audio.sh <pack>` | Prépare les morceaux de `musique_in/` (sources) : volume -19 LUFS et fondu d'entrée de 2,5 s. |
| `echo_contenu.py`, `echo_structures.py`, `avant_poste.py`, `structures_plus.py`, `ruine.py`… | Contenu et structures (NBT) du pack. |
| `borne/`, `trone/`, `balise7/` | Modèles 3D en voxels et leurs aperçus ; `borne/integrer.py` écrit les modèles des bornes dans le mod. |
| `anglais/carte.py`, `anglais/appliquer.py` | Table français → anglais des identifiants et fichiers (passage en anglais du 4 novembre). |
| `retouches_liam/` | Textures retouchées par Liam : ne jamais les écraser. |

## Non sauvegardé (téléchargeable à nouveau)

- `mcmeta-assets`, `mcmeta-data`, `mcmeta-reg` partiellement : ressources et données de Minecraft 1.21.1 (dépôt GitHub misode/mcmeta, branches `assets`, `data`, `registries`). Seuls la police `ascii.png` et `sounds.json` sont gardés.
- Les sources d'autres mods décompressées pour étude (Create, Gunsmith, FTB, etc.).
- `avant_poste_pieces.json` : cache régénéré par `avant_poste.py`.
- Le zip livré (`empire-airain-pack.zip`, le même pour les joueurs et le serveur) : se refait depuis `pack/` avec
  `zip -qr ../empire-airain-pack.zip config defaultconfigs mods schematics`.

- Les clones de dépôts externes (`ars`, `cj`, `kjsc`, `kjsrc`, `mcmeta-reg`, `sb`, `simproj`, `ss`) : sources d'autres mods et registres de Minecraft, à recloner si besoin.
- Ordre des générateurs de ressources : passerelles_ressources, ateliers_ressources, atelier_ressources, puis mecanismes_ressources en dernier (il ajoute la condition « retracted » aux passerelles).

- Après tout générateur de textures : python3 outils/rouge_imperial.py (dépôt du mod), qui ne recolore que les textures patinées pas encore traitées.
- Après textures_finales.py : outils/airain/cisele_ressources.py (airain ciselé d après la retouche de Liam), puis outils/rouge_imperial.py. Les retouches de Liam (outils/textures_liam.txt du dépôt du mod) ne sont jamais écrasées.

## Interface HD (17 au 21 novembre 2026)

Le pack « Airain-Interface-HD » est rangé dans le mod lui-même (`src/main/resources/resourcepacks/interface_hd` sur `main`).
Les scripts qui l'ont généré (maquettes `gui_neuf`) n'ont pas été sauvegardés et sont perdus : une retouche de l'interface
se fait désormais directement sur les images du pack, ou en réécrivant le générateur de la pièce concernée.

## Depuis la 1.92 : plus de dossier `kubejs`

Les anciens fichiers de `pack/kubejs` sont dans le dépôt du mod :
- données (structures, butins, recettes, prédicats, tags…) : `src/main/resources/resourcepacks/airain_donnees/data/`, pack intégré toujours actif, au-dessus des autres mods ;
- textures, langues, sons : `src/main/resources/assets/` ;
- les scripts sont réécrits en Java dans `fr.chatmort.airain.pack`.
Les générateurs de `outils/` qui écrivaient dans `pack/kubejs/data` ou `pack/kubejs/assets` doivent viser ces dossiers du mod.

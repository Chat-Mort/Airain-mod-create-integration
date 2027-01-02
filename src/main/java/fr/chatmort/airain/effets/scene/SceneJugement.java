package fr.chatmort.airain.effets.scene;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : le Jugement. Une épée géante sort d'un ciel d'engrenages et tombe quand le joueur abat la sienne.
 * Reprise exacte de l'aperçu validé par Liam (31 déc. 2026) : tout est calculé à partir du temps écoulé, rien n'est mémorisé,
 * donc le mouvement est fluide à toute fréquence d'images et identique chez tous les joueurs.
 * Repère : l'origine est au sol, sous la cible ; 1 = un bloc.
 */
public final class SceneJugement {
	private SceneJugement() {}

	// ------------------------------------------------------------ la partition (secondes)
	public static final float SCEAU = .1f, CIEL = .2f, SORT = .5f, PEND = .98f, TOMBE = 1.02f, IMPACT = 1.16f, V1 = 1.42f, V2 = 1.56f, FIN = 2.7f, DUREE = 4.4f;
	/** Hauteur du ciel d'engrenages. */
	public static final float HC = 13.4f;

	/** Ce que la scène doit savoir du monde à cet instant. */
	public static final class Etat {
		public Vol vol;                                                  // le vol en cours (les deux couronnes)
		public float t;                                                  // secondes depuis le début
		public float k = 1;                                              // échelle du ciel (plus petit sous un plafond bas)
		public final Vector3f lanceur = new Vector3f(0, 0, 4.6f);        // pieds de celui qui frappe
		public boolean moi;                                              // vu par ses propres yeux : les filets s'écartent
		public Vector3f garde, pointe;                                   // la lame tenue (null : vue par ses propres yeux)
		public Vector3f[] voisins = {};                                  // pieds des ennemis voisins
		public Voxels epee;                                              // l'arme, pixel par pixel
		public float[] grande, petite;                                   // engrenages : x y z, normale, u v
		public Sol sol = (x, z) -> 0;                                    // hauteur du sol (NaN : pas de sol)
		public boolean auSol = true;                                     // faux : cible trop haut, pas de décor au sol
		public float face;                                               // angle qui tourne le plat de l'épée vers celui qui regarde
		public float jour = .82f;                                        // lumière du monde sur les débris (0 à 1)
		public float[][] bloc = {{0, 0, 1, 1}, {0, 0, 1, 1}};            // texture du bloc arraché : côté, dessus
		public float[] herbe = {1, 1, 1};                                // teinte du dessus
		// 2.0 : ce dont les cinq autres pouvoirs ont besoin
		public float decalX = .5f, decalZ = .5f;                         // centre du bloc le plus proche de l'origine
		public float force = 1;                                          // taille ou portée, selon le palier (1 = arme impériale)
		public String nom = ""; public float[] lettres = {};                 // gravure : le nom de la plaque, et le milieu de chaque lettre
		public float pente;                                              // l'onde monte ou descend vers sa cible
		public boolean echo;                                             // couleurs de l'Écho
		public Matrix4f arme;                                            // l'arme tenue : poignée à l'origine, lame vers +y (null : pas vue)
		public Matrix4f vue;                                             // à la 1re personne : le repère de la caméra
		public float[] tailles = {};                                     // hauteur des ennemis touchés
		public Matiere matiere;                                          // la texture du bloc de chaque colonne du sol
		// 2.0 : ce dont les deux scènes du choix final ont besoin
		public Sol loin = (x, z) -> 0;                                   // hauteur du paysage, loin autour (NaN : inconnu)
		public float cap;                                                // où regarde celui qui a choisi (0 = vers la machine)
		public float place = 1;                                          // 1 à ciel ouvert, moins sous un plafond : la sphère se fait plus petite
		public boolean couvert;                                          // il y a un toit au-dessus
		public float coeur = 3.05f;                                      // hauteur du Cœur au-dessus du sol
		public java.util.function.Function<String, Voxels> objet;        // un objet du jeu, pixel par pixel
		// 2.0 : ce dont l'assaut de la balise a besoin
		public float[] bord = {};                                        // hauteur du sol au pied de la muraille, tout autour
		public int[] donnees = {};                                       // foreuses ou noyaux (SceneSiege.lire)
		public Terre[] terres = {};                                      // la terre de chaque foreuse
		public Vector3f[] joueurs = {};                                  // les défenseurs présents
		public float phare, compte = -1, perce = -1, sortie;             // angle du phare ; temps du compte à rebours et des foreuses en cours ; muraille qui s'efface
		// 2.0 : ce dont les scènes des gardiens ont besoin
		public final Vector3f gardien = new Vector3f();                  // ses pieds
		public float gCap, echelle = 1;                                  // où il regarde (0 = vers +z), sa taille
		public float devant = 9;                                         // rappel au trône : place devant ses yeux, en blocs
		public float libre = 16, arriere = 4;                            // place au-dessus de lui et dans son dos, en blocs
		public float[] caps = {};                                        // où regardent les gardiens voisins
		public boolean court, sobre;                                     // tir abrégé ; vu de loin ou au milieu de beaucoup d'autres : moins de débris
		// 2.0 : ce dont les scènes des sceptres ont besoin ; un rang par gardien, dans l'ordre de « voisins »
		public Vector3f[] de = {}, vers = {};                            // d'où il part, où il arrive
		public boolean[] vise = {}, la = {};                             // il a un ennemi à charger ; il est encore debout
		public float[] cote = {};                                        // la direction de sa charge (0 = vers +z)
		public SceneGardien.Pose[] reel = {};                            // sa pose telle que le jeu vient de la dessiner (null : inconnue)
		// 2.0 : ce dont les scènes du Chœur des Égarés ont besoin
		public final Vector3f reso = new Vector3f(0, 1.5f, 1.9f), bete = new Vector3f(0, 0, 10);   // le résonateur ; les pieds de la bête, là où on la dessine
		public float beteCap = (float) Math.PI, beteH = 2.5f, beteL = 2.5f;   // où elle regarde (0 = vers +z), sa hauteur, sa largeur
		public float[] peau = {}; public int nPeau;                      // ses facettes, relevées sur son vrai modèle (SceneChoeur.FACE nombres chacune)
		public boolean eau;                                              // dans le vide, le sol noir est un miroir
		public int jMoi = -1;                                            // lequel des joueurs regarde par ses propres yeux
		// 2.0 : ce dont l'avant-poste rallumé et le relais apaisé ont besoin : les vrais blocs autour, dans le repère de la scène
		public float[][] lampes = {};                                    // {x, y, z, sorte} : 0 vitre, 1 lampe, 2 cristal
		public float[][] bannieres = {}, comptoirs = {};                 // vraies bannières et vrais comptoirs de la zone
		public float tour, limite = 46;                                  // rotation de la scène ; jusqu'où va la zone protégée
		public String[] tenue = {};                                      // forges de garnison : l'équipement du joueur (bottes, jambières, plastron, casque, arme)
		// 2.0 : ce dont les petites retouches ont besoin
		public SceneLivraison.Morceau[] morceaux = {};                   // la caisse de l'Écho, coupée en soixante-quatre
		public float[][] formes = {};                                    // sonar : les facettes de chaque créature, dans le repère de la scène (null : pas vue)
		private Vector3f depart;
		/** Le point de départ de l'obus, calculé une seule fois. */
		Vector3f depart(java.util.function.Supplier<Vector3f> f) { return depart == null ? depart = f.get() : depart; }
		boolean touche() { return voisins.length > 0; }
	}
	public interface Sol { float y(float x, float z); }
	/** Texture (côté, dessus) et teinte du bloc qui se trouve au sol en (x, z). */
	public record Terre(float[][] bloc, float[] herbe) {}
	public interface Matiere { Terre en(float x, float z); }

	/** Les pixels opaques d'une texture d'épée tenue en diagonale, pointe en haut à droite. */
	public static final class Voxels {
		final int n; final float[] u, v, r, haut, cr, cv, cb; final float uMax, lg; final float px;
		/** argb : couleur du pixel (x, y), lignes du haut vers le bas. */
		public Voxels(int cote, int[] argb) {
			int k = 0;
			for (int c : argb) if ((c >>> 24) >= 100) k++;
			n = k; u = new float[n]; v = new float[n]; r = new float[n]; haut = new float[n]; cr = new float[n]; cv = new float[n]; cb = new float[n];
			px = 32f / cote;
			float mi = (cote - 1) / 2f, min = 1e9f, max = -1e9f; k = 0;
			for (int y = 0; y < cote; y++) for (int x = 0; x < cote; x++) {
				int c = argb[y * cote + x];
				if ((c >>> 24) < 100) continue;
				float a = x - mi, b = mi - y;
				u[k] = (a + b) / 1.4142f; v[k] = (a - b) / 1.4142f; r[k] = hs(x * 7.3f + y * 91.7f);
				cr[k] = (c >> 16 & 255) / 255f; cv[k] = (c >> 8 & 255) / 255f; cb[k] = (c & 255) / 255f;
				min = Math.min(min, u[k]); max = Math.max(max, u[k]); k++;
			}
			uMax = max; lg = max - min;
			for (int i = 0; i < n; i++) haut[i] = (u[i] - min) / Math.max(1, max - min);
		}
	}

	// ------------------------------------------------------------ petits outils
	static final float PI2 = 6.2832f;
	static float cl(float x, float a, float b) { return Math.min(b, Math.max(a, x)); }
	static float cl(float x) { return cl(x, 0, 1); }
	/** Passage doux de 0 à 1 entre a et b. */
	public static float S(float a, float b, float x) { x = cl((x - a) / (b - a)); return x * x * (3 - 2 * x); }
	static float L(float a, float b, float k) { return a + (b - a) * k; }
	static float out(float x) { float m = 1 - cl(x); return 1 - m * m * m; }
	static float back(float x) { float m = cl(x) - 1; return 1 + 2.9f * m * m * m + 1.9f * m * m; }
	static float exp(float x) { return (float) Math.exp(x); }
	static float sin(float x) { return (float) Math.sin(x); }
	static float cos(float x) { return (float) Math.cos(x); }
	static float hs(float n) { double x = Math.sin(n * 127.1) * 43758.5453; return (float) (x - Math.floor(x)); }

	/** Lumière de la scène sur une face : ciel, sol et une lueur de côté, pour que l'épée se lise de jour comme de nuit. */
	/** Éclairage du terrain soulevé : bleuté la nuit, celui des blocs du jeu en plein jour. */
	static float terrain(Vector3f n, int canal, float jour) {
		float k = S(.5f, 1, jour), g = n.y * n.y * (n.y > 0 ? 1 : .5f) + n.z * n.z * .8f + n.x * n.x * .6f;
		return (lumiere(n, canal) / .82f * (1 - k) + g * k) * jour;
	}
	/** La lampe de la scène en train de se dessiner, quand elle éclaire tout ce qu'elle montre (null : aucune). */
	static Cite.Jour jour;
	static float lumiere(Vector3f n, int canal) {
		float h = .5f * n.y + .5f, dir = Math.max(0, (-6 * n.x + 12 * n.y + 8 * n.z) / 15.62f) * .55f;
		return (L(SOL[canal], AIR[canal], h) * .85f + LUNE[canal] * dir) + (jour == null ? 0 : jour.plus(n, canal));
	}
	private static final float[] AIR = {.663f, .714f, .933f}, SOL = {.29f, .263f, .314f}, LUNE = {.804f, .839f, 1f};

	// ------------------------------------------------------------ particules : position calculée à partir de l'âge
	private record Etincelle(float t, int ou, float vx, float vy, float vz, float vie, float l) {}
	private record Braise(float t, float x, float z, float vx, float vy, float vz, float vie, float f) {}
	private record Debris(float x, float z, float vx, float vy, float vz, float s, float r, float vie) {}
	private record Dalle(float a, float r, float h, float i, float s, float q) {}
	private static final Etincelle[] ETI = new Etincelle[350];
	private static final Braise[] BRA = new Braise[110];
	private static final Debris[] DEB = new Debris[90];
	private static final Dalle[] DAL = new Dalle[26];
	static {
		var R = new java.util.Random(7);
		for (int i = 0; i < ETI.length; i++) {
			float a = R.nextFloat() * PI2;
			if (i < 230) { float h = R.nextFloat(), v = (4 + R.nextFloat() * 13) * (1 - h * .6f);
				ETI[i] = new Etincelle(IMPACT + R.nextFloat() * .05f, 0, cos(a) * v, 5 + h * 13 * R.nextFloat(), sin(a) * v, .45f + R.nextFloat() * .85f, .03f + R.nextFloat() * .045f); }
			else { int k = i < 290 ? 1 : 2; float v = 2 + R.nextFloat() * 6;
				ETI[i] = new Etincelle((k == 1 ? V1 : V2) + .09f, k, cos(a) * v, 2 + R.nextFloat() * 7, sin(a) * v, .35f + R.nextFloat() * .5f, .025f + R.nextFloat() * .03f); }
		}
		for (int i = 0; i < BRA.length; i++) { float a = R.nextFloat() * PI2, r = (float) Math.sqrt(R.nextFloat()) * 5;
			BRA[i] = new Braise(IMPACT + .2f + R.nextFloat() * 1.7f, cos(a) * r, sin(a) * r, (R.nextFloat() - .5f) * .5f, .7f + R.nextFloat() * 1.8f, (R.nextFloat() - .5f) * .5f, .8f + R.nextFloat() * .9f, R.nextFloat() * 6); }
		for (int i = 0; i < DEB.length; i++) { float a = R.nextFloat() * PI2, r = .6f + R.nextFloat() * 2.2f, v = 2 + R.nextFloat() * 6;
			DEB[i] = new Debris(cos(a) * r, sin(a) * r, cos(a) * v, 5 + R.nextFloat() * 8, sin(a) * v, i < 9 ? .4f + R.nextFloat() * .22f : .12f + R.nextFloat() * .2f, R.nextFloat(), 1.5f + R.nextFloat() * .8f); }
		for (int i = 0; i < DAL.length; i++) DAL[i] = new Dalle(i / 26f * PI2 + R.nextFloat() * .15f, 1.5f + (i % 2) * 1.2f + R.nextFloat() * .3f, .22f + R.nextFloat() * .3f, .25f + R.nextFloat() * .35f, .6f + R.nextFloat() * .35f, R.nextFloat());
	}

	/** Secousse de la vue, de 0 à 1 (0 avant l'impact, puis elle s'éteint). */
	public static float secousse(float t) { return t < IMPACT ? 0 : exp(-(t - IMPACT) * 4.2f); }
	/** Hauteur d'une cible écrasée par le coup : elle se tasse puis se redresse comme un ressort. */
	public static float ecrase(float a) { return a < 0 || a > .7f ? 1 : 1 - .6f * exp(-a * 6) * cos(a * 20); }

	// ------------------------------------------------------------ l'image à l'instant t
	public static void dessiner(Etat e, Toile w) {
		float t = e.t, I = t - IMPACT, hc = HC * e.k, vie = 1 - S(FIN + .7f, FIN + 1.4f, t);
		float ec = I > 0 ? exp(-I * 8) : 0;
		filets(e, w, t);
		lame(e, w, t);
		ciel(e, w, t, I, hc, vie);
		if (e.auSol) sol(e, w, t, I, vie, ec);
		grandeEpee(e, w, t, I, hc);
		impact(e, w, t, I, ec);
		if (e.auSol) debris(e, w, I);
		particules(e, w, t);
		voisins(e, w, t, I);
	}

	/** La lame de celui qui frappe s'illumine de la garde à la pointe. */
	private static void lame(Etat e, Toile w, float t) {
		if (e.garde == null || e.pointe == null) return;
		float bl = S(.05f, .4f, t) * (1 - S(1.5f, 2.1f, t)), ec = .8f * exp(-Math.abs(t - .42f) * 9);
		w.halo(e.pointe.x, e.pointe.y, e.pointe.z, .6f + 1.5f * bl + ec, bl);
		for (int i = 1; i < 5; i++) { float q = i / 5f; w.halo(L(e.garde.x, e.pointe.x, q), L(e.garde.y, e.pointe.y, q), L(e.garde.z, e.pointe.z, q), .42f, bl * .45f); }
	}

	/** Filets de lumière qui montent autour de celui qui frappe. */
	private static void filets(Etat e, Toile w, float t) {
		float fa = S(0, .15f, t) * (1 - S(.75f, 1.05f, t));
		if (fa <= 0) return;
		Vector3f p = new Vector3f(), q = new Vector3f();
		for (int k = 0; k < 4; k++) {
			boolean suite = false;
			for (int i = 0; i <= 26; i++) {
				float u = i / 26f, h = u * 2.9f - 1f + t * 3.2f, y = cl(h, 0, 2.9f), a = k * 1.571f + h * 2.6f + t * 3, r = .95f * (1 - y / 3.6f) * (e.moi ? 1.7f : 1) + .06f;
				q.set(e.lanceur.x + cos(a) * r, e.lanceur.y + y + .05f, e.lanceur.z + sin(a) * r);
				if (suite && h > 0 && h < 2.9f) {
					float al = fa * sin(u * 3.14f), g = .35f * al;
					w.ruban(p, q, .09f, .09f, g, .6f * g, .15f * g, g, .6f * g, .15f * g);
					w.ruban(p, q, .03f, .03f, al, .95f * al, .7f * al, al, .95f * al, .7f * al);
				}
				suite = true; p.set(q);
			}
		}
	}

	/** Les cinq engrenages, le cadran du ciel, l'ouverture et le faisceau. */
	private static void ciel(Etat e, Toile w, float t, float I, float hc, float vie) {
		float as = back((t - CIEL) / .5f), fe = S(FIN + .65f, FIN + 1.3f, t), k = e.k;
		float ro = t * .9f + S(PEND, IMPACT, t) * 1.5f + (I > 0 ? out(I) * .8f : 0), gk = cl(as, 0, 1.2f) * (1 - fe);
		if (gk > .01f) roue(w, e.grande, 0, hc + ((1 - cl(as)) * 5 + fe * 5) * k, 0, gk * k, ro);
		for (int i = 0; i < 4; i++) {
			float a = i * 1.5708f + .7854f, b = back((t - CIEL - .08f - i * .06f) / .45f), f = 1 - fe, d = (6.45f + (1 - cl(b)) * 9 + fe * 7) * k;
			if (b > 0 && f > .02f) roue(w, e.petite, cos(a) * d, hc + (1 - cl(b)) * 2 * k, sin(a) * d, Math.max(.001f, f * cl(b * 2)) * k, -ro * 28 / 12 + .13f + a * (28f / 12 + 1));
		}
		float op = .75f * vie * (1 - fe);
		if (op > .01f && t > CIEL) disque(w, M.CADRAN_CIEL, hc + .4f * k, 7.5f * k, -t * .35f, S(CIEL, .8f, t) * 1.3f, op);
		float ouv = S(.4f, .7f, t) * (1 - S(.1f, .9f, I)) * .9f + (t > FIN ? S(FIN, FIN + .4f, t) * (1 - fe) * .8f : 0);
		if (ouv > .01f) disque(w, M.HALO, hc + .1f, 3.5f * k * (1 + .1f * sin(t * 20)), 0, 9, ouv);
		float fo = S(.45f, .8f, t) * (1 - S(PEND, IMPACT, t));
		if (fo > .01f) cylindre(w, 1.5f * k, 2.5f * k, hc, 0, 3, t * .7f, .5f * fo, 1);
	}

	/** Un engrenage : la forme de l'aperçu, éclairée face par face. */
	static void roue(Toile w, float[] g, float x, float y, float z, float ech, float rot) {
		if (g == null) return;
		float c = cos(rot), s = sin(rot);
		Vector3f n = new Vector3f();
		for (int i = 0; i + 24 <= g.length; i += 24) {
			// la roue est couchée : (x, y, z) de la forme devient (x, −z, y), centrée sur son épaisseur
			float nx = g[i + 3], ny = -g[i + 5], nz = g[i + 4];
			n.set(nx * c + nz * s, ny, -nx * s + nz * c);
			float px = 0, py = 0, pz = 0;
			for (int j = 0; j < 4; j++) {
				int o = i + Math.min(j, 2) * 8;
				float X = g[o] * ech, Y = (-g[o + 2] + .26f) * ech, Z = g[o + 1] * ech;
				px = x + X * c + Z * s; py = y + Y; pz = z - X * s + Z * c;
				if (j == 0 && (w.oeil.x - px) * n.x + (w.oeil.y - py) * n.y + (w.oeil.z - pz) * n.z <= 0) break;   // face cachée
				w.s(M.AIRAIN, px, py, pz, g[o + 6] * .5f, g[o + 7] * .5f, Math.min(1, (lumiere(n, 0) + .47f) * .8f), Math.min(1, (lumiere(n, 1) + .35f) * .8f), Math.min(1, (lumiere(n, 2) + .12f) * .8f), 1);
			}
		}
	}

	/** Un disque de texture à plat dans le ciel, qui se révèle du centre vers le bord. */
	private static void disque(Toile w, M m, float y, float r, float rot, float rayon, float op) {
		for (int i = 0; i < 40; i++) for (int j = 0; j < 8; j++) {
			for (int s = 0; s < 4; s++) {
				float a = (i + (s == 1 || s == 2 ? 1 : 0)) / 40f * PI2, q = (j + (s > 1 ? 1 : 0)) / 8f * 1.04f;
				w.s(m, cos(a + rot) * q * r, y, sin(a + rot) * q * r, .5f + cos(a) * q * .5f, .5f + sin(a) * q * .5f, 1, 1, 1, cl(op * S(rayon, rayon - .12f, q)));
			}
		}
	}

	/** Colonne ou mur de lumière, plus vif en bas (ou en haut si sens = 1). */
	private static void cylindre(Toile w, float r0, float r1, float h, float y, float rep, float rot, float op, int sens) {
		op = cl(op);
		for (int i = 0; i < 40; i++) for (int s = 0; s < 4; s++) {
			float q = (i + (s == 1 || s == 2 ? 1 : 0)) / 40f, a = q * PI2 + rot, r = s > 1 == (sens == 1) ? r0 : r1;
			float haut = s > 1 ? 1 : 0;
			w.s(M.COLONNE, cos(a) * r, y + haut * h, sin(a) * r, q * rep, sens == 1 ? haut : 1 - haut, 1, 1, 1, op);
		}
	}

	// ------------------------------------------------------------ le sol
	private static void sol(Etat e, Toile w, float t, float I, float vie, float ec) {
		// le cadran se trace dans le sens des aiguilles
		float ang = S(SCEAU, .72f, t) * 6.4f, op = (.95f + .5f * exp(-Math.abs(I) * 6)) * vie * (I > 0 ? L(1, .55f, S(0, .6f, I)) : 1), ch = S(2.6f, 3.4f, t) * .8f;
		float rot = -.12f * S(0, 1, t) + (I > 0 ? .5f * out(I / 2.5f) : 0), taille = 5 * L(.8f, 1, out(t / .7f)) * (I > 0 ? 1 + .05f * exp(-I * 7) : 1);
		if (op > .01f && ang > 0) tapis(e, w, M.CADRAN_SOL, taille, rot, .03f, (r, a) -> { float d = ang - a; return op * (ang > PI2 ? 1 : S(0, .12f, d)); }, ch);
		if (ang < PI2 && ang > 0) tapis(e, w, M.CADRAN_ECLAT, taille, rot, .034f, (r, a) -> { float d = ang - a; return d < 0 ? 0 : S(.3f, 0, d) * S(0, .06f, d); }, 0);
		// l'aiguille fait un tour et arrive sur XII à l'impact
		float ai = S(.25f, .45f, t) * (1 - S(0, .35f, I));
		if (ai > .01f) { float a = PI2 * (1 - S(.3f, IMPACT, t)), sx = sin(a), cz = cos(a); Vector3f p = new Vector3f(), q = new Vector3f();
			for (int i = 0; i < 6; i++) { float r0 = i * .517f, r1 = r0 + .517f; aPlat(e, w, -sx * r0, -cz * r0, -sx * r1, -cz * r1, cz * .11f, -sx * .11f, ai); } }
		// fissures : un creux sombre, puis l'or qui refroidit
		float fr = out(I / .34f) * 1.3f, ft = 1 - S(3.3f, 4.2f, t);
		if (I > 0 && ft > .01f) {
			tapis(e, w, M.FISSURES_NOIRES, 6.5f, 0, .022f, (r, a) -> .95f * ft * S(fr, fr - .12f, r), 0);
			float or = ft * (.82f + .18f * sin(t * 7) + ec * 1.2f);
			tapis(e, w, M.FISSURES_OR, 6.5f, 0, .026f, (r, a) -> or * S(fr, fr - .12f, r) * L(.3f, 1, S(.04f, .3f, r)), S(2.3f, 3.6f, t));
		}
		float lu = I > 0 ? (.26f + .05f * sin(t * 7) + ec * .7f) * ft : .16f * S(.3f, .9f, t);
		if (lu > .01f) tapis(e, w, M.HALO, 8, 0, .04f, (r, a) -> lu, 0);
		// ondes de choc
		for (int i = 0; i < 3; i++) {
			float q = I - i * .09f, d = i == 0 ? .62f : i == 1 ? .8f : 1.1f;
			if (q <= 0 || q >= d) continue;
			float r = out(q / d) * (i == 0 ? 10.5f : i == 1 ? 7.5f : 13), a = (float) Math.pow(1 - cl(q / d), 1.4) * (i == 0 ? 1 : i == 1 ? .8f : .45f);
			for (int s = 0; s < 72; s++) for (int j = 0; j < 4; j++) couronne(e, w, M.ANNEAU, s / 72f * PI2, (s + 1) / 72f * PI2, r, .58f + j * .105f, .685f + j * .105f, .06f + i * .01f, a);
		}
		float q = I / .62f;
		if (q > 0 && q < 1) { float r = out(q) * 9, h = 2.3f * (1 - q) + .05f, a = .85f * (1 - q);
			for (int i = 0; i < 64; i++) { float a0 = i / 64f * PI2, a1 = (i + 1) / 64f * PI2, x0 = cos(a0) * r, z0 = sin(a0) * r, x1 = cos(a1) * r, z1 = sin(a1) * r, y0 = e.sol.y(x0, z0), y1 = e.sol.y(x1, z1);
				if (Float.isNaN(y0) || Float.isNaN(y1) || Math.abs(y0 - y1) > 1.05f) continue;                    // s'arrête aux murs
				w.s(M.COLONNE, x0, y0, z0, i / 16f, 1, 1, 1, 1, a); w.s(M.COLONNE, x1, y1, z1, (i + 1) / 16f, 1, 1, 1, 1, a);
				w.s(M.COLONNE, x1, y1 + h, z1, (i + 1) / 16f, 0, 1, 1, 1, a); w.s(M.COLONNE, x0, y0 + h, z0, i / 16f, 0, 1, 1, 1, a); } }
	}

	private interface Voile { float a(float rayon, float angle); }

	/** Pose une image carrée sur le sol, bloc par bloc : elle épouse les marches du terrain. demi = demi-côté ; ch = refroidie (vire au rouge). */
	private static void tapis(Etat e, Toile w, M m, float demi, float rot, float dy, Voile voile, float ch) {
		float c = cos(rot), s = sin(rot), pas = 1 / 3f, g = L(1, .28f, ch), b = L(1, .12f, ch);
		int n = (int) Math.ceil(demi * 1.02f / pas);
		for (int i = -n; i < n; i++) for (int j = -n; j < n; j++) {
			float mx = (i + .5f) * pas, mz = (j + .5f) * pas;
			if (mx * mx + mz * mz > demi * demi * 1.08f) continue;
			float y = e.sol.y(mx, mz);
			if (Float.isNaN(y)) continue;
			float[] al = new float[4]; float max = 0;
			for (int k = 0; k < 4; k++) { float x = (i + (k == 1 || k == 2 ? 1 : 0)) * pas, z = (j + (k > 1 ? 1 : 0)) * pas, X = (x * c - z * s) / demi, Z = (x * s + z * c) / demi;
				float a = (float) Math.atan2(X, -Z); if (a < 0) a += PI2;
				// le raccord du tour complet : un coin juste avant midi ne doit pas compter comme juste après
				float am = (float) Math.atan2(mx * c - mz * s, -(mx * s + mz * c)); if (am < 0) am += PI2;
				if (am - a > 3) a += PI2; else if (a - am > 3) a -= PI2;
				al[k] = cl(voile.a((float) Math.sqrt(X * X + Z * Z), a)); max = Math.max(max, al[k]); }
			if (max < .004f) continue;
			for (int k = 0; k < 4; k++) { float x = (i + (k == 1 || k == 2 ? 1 : 0)) * pas, z = (j + (k > 1 ? 1 : 0)) * pas, X = (x * c - z * s) / demi, Z = (x * s + z * c) / demi;
				w.s(m, x, y + dy, z, .5f + X * .5f, .5f + Z * .5f, 1, g, b, al[k]); }
		}
	}

	/** Un trait de lumière plat sur le sol. */
	private static void aPlat(Etat e, Toile w, float x0, float z0, float x1, float z1, float ex, float ez, float a) {
		float y0 = e.sol.y(x0, z0), y1 = e.sol.y(x1, z1);
		if (Float.isNaN(y0) || Float.isNaN(y1)) return;
		w.s(M.LUM, x0 - ex, y0 + .05f, z0 - ez, 0, 0, 1, .886f, .627f, a); w.s(M.LUM, x0 + ex, y0 + .05f, z0 + ez, 0, 0, 1, .886f, .627f, a);
		w.s(M.LUM, x1 + ex, y1 + .05f, z1 + ez, 0, 0, 1, .886f, .627f, a); w.s(M.LUM, x1 - ex, y1 + .05f, z1 - ez, 0, 0, 1, .886f, .627f, a);
	}

	private static void couronne(Etat e, Toile w, M m, float a0, float a1, float r, float q0, float q1, float dy, float al) {
		float[] y = new float[4];
		for (int k = 0; k < 4; k++) { float a = k == 1 || k == 2 ? a1 : a0, q = k > 1 ? q1 : q0; y[k] = e.sol.y(cos(a) * q * r, sin(a) * q * r); if (Float.isNaN(y[k]) || Math.abs(y[k] - y[0]) > 1.05f) return; }
		for (int k = 0; k < 4; k++) { float a = k == 1 || k == 2 ? a1 : a0, q = k > 1 ? q1 : q0;
			w.s(m, cos(a) * q * r, y[k] + dy, sin(a) * q * r, .5f + cos(a) * q * .5f, .5f + sin(a) * q * .5f, 1, 1, 1, al); }
	}

	// ------------------------------------------------------------ la grande épée
	private static void grandeEpee(Etat e, Toile w, float t, float I, float hc) {
		float k = cl((t - FIN) / 1.25f), px = .27f * e.k, susp = 5 * e.k, plante = -1.6f * e.k;
		float y = hauteur(t, I, hc, susp, plante);
		if (t > SORT && k < 1 && e.epee != null) {
			float tr = I > 0 ? sin(I * 48) * .05f * exp(-I * 6) : 0;
			Float plafond = t < IMPACT || k > 0 ? hc + .2f : null;
			float m = exp(-Math.abs(I) * 7) * .5f + k * .5f;
			epee(w, e.epee, tr, y, 0, px, e.face - .3f, k, hc, plafond, 0, .05f + m, .035f + m * .62f, .01f + m * .2f, 1);
			float a = .4f + .5f * exp(-Math.abs(I) * 5) + (I > 0 ? .1f * sin(t * 9) : 0) + (t < IMPACT ? .18f * S(.6f, 1, t) : 0) + k * .4f;
			epee(w, e.epee, tr, y, 0, px, e.face - .3f, k, hc, plafond, 1, 0, 0, 0, cl(a));
		}
		// traînée de la chute
		if (t > TOMBE && I < .22f) {
			float al = .8f * (1 - S(0, .22f, I)); Vector3f p = new Vector3f(), q = new Vector3f();
			for (int i = 0; i < 7; i++) { float a = i * .9f, r = .25f + i * .16f; p.set(cos(a) * r, y + 3, sin(a) * r); q.set(cos(a) * r, Math.min(hc, y + 17), sin(a) * r);
				if (q.y > p.y) w.ruban(p, q, .14f, .02f, al, .8f * al, .4f * al, 0, 0, 0); }
		}
	}

	private static float hauteur(float t, float I, float hc, float susp, float plante) {
		if (I > 0) return plante + sin(I * 55) * .09f * exp(-I * 7);
		if (t > TOMBE) { float f = cl((t - TOMBE) / (IMPACT - TOMBE)); return L(susp + .45f, plante, f * f); }
		return L(hc + .3f, susp, out((t - SORT) / (PEND - SORT))) + sin(t * 70) * .035f * S(.75f, .95f, t) + .45f * S(PEND - .08f, TOMBE, t);
	}

	static final Quaternionf Q0 = new Quaternionf().rotationZ((float) Math.PI / 4);
	static final Vector3f AX = new Vector3f(.5f, .7f, .3f).normalize();

	/** Une épée de cubes, pointe en bas en (x, y, z). k = part défaite (0 à 1) ; mode 0 : pleine, 1 : contour lumineux, 2 : spectre. */
	private static void epee(Toile w, Voxels o, float x, float y, float z, float px, float rot, float k, float hc, Float plafond, int mode, float er, float eg, float eb, float al) {
		px *= o.px;
		float c = cos(rot), s = sin(rot), gros = mode == 1 ? 1.9f : 1, ep = mode == 2 ? 1.3f : 2;
		Matrix4f m = new Matrix4f(); Quaternionf q = new Quaternionf(), q1 = new Quaternionf();
		for (int i = 0; i < o.n; i++) {
			float X = o.v[i] * px, Y = (o.uMax - o.u[i]) * px, Z = 0, e = 1, tour = 0, d = cl(k * 1.55f - (1 - o.haut[i]) * .45f - o.r[i] * .1f);
			if (d >= 1) continue;
			if (d > 0) { float b = d * d; Y += b * (hc - y - Y) * 1.02f; float a = o.r[i] * 6.28f + d * 5, l = sin(d * 3.14f) * (1.2f + o.r[i] * 2);
				X = X * (1 - b) + cos(a) * l; Z = sin(a) * l; e = 1 - d * .75f; tour = d * 9 * (o.r[i] + .3f); }
			if (plafond != null && y + Y > plafond) continue;
			q.rotationY(-rot).mul(Q0); if (tour != 0) q.mul(q1.rotationAxis(tour, AX));
			float pr = px * ep * (o.haut[i] < .36f ? 1.5f : 1) * (mode == 1 ? .7f : 1) * e;
			m.translationRotateScale(x + X * c - Z * s, y + Y, z + X * s + Z * c, q.x, q.y, q.z, q.w, px * gros * e, px * gros * e, pr);
			final int v = i;
			if (mode == 0) w.cube(M.VOXEL, m, false, null, (f, n, r) -> { r[0] = Math.min(1, o.cr[v] * lumiere(n, 0) + er); r[1] = Math.min(1, o.cv[v] * lumiere(n, 1) + eg); r[2] = Math.min(1, o.cb[v] * lumiere(n, 2) + eb); r[3] = 1; });
			else w.cube(M.LUM, m, mode == 1, null, (f, n, r) -> { r[0] = 1; r[1] = .776f; r[2] = .353f; r[3] = mode == 2 && f < 4 ? 0 : al; });   // spectre : faces avant seules, sans quadrillage
		}
	}

	// ------------------------------------------------------------ impact, débris, particules, voisins
	private static void impact(Etat e, Toile w, float t, float I, float ec) {
		if (I <= 0) return;
		if (I < .9f) w.halo(0, 1.1f, 0, 6 + out(I * 3) * 11, ec);
		if (I < 1.3f) { float g = .5f + out(I * 3) * 1.3f;
			cylindre(w, 1.5f * g, 1.1f * g, 15 * e.k, 0, 2, t * 1.4f, .8f * exp(-I * 3.2f), 0);
			cylindre(w, .55f, .5f, 17 * e.k, 0, 1, 0, exp(-I * 4.5f), 0); }
		w.halo(0, -1.6f * e.k + 7.6f * e.k, 0, 3.2f, S(.1f, .25f, I) * (1 - S(.5f, .9f, I)));
	}

	private static void debris(Etat e, Toile w, float I) {
		if (I <= 0) return;
		Matrix4f m = new Matrix4f(); Quaternionf q = new Quaternionf(), q1 = new Quaternionf();
		float c = exp(-I * 1.5f), dx = e.lanceur.x, dz = e.lanceur.z, dl = Math.max(.01f, (float) Math.sqrt(dx * dx + dz * dz));
		for (Debris d : DEB) {
			// vers celui qui frappe, les blocs volent moins loin : ils ne lui bouchent pas la vue
			float vl = Math.max(.01f, (float) Math.sqrt(d.vx * d.vx + d.vz * d.vz)), f = (d.vx * dx + d.vz * dz) / (vl * dl) > .55f ? .35f : 1;
			float a = I, at = d.vy / 11, av = a > at ? at + Math.min(a - at, .35f) * .4f : a, x = d.x + d.vx * f * av, z = d.z + d.vz * f * av, g = e.sol.y(x, z);
			float y = a > at ? Math.max(0, a - at < .35f ? 1.6f * (a - at) - 4.57f * (a - at) * (a - at) : 0) : .1f + d.vy * a - 11 * a * a;
			float s = d.s * (1 - S(d.vie, d.vie + .5f, a));
			if (s < .01f || Float.isNaN(g)) continue;
			q.rotationAxis(Math.min(a, at + .3f) * (5 + d.r * 9), AX);
			m.translationRotateScale(x, Math.max(g, 0) * cl(a / at) + y + s / 2, z, q.x, q.y, q.z, q.w, s, s, s);
			bloc(e, w, m, false, .42f * c, .2f * c, .04f * c);
		}
		for (Dalle d : DAL) {
			float p = I - (d.r - 1.5f) * .035f, k = back(p / .2f) * (1 - S(2, 2.9f, I)), x = cos(d.a) * (d.r + .35f * k), z = sin(d.a) * (d.r + .35f * k), g = e.sol.y(x, z);
			if (p <= 0 || k < .02f || Float.isNaN(g)) continue;
			q.rotationY(-d.a).mul(q1.rotationZ(d.i * k));
			m.translationRotateScale(x, g - .62f + d.h * k, z, q.x, q.y, q.z, q.w, d.s, 1, d.s);
			bloc(e, w, m, true, .34f * c + .05f, .16f * c + .02f, .03f * c);
		}
	}

	/** Un morceau du vrai bloc du sol, puis la chaleur de l'or par-dessus. */
	static void bloc(Etat e, Toile w, Matrix4f m, boolean dessus, float r, float g, float b) {
		w.cube(M.BLOC, m, false, dessus ? e.bloc : new float[][] {e.bloc[0], e.bloc[0]}, (f, n, k) -> { for (int i = 0; i < 3; i++) k[i] = Math.min(1, terrain(n, i, e.jour) * (dessus && f == 2 ? e.herbe[i] : 1)); k[3] = 1; });
		w.cube(M.LUM, m, false, null, (f, n, k) -> { k[0] = r; k[1] = g; k[2] = b; k[3] = 1; });
	}

	private static void particules(Etat e, Toile w, float t) {
		Vector3f A = new Vector3f(), B = new Vector3f();
		for (Etincelle p : ETI) {
			float a = t - p.t;
			if (a <= 0 || a > p.vie || p.ou > e.voisins.length) continue;
			Vector3f o = p.ou == 0 ? null : e.voisins[p.ou - 1];
			float ox = o == null ? 0 : o.x, oy = o == null ? 0 : o.y, oz = o == null ? 0 : o.z, a2 = Math.max(0, a - .05f), q = 1 - a / p.vie;
			A.set(ox + p.vx * a, oy + Math.max(.03f, .2f + p.vy * a - 9.5f * a * a), oz + p.vz * a); B.set(ox + p.vx * a2, oy + Math.max(.03f, .2f + p.vy * a2 - 9.5f * a2 * a2), oz + p.vz * a2);
			float f = q + .2f;
			w.ruban(B, A, p.l * .3f, p.l * (.4f + q), 0, 0, 0, f, L(.45f, .95f, q) * f, L(.1f, .7f, q * q) * f);
		}
		if (!e.auSol) return;
		for (Braise p : BRA) {
			float a = t - p.t;
			if (a <= 0 || a > p.vie) continue;
			float q = sin(a / p.vie * 3.14f), g = e.sol.y(p.x, p.z);
			if (Float.isNaN(g)) continue;
			A.set(p.x + p.vx * a + sin(a * 4 + p.f) * .12f, g + .05f + p.vy * a, p.z + p.vz * a); B.set(A).add(0, .08f, 0);
			w.ruban(A, B, .035f, .035f, q, .65f * q, .2f * q, q, .65f * q, .2f * q);
		}
	}

	/** Un arc part de la garde vers chaque voisin, puis une petite épée s'abat sur lui. */
	private static void voisins(Etat e, Toile w, float t, float I) {
		Vector3f garde = new Vector3f(0, 6 * e.k, 0), but = new Vector3f();
		for (int i = 0; i < e.voisins.length && i < 2; i++) {
			Vector3f z = e.voisins[i]; float a = t - (i == 0 ? V1 : V2), ha = a - .09f;
			if (a > -.2f && a < .4f) eclair(w, garde, but.set(z.x, z.y + L(4.6f, 1.2f, S(0, .09f, a)), z.z), t, i * 50, S(-.2f, -.08f, a) * (1 - S(.15f, .4f, a)));
			if (a > -.2f && a < 1.3f && e.epee != null) {
				float f = cl(a / .09f), y = ha < 0 ? L(5, -.35f, f * f) : -.35f;
				epee(w, e.epee, z.x, z.y + y, z.z, .095f, e.face + .4f - i * .8f, 0, 0, null, 2, 0, 0, 0, S(-.2f, -.02f, a) * (1 - S(.7f, 1.3f, a)));
			}
			if (ha > 0 && ha < .6f) w.halo(z.x, z.y + 1, z.z, 3 + out(ha * 3) * 4, exp(-ha * 8));
		}
	}

	private static void eclair(Toile w, Vector3f a, Vector3f b, float t, int gr, float al) {
		float g = (float) Math.floor(t * 22); int n = 16;
		Vector3f p = new Vector3f(a), q = new Vector3f(), f = new Vector3f();
		for (int i = 1; i <= n; i++) {
			a.lerp(b, i / (float) n, q); q.y += sin(i / (float) n * 3.1416f) * 1.1f;
			if (i < n) q.add(hs(g * 31 + i * 7 + gr) - .5f, hs(g * 17 + i * 3 + gr) - .5f, hs(g * 13 + i * 5 + gr) - .5f);
			w.ruban(p, q, .34f, .34f, .2f * al, .1f * al, .02f * al, .2f * al, .1f * al, .02f * al);
			w.ruban(p, q, .13f, .13f, .6f * al, .43f * al, .15f * al, .6f * al, .43f * al, .15f * al);
			w.ruban(p, q, .045f, .045f, al, al, .9f * al, al, al, .9f * al);
			if (i < n - 2 && hs(g + i * 9.7f + gr) > .72f) {
				f.set(q).add((hs(i + g) - .5f) * 2, (hs(i * 2 + g) - .6f) * 2, (hs(i * 3 + g) - .5f) * 2);
				w.ruban(q, f, .07f, .01f, .6f * al, .42f * al, .18f * al, 0, 0, 0);
			}
			p.set(q);
		}
	}
}

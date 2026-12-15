package fr.chatmort.airain.effets;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

/**
 * 2.0 (lot 45) : le spectacle des pouvoirs des armes et outils. Rien ici ne change les règles (dégâts, portées, recharges) :
 * seulement ce qu'on voit. Doré pour l'Empire, cyan pour l'Écho. Certains effets sont différés de quelques ticks
 * (onde qui avance, pulsation qui remonte un filon) : ils passent par une petite file vidée à chaque tick du serveur.
 */
public final class Spectacle {
	private Spectacle() {}

	private record Plus(ServerLevel sl, long quand, Runnable r) {}
	private static final List<Plus> FILE = new ArrayList<>();

	public static void plusTard(ServerLevel sl, int ticks, Runnable r) { FILE.add(new Plus(sl, sl.getGameTime() + ticks, r)); }

	public static void tick(ServerTickEvent.Post e) {
		if (FILE.isEmpty()) return;
		List<Runnable> prets = new ArrayList<>();
		Iterator<Plus> it = FILE.iterator();
		while (it.hasNext()) { Plus p = it.next(); if (p.sl().getGameTime() >= p.quand()) { prets.add(p.r()); it.remove(); } }
		for (Runnable r : prets) r.run();
	}
	public static void arret(net.neoforged.neoforge.event.server.ServerStoppedEvent e) { FILE.clear(); }

	static final DustParticleOptions OR = new DustParticleOptions(new Vector3f(1f, 0.8f, 0.3f), 1.4f);
	static final DustParticleOptions ROSE = new DustParticleOptions(new Vector3f(1f, 0.6f, 0.68f), 1.6f);
	static final DustParticleOptions CYAN = new DustParticleOptions(new Vector3f(0.22f, 0.88f, 0.91f), 1.3f);

	private static void un(ServerLevel sl, ParticleOptions o, double x, double y, double z) { sl.sendParticles(o, x, y, z, 1, 0, 0, 0, 0); }
	private static void vers(ServerLevel sl, ParticleOptions o, Vec3 p, Vec3 v) { sl.sendParticles(o, p.x, p.y, p.z, 0, v.x, v.y, v.z, 1); }

	/** Une ligne brisée (éclair) de a à b : cœur blanc, gaine colorée. */
	public static void eclair(ServerLevel sl, Vec3 a, Vec3 b, ParticleOptions gaine) {
		int n = Math.max(4, (int) (a.distanceTo(b) * 2.5));
		Vec3 prec = a;
		for (int i = 1; i <= n; i++) {
			Vec3 q = a.lerp(b, i / (double) n);
			if (i < n) q = q.add((sl.random.nextDouble() - .5) * .5, (sl.random.nextDouble() - .5) * .3, (sl.random.nextDouble() - .5) * .5);
			for (int k = 0; k < 3; k++) {
				Vec3 r = prec.lerp(q, k / 3.0);
				un(sl, ParticleTypes.END_ROD, r.x, r.y, r.z);
				sl.sendParticles(gaine, r.x, r.y, r.z, 2, 0.06, 0.06, 0.06, 0);
			}
			prec = q;
		}
	}

	/** Cercle de runes (points) au sol. */
	public static void cercle(ServerLevel sl, Vec3 c, double r, int n, ParticleOptions o) {
		for (int i = 0; i < n; i++) {
			double a = i * Math.PI * 2 / n;
			un(sl, o, c.x + Math.cos(a) * r, c.y + 0.05, c.z + Math.sin(a) * r);
		}
	}

	/** Anneau qui s'élargit au sol (onde de choc). */
	public static void anneau(ServerLevel sl, Vec3 c, int n, double vitesse, ParticleOptions o) {
		for (int i = 0; i < n; i++) {
			double a = i * Math.PI * 2 / n;
			vers(sl, o, c.add(0, 0.1, 0), new Vec3(Math.cos(a) * vitesse, 0.01, Math.sin(a) * vitesse));
		}
	}

	// ------------------------------------------------------------ Verdict : Jugement
	public static void jugement(ServerLevel sl, Vec3 cible, Vec3 pied, List<Vec3> voisins) {
		cercle(sl, pied, 1.3, 28, Effets.ETINCELLE.get());
		cercle(sl, pied, 0.8, 18, OR);
		eclair(sl, cible.add(0, 9, 0), cible, OR);
		sl.sendParticles(ParticleTypes.FLASH, cible.x, cible.y, cible.z, 1, 0, 0, 0, 0);
		sl.sendParticles(Effets.ETINCELLE.get(), cible.x, cible.y, cible.z, 40, 0.3, 0.3, 0.3, 0.3);
		int k = 0;
		for (Vec3 v : voisins) { int d = 2 + 2 * k++; plusTard(sl, d, () -> { eclair(sl, cible, v, OR); sl.sendParticles(Effets.ETINCELLE.get(), v.x, v.y, v.z, 16, 0.2, 0.2, 0.2, 0.2); }); }
	}

	// ------------------------------------------------------------ Aube : Iai
	/** À chaque tick de la ruée : une silhouette de lumière d'aube reste là où était le joueur. */
	public static void ruee(ServerLevel sl, Vec3 pied, double haut) {
		for (double y = 0.1; y < haut; y += 0.22) sl.sendParticles(Effets.AUBE.get(), pied.x, pied.y + y, pied.z, 1, 0.12, 0.02, 0.12, 0.0);
		sl.sendParticles(ROSE, pied.x, pied.y + haut * 0.6, pied.z, 2, 0.15, 0.3, 0.15, 0);
	}
	/** Fin de la ruée : un trait de lumière d'aube relie le départ à l'arrivée ; les cibles éclatent un instant après. */
	public static void tranche(ServerLevel sl, Vec3 de, Vec3 a, List<Vec3> cibles) {
		int n = Math.max(6, (int) (de.distanceTo(a) * 6));
		for (int i = 0; i <= n; i++) {
			Vec3 q = de.lerp(a, i / (double) n);
			un(sl, ParticleTypes.END_ROD, q.x, q.y, q.z);
			sl.sendParticles(ROSE, q.x, q.y, q.z, 1, 0.02, 0.02, 0.02, 0);
		}
		plusTard(sl, 6, () -> { for (Vec3 c : cibles) sl.sendParticles(Effets.AUBE.get(), c.x, c.y, c.z, 24, 0.3, 0.4, 0.3, 0.18); });
	}

	// ------------------------------------------------------------ Rempart / Glas : Fracas
	public static void fracas(ServerLevel sl, Vec3 c, double r, boolean echo) {
		ParticleOptions braise = echo ? Effets.FUMEE_ECHO.get() : Effets.ETINCELLE.get();
		for (int i = 0; i < 10; i++) {                                  // fissures incandescentes en étoile
			double a = i * Math.PI * 2 / 10 + sl.random.nextDouble() * 0.3;
			for (double d = 0.4; d < r; d += 0.35) {
				double x = c.x + Math.cos(a) * d + (sl.random.nextDouble() - .5) * .15, z = c.z + Math.sin(a) * d + (sl.random.nextDouble() - .5) * .15;
				un(sl, echo ? ParticleTypes.GLOW : ParticleTypes.SMALL_FLAME, x, c.y + 0.05, z);
				if (sl.random.nextInt(3) == 0) sl.sendParticles(braise, x, c.y + 0.1, z, 1, 0, 0.05, 0, 0.05);
			}
		}
		anneau(sl, c, 36, r * 0.16, echo ? Effets.FUMEE_ECHO.get() : Effets.VAPEUR.get());
		plusTard(sl, 4, () -> anneau(sl, c, 28, r * 0.11, echo ? Effets.FUMEE_ECHO.get() : Effets.VAPEUR.get()));
	}
	/** Glas : la cloche résonne tant que la zone dure (appelé toutes les 20 ticks). */
	public static void glas(ServerLevel sl, Vec3 c, double r) {
		anneau(sl, c, 32, r * 0.12, ParticleTypes.GLOW);
		cercle(sl, c, r, 40, CYAN);
		sl.playSound(null, BlockPos.containing(c), Sons.GLAS.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1f);
	}

	// ------------------------------------------------------------ Jumelles : Tourbillon
	public static void tourbillon(ServerLevel sl, Vec3 c, long t, boolean echo) {
		ParticleOptions trace = echo ? Effets.FUMEE_ECHO.get() : Effets.ETINCELLE.get();
		for (int lame = 0; lame < 2; lame++) {
			double a = t * 0.75 + lame * Math.PI;
			for (double d = -0.5; d <= 0; d += 0.125) {                    // traînée derrière chaque lame
				double b = a + d;
				un(sl, echo ? CYAN : OR, c.x + Math.cos(b) * 2.0, c.y + 0.9, c.z + Math.sin(b) * 2.0);
			}
			sl.sendParticles(trace, c.x + Math.cos(a) * 2.0, c.y + 0.9, c.z + Math.sin(a) * 2.0, 2, 0.05, 0.05, 0.05, 0.05);
		}
		if (t == 0)                                                          // couronne de dents d'engrenage
			for (int i = 0; i < 16; i++) {
				double a = i * Math.PI / 8;
				vers(sl, trace, c.add(Math.cos(a) * 2.6, 0.9, Math.sin(a) * 2.6), new Vec3(Math.cos(a) * 0.25, 0.05, Math.sin(a) * 0.25));
			}
	}

	// ------------------------------------------------------------ Lame de la Prêtresse : Onde
	/** Des anneaux cyan avancent sur la ligne et grandissent ; un par bloc, un tick d'écart. */
	public static void onde(ServerLevel sl, Vec3 de, Vec3 dir, double portee) {
		Vec3 h = Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : dir.cross(new Vec3(0, 1, 0)).normalize();
		Vec3 v = h.cross(dir).normalize();
		for (int i = 1; i <= (int) portee; i++) {
			final int k = i;
			plusTard(sl, i / 2, () -> {
				Vec3 c = de.add(dir.scale(k));
				double r = 0.35 + k * 0.09;
				for (int j = 0; j < 16; j++) {
					double a = j * Math.PI / 8;
					Vec3 q = c.add(h.scale(Math.cos(a) * r)).add(v.scale(Math.sin(a) * r));
					un(sl, ParticleTypes.GLOW, q.x, q.y, q.z);
				}
				un(sl, ParticleTypes.END_ROD, c.x, c.y, c.z);
			});
		}
	}

	// ------------------------------------------------------------ Cordeau de maçon
	static final DustParticleOptions CRAIE = new DustParticleOptions(new Vector3f(0.96f, 0.95f, 0.92f), 1.1f);

	/** La ficelle claque entre A et B : elle vibre trois fois en s'amortissant, puis laisse un nuage de craie. */
	public static void cordeau(ServerLevel sl, Vec3 a, Vec3 b) {
		Vec3 d = b.subtract(a);
		Vec3 cote = Math.abs(d.y) > 0.9 * d.length() ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
		int n = Math.max(6, Math.min(160, (int) (d.length() * 3)));
		double[] amp = {0.35, -0.22, 0.12, -0.05};
		for (int k = 0; k < amp.length; k++) {
			final double am = amp[k];
			plusTard(sl, k * 2, () -> {
				for (int i = 0; i <= n; i++) {
					double u = i / (double) n;
					Vec3 q = a.add(d.scale(u)).add(cote.scale(am * Math.sin(Math.PI * u)));
					un(sl, CRAIE, q.x, q.y, q.z);
				}
			});
		}
		plusTard(sl, 8, () -> {
			for (int i = 0; i <= n; i += 2) {
				Vec3 q = a.add(d.scale(i / (double) n));
				sl.sendParticles(CRAIE, q.x, q.y, q.z, 2, 0.08, 0.08, 0.08, 0.01);
			}
		});
	}

	/** Les blocs posés au cordeau : une bouffée de craie sur quelques-uns. */
	public static void craie(ServerLevel sl, List<BlockPos> cases) {
		int pas = Math.max(1, cases.size() / 48);
		for (int i = 0; i < cases.size(); i += pas) {
			BlockPos c = cases.get(i);
			sl.sendParticles(CRAIE, c.getX() + .5, c.getY() + .9, c.getZ() + .5, 3, 0.3, 0.1, 0.3, 0.01);
		}
	}

	// ------------------------------------------------------------ Forge-filon : Filon
	/** Une pulsation dorée remonte le filon bloc par bloc, chaque minerai cerclé de lumière. */
	public static void filon(ServerLevel sl, List<BlockPos> blocs) {
		for (int i = 0; i < blocs.size(); i++) {
			BlockPos b = blocs.get(i);
			plusTard(sl, i, () -> {
				for (int k = 0; k < 12; k++) {                                // les arêtes du cube
					double u = sl.random.nextDouble();
					double x = b.getX() + (k % 3 == 0 ? u : (k & 1)), y = b.getY() + (k % 3 == 1 ? u : ((k >> 1) & 1)), z = b.getZ() + (k % 3 == 2 ? u : ((k >> 2) & 1));
					un(sl, Effets.ETINCELLE.get(), x, y, z);
				}
				un(sl, ParticleTypes.END_ROD, b.getX() + .5, b.getY() + .5, b.getZ() + .5);
			});
		}
	}

	// ------------------------------------------------------------ effets du monde (2.0)
	/** Arc de la balise : éclair cyan depuis le phare, gerbe d'étincelles à l'impact. */
	public static void arcBalise(ServerLevel sl, Vec3 de, Vec3 a) {
		eclair(sl, de, a, CYAN);
		sl.sendParticles(Effets.ETINCELLE.get(), a.x, a.y, a.z, 14, 0.2, 0.3, 0.2, 0.25);
		sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, a.x, a.y, a.z, 10, 0.3, 0.4, 0.3, 0.1);
	}

	/** Le siège parle : spirale qui monte autour du trône (ou de l'autel) pendant une seconde et demie, puis anneau au sol. */
	public static void siege(ServerLevel sl, Vec3 c, boolean trone) {
		ParticleOptions o = trone ? Effets.PAILLETTE.get() : Effets.FUMEE_ECHO.get(), d = trone ? OR : CYAN;
		for (int t = 0; t < 30; t += 2) {
			final int k = t;
			plusTard(sl, t, () -> {
				for (int b = 0; b < 3; b++) {
					double a = k * 0.42 + b * Math.PI * 2 / 3, r = 1.3 - k * 0.03;
					un(sl, o, c.x + Math.cos(a) * r, c.y + k * 0.12, c.z + Math.sin(a) * r);
					un(sl, d, c.x + Math.cos(a) * r, c.y + k * 0.12, c.z + Math.sin(a) * r);
				}
			});
		}
		plusTard(sl, 30, () -> {
			sl.sendParticles(trone ? ParticleTypes.END_ROD : ParticleTypes.SCULK_SOUL, c.x, c.y + 3.6, c.z, 24, 0.15, 0.15, 0.15, 0.12);
			anneau(sl, c, 40, 0.45, o);
		});
	}

	/** Décret de guerre : le joueur ramené au trône surgit dans une colonne de lumière. */
	public static void relevailles(ServerLevel sl, Vec3 p) {
		for (int y = 0; y < 12; y++) {
			un(sl, ParticleTypes.END_ROD, p.x, p.y + y * 0.35, p.z);
			sl.sendParticles(OR, p.x, p.y + y * 0.35, p.z, 3, 0.25, 0.1, 0.25, 0);
		}
		anneau(sl, p, 32, 0.4, Effets.AUBE.get());
		cercle(sl, p, 1.2, 24, OR);
	}

	/** Sonar de la Fin : trois ondes d'Écho qui s'élargissent l'une après l'autre. */
	public static void sonar(ServerLevel sl, Vec3 p) {
		for (int v = 0; v < 3; v++) {
			final int k = v;
			plusTard(sl, v * 5, () -> {
				anneau(sl, p.add(0, k * 0.4, 0), 48, 0.5 - k * 0.08, k == 0 ? ParticleTypes.SCULK_SOUL : Effets.FUMEE_ECHO.get());
				sl.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y + 1, p.z, 1, 0, 0, 0, 0);
			});
		}
	}
}

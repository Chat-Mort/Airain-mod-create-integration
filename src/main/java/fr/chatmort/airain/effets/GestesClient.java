package fr.chatmort.airain.effets;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.chatmort.airain.armure.ArmeItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * 2.0 : poses du corps pendant les capacités d'armes, validées en aperçu (rapport « Animations de la 2.0 »).
 * Une pose = des angles en degrés, comptés comme dans l'aperçu :
 * rp/lp bras levé vers l'avant, ry/ly bras ramené devant le corps, rr/lr bras écarté sur le côté,
 * gr/gl jambe avancée, lean buste penché en avant, tw buste tourné vers la gauche, hx tête baissée,
 * it/ir arme inclinée dans la main (40 = tenue du jeu) et tournée autour du bras, Y le corps baissé ou soulevé (pixels), sh tremblement.
 * Les mêmes poses servent à la 3e personne (modèle du joueur, vu par les autres) et à la 1re personne (l'arme suit le geste).
 */
public final class GestesClient {
	private GestesClient() {}

	static final int Y = 0, LEAN = 1, TW = 2, HX = 3, RP = 4, RY = 5, RR = 6, LP = 7, LY = 8, LR = 9, GR = 10, GL = 11, IT = 12, IR = 13, SH = 14, W = 15, N = 16;
	/** Adoucissements : aller-retour, coup sec, accélération, linéaire, et coup qui dépasse un peu sa cible avant de s'y poser. */
	static final int IO = 0, SNAP = 1, IN = 2, LIN = 3, BACK = 4;

	private record Cle(float t, float[] v, int ease) {}

	/** Suite de clés : chaque clé reprend la précédente et ne change que ce qu'elle nomme. */
	private static final class Suite {
		final List<Cle> cles = new ArrayList<>();
		float[] cur;
		Suite(float[] depart) { cur = depart.clone(); cles.add(new Cle(0, cur.clone(), IO)); }
		Suite k(float t, int e, float... iv) { cur = cur.clone(); for (int i = 0; i < iv.length; i += 2) cur[(int) iv[i]] = iv[i + 1]; cles.add(new Cle(t, cur, e)); return this; }
		/** Une clé écrite comme dans l'aperçu, en radians : bras droit et gauche (avant, côté), buste, tête, jambes. */
		Suite r(double t, int e, double dx, double dz, double gx, double gz, double c, double h, double jd, double jg) { float g = Mth.RAD_TO_DEG; return k((float) t, e, RP, (float) -dx * g, RY, 0, RR, (float) dz * g, LP, (float) -gx * g, LY, 0, LR, (float) -gz * g, LEAN, (float) c * g, HX, (float) h * g, GR, (float) -jd * g, GL, (float) -jg * g); }
		/** La hauteur du corps à la dernière clé, en pixels. */
		Suite y(float h) { cur[Y] = h; return this; }
		/** Le bras ramené devant le corps à la dernière clé. */
		Suite ry(float a) { cur[RY] = a; return this; }
		Suite ly(float a) { cur[LY] = a; return this; }
		/** L'inclinaison de l'arme à la dernière clé : 40 = tenue droit devant, -90 = dans l'axe du bras. */
		Suite it(float a) { cur[IT] = a; return this; }
		Suite vers(float t, int e, float[] base, float... iv) { cur = base.clone(); return k(t, e, iv); }
		float duree() { return cles.get(cles.size() - 1).t(); }
	}

	static float[] base(float... iv) { float[] v = new float[N]; for (int i = 0; i < iv.length; i += 2) v[(int) iv[i]] = iv[i + 1]; return v; }

	/** Tenues : d'une main comme dans le jeu ; katana à deux mains, lame basse vers l'arrière. */
	static final float[] R1 = base(RP, 18, IT, 40);
	static final float[] RK = base(RP, 26, RY, 16, LP, 36, LY, 50, IT, -145);
	/** Fin de la coupe du katana : les deux mains en haut à gauche. */
	static final float[] COUPE = base(RP, 155, RY, 46, LP, 150, LY, 24, IT, -85, TW, 28, LEAN, 4, HX, -6);
	/** Espadon levé à deux mains au-dessus de la tête (charge du Fracas). */
	static final float[] LEVE = base(RP, 174, LP, 174, RR, -12, LR, -12, IT, -90, LEAN, -10, HX, -8);

	private static final Suite[] SUITES = new Suite[Geste.values().length];
	static {
		// Jugement : la lame monte au ciel pendant que l'épée géante descend ; on l'abat, et elle tombe avec elle (impact à 1,16 s)
		SUITES[Geste.JUGEMENT.ordinal()] = new Suite(R1).k(.12f, IO, RP, 120, IT, 20, LEAN, -2, HX, -6)
			.k(.42f, BACK, RP, 172, RY, 0, IT, -90, LEAN, -8, HX, -34, LP, 28, LR, 42, Y, 1).k(.55f, IO, Y, 0).k(.98f, IO, LEAN, -11, RP, 178)
			.k(1.16f, IN, RP, 42, IT, -80, LEAN, 20, HX, 7, LP, -38, LR, 16, GR, 24, GL, -26, Y, -2).k(1.7f, IO).vers(2.3f, IO, R1);
		// Onde : la lame se tend, l'œil s'ouvre au bout ; à 1 s il hurle et tout le corps pousse
		SUITES[Geste.ONDE.ordinal()] = new Suite(R1).k(.35f, IO, RP, 98, IT, -90, LEAN, 5, LP, -20, LR, 20, GR, 20, GL, -23, Y, -1)
			.k(.95f, IO, RP, 84, LEAN, -3, LP, -28, LR, 23, GR, 14, GL, -26, Y, -1.6f).k(1.06f, BACK, RP, 112, LEAN, 17, LP, -50, LR, 28, GR, 44, GL, -38, Y, -3).k(2.4f, IO).vers(3.1f, IO, R1);
		// Iai : on se ramasse, une main sur la poignée ; à 0,95 s la ruée et la coupe ; puis on rengaine lentement
		SUITES[Geste.IAI.ordinal()] = new Suite(RK).k(.4f, IO, RP, 44, RY, 50, LP, 36, LY, 22, IT, -160, LEAN, 20, HX, 0, GR, 35, GL, -35, Y, -3.8f)
			.k(.92f, IO, RP, 48, RY, 54, LEAN, 24, HX, -4, GR, 41, GL, -40, Y, -4.8f).vers(1.02f, BACK, COUPE, LEAN, 17, GR, 48, GL, -40, Y, -4.8f).k(1.35f, IO, LEAN, 13, GR, 44, GL, -34, Y, -4)
			.vers(2f, IO, RK, LEAN, 7, HX, 16, GR, 11, GL, -11, Y, -1).k(2.9f, IO, LEAN, 1, HX, 6, Y, 0, GR, 0, GL, 0).vers(3.8f, IO, RK);
		// Tourbillon : la double lame tournoie au-dessus de la main levée, puis le bras l'arrête net et la roue part
		SUITES[Geste.TOURBILLON.ordinal()] = new Suite(R1).k(.25f, BACK, RP, 172, RR, 6, IT, 0, LP, 34, LR, 34, LEAN, 3, GR, 17, GL, -17, Y, -1, HX, -6)
			.k(1.48f, IO, LEAN, 6, LP, 40, LR, 43, GR, 24, GL, -24, Y, -2).k(1.6f, SNAP, RP, 100, RY, 34, IT, -40, LP, -34, LR, 28, LEAN, 16, GR, 40, GL, -34, Y, -3, HX, 0).k(2.5f, IO, LEAN, 12).vers(3.3f, IO, R1);
		// Iai de l'Écho : la même ruée ; puis la lame se lève avec la lune et s'abat avec elle (3,05 s)
		SUITES[Geste.IAI_ECHO.ordinal()] = new Suite(RK).k(.4f, IO, RP, 44, RY, 50, LP, 36, LY, 22, IT, -160, LEAN, 20, HX, 0, GR, 35, GL, -35, Y, -3.8f)
			.k(.92f, IO, RP, 48, RY, 54, LEAN, 24, HX, -4, GR, 41, GL, -40, Y, -4.8f).vers(1.02f, BACK, COUPE, LEAN, 17, GR, 48, GL, -40, Y, -4.8f).k(1.6f, IO, LEAN, 13, GR, 44, GL, -34, Y, -4)
			.vers(2f, IO, RK, LEAN, 7, HX, 16, GR, 11, GL, -11, Y, -1).k(2.45f, IO).k(2.86f, IO, RP, 174, LP, 172, RY, 8, LY, 10, IT, -90, LEAN, -10, HX, -18, GR, -8, GL, 8, Y, 0)
			.k(3.1f, IN, RP, 56, LP, 58, IT, -92, LEAN, 22, HX, 4, GR, 36, GL, -30, Y, -2.6f).k(3.7f, IO, LEAN, 17).vers(4.6f, IO, RK);
		// Tourbillon de l'Écho : on lance la lame au ciel, les bras s'ouvrent, puis on abat la tour deux fois et on rattrape la lame
		SUITES[Geste.TOURBILLON_ECHO.ordinal()] = new Suite(R1).k(.1f, IO, RP, 20, LEAN, 8, Y, -1.5f).k(.22f, BACK, RP, 174, LP, 150, LEAN, -8, HX, -28, Y, 0)
			.k(.9f, IO, RP, 40, LP, 40, RR, 78, LR, 78, LEAN, -10, HX, -26, GR, -9, GL, 4).k(1.48f, IO, RP, 168, LP, 168, RR, 18, LR, 18, LEAN, -14, HX, -28, GR, -20, GL, -10)
			.k(1.65f, IN, RP, 26, LP, 26, RR, 26, LR, 26, LEAN, 24, HX, 12, GR, 28, GL, -10).k(2.1f, IO, RP, 40, LP, 40, RR, 34, LR, 34, LEAN, 11, HX, 0, GR, 16, GL, -6)
			.k(2.43f, IO, RP, 168, LP, 168, RR, 18, LR, 18, LEAN, -16, HX, -28, GR, -22, GL, -12).k(2.6f, IN, RP, 26, LP, 26, RR, 28, LR, 28, LEAN, 26, HX, 12, GR, 34, GL, -14)
			.k(3.15f, IO, RP, 156, LP, 20, RR, 4, LR, 10, LEAN, -3, HX, -22, GR, 0, GL, 0).k(3.5f, IO, RP, 75, LEAN, 6, HX, 0, GR, 14, GL, -14, Y, -1).vers(4.2f, IO, R1);
		// Rallumer le Cœur : la main tend l'étoile, le premier battement repousse, puis les bras s'ouvrent au soleil et à la couronne (aperçu du choix final)
		SUITES[Geste.RALLUMER.ordinal()] = new Suite(R1).k(.05f, IO, RP, 63, RY, 6, LEAN, 5).k(.42f, IN, RP, 89, RY, 9, LEAN, 13).k(.95f, IO, RP, 83, RY, 6, LEAN, 9)
			.k(1.15f, SNAP, RP, 34, RY, 0, RR, 29, LP, 34, LR, 29, LEAN, -7, GR, 17, GL, -14).k(4.2f, IO, RP, 11, RR, 17, LP, 11, LR, 17, LEAN, 0, GR, 0, GL, 0).k(6.3f, IO, RP, 6, RR, 9, LP, 6, LR, 9)
			.k(7.13f, SNAP, RP, 109, RY, -20, RR, 0, LP, 109, LY, -20, LR, 0, LEAN, -11, GR, 20, GL, -17).k(8.4f, IO, RP, 17, RY, 0, RR, 46, LP, 17, LY, 0, LR, 46, LEAN, -7, GR, 0, GL, 0)
			.k(10.6f, IO, RP, 6, RR, 20, LP, 6, LR, 20, LEAN, 0).k(11.15f, IO, LEAN, 3).k(11.7f, SNAP, RP, 17, RR, 66, LP, 17, LR, 66, LEAN, -6).k(12.6f, IO, RP, 3, RR, 6, LP, 3, LR, 6, LEAN, 0).vers(13.6f, IO, R1);
		// Libérer les âmes : le diapason frappe, monte vers la tour, puis les bras s'ouvrent quand le Cœur se brise
		SUITES[Geste.LIBERER.ordinal()] = new Suite(R1).k(.05f, IO, RP, 132, RR, 11, LEAN, -7).k(.43f, IO, RP, 155, RR, 14, LEAN, -11).k(.55f, IN, RP, 66, RR, 0, LEAN, 14, GR, 20, GL, -14)
			.k(1.2f, IO, RP, 74, LEAN, 3).k(2, IO, RP, 166, LP, 17, LR, 17, LEAN, -7, GR, 0, GL, 0).k(4.6f, IO, RP, 169, LP, 20, LR, 20, LEAN, -9).k(5.3f, IO, RP, 34, LP, 34, LR, 0, LEAN, 3)
			.k(6.9f, IO, RP, 46, RR, 17, LP, 46, LR, 17).k(7.68f, SNAP, RP, 109, RR, 40, LP, 109, LR, 40, LEAN, -16, GR, -20, GL, 6).k(8.7f, IO, RP, 6, RR, 9, LP, 6, LR, 9, LEAN, 0, GR, 0, GL, 0)
			.k(13, IO, LEAN, -6).k(14.2f, IO, RP, 11, LP, 109, LY, 40, LEAN, 7, HX, 14).k(15.3f, IO, LP, 6, LY, 0, LEAN, 0, HX, 0).vers(16, IO, R1);
		// L'assaut de la balise : la main tire la commande, puis on lève les yeux vers la muraille ; à la victoire, le souffle repousse puis le poing se lève
		SUITES[Geste.BALISE.ordinal()] = new Suite(R1).k(.05f, IO, RP, 63, LEAN, 3).k(.22f, IN, RP, 97, LEAN, 7).k(.45f, IO, RP, 83, LEAN, 3).k(1.1f, SNAP, RP, 11, RR, 11, LP, 6, LR, 11, LEAN, -3, HX, -20).k(1.9f, IO, RP, 6, RR, 0, LR, 0, LEAN, 0).vers(2.6f, IO, R1);
		SUITES[Geste.VICTOIRE.ordinal()] = new Suite(R1).k(1.9f, IO, RP, 6, RR, 9, LP, 6, LR, 9, HX, -14).k(2.85f, IO, HX, -20).k(3.02f, SNAP, RP, 69, RR, 17, LP, 97, LR, 17, LEAN, -11, HX, -6, GR, -20, GL, 14).k(4.4f, IO, RP, 11, RR, 11, LP, 11, LR, 11, LEAN, 0, HX, -22, GR, 0, GL, 0)
			.k(5.4f, SNAP, RP, 172, RR, 9, LP, 6, LEAN, -6).k(7.3f, IO, RP, 175).k(8, IO, RP, 11, LP, 77, LR, 0, LEAN, 0, HX, 0).k(9.2f, IO, LP, 77, HX, 14).vers(10.2f, IO, R1);
		// Les décrets : le poing se lève, puis s'abat en même temps que le sceau ; ensuite chaque décret a son geste (aperçu du trône)
		SUITES[Geste.DECRET_GUERRE.ordinal()] = new Suite(R1).r(.5, IO, -.9, .1, -.5, 0, 0, -.05, 0, 0).r(1.1, IO, -2.6, .15, -.5, 0, 0, -.3, 0, 0).r(2.35, IO, -2.9, .15, -.5, 0, 0, -.35, 0, 0).r(2.7, IN, -1.1, 0, -.5, 0, .08, .12, 0, 0).r(3.6, IO, -.6, 0, -.5, 0, 0, -.1, 0, 0).r(5.5, IO, -.55, 0, -.5, 0, 0, -.1, 0, 0).r(5.9, BACK, -2.55, .1, -.5, 0, 0, -.3, 0, 0).r(8, IO, -2.55, .1, -.5, 0, 0, -.3, 0, 0).r(8.8, IO, -.55, 0, -.5, 0, 0, 0, 0, 0).vers(9.6f, IO, R1);
		SUITES[Geste.DECRET_FORGE.ordinal()] = new Suite(R1).r(.5, IO, -.9, .1, -.5, 0, 0, -.05, 0, 0).r(1.1, IO, -2.6, .15, -.5, 0, 0, -.3, 0, 0).r(2.35, IO, -2.9, .15, -.5, 0, 0, -.35, 0, 0).r(2.7, IN, -1.1, 0, -.5, 0, .08, .12, 0, 0).r(3.6, IO, -.6, 0, -.5, 0, 0, -.1, 0, 0).r(3.98, IO, -.6, 0, -.5, 0, 0, -.1, 0, 0).r(4.28, IO, -2.2, 0, -.5, 0, 0, -.12, 0, 0).r(4.40, IN, -.6, 0, -.5, 0, .05, 0, 0, 0).r(4.75, IO, -.6, 0, -.5, 0, 0, -.1, 0, 0).r(5.03, IO, -2.2, 0, -.5, 0, 0, -.12, 0, 0).r(5.15, IN, -.6, 0, -.5, 0, .05, 0, 0, 0).r(5.40, IO, -.6, 0, -.5, 0, 0, -.1, 0, 0).r(5.68, IO, -2.2, 0, -.5, 0, 0, -.12, 0, 0).r(5.80, IN, -.6, 0, -.5, 0, .05, 0, 0, 0).r(6.20, IO, -.6, 0, -.5, 0, 0, -.1, 0, 0).r(6.48, IO, -2.2, 0, -.5, 0, 0, -.12, 0, 0).r(6.60, IN, -.6, 0, -.5, 0, .05, 0, 0, 0).r(7, IO, -.6, 0, -.5, 0, 0, -.12, 0, 0).r(9.6, IO, -.6, 0, -.5, 0, 0, -.12, 0, 0).vers(10.4f, IO, R1);
		SUITES[Geste.DECRET_PROSPERITE.ordinal()] = new Suite(R1).r(.5, IO, -.9, .1, -.5, 0, 0, -.05, 0, 0).r(1.1, IO, -2.6, .15, -.5, 0, 0, -.3, 0, 0).r(2.35, IO, -2.9, .15, -.5, 0, 0, -.35, 0, 0).r(2.7, IN, -1.1, 0, -.5, 0, .08, .12, 0, 0).r(3.6, IO, -.6, 0, -.5, 0, 0, -.1, 0, 0).r(7.4, IO, -.6, 0, -.6, 0, 0, -.1, 0, 0).r(7.9, BACK, -1.8, .6, -1.8, -.6, 0, -.1, 0, 0).r(9, IO, -1.8, .6, -1.8, -.6, 0, -.1, 0, 0).r(9.8, IO, -.6, 0, -.6, 0, 0, -.1, 0, 0).vers(10.4f, IO, R1);
		// Le chant : les bras s'ouvrent avec ceux de la Prêtresse
		SUITES[Geste.CHANT.ordinal()] = new Suite(R1).r(.8, IO, -.8, .3, -.8, -.3, 0, -.15, 0, 0).r(1.7, IO, -1.1, .9, -1.1, -.9, 0, -.35, 0, 0).r(2.8, IO, -1.5, 1.25, -1.5, -1.25, -.06, -.55, 0, 0).r(4, IO, -1.2, .9, -1.2, -.9, 0, -.4, 0, 0).r(8, IO, -.7, .3, -.7, -.3, 0, -.15, 0, 0).r(9.5, IO, -.5, 0, -.5, 0, 0, 0, 0, 0).vers(10.4f, IO, R1);
		// Le rappel : le coup renverse le corps, le temps le suspend, les chaînes écartent les bras puis l'arrachent vers le haut
		SUITES[Geste.MORT_TRONE.ordinal()] = new Suite(R1).r(.2, SNAP, .5, .5, .6, -.5, -.25, -.35, -.5, .3).r(1.55, IO, .5, .55, .6, -.55, -.28, -.4, -.5, .3).r(2.2, IO, -.2, 1.35, -.2, -1.35, 0, -.6, .1, -.1).r(2.9, BACK, -2.9, .2, -2.9, -.2, 0, -.6, .15, -.05).k(4.2f, IO);
		// La retombée au trône : un genou à terre, il se relève, et lève le poing avec ses gardiens
		SUITES[Geste.RETOUR_TRONE.ordinal()] = new Suite(R1).r(.02, IO, -2.6, .3, -2.6, -.3, 0, 0, 0, 0).r(.75, IO, -2.4, .4, -2.4, -.4, 0, .2, -.2, .2).r(.85, SNAP, .35, 0, -.9, 0, .5, .45, -1.2, .75).y(-4.5f).r(1.6, IO, .3, 0, -.8, 0, .45, .4, -1.15, .7).r(2.4, IO, 0, 0, 0, 0, 0, -.12, 0, 0).y(0)
			.r(3, BACK, -2.7, .15, 0, 0, 0, -.25, 0, 0).r(4.1, IO, -2.7, .15, 0, 0, 0, -.25, 0, 0).vers(4.9f, IO, R1);
		// Le Chœur des Égarés : le diapason frappe ; on lève les yeux, on se protège de la naissance et du cri ; puis les deux mains se tendent vers les huit échos
		SUITES[Geste.CHOEUR_EVEIL.ordinal()] = new Suite(R1).r(0.3, IO, -2.2, 0.2, 0.2, 0, -0.08, -0.1, 0, 0).r(0.55, IN, -1.25, -0.12, 0.3, 0, 0.16, 0.05, 0, 0).r(1.1, IO, -1.2, -0.1, 0.1, 0, 0.08, 0, 0, 0).r(2.2, IO, -0.5, 0, 0, 0, 0, -0.2, 0, 0).r(5, IO, -0.3, 0, -0.1, 0, 0, -0.35, 0, 0).r(7.4, IO, -0.5, 0, -0.5, 0, 0, -0.35, 0.2, -0.15).r(8.75, IO, -0.9, 0, -0.9, 0, 0, -0.3, 0, 0).r(8.95, SNAP, -1.9, 0.35, -1.9, -0.35, -0.15, 0.1, 0.3, -0.3).r(10.3, IO, -1.3, 0, -1.2, 0, 0, -0.05, 0.2, -0.2).r(11, SNAP, -2.1, 0.4, -2.1, -0.4, 0.2, 0.25, 0.4, -0.55).r(12, IO, -2, 0.4, -2, -0.4, 0.18, 0.2, 0.4, -0.5).r(12.8, IO, -1.1, 0, -0.4, 0, 0, 0, 0.2, -0.2).vers(13.6f, IO, R1);
		SUITES[Geste.CHOEUR_VOIR.ordinal()] = new Suite(R1).r(2.2, IO, 0, 0, 0, 0, 0, -0.2, 0, 0).r(5, IO, -0.3, 0, -0.1, 0, 0, -0.35, 0, 0).r(7.4, IO, -0.5, 0, -0.5, 0, 0, -0.35, 0.2, -0.15).r(8.75, IO, -0.9, 0, -0.9, 0, 0, -0.3, 0, 0).r(8.95, SNAP, -1.9, 0.35, -1.9, -0.35, -0.15, 0.1, 0.3, -0.3).r(10.3, IO, -1.3, 0, -1.2, 0, 0, -0.05, 0.2, -0.2).r(11, SNAP, -2.1, 0.4, -2.1, -0.4, 0.2, 0.25, 0.4, -0.55).r(12, IO, -2, 0.4, -2, -0.4, 0.18, 0.2, 0.4, -0.5).r(12.8, IO, -1.1, 0, -0.4, 0, 0, 0, 0.2, -0.2).vers(13.6f, IO, R1);
		SUITES[Geste.CHOEUR_LIBERE.ordinal()] = new Suite(R1).r(0.1, IO, -1.6, 0, -0.5, 0, 0.1, 0, 0.3, -0.3).r(0.8, IO, -1, 0, -0.4, 0, 0, 0, 0.2, -0.2).r(2.2, IO, -0.6, 0, -0.4, 0, 0, -0.1, 0, 0).r(2.65, SNAP, -1.2, 0, -1.1, 0, -0.05, -0.15, 0, 0).r(4.5, IO, -0.2, 0, -0.2, 0, 0, -0.3, 0, 0).r(8.5, IO, -0.2, 0, -0.2, 0, 0, -0.35, 0, 0).r(9.3, SNAP, -0.6, 0.5, -0.6, -0.5, 0, -0.45, 0, 0).r(11, IO, -0.2, 0, -0.2, 0, 0, -0.5, 0, 0).r(11.8, IO, -0.3, 0, -0.3, 0, 0, 0.02, 0, 0).r(12.6, IO, -1.25, -0.15, -1.25, 0.15, 0, 0.05, 0, 0).r(14.6, IO, -1.3, -0.15, -1.3, 0.15, 0, 0.05, 0, 0).r(15.6, IO, -0.2, 0, -0.2, 0, 0, -0.5, 0, 0).vers(17f, IO, R1);
		// le sacre : les mêmes poses que dans l'aperçu
		SUITES[Geste.SACRER.ordinal()] = new Suite(R1).r(0.35, IO, -1.5, 0, 0, 0, 0.05, 0, 0, 0).r(0.7, IO, -1.3, 0.1, 0, 0, 0.1, 0, 0, 0).r(1.5, IO, -0.3, 0, 0, 0, 0, -0.1, 0, 0).r(2.35, IO, -0.2, 0, 0, 0, 0, -0.55, 0, 0).r(4.6, IO, 0, 0, 0, 0, 0, -0.1, 0, 0).r(6.5, IO, 0, 0, 0, 0, 0, -0.3, 0.05, 0).r(9.55, IO, 0, 0, 0, 0, 0, -0.25, 0, 0).r(9.85, IO, -2.1, -0.35, 0, 0, 0, -0.05, 0, 0).r(10.2, IO, -1.9, -0.3, 0, 0, 0, -0.3, 0, 0).r(11, IO, 0, 0, 0, 0, 0, -0.6, 0, 0).r(12.4, SNAP, -2.7, -0.3, -2.7, 0.3, 0, -0.5, 0, 0).r(13.4, IO, -2.5, -0.3, -2.5, 0.3, 0, -0.3, 0, 0).r(14.2, IO, -0.1, 0, 0, 0, 0, -0.05, 0, 0).vers(16f, IO, R1);
		SUITES[Geste.SACRER_ECHO.ordinal()] = new Suite(R1).r(0.35, IO, -1.5, 0, 0, 0, 0.05, 0, 0, 0).r(0.8, IO, -2.2, 0, 0, 0, 0, 0, 0, 0).r(1.5, IO, -0.4, 0, 0, 0, 0, 0, 0, 0).r(2.6, IO, 0, 0, 0, 0, 0.12, 0.45, 0, 0).r(4.2, IO, 0, 0, 0, 0, 0.12, 0.5, 0, 0).r(5, IO, 0, 0, 0, 0, 0, -0.2, 0, 0).r(7, IO, 0, 0, 0, 0, 0, -0.35, 0, 0).r(8.2, IO, -1.6, 0, -1.2, 0, -0.12, -1, -0.15, 0.2).r(9.3, IO, -1, 0, -0.8, 0, 0, -0.5, 0, 0).r(10.5, IO, 0, 0, 0, 0, 0, -0.3, 0, 0).r(12.5, IO, 0, 0, 0, 0, 0, -0.65, 0, 0).r(13, SNAP, -2.4, -0.5, -2.4, 0.5, 0, -0.55, 0, 0).r(13.7, IO, -2.2, -0.5, -2.2, 0.5, 0, -0.3, 0, 0).r(14.8, IO, 0, 0, 0, 0, 0, -0.35, 0, 0).vers(16.4f, IO, R1);
		SUITES[Geste.CONSACRER.ordinal()] = new Suite(R1).r(0.35, IO, -0.9, 0, 0, 0, 0.08, 0, 0, 0).r(0.55, SNAP, -2.4, 0, 0, 0, -0.05, -0.2, 0, 0).r(1.3, IO, -0.6, 0, 0, 0, 0, -0.35, 0, 0).r(2.4, IO, -0.2, 0, 0, 0, 0, -0.35, 0, 0).r(4.35, IO, 0, 0, 0, 0, 0, -0.4, 0, 0).r(4.65, SNAP, 0, 0, -1.7, 0.2, -0.06, -0.1, 0, 0).r(5.6, IO, 0, 0, -1.5, 0.2, 0, -0.15, 0, 0).r(6.4, IO, 0, 0, -0.1, 0, 0, -0.3, 0, 0).r(7.45, SNAP, -0.5, 0, -0.5, 0, -0.08, -0.1, 0, 0).vers(9.6f, IO, R1);
		// l'avant-poste et le relais : les mêmes poses que dans l'aperçu ; le diapason est dans la main droite
		SUITES[Geste.POSTE.ordinal()] = new Suite(R1).r(0.02, IO, -0.3, 0, 0, 0, 0, 0, 0, 0).r(0.45, IO, -2.75, 0, 0.15, 0, 0, -0.3, 0, 0).r(1.35, IO, -2.8, 0, 0.15, 0, 0, -0.35, 0, 0).r(1.8, IN, -1, 0, 0.3, 0, 0.25, 0.2, 0, 0).r(2.4, IO, -0.7, 0, 0, 0, 0.12, 0, 0, 0).r(3.4, IO, -0.1, 0, 0, 0, 0, -0.1, 0, 0).r(5, IO, 0, 0, 0, 0, -0.05, -0.45, 0, 0).r(7, IO, 0, 0, 0, 0, -0.06, -0.5, 0, 0).r(7.25, SNAP, -2, 0.3, 0, 0, -0.12, -0.35, 0, 0).r(8.4, IO, -1.8, 0.25, 0, 0, 0, -0.4, 0, 0).r(9.3, IO, 0, 0, 0, 0, 0, -0.35, 0, 0).r(11.2, IO, 0, 0, 0, 0, 0, -0.1, 0, 0).r(12.9, IO, 0, 0, 0, 0, 0, -0.05, 0, 0).r(13.2, SNAP, -1.9, 0, 0, 0, 0, -0.05, 0, 0).ry(28).r(14, IO, -1.9, 0, 0, 0, 0, 0, 0, 0).ry(28).r(14.5, IO, 0, 0, 0, 0, 0, -0.3, 0, 0).r(16.2, IO, 0, 0, 0, 0, 0, -0.15, 0, 0).vers(16.599999999999998f, IO, R1);
		SUITES[Geste.RELAIS.ordinal()] = new Suite(R1).r(0.02, IO, -0.9, 0, -0.3, 0, 0.3, 0.1, -0.5, 0.4).r(0.45, IO, -1.9, 0, -0.3, 0, 0.25, -0.1, -0.5, 0.4).r(0.85, IN, -0.9, 0, -0.5, 0, 0.42, 0.05, -0.6, 0.5).r(1.4, IO, -1.5, 0, -0.5, 0, 0.2, -0.2, -0.4, 0.3).r(1.95, IO, -2.3, 0, -0.6, -0.2, 0, -0.3, 0, 0).r(3.15, IO, -2, 0, -0.2, 0, 0, -0.3, 0, 0).r(4, IO, -1.6, 0, -1.5, 0, 0.12, -0.2, 0, 0).ly(20).r(5.4, IO, -0.6, 0, -0.3, 0, 0, -0.35, 0, 0).r(9.65, IO, -0.3, 0, 0, 0, 0, -0.35, 0, 0).r(10.05, SNAP, -0.8, 0.5, -0.8, -0.5, -0.1, -0.45, 0, 0).r(12.2, IO, 0, 0, -0.2, 0, 0, -0.5, 0, 0).r(13, SNAP, 0, 0, -2.7, 0, -0.12, -0.7, 0, 0).r(14, IO, 0, 0, -2.2, -0.3, 0, -0.4, 0, 0).r(15.4, IO, 0, 0, -0.1, 0, 0, -0.2, 0, 0).r(17.4, IO, 0, 0, 0, 0, 0, -0.15, 0, 0).vers(17.799999999999997f, IO, R1);
		// la balise consacrée et les améliorations de capitale : les mêmes poses que dans l'aperçu
		SUITES[Geste.BALISE_SACREE.ordinal()] = new Suite(R1).r(0.3, IO, -0.9, 0, 0, 0, 0.08, 0, 0, 0).r(0.5, SNAP, -2.3, 0, 0, 0, -0.05, -0.1, 0, 0).r(1.2, IO, -0.5, 0, 0, 0, 0, -0.3, 0, 0).r(2, IO, -0.3, 0, 0, 0, 0, -0.45, 0, 0).r(3.2, SNAP, -0.7, -0.5, -0.7, 0.5, -0.08, -0.5, 0, 0).r(5, IO, -0.2, 0, -0.2, 0, 0, -0.25, 0, 0).r(5.03, IO, -2.9, -0.3, 0, 0, 0, -0.3, 0, 0).r(5.2, IN, -1.3, -0.4, 0, 0, 0.12, -0.05, 0, 0).r(5.38, IO, -2.9, 0.3, 0, 0, 0, -0.3, 0, 0).r(5.55, IN, -1.3, 0.4, 0, 0, 0.12, -0.05, 0, 0).r(5.73, IO, -2.9, -0.3, 0, 0, 0, -0.3, 0, 0).r(5.9, IN, -1.3, -0.4, 0, 0, 0.12, -0.05, 0, 0).r(6.08, IO, -2.9, 0.3, 0, 0, 0, -0.3, 0, 0).r(6.25, IN, -1.3, 0.4, 0, 0, 0.12, -0.05, 0, 0).r(6.8, IO, -1.6, 0, -1.6, 0, 0, -0.2, 0, 0).r(7.1, SNAP, -1.6, -1.2, -1.6, 1.2, -0.08, -0.3, 0, 0).r(7.7, IO, -0.4, 0, -0.4, 0, 0, -0.4, 0, 0).r(8.4, SNAP, -2.5, -0.2, 0, 0, 0, -0.35, 0, 0).vers(10.4f, IO, R1);
		SUITES[Geste.AGRANDIR.ordinal()] = new Suite(R1).r(0.25, IO, -0.8, 0, 0, 0, 0.08, 0, 0, 0).r(0.45, SNAP, -2.1, 0, 0, 0, -0.04, -0.1, 0, 0).r(1, IO, -0.5, 0, 0, 0, 0, -0.1, 0, 0).r(1.9, IO, 0, 0, 0, 0, 0, -0.3, 0, 0).r(3.3, IO, -1.5, 0, -1.5, 0, 0.1, -0.1, 0, 0).r(3.5, IO, -1.7, 0, -1.7, 0, 0.16, 0, 0.35, -0.3).r(3.66, SNAP, -1.15, 0, -1.15, 0, 0.34, 0, 0.5, -0.5).r(4.1, IO, -1.6, 0, -1.6, 0, 0.12, 0, 0.3, -0.3).r(4.3, IO, -1.7, 0, -1.7, 0, 0.16, 0, 0.35, -0.3).r(4.46, SNAP, -1.15, 0, -1.15, 0, 0.34, 0, 0.5, -0.5).r(4.9, IO, -1.6, 0, -1.6, 0, 0.12, 0, 0.3, -0.3).r(5.1, IO, -1.7, 0, -1.7, 0, 0.16, 0, 0.35, -0.3).r(5.26, SNAP, -1.15, 0, -1.15, 0, 0.34, 0, 0.5, -0.5).r(5.7, IO, -1.6, 0, -1.6, 0, 0.12, 0, 0.3, -0.3).r(6.2, IO, -0.2, 0, 0, 0, 0, -0.35, 0, 0).r(7.8, IO, 0, 0, 0, 0, 0, -0.35, 0, 0).r(8.1, IO, -2.1, -0.35, 0, 0, 0, -0.15, 0, 0).ry(29).r(8.9, IO, -1.9, -0.3, 0, 0, 0, -0.2, 0, 0).ry(23).r(9.9, IO, -0.1, 0, 0, 0, 0, -0.05, 0, 0).vers(11.2f, IO, R1);
		SUITES[Geste.INFIRMERIE.ordinal()] = new Suite(R1).r(0.25, IO, -0.8, 0, 0, 0, 0.08, 0, 0, 0).r(0.45, SNAP, -2.1, 0, 0, 0, -0.04, -0.1, 0, 0).r(1, IO, -0.5, 0, 0, 0, 0, -0.1, 0, 0).r(1.5, IO, -0.5, 0, -0.5, 0, 0.35, 0.3, 0, 0).r(3, IO, -0.5, 0, -0.6, 0, 0.38, -0.2, 0, 0).r(6.9, IO, -0.5, 0, -0.6, 0, 0.34, -0.3, 0, 0).r(7.65, IO, 0, 0, 0, 0, 0.3, -0.1, 0, 0).r(8.1, SNAP, -0.9, -0.5, -0.9, 0.5, -0.12, -0.4, 0, 0).r(8.3, IO, -2.7, -0.2, 0, 0, 0, -0.25, 0, 0).r(9.3, IO, -0.1, 0, 0, 0, 0, -0.05, 0, 0).vers(10.6f, IO, R1);
		SUITES[Geste.METEO.ordinal()] = new Suite(R1).r(0.25, IO, -0.8, 0, 0, 0, 0.08, 0, 0, 0).r(0.45, SNAP, -2.1, 0, 0, 0, -0.04, -0.1, 0, 0).r(1, IO, -0.5, 0, 0, 0, 0, -0.1, 0, 0).r(1.6, IO, 0, 0, 0, 0, 0, -0.4, 0, 0).r(2.9, IO, -0.3, 0, 0, 0, 0, -0.45, 0, 0).r(3.55, IO, -2.2, 0, -2.2, 0, -0.1, -0.3, 0, 0).r(4.25, SNAP, -0.9, 0, -0.9, 0, 0.3, -0.1, 0.3, -0.3).r(4.9, IO, -0.2, 0, 0, 0, 0, -0.5, 0, 0).r(5.3, IO, -1.7, 0, 0, 0, 0, -0.2, 0, 0).r(5.8, IO, 0, 0, 0, 0, 0, -0.35, 0, 0).r(6.9, IO, -1.7, 0, 0, 0, 0, -0.2, 0, 0).r(7.2, IO, -0.4, 0, 0, 0, -0.08, -0.5, 0, 0).r(8.35, IO, -2.3, 0, -2.3, 0, -0.14, -0.3, 0, 0).r(8.75, SNAP, -1, 0, -1, 0, 0.32, -0.1, 0.35, -0.35).r(9.3, IO, -2.5, -0.5, -2.5, 0.5, 0, -0.5, 0, 0).r(10.5, IO, -0.1, 0, 0, 0, 0, -0.05, 0, 0).vers(11.8f, IO, R1);
		SUITES[Geste.FORGE_GARNISON.ordinal()] = new Suite(R1).r(0.25, IO, -0.8, 0, 0, 0, 0.08, 0, 0, 0).r(0.45, SNAP, -2.1, 0, 0, 0, -0.04, -0.1, 0, 0).r(1, IO, -0.5, 0, 0, 0, 0, -0.1, 0, 0).r(1.15, IO, 0, 0, 0, 0, 0, -0.2, 0, 0).r(1.35, SNAP, -0.6, -0.9, -0.6, 0.9, -0.1, -0.4, 0, 0).r(2.4, IO, -0.3, 0, -0.3, 0, 0, -0.4, 0, 0).r(3.15, IO, -2.9, 0, 0, 0, -0.1, -0.5, 0, 0).r(3.45, IN, -0.7, 0, 0, 0, 0.3, -0.1, 0.3, -0.3).r(4.1, IO, -2.9, 0, 0, 0, -0.1, -0.5, 0, 0).r(4.4, IN, -0.7, 0, 0, 0, 0.3, -0.1, 0.3, -0.3).r(5.05, IO, -2.9, 0, 0, 0, -0.1, -0.5, 0, 0).r(5.35, IN, -0.7, 0, 0, 0, 0.3, -0.1, 0.3, -0.3).r(6.1, IO, 0, 0, 0, 0, 0, -0.35, 0, 0).r(6.5, IO, 0, 0, -1.9, 0.2, -0.08, -0.2, 0, 0).r(7.1, IO, 0, -0.5, 0, 0.5, 0, -0.05, 0, 0).r(7.53, IO, 0, -0.55, 0, 0.55, 0, 0.35, 0, 0).r(8.35, IO, 0, -0.55, 0, 0.55, 0, -0.1, 0, 0).r(8.35, IO, -1.5, -0.1, 0, 0, 0, 0, 0, 0).r(8.85, SNAP, -2.75, -0.15, 0, 0, -0.05, -0.25, 0, 0).r(9.3, IO, -2.6, -0.15, 0, 0, 0, -0.2, 0, 0).r(9.7, IO, -0.1, 0, 0, 0, 0, -0.05, 0, 0).vers(11.0f, IO, R1);
		SUITES[Geste.AGRANDIR_ECHO.ordinal()] = new Suite(R1).r(0.25, IO, -0.8, 0, 0, 0, 0.08, 0, 0, 0).r(0.45, SNAP, -2.1, 0, 0, 0, -0.04, -0.1, 0, 0).r(1, IO, -0.5, 0, 0, 0, 0, -0.1, 0, 0).r(2, IO, 0, 0, 0, 0, 0, -0.4, 0, 0).r(3.8, IO, 0, 0, 0, 0, -0.05, -0.6, 0, 0).r(4.35, IO, -0.3, 0, -0.3, 0, 0, -0.6, 0, 0).r(4.5, IO, -0.5, 0, -0.5, 0, 0.15, -0.5, 0, 0).r(5.6, SNAP, -1.2, -1.3, -1.2, 1.3, -0.12, -0.4, 0, 0).r(6.8, IO, -0.8, -1.2, -0.8, 1.2, 0, -0.2, 0, 0).r(8, IO, -0.2, 0, -0.2, 0, 0, -0.35, 0, 0).r(9.9, IO, -0.1, 0, 0, 0, 0, -0.05, 0, 0).vers(11.2f, IO, R1);
		SUITES[Geste.INFIRMERIE_ECHO.ordinal()] = new Suite(R1).r(0.25, IO, -0.8, 0, 0, 0, 0.08, 0, 0, 0).r(0.45, SNAP, -2.1, 0, 0, 0, -0.04, -0.1, 0, 0).r(1, IO, -0.5, 0, 0, 0, 0, -0.1, 0, 0).r(1.8, IO, -0.4, 0, -0.4, 0, 0.4, 0.2, 0, 0).r(3.2, IO, -0.4, 0, -0.5, 0, 0.3, -0.55, 0, 0).r(6.7, IO, -0.4, 0, -0.5, 0, 0.3, -0.4, 0, 0).r(7.55, SNAP, -0.5, -0.9, -0.5, 0.9, -0.25, -0.35, 0.25, 0.1).y(25.6f).r(7.95, IO, -0.6, -1, -0.6, 1, -0.25, -0.4, 0.25, 0.1).y(29f).r(8.9, IO, -0.4, -0.3, -0.4, 0.3, 0, -0.5, 0, 0).y(0).vers(11.0f, IO, R1);
		SUITES[Geste.METEO_ECHO.ordinal()] = new Suite(R1).r(0.25, IO, -0.8, 0, 0, 0, 0.08, 0, 0, 0).r(0.45, SNAP, -2.1, 0, 0, 0, -0.04, -0.1, 0, 0).r(1, IO, -0.5, 0, 0, 0, 0, -0.1, 0, 0).r(1.6, IO, -0.3, 0, -0.3, 0, 0.1, -0.1, 0, 0).r(2.6, IO, -1.5, -0.9, -1.5, 0.9, 0, -0.4, 0, 0).r(3.15, SNAP, -1.6, 0.25, -1.6, -0.25, 0, -0.35, 0, 0).r(3.95, IO, -1.7, 0.3, -1.6, -0.25, 0, -0.35, 0, 0).r(4.65, SNAP, -1.9, -1.1, -1.6, -0.2, 0, -0.5, 0, 0).r(5.5, IO, -1, 0, -1, 0, 0.1, -0.3, 0, 0).r(6.4, SNAP, -2.8, 0, -2.8, 0, -0.08, -0.6, 0, 0).r(7.2, IO, -1.7, 0.3, -1.7, -0.3, 0, -0.35, 0, 0).r(8.5, IO, -1.65, 0.4, -1.65, -0.4, 0.1, -0.35, 0, 0).r(9.15, SNAP, -2.4, -0.8, -2.4, 0.8, -0.12, -0.65, 0, 0).r(9.8, IO, -1.6, -0.8, -1.6, 0.8, 0, -0.5, 0, 0).r(10.7, IO, -0.1, 0, 0, 0, 0, -0.05, 0, 0).vers(12.0f, IO, R1);
		SUITES[Geste.FORGE_ECHO.ordinal()] = new Suite(R1).r(0.25, IO, -0.8, 0, 0, 0, 0.08, 0, 0, 0).r(0.45, SNAP, -2.1, 0, 0, 0, -0.04, -0.1, 0, 0).r(1, IO, -0.5, 0, 0, 0, 0, -0.1, 0, 0).r(1.3, SNAP, -0.9, -1, -0.9, 1, -0.12, -0.45, 0, 0).r(2.6, IO, -0.7, -0.6, -0.7, 0.6, 0, -0.35, 0, 0).r(3.1, IO, -2.1, -0.35, -0.3, 0, 0, -0.35, 0, 0).r(3.5, IO, -1.4, 0.35, -0.3, 0, 0, -0.35, 0, 0).r(3.9, IO, -2.1, -0.35, -0.3, 0, 0, -0.35, 0, 0).r(4.3, IO, -1.4, 0.35, -0.3, 0, 0, -0.35, 0, 0).r(4.7, IO, -2.1, -0.35, -0.3, 0, 0, -0.35, 0, 0).r(5.1, IO, -1.4, 0.35, -0.3, 0, 0, -0.35, 0, 0).r(5.5, IO, -2.1, -0.35, -0.3, 0, 0, -0.35, 0, 0).r(5.9, IO, -1.4, 0.35, -0.3, 0, 0, -0.35, 0, 0).r(6.3, IO, -1.3, 0.3, -1.3, -0.3, 0.08, -0.3, 0, 0).r(6.55, SNAP, -1.4, -1.1, -1.4, 1.1, -0.1, -0.35, 0, 0).r(7.1, IO, 0, -0.6, 0, 0.6, 0, -0.05, 0, 0).r(7.9, IO, 0, -0.6, 0, 0.6, 0, 0.1, 0, 0).r(8.1, IO, -1.5, 0, 0, 0, 0, -0.1, 0, 0).r(8.6, SNAP, -2.7, -0.25, 0, 0, -0.06, -0.3, 0, 0).r(9.3, IO, -2.5, -0.25, 0, 0, 0, -0.2, 0, 0).r(9.7, IO, -0.1, 0, 0, 0, 0, -0.05, 0, 0).vers(11.0f, IO, R1);
		// la table d'enchantement
		SUITES[Geste.PRESSE.ordinal()] = new Suite(R1).r(0.02, IO, -0.7, 0, -0.7, 0, 0, 0.2, 0, 0).r(0.6, IO, 0, 0, 0, 0, 0, -0.1, 0, 0).r(2.6, IO, 0, 0, 0, 0, -0.05, -0.2, 0, 0).r(3.15, IO, -0.3, 0, -0.3, 0, -0.15, -0.1, 0.15, -0.2).r(4.9, IO, -0.3, 0, -0.3, 0, 0, -0.25, 0, 0).r(5, SNAP, -1.7, 0, -1.5, 0, -0.25, 0.1, 0.25, -0.35).r(6.2, IO, -0.2, 0, -0.2, 0, 0, 0, 0, 0).r(6.8, IO, -1.5, 0, 0, 0, 0, -0.1, 0, 0).r(7.1, IO, -1.5, 0, 0, 0, 0, 0, 0, 0).r(7.25, IO, -1.1, 0, 0, 0, 0.1, 0, 0, 0).r(7.9, IO, -2.5, 0, 0, 0, -0.05, -0.35, 0, 0).r(9, IO, -2.4, 0, 0, 0, 0, -0.35, 0, 0).vers(9.6f, IO, R1);
		// Double coup : le revers, comme un ressort
		SUITES[Geste.DOUBLE.ordinal()] = new Suite(R1).k(.12f, IO, RP, 95, RY, 45, IR, 180, IT, 0, TW, 14).k(.25f, BACK, RP, 85, RY, -55, TW, -22, IR, 200)
			.k(.6f, IO).vers(1f, IO, R1, IR, 360);
		// Fracas : les plaques se verrouillent autour de la lame levée, puis tout le corps abat le marteau (impact à 1,14 s)
		SUITES[Geste.FRACAS.ordinal()] = new Suite(LEVE).k(.4f, IO, LEAN, -9, HX, -17, GR, -14, GL, 11).k(.95f, IO, LEAN, -17, HX, -20, RP, 180, LP, 176, GR, -19, GL, 15)
			.k(1.14f, IN, RP, 72, LP, 72, IT, -96, LEAN, 32, HX, 4, GR, 48, GL, -34, Y, -3).k(2.5f, IO, LEAN, 28).vers(3.2f, IO, R1);
		// Rappel : le sceptre jaillit vers le ciel et y reste pendant que la sirène appelle ; il s'abaisse quand les gardiens frappent le sol (aperçu des sceptres)
		SUITES[Geste.RAPPEL.ordinal()] = new Suite(R1).r(0.4, IO, -0.1, 0, 0, 0, 0.1, 0.1, 0, 0).it(40).r(0.85, BACK, -3.05, 0.12, 0.15, -0.25, -0.08, -0.35, 0, 0).it(-13).r(2.5, IO, -3.05, 0.12, 0.15, -0.25, -0.05, -0.3, 0, 0).it(-13).r(4.9, IO, -2.95, 0.12, 0.1, -0.2, 0, -0.05, 0, 0).it(-13).r(5.22, IN, -1.25, 0.05, 0.1, -0.15, 0.06, 0.05, 0, 0).it(40).r(6.3, IO, -1.2, 0.05, 0.1, -0.12, 0, 0, 0, 0).it(40).vers(7.4f, IO, R1);
		// Charge : le sceptre levé pendant que la pression monte, puis abattu vers l'ennemi
		SUITES[Geste.CHARGE.ordinal()] = new Suite(R1).r(0.7, BACK, -2.95, 0.15, 0.1, -0.2, 0, -0.2, 0, 0).it(-13).r(2, IO, -3.1, 0.15, 0.1, -0.2, -0.1, -0.25, 0, 0).it(-13).r(2.3, IO, -3.4, 0.15, -0.3, -0.3, -0.2, -0.2, 0, 0).it(-13).r(2.5, IN, -1.5, 0, 0.6, -0.2, 0.28, -0.15, -0.5, 0.45).it(9).r(4.6, IO, -1.55, 0, 0.5, -0.2, 0.22, -0.12, -0.5, 0.45).it(9).r(5.8, IO, -0.7, 0, 0, 0, 0, 0, 0, 0).it(40).vers(6.6f, IO, R1);
		// Marteau-pilon : on le soulève à deux mains pour régler la tête, puis on le repose
		SUITES[Geste.MARTEAU_BASCULE.ordinal()] = new Suite(R1).k(.12f, BACK, RP, 72, RY, 20, LP, 62, LY, 40, IT, 15, HX, 12, LEAN, 4)
			.k(.55f, IO, IT, 25).vers(.9f, IO, R1);
		// coups : un petit recul de l'épaule ; en 5 × 5, tout le corps encaisse
		SUITES[Geste.MARTEAU_COUP.ordinal()] = new Suite(R1).k(.05f, SNAP, RP, 34, IT, 52, LEAN, -2).vers(.3f, IO, R1);
		SUITES[Geste.MARTEAU_LOURD.ordinal()] = new Suite(R1).k(.06f, SNAP, RP, 48, IT, 62, LEAN, -6, Y, -1, HX, -4).k(.18f, IO, LEAN, 4, RP, 26)
			.vers(.55f, IO, R1);
		// clé : coup de poignet
		SUITES[Geste.CLE.ordinal()] = new Suite(R1).k(.07f, IO, RP, 40, IR, -35).k(.18f, BACK, IR, 25).vers(.4f, IO, R1);
		// cordeau : on tire le fil à deux mains et on le lâche
		SUITES[Geste.CORDEAU.ordinal()] = new Suite(R1).k(.12f, IO, RP, 64, LP, 52, LY, 30, LEAN, 4).k(.2f, SNAP, RP, 44, LP, 34).vers(.6f, IO, R1);
		SUITES[Geste.ECHO.ordinal()] = new Suite(R1).k(.6f, IO);
		// Onde du sceptre : la main gauche bande l'arc de lune et lâche la corde (l'onde part à 1 s)
		SUITES[Geste.ONDE_SCEPTRE.ordinal()] = new Suite(R1).r(0.28, SNAP, -1.5, -0.35, -1.5, 0.35, 0, -0.05, 0, 0).it(-27).r(0.9, IO, -1.62, -0.1, -1.35, 0.95, -0.12, -0.05, -0.35, 0.35).it(-27).r(1, IN, -1.62, 0.1, -1.2, -0.6, 0.14, 0, -0.4, 0.4).it(-27).r(1.8, IO, -1.6, 0.1, -1, -0.5, 0.05, 0, -0.35, 0.35).it(-27).r(2.4, IO, -1.7, -0.2, -1.2, 0.2, 0, -0.15, 0, 0).it(-27).r(3.3, IO, -1.3, 0, -0.7, 0, 0, -0.1, 0, 0).it(0).vers(4.2f, IO, R1);
		// Sort amplifié : la main libre lance, le sceptre accompagne
		SUITES[Geste.SORT.ordinal()] = new Suite(R1).r(.08, IN, -1.35, 0, -1.6, 0, .12, 0, 0, 0).it(34).r(.5, IO, -1.45, 0, -1.55, 0, .06, 0, 0, 0).it(34).r(.8, IO, -1.5, 0, -1.1, 0, 0, -.1, 0, 0).it(34).vers(1.3f, IO, R1);
	}

	/** Le marteau-pilon : le manche finit presque à plat, la tête s'écrase devant (le Glas, lui, garde la lame plantée au sol). */
	private static final Suite MARTEAU = new Suite(LEVE).k(.4f, IO, LEAN, -9, HX, -17, GR, -14, GL, 11).k(.95f, IO, LEAN, -17, HX, -20, RP, 180, LP, 176, GR, -19, GL, 15)
		.k(1.14f, IN, RP, 92, LP, 92, IT, -55, LEAN, 32, HX, 4, GR, 48, GL, -34, Y, -3).k(2.5f, IO, LEAN, 28).vers(3.2f, IO, R1);

	static float ease(int e, float k) {
		return switch (e) {
			case SNAP -> 1 - (float) Math.pow(1 - k, 5);
			case IN -> k * k * k;
			case LIN -> k;
			case BACK -> { float c1 = 1.9f, c3 = c1 + 1; float m = k - 1; yield 1 + c3 * m * m * m + c1 * m * m; }
			default -> k < .5f ? 4 * k * k * k : 1 - (float) Math.pow(-2 * k + 2, 3) / 2;
		};
	}

	static float[] lire(Suite s, float t) {
		List<Cle> c = s.cles;
		if (t >= s.duree()) return c.get(c.size() - 1).v().clone();
		for (int i = 0; i < c.size() - 1; i++) {
			Cle a = c.get(i), b = c.get(i + 1);
			if (t >= a.t() && t < b.t()) return melange(a.v(), b.v(), b.t() > a.t() ? ease(b.ease(), (t - a.t()) / (b.t() - a.t())) : 1);
		}
		return c.get(0).v().clone();
	}

	static float[] melange(float[] a, float[] b, float k) { float[] r = new float[N]; for (int i = 0; i < N; i++) r[i] = a[i] + (b[i] - a[i]) * k; return r; }

	// ------------------------------------------------------------ gestes en cours
	/** Un geste en cours. Compté sur l'âge du joueur (et non l'heure du monde, que le serveur recale chaque seconde et qui perd
	 *  sa fraction de tick dans un « float » sur un vieux monde) : le mouvement ne saute pas et ne revient pas en arrière. */
	private static final class EnCours {
		final Geste g; final int debut;
		net.minecraft.world.item.Item objet;                       // l'arme du geste
		float lache = -1;                                            // instant (ticks) où le joueur est passé à autre chose
		EnCours(Geste g, int debut) { this.g = g; this.debut = debut; }
	}
	/** Le geste s'efface en 3 ticks quand le joueur change d'objet ou enchaîne un coup. */
	private static final float RELACHE = 3f;
	/** Moment (s) où le geste a porté : après, un nouveau coup reprend la main. */
	private static float porte(Geste g) { return switch (g) { case TOURBILLON -> 1.6f; case TOURBILLON_ECHO -> 3.15f; case JUGEMENT -> 1.16f; case FRACAS -> 1.14f; case IAI -> 2.05f; case IAI_ECHO -> 3.1f; case ONDE -> 1.06f; case ONDE_SCEPTRE -> 1.1f; case RAPPEL -> 2.3f; case CHARGE -> 2.6f; default -> .25f; }; }
	private static final Map<Integer, EnCours> EN_COURS = new HashMap<>();

	public static void demarrer(Geste.Paquet m) {
		var mc = Minecraft.getInstance();
		if (mc.level == null || m.geste() < 0 || m.geste() >= Geste.values().length) return;
		if (EN_COURS.size() > 64) EN_COURS.clear();
		if (!(mc.level.getEntity(m.entite()) instanceof Player p)) return;
		EN_COURS.put(m.entite(), new EnCours(Geste.values()[m.geste()], p.tickCount));
	}

	/** La pose du joueur à cet instant, ou null s'il n'y a rien à changer au jeu. */
	static float[] pose(Player p, float pt) {
		float maintenant = p.tickCount + pt;
		float[] v = null;
		float relache = 0;
		EnCours e = EN_COURS.get(p.getId());
		if (e != null) {
			float t = (p.tickCount - e.debut + pt) / 20f;
			if (e.g == Geste.ONDE_SCEPTRE || e.g == Geste.RAPPEL) t = fr.chatmort.airain.effets.scene.SceneClient.temps(p, e.g == Geste.RAPPEL ? fr.chatmort.airain.effets.scene.Scene.RAPPEL_SCEPTRE : fr.chatmort.airain.effets.scene.Scene.ONDE_SCEPTRE, t);   // délais réglables
			var tenu = p.getMainHandItem().getItem();
			Suite s = e.g == Geste.FRACAS && tenu instanceof ArmeItem f && f.lignee != fr.chatmort.airain.armure.Lignee.ECHO ? MARTEAU : SUITES[e.g.ordinal()];
			if (e.objet == null) e.objet = tenu;
			if (e.g == Geste.MORT_TRONE || e.g == Geste.RETOUR_TRONE && t < 2.4f) { /* il ne s'appartient plus */ }
			else if (e.g.ordinal() >= Geste.DECRET_GUERRE.ordinal() || e.g == Geste.RALLUMER || e.g == Geste.LIBERER || e.g == Geste.BALISE || e.g == Geste.VICTOIRE) {                            // une longue scène : le corps se libère dès que le joueur marche ou frappe
				if (e.lache < 0 && t > (e.g.ordinal() >= Geste.BALISE.ordinal() ? .5f : 1.3f) && (Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) > .06 || p.swinging)) e.lache = maintenant;
			} else if (e.lache < 0 && (tenu != e.objet || t > porte(e.g) + .2f && p.swinging && p.swingTime <= 1 || (e.g == Geste.RAPPEL && t > 2.5f || e.g == Geste.CHARGE && t > 2.9f) && Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) > .06)) e.lache = maintenant;
			if (e.lache >= 0) { relache = (maintenant - e.lache) / RELACHE; if (relache >= 1) t = Float.MAX_VALUE; }
			if (e.g == Geste.ECHO || e.g == Geste.MARTEAU_COUP) { if (t >= s.duree() || t < 0) EN_COURS.remove(p.getId()); }   // 1re personne seulement (le minage garde son geste)
			else if (t >= 0 && t < s.duree()) { v = lire(s, t);
				boolean enchaine = e.g == Geste.IAI || e.g == Geste.IAI_ECHO || e.g == Geste.FRACAS;          // partent d'une pose déjà tenue (garde du katana, espadon levé)
				v[W] = (enchaine ? 1 : Math.min(1, t / .08f)) * (e.g == Geste.IAI || e.g == Geste.IAI_ECHO ? 1 : Math.min(1, (s.duree() - t) / .3f));
				if (relache > 0) {
					// le katana revient à sa garde (ou à son coup) à deux mains ; les autres armes à la pose du jeu
					if (p.getMainHandItem().getItem() instanceof ArmeItem a && a.type == ArmeItem.Type.KATANA) v = melange(v, garde(p, pt), relache);
					else v[W] *= 1 - relache;
				} }
			else EN_COURS.remove(p.getId());
		}
		if (v == null) {
			ItemStack m = p.getMainHandItem();
			if (!(m.getItem() instanceof ArmeItem a)) return null;
			if (a.type == ArmeItem.Type.ESPADON && p.isUsingItem() && p.getUseItem() == m) {        // charge du Fracas
				float u = p.getTicksUsingItem() + pt;
				v = melange(R1, LEVE, ease(IO, Math.min(1, u / 6f)));
				float c = Math.min(1, u / 20f);
				v[Y] -= 4 * c; v[LEAN] -= 6 * c; v[GR] += 12 * c; v[GL] -= 12 * c;
				if (u >= 15) v[SH] = maintenant;                                                    // prêt : l'espadon tremble
				v[W] = Math.min(1, u / 3f);
			} else if (a.type == ArmeItem.Type.KATANA) {                                          // tenue à deux mains, coup normal coordonné
				v = garde(p, pt);
			} else return null;
		}
		if (p.getMainArm() == HumanoidArm.LEFT) {                                                 // gaucher : poses en miroir
			miroir(v);
		}
		return v;
	}

	/** Échange la gauche et la droite d'une pose. */
	private static void miroir(float[] v) {
		for (int[] x : new int[][] {{RP, LP}, {RY, LY}, {RR, LR}, {GR, GL}}) { float t = v[x[0]]; v[x[0]] = v[x[1]]; v[x[1]] = t; }
		v[TW] = -v[TW];
	}

	/** Katana : la garde à deux mains, ou le coup normal qui en part. */
	private static float[] garde(Player p, float pt) {
		float at = p.getAttackAnim(pt);
		float[] v = at > 0 ? melange(RK, COUPE, at < .5f ? ease(BACK, at / .5f) : 1 - ease(IO, (at - .5f) / .5f)) : RK.clone();
		v[W] = 1;
		return v;
	}

	/** Couché, en nage ou en vol plané : le corps du jeu n'est plus debout, on lui laisse sa pose. */
	private static boolean couche(Player p) { return p.isSleeping() || p.isFallFlying() || p.isVisuallySwimming() || p.isAutoSpinAttack(); }

	// ------------------------------------------------------------ 3e personne : le modèle du joueur
	public static void appliquer(HumanoidModel<?> m, LivingEntity ent, float age) {
		if (!(ent instanceof Player p) || couche(p)) return;
		float pt = Mth.clamp(age - p.tickCount, 0, 1);
		float[] v = pose(p, pt);
		if (v == null) { voler(m, p, pt); return; }
		if (v[W] <= 0) return;
		float w = ease(IO, Mth.clamp(v[W], 0, 1));                  // fondu avec la pose du jeu : pas de saut au début ni à la fin
		float L = v[LEAN] * Mth.DEG_TO_RAD, tw = v[TW] * Mth.DEG_TO_RAD;
		// 1.99.10 : accroupi, le jeu penche le buste de 0,5 radian et recule les hanches ; la pose s'ajoute à cette inclinaison
		float hy = 12, hz = 0, tete = 0;
		if (m.crouching) { L += 0.5f; hy = 13.73f; hz = 5.75f; tete = 1; }
		float cl = Mth.cos(L), sl = Mth.sin(L), ct = Mth.cos(tw), st = Mth.sin(tw);
		float ny = hy - 12 * cl, nz = hz - 12 * sl;                     // le cou, quand le buste se penche autour des hanches
		vers(m.body, 0, ny, nz, L, tw, m.body.zRot, w);
		vers(m.head, m.head.x, ny + tete, nz, m.head.xRot + v[HX] * Mth.DEG_TO_RAD, m.head.yRot, m.head.zRot, w);
		vers(m.rightArm, -ct * 5, ny + 2 * cl, nz + 2 * sl + st * 5, -v[RP] * Mth.DEG_TO_RAD + L, -v[RY] * Mth.DEG_TO_RAD + tw, v[RR] * Mth.DEG_TO_RAD, w);
		vers(m.leftArm, ct * 5, ny + 2 * cl, nz + 2 * sl - st * 5, -v[LP] * Mth.DEG_TO_RAD + L, v[LY] * Mth.DEG_TO_RAD + tw, -v[LR] * Mth.DEG_TO_RAD, w);
		m.rightLeg.xRot -= v[GR] * Mth.DEG_TO_RAD * w; m.leftLeg.xRot -= v[GL] * Mth.DEG_TO_RAD * w;
		m.hat.copyFrom(m.head);
	}

	/** 2.0 : le corps de celui qui vole avec sa couronne. La tête suit toujours son regard, et un bras qui frappe ou se sert d'un objet garde son geste. */
	private static void voler(HumanoidModel<?> m, Player p, float pt) {
		var vol = fr.chatmort.airain.effets.scene.VolClient.vol(p, pt); if (vol == null) return;
		float[] v = vol.tenue(); float w = Mth.clamp(v[0], 0, 1), c = v[5]; boolean libre = !p.swinging && !p.isUsingItem();
		float tete = Mth.clamp(m.head.xRot - vol.tangage * (1 - Mth.clamp(Math.abs(vol.roulis) - 1.2f, 0, 1)), -1.35f, 1.2f), ny = 12 - 12 * Mth.cos(c), nz = -12 * Mth.sin(c), cl = Mth.cos(c), sl = Mth.sin(c);
		m.head.xRot = tete; if (w > 0) {
			vers(m.body, 0, ny, nz, c, 0, 0, w); vers(m.head, m.head.x, ny, nz, tete, m.head.yRot, m.head.zRot, w); float a = libre ? w : 0;
			vers(m.rightArm, -5, ny + 2 * cl, nz + 2 * sl, v[1] + c, 0, v[2], a); vers(m.leftArm, 5, ny + 2 * cl, nz + 2 * sl, v[3] + c, 0, v[4], a);
			m.rightLeg.xRot = Mth.lerp(w, m.rightLeg.xRot, v[6]); m.leftLeg.xRot = Mth.lerp(w, m.leftLeg.xRot, v[7]); }
		m.hat.copyFrom(m.head);
	}

	private static void vers(net.minecraft.client.model.geom.ModelPart q, float x, float y, float z, float rx, float ry, float rz, float w) {
		q.x = Mth.lerp(w, q.x, x); q.y = Mth.lerp(w, q.y, y); q.z = Mth.lerp(w, q.z, z);
		q.xRot = Mth.lerp(w, q.xRot, rx); q.yRot = Mth.lerp(w, q.yRot, ry); q.zRot = Mth.lerp(w, q.zRot, rz);
	}

	/** L'arme tenue suit l'inclinaison voulue (appelé juste après le placement dans la main). */
	public static void tenue(LivingEntity ent, ItemStack s, HumanoidArm bras, PoseStack ps) {
		if (!(ent instanceof Player p) || bras != p.getMainArm() || s != p.getMainHandItem() || couche(p)) return;
		float[] v = pose(p, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true));
		if (v == null) return;
		float w = ease(IO, Mth.clamp(v[W], 0, 1));
		ps.translate(0, 0.625f, 0);                                     // pivot dans la main
		if (v[IR] != 0) ps.mulPose(Axis.YP.rotationDegrees(v[IR] * w));
		if (v[IT] != 40) ps.mulPose(Axis.XP.rotationDegrees((40 - v[IT]) * w));
		ps.translate(0, -0.625f, 0);
		float tb = temps(p, Geste.TOURBILLON);
		if (tb > .1f && tb < fr.chatmort.airain.effets.scene.SceneTourbillon.DP) tournoyer(ps, tb);
		if (fr.chatmort.airain.effets.scene.SceneClient.sousPresse(p)) { fr.chatmort.airain.effets.scene.SceneClient.lame(p, ps); ps.scale(1e-4f, 1e-4f, 1e-4f); return; }   // l'arme est encore sous la presse
		fr.chatmort.airain.effets.scene.SceneClient.lame(p, ps);       // le Jugement illumine la lame
		float te = temps(p, Geste.TOURBILLON_ECHO);                     // lancée : la scène la dessine au cœur de la tour
		if (te > .2f && te < fr.chatmort.airain.effets.scene.SceneTourbillonEcho.RATTRAPE) ps.scale(1e-4f, 1e-4f, 1e-4f);
	}

	/** Temps écoulé (s) du geste d'un joueur, ou -1. */
	private static float temps(Player p, Geste g) {
		EnCours e = EN_COURS.get(p.getId());
		return e == null || e.g != g || e.lache >= 0 ? -1 : (p.tickCount - e.debut + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true)) / 20f;
	}
	/** Tourbillon : la double lame tourne à plat au-dessus de la main, exactement avec les rubans de lumière de la scène. */
	private static void tournoyer(PoseStack ps, float t) {
		var m = ps.last().pose(); var main = m.transformPosition(0, .625f, 0, new org.joml.Vector3f()); float ech = m.getScale(new org.joml.Vector3f()).x;
		float a = fr.chatmort.airain.effets.scene.SceneTourbillon.angle(t);
		var q = new org.joml.Quaternionf().rotationY(-a - Mth.HALF_PI).rotateX(0);
		m.translationRotateScale(main.x, main.y + .15f, main.z, q.x, q.y, q.z, q.w, ech, ech, ech).translate(0, -.625f, 0);
		ps.last().normal().set(q);
	}

	// corps baissé ou soulevé, tremblement
	private static final Set<Integer> DECALES = new HashSet<>();

	public static void avant(RenderPlayerEvent.Pre e) {
		if (couche(e.getEntity())) return;
		if (fr.chatmort.airain.effets.scene.SceneClient.brise(e.getEntity(), e.getPartialTick())) { e.setCanceled(true); return; }
		float vol = fr.chatmort.airain.effets.scene.SceneClient.vol(e.getEntity(), e.getPartialTick());
		float[] v = pose(e.getEntity(), e.getPartialTick());
		var ailes = v == null && vol <= 0 ? fr.chatmort.airain.effets.scene.VolClient.vol(e.getEntity(), e.getPartialTick()) : null;
		if (ailes != null) { e.getPoseStack().pushPose(); e.getPoseStack().mulPose(ailes.bascule()); DECALES.add(e.getEntity().getId()); return; }
		if (v == null) { if (vol <= 0) return; v = base(); }
		if (v[Y] == 0 && v[SH] == 0 && vol <= 0) return;
		e.getPoseStack().pushPose();
		float dx = 0, dz = 0;
		if (v[SH] != 0) { dx = Mth.sin(v[SH] * 3.1f) * 0.02f; dz = Mth.cos(v[SH] * 2.3f) * 0.02f; }
		e.getPoseStack().translate(dx, v[Y] * Mth.clamp(v[W], 0, 1) / 16f * 0.9375f + vol, dz);
		DECALES.add(e.getEntity().getId());
	}

	public static void apres(RenderPlayerEvent.Post e) { if (DECALES.remove(e.getEntity().getId())) e.getPoseStack().popPose(); }

	// ------------------------------------------------------------ 1re personne : secousses, roulis et champ de vision
	/** Temps écoulé (s) du geste en cours du joueur local, ou -1. */
	public static float local(Geste g, float pt) {
		var mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return -1;
		EnCours e = EN_COURS.get(mc.player.getId());
		if (e == null || e.g != g) return -1;
		return (mc.player.tickCount - e.debut + pt) / 20f;
	}

	private static float impulsion(float t, float a, float duree) { return t < a || t > a + duree ? 0 : 1 - (t - a) / duree; }

	public static void camera(net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles e) {
		var mc = Minecraft.getInstance();
		if (mc.player == null || !mc.options.getCameraType().isFirstPerson() || fr.chatmort.airain.effets.scene.SceneClient.enFilm()) return;
		float pt = (float) e.getPartialTick(), k = mc.options.screenEffectScale().get().floatValue();
		if (k <= 0) return;
		float pitch = 0, yaw = 0, roll = 0, t;
		float bruit = (mc.player.tickCount + pt) * 2.7f;
		if ((t = Math.max(local(Geste.IAI, pt), local(Geste.IAI_ECHO, pt)) - .95f) >= 0) roll -= 7 * (t < .15f ? ease(SNAP, t / .15f) : Math.max(0, 1 - (t - .15f) / .5f));
		if ((t = local(Geste.ONDE_SCEPTRE, pt)) >= 0) pitch -= 1.6f * impulsion(fr.chatmort.airain.effets.scene.SceneClient.temps(mc.player, fr.chatmort.airain.effets.scene.Scene.ONDE_SCEPTRE, t), 1, .25f);
		if ((t = local(Geste.DOUBLE, pt)) >= 0) yaw += 1.2f * impulsion(t, .22f, .2f);
		if ((t = local(Geste.MARTEAU_LOURD, pt)) >= 0) { float f = impulsion(t, 0, .3f); pitch += (Mth.sin(bruit * 3.3f) * .9f + .8f) * f * f; }
		if ((t = local(Geste.MARTEAU_COUP, pt)) >= 0) pitch += .35f * impulsion(t, 0, .15f);
		if ((t = local(Geste.CORDEAU, pt)) >= 0) pitch -= .5f * impulsion(t, .2f, .2f);
		e.setPitch(e.getPitch() + pitch * k); e.setYaw(e.getYaw() + yaw * k); e.setRoll(e.getRoll() + roll * k);
	}

	public static void champ(net.neoforged.neoforge.client.event.ViewportEvent.ComputeFov e) {
		var mc = Minecraft.getInstance();
		if (mc.player == null || !e.usedConfiguredFov()) return;
		float pt = (float) e.getPartialTick(), k = mc.options.fovEffectScale().get().floatValue();
		float m = 0, t;
		if ((t = Math.max(local(Geste.IAI, pt), local(Geste.IAI_ECHO, pt)) - .85f) >= 0) m += .22f * (t < .1f ? t / .1f : Math.max(0, 1 - (t - .1f) / .5f));   // la ruée étire la vue
		if ((t = local(Geste.FRACAS, pt)) >= 0) m += .09f * impulsion(t, 1.14f, .4f);                              // l'impact la resserre
		if ((t = local(Geste.JUGEMENT, pt)) >= 0) m += .08f * impulsion(t, 1.16f, .5f);                             // la chute de l'épée ouvre la vue
		if ((t = local(Geste.ONDE, pt)) >= 0) m += t < 1 ? -.05f * Mth.clamp((t - .6f) / .4f, 0, 1) : .11f * impulsion(t, 1, .6f);
		if ((t = local(Geste.TOURBILLON, pt)) >= 0) m += .1f * impulsion(t, 1.6f, .5f);                             // la roue part
		if ((t = local(Geste.IAI_ECHO, pt)) >= 0) m += .1f * impulsion(t, 3.05f, .5f);                             // la lune passe
		if ((t = local(Geste.TOURBILLON_ECHO, pt)) >= 0) m += .11f * Math.max(impulsion(t, 1.7f, .5f), impulsion(t, 2.65f, .5f));   // chaque vague ouvre la vue
		if ((t = local(Geste.ECHO, pt)) >= 0) m += .05f * Mth.sin(Mth.clamp(t / .6f, 0, 1) * Mth.PI);      // l'onde d'Écho fait respirer la vue
		if ((t = local(Geste.MARTEAU_LOURD, pt)) >= 0) m -= .03f * impulsion(t, 0, .25f);
		if (m != 0) e.setFOV(e.getFOV() * (1 + m * k));
	}

	// ------------------------------------------------------------ 1re personne : l'arme suit le même geste
	/** Inclinaison du manche (radians, négatif = penché vers l'avant), puis place de la tête du sceptre à l'écran. */
	private static final float[] REPOS = {-.35f, .51f, .18f, -1.21f};
	private static void tete(int cote, float... q) { fr.chatmort.airain.effets.scene.SceneSceptreEcho.TETE.set(cote * q[1], q[2], q[3]); }
	private static float s(float a, float b, float t) { return fr.chatmort.airain.effets.scene.SceneJugement.S(a, b, t); }
	/** Les poses à la 1re personne de l'aperçu des sceptres ; null = aucun geste de sceptre. */
	private static float[] sceptre(LocalPlayer p, float pt) {
		float t, r, x = .62f, y, z = -.95f;
		if ((t = local(Geste.RAPPEL, pt)) >= 0) { t = fr.chatmort.airain.effets.scene.SceneClient.temps(p, fr.chatmort.airain.effets.scene.Scene.RAPPEL_SCEPTRE, t); r = -.1f - .35f * s(.5f, .9f, t) + .6f * s(4.95f, 5.15f, t) * (1 - s(6.2f, 7.2f, t)); y = -.7f + .2f * s(.5f, .9f, t) - .1f * s(4.9f, 5.1f, t); }
		else if ((t = local(Geste.CHARGE, pt)) >= 0) { r = -.4f * s(.3f, .7f, t) * (1 - s(2.35f, 2.5f, t)) - 1.05f * s(2.35f, 2.5f, t) * (1 - s(5, 5.8f, t)); y = -.68f + .12f * s(.3f, .7f, t); z -= .12f * s(2.35f, 2.5f, t); }
		else if ((t = local(Geste.ONDE_SCEPTRE, pt)) >= 0) { t = fr.chatmort.airain.effets.scene.SceneClient.temps(p, fr.chatmort.airain.effets.scene.Scene.ONDE_SCEPTRE, t); float c = t < 1 ? s(.35f, .95f, t) : 0, f = t < 1 ? 0 : (float) Math.exp(-(t - 1) * 4); r = -.55f - .12f * c + .2f * f; x = .5f; y = -.62f + .05f * c; z = -.85f + .1f * c - .18f * f; }
		else if ((t = local(Geste.SORT, pt)) >= 0) { r = -.25f + .12f * s(0, .07f, t) * (1 - s(.8f, 1.3f, t)); y = -.68f; z = -.98f; }
		else return null;
		return new float[] {r, .83f * x, .83f * (y + .93f * Mth.cos(r)), z + .93f * Mth.sin(r)};           // le champ de la main est de 70, celui de l'aperçu de 80
	}
	public static final IClientItemExtensions MAIN = new IClientItemExtensions() {
		@Override
		public boolean applyForgeHandTransform(PoseStack ps, LocalPlayer p, HumanoidArm bras, ItemStack pile, float pt, float equipe, float coup) {
			if (bras != p.getMainArm() || pile != p.getMainHandItem()) return false;
			float[] v = pose(p, pt);
			boolean sceptre = pile.getItem() instanceof fr.chatmort.airain.armure.SceptreItem; int cote = bras == HumanoidArm.RIGHT ? 1 : -1;
			if (sceptre) { var o = Minecraft.getInstance().options; fr.chatmort.airain.effets.scene.SceneSceptreEcho.CHAMP = (float) (Math.tan(Math.toRadians(o.fov().get() / 2.0)) / Math.tan(Math.toRadians(35))); tete(cote, REPOS); }
			if (v == null) return false;
			float[] q = sceptre ? sceptre(p, pt) : null;
			if (q != null) {                                                // les sceptres : la tête reste bien en vue, comme dans l'aperçu
				float w = ease(IO, Mth.clamp(v[W], 0, 1)), a = (q[0] + .35f) * w, x = Mth.lerp(w, REPOS[1], q[1]), y = Mth.lerp(w, REPOS[2], q[2]), z = Mth.lerp(w, REPOS[3], q[3]), r = -.35f + a;
				tete(cote, r, x, y, z); float cx = x, cy = y - .96f * Mth.cos(r), cz = z - .96f * Mth.sin(r), c = Mth.cos(a), s = Mth.sin(a);      // le milieu du manche
				ps.translate(cote * (cx + .05f), cy - (-.2f * c + .16f * s) + equipe * -.6f, cz - (-.2f * s - .16f * c)); ps.mulPose(Axis.XP.rotation(a)); return true;
			}
			// Jugement : à la 1re personne la lame reste visible, dressée à droite, pendant que l'épée descend du ciel
			float j = local(Geste.JUGEMENT, pt);
			if (j >= 0 && j < 1.16f) { float h = ease(IO, Mth.clamp(j / .4f, 0, 1)) * (1 - ease(IO, Mth.clamp((j - .98f) / .18f, 0, 1))); v[RP] = Mth.lerp(h, v[RP], 50); v[IT] = Mth.lerp(h, v[IT], 14); }
			// Iai : après la ruée, la lame reste tendue devant soi, puis on la rengaine
			float d1 = Math.max(local(Geste.IAI, pt), local(Geste.IAI_ECHO, pt));
			if (d1 >= .95f && d1 < 2) { float h = ease(IO, Mth.clamp((d1 - .95f) / .08f, 0, 1)) * (1 - ease(IO, Mth.clamp((d1 - 1.45f) / .4f, 0, 1))); v[RP] = Mth.lerp(h, v[RP], 48); v[RY] = Mth.lerp(h, v[RY], 6); v[IT] = Mth.lerp(h, v[IT], -20); }
			int i = bras == HumanoidArm.RIGHT ? 1 : -1;
			if (i < 0) miroir(v);                                         // gaucher : on relit la pose côté droit, « i » la retourne à l'écran
			float w = ease(IO, Mth.clamp(v[W], 0, 1));
			for (int k = 0; k < N; k++) if (k != W && k != SH) v[k] = Mth.lerp(w, R1[k], v[k]);   // fondu depuis la tenue du jeu
			// 1.99.10 : le coup normal du jeu, dosé par ce que la pose lui laisse : on enchaîne sans saut en entrant et en sortant du geste
			float d = coup > 0 ? 1 - w : 0, rc = Mth.sqrt(coup);
			if (d > 0) ps.translate(i * -0.4f * Mth.sin(rc * Mth.PI) * d, 0.2f * Mth.sin(rc * Mth.TWO_PI) * d, -0.2f * Mth.sin(coup * Mth.PI) * d);
			ps.translate(i * 0.56f, -0.52f + equipe * -0.6f, -0.72f);     // place de la main dans le jeu
			if (d > 0) {
				float f1 = Mth.sin(rc * Mth.PI) * d;
				ps.mulPose(Axis.YP.rotationDegrees(i * (45 - 20 * Mth.sin(coup * coup * Mth.PI) * d)));
				ps.mulPose(Axis.ZP.rotationDegrees(i * f1 * -20));
				ps.mulPose(Axis.XP.rotationDegrees(f1 * -80));
				ps.mulPose(Axis.YP.rotationDegrees(i * -45));
			}
			if (v[SH] != 0) ps.translate(Mth.sin(v[SH] * 3.1f) * 0.012f, Mth.cos(v[SH] * 2.3f) * 0.012f, 0);
			ps.translate(0, 0, -v[LEAN] * 0.004f);                       // on se fend vers l'avant
			// le bras tourne autour de l'épaule (derrière et au-dessus de la main)
			ps.translate(i * 0.05f, 0.15f, 0.55f);
			ps.mulPose(Axis.YP.rotationDegrees(i * v[RY] * 0.8f));
			ps.mulPose(Axis.XP.rotationDegrees((v[RP] - 18) * 0.8f));
			ps.translate(-i * 0.05f, -0.15f, -0.55f);
			// l'arme dans la main
			if (v[IT] != 40) ps.mulPose(Axis.XP.rotationDegrees(v[IT] - 40));
			if (v[IR] != 0) ps.mulPose(Axis.YP.rotationDegrees(i * v[IR]));
			return true;
		}
	};
}

package fr.chatmort.airain.gardien;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.IronGolemModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Golem de laiton au vert-de-gris ; en panne, il est assis, tête basse, couvert de mousse. */
public class GardienRenderer extends MobRenderer<GardienEntity, GardienRenderer.Modele> {
	private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("airain", "textures/entity/guardian.png");
	private static final ResourceLocation CAPITAINE = ResourceLocation.fromNamespaceAndPath("airain", "textures/entity/guardian_captain.png");
	private static final ResourceLocation ECHO = ResourceLocation.fromNamespaceAndPath("airain", "textures/entity/guardian_echo.png");
	private static final ResourceLocation MOUSSE = ResourceLocation.fromNamespaceAndPath("airain", "textures/entity/guardian_moss.png");

	public GardienRenderer(EntityRendererProvider.Context ctx) {
		super(ctx, new Modele(ctx.bakeLayer(ModelLayers.IRON_GOLEM)), 0.7f);
		addLayer(new Peaux(this));
		addLayer(new Fissures(this));
		addLayer(new Mousse(this));
		addLayer(new ModulesCouche(this, ctx));
		addLayer(new EliteCouche(this, ctx));
		addLayer(new Lueur(this));
	}

	/** 2.0 : la scène que joue le gardien en train d'être dessiné (réveil, tir, promotion), ou null. Lue par le modèle et ses couches. */
	static fr.chatmort.airain.effets.scene.SceneGardien.Jeu jeu;

	@Override
	public void render(GardienEntity e, float lacet, float pt, PoseStack pose, MultiBufferSource tampon, int lumiere) {
		jeu = fr.chatmort.airain.effets.scene.SceneClient.gardien(e, pt);
		if (jeu != null && jeu.role() < 0) { jeu = null; return; }       // rappelé par le sceptre : il est en route
		float a = e.yBodyRotO, b = e.yBodyRot, c = e.yHeadRotO, d = e.yHeadRot;
		if (jeu != null && jeu.tourne() > 0) {                            // la scène tient son corps face à la cible ou à celui qui le promeut
			float k = jeu.tourne(), ici = Mth.rotLerp(pt, a, b), corps = Mth.rotLerp(k, ici, jeu.cap()), tete = Mth.wrapDegrees(Mth.rotLerp(pt, c, d) - ici) * (1 - k);
			e.yBodyRotO = e.yBodyRot = corps; e.yHeadRotO = e.yHeadRot = corps + tete;
		}
		try { super.render(e, lacet, pt, pose, tampon, lumiere); }
		finally { e.yBodyRotO = a; e.yBodyRot = b; e.yHeadRotO = c; e.yHeadRot = d; jeu = null; }
	}

	/** Le sceptre : il monte sur son piston, il court sur ses rails. */
	@Override
	public net.minecraft.world.phys.Vec3 getRenderOffset(GardienEntity e, float pt) { return super.getRenderOffset(e, pt).add(fr.chatmort.airain.effets.scene.SceneClient.decale(e, pt)); }

	/** Pendant que la nouvelle peau gagne le corps, le modèle est dessiné pixel par pixel (couche Peaux). */
	@Override
	protected net.minecraft.client.renderer.RenderType getRenderType(GardienEntity e, boolean visible, boolean fantome, boolean contour) { return jeu != null && jeu.peau() == 1 && visible ? null : super.getRenderType(e, visible, fantome, contour); }

	static int couleur(float r, float g, float b) { return net.minecraft.util.FastColor.ARGB32.colorFromFloat(1, Math.min(1, r), Math.min(1, g), Math.min(1, b)); }

	@Override
	public ResourceLocation getTextureLocation(GardienEntity e) { return jeu != null && jeu.peau() == 0 ? TEXTURE : e.capitaine() ? CAPITAINE : e.echo() ? ECHO : TEXTURE; }

	@Override
	protected void setupRotations(GardienEntity e, PoseStack pose, float bob, float yRot, float pt, float echelle) {
		super.setupRotations(e, pose, bob, yRot, pt, echelle);
		if (jeu != null && jeu.role() == 0) {
			var p = jeu.pose();
			if (p.echelle != 1 || jeu.genre() == fr.chatmort.airain.effets.scene.Scene.CAPITAINE) { float k = p.echelle / echelle; pose.scale(k, k, k); }
			pose.translate(0, 0, p.glisse); pose.mulPose(Axis.XP.rotation(-p.rx)); pose.mulPose(Axis.ZP.rotation(p.rz)); pose.translate(0, p.y - .8f * p.a, 0);
		}
		float a = Math.max(0, e.eveil(pt)), assis = 1 - lisse(a);
		if (assis > 0) {
			pose.translate(0f, -0.8f * assis, 0f);
			if (a > 0 && a < 1)                                          // il se relève (ou s'effondre) en grinçant
				pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin((e.tickCount + pt) * 2.1f) * 3.5f * a * (1 - a) * 4));
			if (a == 0) return;
		}
		if (e.walkAnimation.speed() >= 0.01f && !(jeu != null && jeu.genre() == fr.chatmort.airain.effets.scene.Scene.CHARGE)) {
			float f = 13f, g = e.walkAnimation.position(pt) + 6f;
			float h = (Math.abs(g % f - f * 0.5f) - f * 0.25f) / (f * 0.25f);
			pose.mulPose(Axis.ZP.rotationDegrees(6.5f * h));
		}
	}

	/** Courbe douce (début et fin lents). */
	static float lisse(float t) { return t * t * (3 - 2 * t); }

	public static class Modele extends IronGolemModel<GardienEntity> {
		private final ModelPart tete, corps, brasD, brasG, jambeD, jambeG;

		public Modele(ModelPart racine) {
			super(racine);
			tete = racine.getChild("head");
			corps = racine.getChild("body");
			brasD = racine.getChild("right_arm");
			brasG = racine.getChild("left_arm");
			jambeD = racine.getChild("right_leg");
			jambeG = racine.getChild("left_leg");
		}

		public ModelPart tete() { return tete; }
		public ModelPart corps() { return corps; }
		public ModelPart brasD() { return brasD; }
		public ModelPart brasG() { return brasG; }

		/** Poids de la pose assise (0 debout, 1 en panne), calculé dans prepareMobModel avec la fraction de tick. */
		private float assis;

		@Override
		public void setupAnim(GardienEntity e, float pas, float ampleur, float age, float lacet, float tangage) {
			// le modèle est partagé par tous les gardiens : on repart de zéro pour ce que le golem vanilla ne remet pas
			brasD.yRot = brasG.yRot = brasD.zRot = brasG.zRot = 0; tete.y = -7f;
			if (assis >= 1) brasD.xRot = brasG.xRot = 0;
			super.setupAnim(e, pas, ampleur, age, lacet, tangage);
			if (assis < 1) {
				// 2.0 : souffle de la chaudière au repos, la tête et les bras respirent doucement
				float repos = (1 - Math.min(1, ampleur * 2)) * (1 - assis), s = Mth.sin(age * 0.07f);
				tete.xRot += s * 0.035f * repos;
				tete.y = -7f + s * 0.25f * repos;
				brasD.zRot += (0.03f + s * 0.025f) * repos;
				brasG.zRot -= (0.03f + s * 0.025f) * repos;
			}
			if (jeu != null) {                                             // 2.0 : la pose de la scène ; pendant la décharge il peut se remettre à marcher
				var p = jeu.pose(); float k = p.tient;
				if (jeu.genre() == fr.chatmort.airain.effets.scene.Scene.TESLA) k *= 1 - fr.chatmort.airain.effets.scene.SceneJugement.S(1.9f, 2.3f, jeu.t()) * Math.min(1, ampleur * 2.5f);
				ModelPart[] m = {tete, brasD, brasG, jambeD, jambeG}; int n = jeu.role() == 0 ? 5 : 2;
				for (int i = 0; i < n; i++) { m[i].xRot += (fr.chatmort.airain.effets.scene.SceneGardien.angle(p, i, 0) - m[i].xRot) * k; m[i].yRot += (fr.chatmort.airain.effets.scene.SceneGardien.angle(p, i, 1) - m[i].yRot) * k; m[i].zRot += (fr.chatmort.airain.effets.scene.SceneGardien.angle(p, i, 2) - m[i].zRot) * k; }
				if (jeu.role() == 0) tete.y += (-7f - tete.y) * k;
				if (jeu.genre() == fr.chatmort.airain.effets.scene.Scene.CHARGE) { var q = new fr.chatmort.airain.effets.scene.SceneGardien.Pose(); float[][] f = {q.te, q.bd, q.bg, q.jd, q.jg}; for (int i = 0; i < 5; i++) { f[i][0] = m[i].xRot; f[i][1] = m[i].yRot; f[i][2] = m[i].zRot; } q.rx = p.rx; q.y = p.y; fr.chatmort.airain.effets.scene.SceneClient.retenir(e, q); }
				return;
			}
			if (assis <= 0) return;
			vers(tete, 0.75f, 0.25f, 0);
			vers(brasD, -0.35f, 0, 0.12f);
			vers(brasG, -0.2f, 0, -0.18f);
			vers(jambeD, -1.45f, 0.2f, 0);
			vers(jambeG, -1.45f, -0.2f, 0);
		}

		private void vers(ModelPart m, float x, float y, float z) {
			m.xRot += (x - m.xRot) * assis; m.yRot += (y - m.yRot) * assis; m.zRot += (z - m.zRot) * assis;
		}

		@Override
		public void prepareMobModel(GardienEntity e, float pas, float ampleur, float pt) {
			assis = 1 - lisse(Math.max(0, e.eveil(pt)));
			if (assis >= 1) return;     // en panne : pas d'animation d'attaque ni de fleur
			super.prepareMobModel(e, pas, ampleur, pt);
		}
	}

	/** Les fissures du golem vanilla, selon ses points de vie. */
	static class Fissures extends RenderLayer<GardienEntity, Modele> {
		Fissures(RenderLayerParent<GardienEntity, Modele> parent) { super(parent); }

		@Override
		public void render(PoseStack pose, MultiBufferSource tampon, int lumiere, GardienEntity e, float pas, float ampleur, float pt, float age, float lacet, float tangage) {
			if (e.isInvisible()) return;
			String n = e.getCrackiness().name().toLowerCase(java.util.Locale.ROOT);
			if (n.equals("none")) return;
			renderColoredCutoutModel(getParentModel(), ResourceLocation.withDefaultNamespace("textures/entity/iron_golem/iron_golem_crackiness_" + n + ".png"),
				pose, tampon, lumiere, e, -1);
		}
	}

	static class Mousse extends RenderLayer<GardienEntity, Modele> {
		Mousse(RenderLayerParent<GardienEntity, Modele> parent) { super(parent); }

		@Override
		public void render(PoseStack pose, MultiBufferSource tampon, int lumiere, GardienEntity e, float pas, float ampleur, float pt, float age, float lacet, float tangage) {
			if (e.isInvisible()) return;
			float reste = jeu == null ? 0 : jeu.mousse();                    // au réveil, elle s'arrache peu à peu
			if (reste > .02f && reste < 1) { getParentModel().renderToBuffer(pose, tampon.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucent(MOUSSE)), lumiere, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, (int) (reste * 255) << 24 | 0xFFFFFF); return; }
			if (reste == 0 && (jeu != null && jeu.role() == 0 || !e.enPanne())) return;
			renderColoredCutoutModel(getParentModel(), MOUSSE, pose, tampon, lumiere, e, -1);
		}
	}

	/** 2.0 : la nouvelle peau gagne le corps pixel par pixel, du haut vers le bas (capitaine) ou depuis le cœur (Écho). */
	static class Peaux extends RenderLayer<GardienEntity, Modele> {
		Peaux(RenderLayerParent<GardienEntity, Modele> parent) { super(parent); }

		@Override
		public void render(PoseStack pose, MultiBufferSource tampon, int lumiere, GardienEntity e, float pas, float ampleur, float pt, float age, float lacet, float tangage) {
			if (e.isInvisible() || jeu == null || jeu.peau() != 1) return;
			peindre(getParentModel(), pose, tampon, e, net.minecraft.client.renderer.RenderType::entityCutoutNoCull, lumiere, -1);
		}
		/** Les deux peaux, chaque pixel avec la sienne. La lueur repasse par les mêmes facettes : dessinée sur le modèle entier, elle se battrait avec elles en profondeur. */
		static void peindre(Modele m, PoseStack pose, MultiBufferSource tampon, GardienEntity e, java.util.function.Function<ResourceLocation, net.minecraft.client.renderer.RenderType> type, int lumiere, int teinte) {
			var l = fr.chatmort.airain.effets.scene.SceneGardien.texels(); ModelPart[] pieces = {m.tete, m.brasD, m.brasG, m.jambeD, m.jambeG, m.corps};
			boolean[] neuf = new boolean[l.length]; float[] d = new float[1]; for (int i = 0; i < l.length; i++) neuf[i] = jeu.nouvelle(l[i], d);
			for (int k = 0; k < 2; k++) { var v = tampon.getBuffer(type.apply(k == 0 ? TEXTURE : e.capitaine() ? CAPITAINE : ECHO)); int ici = -1;
				for (int i = 0; i < l.length; i++) { var x = l[i]; if (neuf[i] != (k == 1)) continue;
					if (x.piece() != ici) { if (ici >= 0) pose.popPose(); ici = x.piece(); pose.pushPose(); pieces[ici].translateAndRotate(pose); }
					for (int n = 0; n < 4; n++) { int c = x.ny() > 0 ? n : 3 - n;             // sens des faces : la couche lumineuse masque celles vues de dos
						v.addVertex(pose.last(), x.p()[c * 3] / 16, x.p()[c * 3 + 1] / 16, x.p()[c * 3 + 2] / 16).setColor(teinte).setUv(x.u() + (c == 1 || c == 2 ? x.du() : 0), x.v() + (c > 1 ? x.dv() : 0)).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(lumiere).setNormal(pose.last(), x.nx(), x.ny(), x.nz()); } }
				if (ici >= 0) pose.popPose(); }
		}
	}

	/** 2.0 : le métal rougeoie, bleuit ou se dore pendant les scènes. */
	static class Lueur extends RenderLayer<GardienEntity, Modele> {
		Lueur(RenderLayerParent<GardienEntity, Modele> parent) { super(parent); }

		@Override
		public void render(PoseStack pose, MultiBufferSource tampon, int lumiere, GardienEntity e, float pas, float ampleur, float pt, float age, float lacet, float tangage) {
			if (e.isInvisible() || jeu == null) return;
			float[] l = jeu.pose().emi; if (l[0] + l[1] + l[2] < .03f) return;
			if (jeu.peau() == 1) { Peaux.peindre(getParentModel(), pose, tampon, e, net.minecraft.client.renderer.RenderType::eyes, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, couleur(l[0] * 1.8f, l[1] * 1.8f, l[2] * 1.8f)); return; }
			getParentModel().renderToBuffer(pose, tampon.getBuffer(net.minecraft.client.renderer.RenderType.eyes(getTextureLocation(e))), net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, couleur(l[0] * 1.8f, l[1] * 1.8f, l[2] * 1.8f));
		}
	}
}

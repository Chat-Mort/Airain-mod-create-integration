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
		addLayer(new Fissures(this));
		addLayer(new Mousse(this));
		addLayer(new ModulesCouche(this, ctx));
		addLayer(new EliteCouche(this, ctx));
	}

	@Override
	public ResourceLocation getTextureLocation(GardienEntity e) { return e.capitaine() ? CAPITAINE : e.echo() ? ECHO : TEXTURE; }

	@Override
	protected void setupRotations(GardienEntity e, PoseStack pose, float bob, float yRot, float pt, float echelle) {
		super.setupRotations(e, pose, bob, yRot, pt, echelle);
		float a = Math.max(0, e.eveil(pt)), assis = 1 - lisse(a);
		if (assis > 0) {
			pose.translate(0f, -0.8f * assis, 0f);
			if (a > 0 && a < 1)                                          // il se relève (ou s'effondre) en grinçant
				pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin((e.tickCount + pt) * 2.1f) * 3.5f * a * (1 - a) * 4));
			if (a == 0) return;
		}
		if (e.walkAnimation.speed() >= 0.01f) {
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
			if (e.isInvisible() || !e.enPanne()) return;
			renderColoredCutoutModel(getParentModel(), MOUSSE, pose, tampon, lumiere, e, -1);
		}
	}
}

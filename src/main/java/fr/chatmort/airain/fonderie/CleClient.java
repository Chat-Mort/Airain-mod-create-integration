package fr.chatmort.airain.fonderie;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * 2.0 (lot 45) : la clé à molette d'airain rendue en deux pièces. Son engrenage tourne quand le joueur vise un bloc,
 * comme celui de la clé de Create, et ralentit jusqu'à l'arrêt sinon. Le modèle est celui de Liam, coupé en deux
 * par outils/lot45/cle_engrenage.py (airain_wrench_base + airain_wrench_cog).
 */
public final class CleClient {
	private CleClient() {}

	static final ModelResourceLocation BASE = ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("airain", "item/airain_wrench_base"));
	static final ModelResourceLocation ROUAGE = ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("airain", "item/airain_wrench_cog"));

	public static void modeles(ModelEvent.RegisterAdditional e) { e.register(BASE); e.register(ROUAGE); }

	private static float angle, vitesse;
	private static long dernier;

	/** Avance l'engrenage une fois par image (et non une fois par objet dessiné). */
	private static float angle() {
		long t = System.nanoTime();
		if (t - dernier > 2_000_000L) {
			float dt = Math.min(0.1f, (t - dernier) / 1e9f);
			dernier = t;
			var mc = Minecraft.getInstance();
			HitResult h = mc.hitResult;
			boolean vise = mc.player != null && CleAirain.est(mc.player.getMainHandItem()) && h instanceof BlockHitResult b && h.getType() == HitResult.Type.BLOCK
				&& mc.level != null && !mc.level.getBlockState(b.getBlockPos()).isAir();
			float cible = vise ? 360f : 0f;                                   // degrés par seconde
			vitesse += (cible - vitesse) * Math.min(1f, dt * 4f);
			angle = (angle + vitesse * dt) % 360f;
		}
		return angle;
	}

	private static BlockEntityWithoutLevelRenderer rendu;

	static final IClientItemExtensions EXTENSION = new IClientItemExtensions() {
		@Override
		public BlockEntityWithoutLevelRenderer getCustomRenderer() {
			if (rendu == null) {
				var mc = Minecraft.getInstance();
				rendu = new BlockEntityWithoutLevelRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels()) {
					@Override
					public void renderByItem(ItemStack s, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buf, int lumiere, int overlay) {
						var mm = Minecraft.getInstance().getModelManager();
						var ir = Minecraft.getInstance().getItemRenderer();
						var vc = buf.getBuffer(Sheets.cutoutBlockSheet());
						BakedModel base = mm.getModel(BASE), rouage = mm.getModel(ROUAGE);
						ir.renderModelLists(base, s, lumiere, overlay, ps, vc);
						ps.pushPose();
						ps.translate(9 / 16f, 7.5f / 16f, 8 / 16f);                   // axe de l'engrenage (vertical, au centre du rouage)
						ps.mulPose(Axis.YP.rotationDegrees(angle()));
						ps.translate(-9 / 16f, -7.5f / 16f, -8 / 16f);
						ir.renderModelLists(rouage, s, lumiere, overlay, ps, vc);
						ps.popPose();
					}
				};
			}
			return rendu;
		}
	};

	public static void extensions(RegisterClientExtensionsEvent e) { e.registerItem(EXTENSION, CleAirain.CLE.get()); }
}

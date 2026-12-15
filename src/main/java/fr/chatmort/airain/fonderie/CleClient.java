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

	/** Par joueur : angle, vitesse (degrés par seconde) et dernière mise à jour, pour que chacun voie la clé des autres tourner. */
	private static final java.util.Map<java.util.UUID, double[]> ETATS = new java.util.HashMap<>();

	/** Le joueur qui tient cette pile en main (le rendu reçoit la pile même de l'entité), ou null (au sol, dans un cadre…). */
	private static net.minecraft.world.entity.player.Player porteur(ItemStack s) {
		var mc = Minecraft.getInstance();
		if (mc.level == null) return null;
		for (var p : mc.level.players()) if (p.getMainHandItem() == s || p.getOffhandItem() == s) return p;
		return null;
	}

	/** Ce joueur vise-t-il un bloc ? Le joueur local par son viseur ; les autres par la direction de leur regard (synchronisée). */
	private static boolean vise(net.minecraft.world.entity.player.Player p) {
		var mc = Minecraft.getInstance();
		HitResult h = p == mc.player ? mc.hitResult : p.pick(p.blockInteractionRange(), 1f, false);
		return h instanceof BlockHitResult b && h.getType() == HitResult.Type.BLOCK && !p.level().getBlockState(b.getBlockPos()).isAir();
	}

	/** Avance l'engrenage du porteur une fois par image (et non une fois par objet dessiné). */
	private static float angle(ItemStack s) {
		var p = porteur(s);
		if (p == null) return 0f;
		if (ETATS.size() > 64) ETATS.keySet().removeIf(u -> Minecraft.getInstance().level.getPlayerByUUID(u) == null);
		double[] e = ETATS.computeIfAbsent(p.getUUID(), u -> new double[] {0, 0, System.nanoTime()});
		long t = System.nanoTime();
		if (t - (long) e[2] > 2_000_000L) {
			double dt = Math.min(0.1, (t - (long) e[2]) / 1e9);
			e[2] = t;
			double cible = vise(p) ? 360 : 0;
			e[1] += (cible - e[1]) * Math.min(1, dt * 4);
			e[0] = (e[0] + e[1] * dt) % 360;
		}
		return (float) e[0];
	}

	private static BlockEntityWithoutLevelRenderer rendu;

	static final IClientItemExtensions EXTENSION = new IClientItemExtensions() {
		@Override
		public boolean applyForgeHandTransform(PoseStack ps, net.minecraft.client.player.LocalPlayer p, net.minecraft.world.entity.HumanoidArm bras, ItemStack s, float pt, float equipe, float coup) {
			float t = fr.chatmort.airain.effets.GestesClient.local(fr.chatmort.airain.effets.Geste.CLE, pt);
			if (t < 0 || t > .4f) return false;
			float a = t < .07f ? -35 * t / .07f : t < .18f ? -35 + 60 * (t - .07f) / .11f : 25 * (1 - (t - .18f) / .22f);   // 2.0 : coup de poignet
			ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-a));
			return false;
		}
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
						ps.mulPose(Axis.YP.rotationDegrees(angle(s)));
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

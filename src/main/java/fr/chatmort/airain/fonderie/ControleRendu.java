package fr.chatmort.airain.fonderie;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fr.chatmort.airain.AirainPartials;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;

/** 1.74 : rendus de la salle de contrôle (manettes et voyants du pupitre, aiguille du récepteur, outils et silhouettes du panneau). */
public final class ControleRendu {
	private ControleRendu() {}

	/** Repère du modèle (avant au nord) : rotation de l'état autour du centre du bloc. */
	static void tourner(PoseStack ms, BlockState s) {
		Direction f = s.getValue(BlockStateProperties.HORIZONTAL_FACING);
		float y0 = switch (f) { case EAST -> 90; case SOUTH -> 180; case WEST -> 270; default -> 0; };
		ms.translate(0.5, 0, 0.5); ms.mulPose(Axis.YP.rotationDegrees(-y0)); ms.translate(-0.5, 0, -0.5);
	}

	// ------------------------------------------------------------------ 1.89 : repère d'appairage
	/** Couleur de chaque curseur (rouge, jaune, bleu, vert, violet, turquoise). */
	public static final int[] COULEURS = {0xD63C32, 0xE6AA28, 0x3C8CDC, 0x50AA5A, 0x9B59B6, 0x2EC4C4};
	/** Points d'un dé pour 1 à 6 (positions sur une grille 3 × 3, de 0 à 8). */
	private static final int[][] DE = {{4}, {0, 8}, {0, 4, 8}, {0, 2, 6, 8}, {0, 2, 4, 6, 8}, {0, 2, 3, 5, 6, 8}};

	/** Pastille émaillée de la couleur du curseur i, avec i + 1 points comme un dé. Repère local : carré de 4 px en (x, y),
	 *  posé sur le plan z = 0 et tourné vers -z (épaisseur vers +z). */
	public static void pastille(PoseStack ms, MultiBufferSource buf, int i, int lum) {
		if (i < 0 || i >= COULEURS.length) return;
		VertexConsumer vc = buf.getBuffer(RenderType.cutout());
		var sp = Minecraft.getInstance().getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS)
			.apply(ResourceLocation.fromNamespaceAndPath("airain", "block/polished_white_marble"));
		ms.pushPose();
		ms.scale(1 / 16f, 1 / 16f, 1 / 16f);
		fr.chatmort.airain.stockage.CasierRendu.boite(ms, vc, sp, 0, 0, 0, 4, 4, 0.5f, COULEURS[i], lum);
		for (int k : DE[i]) {
			float x = 0.6f + (k % 3) * 1.1f, y = 0.6f + (k / 3) * 1.1f;
			fr.chatmort.airain.stockage.CasierRendu.boite(ms, vc, sp, x, y, -0.25f, x + 0.7f, y + 0.7f, 0, 0xFFFFFF, lum);
		}
		ms.popPose();
	}

	// ------------------------------------------------------------------ pupitre
	public static class Pupitre implements BlockEntityRenderer<Controle.PupitreBE> {
		public Pupitre(BlockEntityRendererProvider.Context c) {}
		@Override
		public void render(Controle.PupitreBE be, float pt, PoseStack ms, MultiBufferSource buf, int lum, int ov) {
			BlockState s = be.getBlockState();
			VertexConsumer vc = buf.getBuffer(RenderType.cutout());
			for (int i = 0; i < Controle.CURSEURS; i++) {
				int v = be.valeurs[i];
				ms.pushPose();
				tourner(ms, s);
				ms.translate(i * 8 / 16f, 0, 0);
				// pente du plan incliné : 22,5° autour de l'axe x, en y 10, z 0,5 (pixels)
				ms.translate(0, 10 / 16f, 0.5 / 16f); ms.mulPose(Axis.XP.rotationDegrees(-22.5f)); ms.translate(0, -10 / 16f, -0.5 / 16f);
				if (v > 0) CachedBuffers.partial(AirainPartials.VOYANT_PUPITRE, s).light(0xF000F0).renderInto(ms, vc);
				ms.translate(0, 0, -fr.chatmort.airain.effets.Ressort.glisse(be, i, v) * 8 / 15f / 16f);   // 2.0 : la manette glisse
				int col = COULEURS[i];   // 1.89 : chaque manette a la couleur de son curseur
				CachedBuffers.partial(AirainPartials.MANETTE_PUPITRE, s).light(lum).color(col >> 16 & 255, col >> 8 & 255, col & 255, 255).renderInto(ms, vc);
				ms.popPose();
			}
		}
		@Override public boolean shouldRenderOffScreen(Controle.PupitreBE be) { return true; }
	}

	/** Molette sur une glissière visée : un cran par tour (côté client). */
	public static void molette(InputEvent.MouseScrollingEvent e) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.screen != null || mc.level == null || !(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult h)) return;
		BlockState s = mc.level.getBlockState(h.getBlockPos());
		if (!s.is(Controle.PUPITRE.get())) return;
		int[] v = Controle.Pupitre.vise(s, h.getBlockPos(), h.getLocation());
		if (v == null || e.getScrollDeltaY() == 0) return;
		PacketDistributor.sendToServer(new Controle.Molette(h.getBlockPos(), v[0], (int) Math.signum(e.getScrollDeltaY())));
		e.setCanceled(true);
	}

	// ------------------------------------------------------------------ récepteur : aiguille selon la puissance
	public static class Recepteur implements BlockEntityRenderer<Controle.RecepteurBE> {
		public Recepteur(BlockEntityRendererProvider.Context c) {}
		@Override
		public void render(Controle.RecepteurBE be, float pt, PoseStack ms, MultiBufferSource buf, int lum, int ov) {
			BlockState s = be.getBlockState();
			float a = fr.chatmort.airain.effets.Ressort.aiguille(be, 0, s.getValue(Controle.PUISSANCE)) * 18 - 135;   // 0 à gauche, 15 à droite (vu de face) ; 2.0 : amortie
			ms.pushPose();
			tourner(ms, s);
			if (Controle.Recepteur.mural(s)) {
				// plaque murale : cadran debout, centre (8 ; 10)
				ms.translate(8 / 16f, 10 / 16f, 12.65f / 16); ms.mulPose(Axis.ZP.rotationDegrees(a)); ms.translate(-8 / 16f, -10 / 16f, -12.65f / 16);
				CachedBuffers.partial(AirainPartials.AIGUILLE_RECEPTEUR_MUR, s).light(lum).renderInto(ms, buf.getBuffer(RenderType.cutout()));
			} else {
				// dalle : cadran couché, centre (6,5 ; 5,5), l'aiguille tourne autour de la verticale
				ms.translate(6.5f / 16, 0, 5.5f / 16); ms.mulPose(Axis.YP.rotationDegrees(a)); ms.translate(-6.5f / 16, 0, -5.5f / 16);
				CachedBuffers.partial(AirainPartials.AIGUILLE_RECEPTEUR, s).light(lum).renderInto(ms, buf.getBuffer(RenderType.cutout()));
			}
			ms.popPose();
			// 1.89 : pastille du curseur lié, en haut à droite de la plaque (murale) ou dans un coin du dessus (dalle)
			int c = be.curseurLie();
			if (c >= 0) {
				ms.pushPose();
				tourner(ms, s);
				if (Controle.Recepteur.mural(s)) ms.translate(9.5f / 16, 14.5f / 16, 13.1f / 16);   // étiquette dressée sur le cadre, à droite du bouton
				else { ms.translate(11.5f / 16, 5 / 16f, 11.5f / 16); ms.mulPose(Axis.XP.rotationDegrees(90)); ms.translate(0, 0, -0.5f / 16); }
				pastille(ms, buf, c, lum);
				ms.popPose();
			}
		}
	}

	// ------------------------------------------------------------------ panneau à outils : objets accrochés, silhouettes peintes
	private static final Map<Item, ResourceLocation> SILHOUETTES = new HashMap<>();
	/** Silhouette crème de l'objet, tirée de sa texture (pixels opaques). */
	static ResourceLocation silhouette(Item it) {
		return SILHOUETTES.computeIfAbsent(it, k -> {
			var sp = Minecraft.getInstance().getItemRenderer().getModel(new ItemStack(k), null, null, 0).getParticleIcon();
			var c = sp.contents(); int w = c.width(), h = c.height();
			NativeImage im = new NativeImage(w, h, true);
			for (int y = 0; y < h; y++)
				for (int x = 0; x < w; x++) im.setPixelRGBA(x, y, c.isTransparent(0, x, y) ? 0 : 0xFFCFE6EF);   // ABGR : crème (EFE6CF)
			ResourceLocation rl = ResourceLocation.fromNamespaceAndPath("airain", "silhouette/" + BuiltInRegistries.ITEM.getKey(k).toString().replace(':', '_'));
			Minecraft.getInstance().getTextureManager().register(rl, new DynamicTexture(im));
			return rl;
		});
	}
	public static class Panneau implements BlockEntityRenderer<Controle.PanneauBE> {
		public Panneau(BlockEntityRendererProvider.Context c) {}
		@Override
		public void render(Controle.PanneauBE be, float pt, PoseStack ms, MultiBufferSource buf, int lum, int ov) {
			for (int i = 0; i < 3; i++) {
				double x = (i + 0.5) / 3.0;
				ms.pushPose();
				tourner(ms, be.getBlockState());
				// la silhouette peinte ne se voit que sur un crochet vide (retour de Liam : elle faisait une ombre derrière l'outil)
				if (!be.traces[i].isEmpty() && be.outils.get(i).isEmpty()) {
					Item it = BuiltInRegistries.ITEM.get(ResourceLocation.parse(be.traces[i]));
					VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(silhouette(it)));
					var pose = ms.last(); float s = 0.25f, cx = (float) x, cy = 0.47f, z = 14.95f / 16;
					// face avant (vers le nord du modèle) ; la texture est vue à l'endroit depuis l'avant
					vc.addVertex(pose, cx + s, cy - s, z).setColor(255, 255, 255, 255).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lum).setNormal(pose, 0, 0, -1);
					vc.addVertex(pose, cx - s, cy - s, z).setColor(255, 255, 255, 255).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lum).setNormal(pose, 0, 0, -1);
					vc.addVertex(pose, cx - s, cy + s, z).setColor(255, 255, 255, 255).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lum).setNormal(pose, 0, 0, -1);
					vc.addVertex(pose, cx + s, cy + s, z).setColor(255, 255, 255, 255).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lum).setNormal(pose, 0, 0, -1);
				}
				ItemStack st = be.outils.get(i);
				if (!st.isEmpty()) {
					ms.translate(x, 0.47, 14.6 / 16);
					ms.scale(0.45f, 0.45f, 0.45f);
					Minecraft.getInstance().getItemRenderer().renderStatic(st, ItemDisplayContext.FIXED, lum, ov, ms, buf, be.getLevel(), (int) be.getBlockPos().asLong() + i);
				}
				ms.popPose();
			}
		}
	}
}

package fr.chatmort.airain.fonderie;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.HashMap;
import java.util.Map;

/** 1.73 : grands vitraux, côté client. Une texture par dessin (en cache), chaque bloc dessine sa part, des deux côtés. */
public class VitrailRendu implements BlockEntityRenderer<GrandVitrail.BE> {
	private static final Map<String, ResourceLocation> CACHE = new HashMap<>();

	/** Texture du dessin (créée une seule fois par dessin). */
	public static ResourceLocation texture(CompoundTag d) {
		String k = VitrailDessin.cle(d);
		ResourceLocation rl = CACHE.get(k);
		if (rl != null) return rl;
		int W = 16 * VitrailDessin.largeur(d), H = 16 * VitrailDessin.hauteur(d);
		int[] px = VitrailDessin.rendre(d);
		NativeImage im = new NativeImage(W, H, false);
		for (int y = 0; y < H; y++)
			for (int x = 0; x < W; x++) {
				int c = px[y * W + x];   // ARGB -> ABGR (format de NativeImage)
				im.setPixelRGBA(x, y, (c & 0xFF00FF00) | (c & 0xFF) << 16 | (c >> 16 & 0xFF));
			}
		rl = ResourceLocation.fromNamespaceAndPath("airain", "vitrail/" + Integer.toHexString(k.hashCode()) + "_" + CACHE.size());
		Minecraft.getInstance().getTextureManager().register(rl, new DynamicTexture(im));
		CACHE.put(k, rl);
		return rl;
	}

	public VitrailRendu(BlockEntityRendererProvider.Context c) {}

	@Override
	public void render(GrandVitrail.BE be, float pt, PoseStack ms, MultiBufferSource buf, int lum, int ov) {
		if (be.dessin == null) return;
		int w = VitrailDessin.largeur(be.dessin), h = VitrailDessin.hauteur(be.dessin);
		Direction vue = be.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
		VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentCull(texture(be.dessin)));
		float u0 = be.i / (float) w, u1 = (be.i + 1) / (float) w, v0 = (h - 1 - be.k) / (float) h, v1 = (h - be.k) / (float) h;
		ms.pushPose();
		// repère : x vers la droite du joueur qui a posé, face avant vers lui (+z) ; regard nord = sans rotation
		ms.translate(0.5, 0, 0.5);
		ms.mulPose(Axis.YP.rotationDegrees(180 - vue.toYRot()));
		ms.translate(-0.5, 0, -0.5);
		var pose = ms.last();
		float za = 9 / 16f, zb = 7 / 16f;
		// face avant (vers +z)
		vc.addVertex(pose, 0, 0, za).setColor(255, 255, 255, 255).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lum).setNormal(pose, 0, 0, 1);
		vc.addVertex(pose, 1, 0, za).setColor(255, 255, 255, 255).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lum).setNormal(pose, 0, 0, 1);
		vc.addVertex(pose, 1, 1, za).setColor(255, 255, 255, 255).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lum).setNormal(pose, 0, 0, 1);
		vc.addVertex(pose, 0, 1, za).setColor(255, 255, 255, 255).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lum).setNormal(pose, 0, 0, 1);
		// face arrière (vers -z), vue en miroir comme un vrai vitrail
		vc.addVertex(pose, 1, 0, zb).setColor(255, 255, 255, 255).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lum).setNormal(pose, 0, 0, -1);
		vc.addVertex(pose, 0, 0, zb).setColor(255, 255, 255, 255).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lum).setNormal(pose, 0, 0, -1);
		vc.addVertex(pose, 0, 1, zb).setColor(255, 255, 255, 255).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lum).setNormal(pose, 0, 0, -1);
		vc.addVertex(pose, 1, 1, zb).setColor(255, 255, 255, 255).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lum).setNormal(pose, 0, 0, -1);
		ms.popPose();
		cadre(be, w, h, vue, ms, buf, lum);
		// la tache de lumière teintée au sol est retirée (retour de Liam, 3 déc. 2026)
	}

	private static net.minecraft.client.renderer.texture.TextureAtlasSprite sprite(String n) {
		return Minecraft.getInstance().getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.fromNamespaceAndPath("airain", "block/" + n));
	}

	/** 1.89 : un vrai cadre d'airain sur le pourtour du vitrail, en épaisseur (4 px, moulure de 6 px), avec des rivets :
	 *  de profil on voit un châssis et plus une feuille. Chaque bloc du bord dessine sa part ; aucune face superposée. */
	static void cadre(GrandVitrail.BE be, int w, int h, Direction vue, PoseStack ms, MultiBufferSource buf, int lum) {
		boolean g = be.i == 0, d = be.i == w - 1, b = be.k == 0, t = be.k == h - 1;
		if (!(g || d || b || t)) return;
		ms.pushPose();
		ms.translate(0.5, 0, 0.5);
		ms.mulPose(Axis.YP.rotationDegrees(180 - vue.toYRot()));
		ms.translate(-0.5, 0, -0.5);
		ms.scale(1 / 16f, 1 / 16f, 1 / 16f);
		VertexConsumer vc = buf.getBuffer(RenderType.cutout());
		net.minecraft.client.renderer.texture.TextureAtlasSprite cad = sprite("cut_airain"), mou = sprite("airain_block"), riv = sprite("chiseled_airain");
		int c = 0xFFFFFF;
		// montants (gauche, droite) : moulure sur le pixel extérieur, cadre sur les deux suivants
		if (g) { stockage(ms, vc, mou, 0, 0, 5, 1, 16, 11, c, lum); stockage(ms, vc, cad, 1, b ? 1 : 0, 6, 3, t ? 15 : 16, 10, c, lum); }
		if (d) { stockage(ms, vc, mou, 15, 0, 5, 16, 16, 11, c, lum); stockage(ms, vc, cad, 13, b ? 1 : 0, 6, 15, t ? 15 : 16, 10, c, lum); }
		// traverses (bas, haut), entre les montants
		float xa = g ? 1 : 0, xb = d ? 15 : 16, xc = g ? 3 : 0, xd = d ? 13 : 16;
		if (b) { stockage(ms, vc, mou, xa, 0, 5, xb, 1, 11, c, lum); stockage(ms, vc, cad, xc, 1, 6, xd, 3, 10, c, lum); }
		if (t) { stockage(ms, vc, mou, xa, 15, 5, xb, 16, 11, c, lum); stockage(ms, vc, cad, xc, 13, 6, xd, 15, 10, c, lum); }
		// rivets sur les deux faces du cadre, tous les 6 pixels
		for (int k = 2; k < 16; k += 6) {
			if (g) rivet(ms, vc, riv, 1.5f, k, lum);
			if (d) rivet(ms, vc, riv, 13.5f, k, lum);
			if (b) rivet(ms, vc, riv, k, 1.5f, lum);
			if (t) rivet(ms, vc, riv, k, 13.5f, lum);
		}
		ms.popPose();
	}
	private static void rivet(PoseStack ms, VertexConsumer vc, net.minecraft.client.renderer.texture.TextureAtlasSprite s, float x, float y, int lum) {
		stockage(ms, vc, s, x, y, 10, x + 1, y + 1, 10.6f, 0xFFFFFF, lum);
		stockage(ms, vc, s, x, y, 5.4f, x + 1, y + 1, 6, 0xFFFFFF, lum);
	}
	private static void stockage(PoseStack ms, VertexConsumer vc, net.minecraft.client.renderer.texture.TextureAtlasSprite s, float x0, float y0, float z0, float x1, float y1, float z1, int c, int lum) {
		fr.chatmort.airain.stockage.CasierRendu.boite(ms, vc, s, x0, y0, z0, x1, y1, z1, c, lum);
	}

	@Override public int getViewDistance() { return 96; }
}

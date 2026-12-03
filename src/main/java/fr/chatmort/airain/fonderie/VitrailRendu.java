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
		// la tache de lumière teintée au sol est retirée (retour de Liam, 3 déc. 2026)
	}

	@Override public int getViewDistance() { return 96; }
}

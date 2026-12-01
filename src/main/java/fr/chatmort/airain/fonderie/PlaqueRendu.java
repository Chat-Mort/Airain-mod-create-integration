package fr.chatmort.airain.fonderie;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/**
 * 1.76 : la plaque de dédicace, dessinée par la tête du groupe : plaque d'airain (texture faite à la volée selon la largeur,
 * la hauteur, la finition, le filet et les coins, 64 pixels par bloc), puis les lettres gravées : liseré clair dessous, lettre dessus.
 */
public class PlaqueRendu implements BlockEntityRenderer<Plaque.BE> {
	/** Finitions : clair, moyen, sombre, ombre (comme les patines de l'airain). */
	public static final int[][] FINIS = {{0xF6D58A, 0xE0B45E, 0xB8873C, 0x8A5D28}, {0xD9B77E, 0xB98F56, 0x8E6A3C, 0x5F4426},
		{0xC79F74, 0xA07A52, 0x76563A, 0x4D3622}, {0xD98A6A, 0xB8644A, 0x8A4232, 0x5C2620}};
	/** Couleur des lettres : nues (airain sombre), émail noir, émail rouge. */
	public static int encre(int lettres, int fini) { return lettres == 1 ? 0x2B2622 : lettres == 2 ? 0x8E1F1C : FINIS[fini][3]; }
	private static final Map<String, ResourceLocation> CACHE = new HashMap<>();

	public PlaqueRendu(BlockEntityRendererProvider.Context c) {}

	/** Texture de la plaque (créée une fois par combinaison). */
	public static ResourceLocation texture(int nb, int h, int fini, int bord, int coins) {
		String k = nb + "_" + h + "_" + fini + "_" + bord + "_" + coins;
		ResourceLocation rl = CACHE.get(k);
		if (rl != null) return rl;
		int W = nb * 64; int[] A = FINIS[fini];
		NativeImage im = new NativeImage(W, h, false);
		for (int y = 0; y < h; y++)
			for (int x = 0; x < W; x++) pose(im, x, y, eclaircir(A[1], 1.06 - .12 * y / h));
		cadre(im, 0, 0, W - 1, h - 1, A[3]); cadre(im, 1, 1, W - 2, h - 2, A[0]);
		if (bord == 2) { cadre(im, 4, 4, W - 5, h - 5, A[3]); cadre(im, 5, 5, W - 4, h - 4, A[0]); }
		else if (bord == 1) cadre(im, 4, 4, W - 5, h - 5, A[3]);
		if (coins == 1) for (int[] c : new int[][] {{2, 2}, {W - 4, 2}, {2, h - 4}, {W - 4, h - 4}}) {
			pose(im, c[0], c[1], A[0]); pose(im, c[0] + 1, c[1], A[0]); pose(im, c[0], c[1] + 1, A[0]); pose(im, c[0] + 1, c[1] + 1, A[3]);
		}
		rl = ResourceLocation.fromNamespaceAndPath("airain", "plaque/" + k);
		Minecraft.getInstance().getTextureManager().register(rl, new DynamicTexture(im));
		CACHE.put(k, rl);
		return rl;
	}
	private static int eclaircir(int c, double t) {
		int r = (int) Math.min(255, (c >> 16 & 255) * t), g = (int) Math.min(255, (c >> 8 & 255) * t), b = (int) Math.min(255, (c & 255) * t);
		return r << 16 | g << 8 | b;
	}
	private static void pose(NativeImage im, int x, int y, int rgb) {
		im.setPixelRGBA(x, y, 0xFF000000 | (rgb & 0xFF) << 16 | (rgb & 0xFF00) | (rgb >> 16 & 0xFF));   // ABGR
	}
	private static void cadre(NativeImage im, int x0, int y0, int x1, int y1, int c) {
		for (int x = x0; x <= x1; x++) { pose(im, x, y0, c); pose(im, x, y1, c); }
		for (int y = y0; y <= y1; y++) { pose(im, x0, y, c); pose(im, x1, y, c); }
	}

	@Override
	public void render(Plaque.BE be, float pt, PoseStack ms, MultiBufferSource buf, int lum, int ov) {
		if (be.getLevel() == null) return;
		BlockState s = be.getBlockState();
		if (!Plaque.tete(be.getLevel(), be.getBlockPos(), s).equals(be.getBlockPos())) return;
		int nb = Plaque.largeur(be.getLevel(), be.getBlockPos(), s);
		ms.pushPose();
		ControleRendu.tourner(ms, s);
		// repère « face vers +z » : le mur en z = 0, la plaque jusqu'à 1/16 ; le groupe s'étend vers +x (la droite de celui qui regarde)
		ms.translate(0.5, 0, 0.5); ms.mulPose(Axis.YP.rotationDegrees(180)); ms.translate(-0.5, 0, -0.5);
		dessiner(ms, buf, lum, be, nb);
		ms.popPose();
	}
	/** Plaque et lettres dans le repère « face vers +z », coin bas gauche en (0, y0, 0). Sert aussi à l'aperçu de l'écran. */
	public static void dessiner(PoseStack ms, MultiBufferSource buf, int lum, Plaque.BE be, int nb) {
		boolean deux = !be.ligne2.isEmpty();
		int h = deux ? 48 : 32;
		float y0 = deux ? 2 / 16f : 4 / 16f, y1 = y0 + h / 64f, z = 1 / 16f, W = nb;
		VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(texture(nb, h, be.fini, be.bord, be.coins)));
		Matrix4f m = ms.last().pose();
		// face avant
		quad(vc, ms, m, 0, y0, z, W, y0, z, W, y1, z, 0, y1, z, 0, 1, 1, 0, lum, 0, 0, 1);
		// tranches : le liseré du bord de la texture
		float e = 1f / (nb * 64);
		quad(vc, ms, m, 0, y1, 0, W, y1, 0, W, y1, z, 0, y1, z, 0, 0, 1, e * nb, lum, 0, 1, 0);
		quad(vc, ms, m, 0, y0, z, W, y0, z, W, y0, 0, 0, y0, 0, 0, 1 - 1f / h, 1, 1, lum, 0, -1, 0);
		quad(vc, ms, m, 0, y0, 0, 0, y0, z, 0, y1, z, 0, y1, 0, 0, 1, e, 0, lum, -1, 0, 0);
		quad(vc, ms, m, W, y0, z, W, y0, 0, W, y1, 0, W, y1, z, 1 - e, 1, 1, 0, lum, 1, 0, 0);
		// lettres : 1 pixel de police = 1/64 de bloc
		Font font = Minecraft.getInstance().font;
		String[] L = deux ? new String[] {be.ligne1, be.ligne2} : new String[] {be.ligne1};
		int haut = 7 * L.length + 3 * (L.length - 1), ytop = (h - haut) / 2;
		int encre = encre(be.lettres, be.fini), lis = FINIS[be.fini][0];
		for (int i = 0; i < L.length; i++) {
			Component c = Component.literal(L[i]);
			float x = (nb * 64 - font.width(c)) / 2f, y = ytop + i * 10;
			trace(ms, buf, font, c, x, y + 1, y1, z + 0.001f, lis, lum);      // liseré clair, un pixel plus bas
			trace(ms, buf, font, c, x, y, y1, z + 0.002f, encre, lum);
		}
	}
	private static void trace(PoseStack ms, MultiBufferSource buf, Font font, Component c, float x, float y, float y1, float z, int col, int lum) {
		ms.pushPose();
		ms.translate(0, y1, z); ms.scale(1 / 64f, -1 / 64f, 1 / 64f);
		font.drawInBatch(c, x, y, 0xFF000000 | col, false, ms.last().pose(), buf, Font.DisplayMode.POLYGON_OFFSET, 0, lum);
		ms.popPose();
	}
	private static void quad(VertexConsumer vc, PoseStack ms, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2,
							 float x3, float y3, float z3, float u0, float v0, float u1, float v1, int lum, float nx, float ny, float nz) {
		var p = ms.last();
		vc.addVertex(m, x0, y0, z0).setColor(255, 255, 255, 255).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lum).setNormal(p, nx, ny, nz);
		vc.addVertex(m, x1, y1, z1).setColor(255, 255, 255, 255).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lum).setNormal(p, nx, ny, nz);
		vc.addVertex(m, x2, y2, z2).setColor(255, 255, 255, 255).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lum).setNormal(p, nx, ny, nz);
		vc.addVertex(m, x3, y3, z3).setColor(255, 255, 255, 255).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lum).setNormal(p, nx, ny, nz);
	}
	@Override public boolean shouldRenderOffScreen(Plaque.BE be) { return true; }
	@Override public AABB getRenderBoundingBox(Plaque.BE be) { return new AABB(be.getBlockPos()).inflate(Plaque.LARGEUR_MAX); }
}

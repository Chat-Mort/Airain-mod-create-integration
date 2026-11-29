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
	private static final double INCLINAISON = Math.toRadians(30);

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
		if (be.i == 0 && be.k == 0) projeter(be, w, h, vue, pt, ms, buf);
	}

	// ------------------------------------------------------------------ 1.73.1 : lumière du soleil teintée par le vitrail, sur le sol de la salle
	/**
	 * Le bloc du coin bas gauche projette tout le vitrail : ses quatre coins suivent le rayon du soleil jusqu'au sol sous la baie,
	 * du côté opposé au soleil ; la forme obtenue reçoit la texture du vitrail, translucide et lumineuse. Rien la nuit, plus pâle sous la pluie,
	 * rien si le ciel n'est pas visible devant le vitrail ; un seul niveau de sol, pas d'ombre portée des objets.
	 */
	private void projeter(GrandVitrail.BE be, int w, int h, Direction vue, float pt, PoseStack ms, MultiBufferSource buf) {
		var l = be.getLevel();
		if (l == null || !ReglagesClient.LUMIERE_VITRAUX.get() || !l.dimensionType().hasSkyLight()) return;
		double a = l.getSunAngle(pt);
		// vers le soleil : levant à l'est (+x) ; course inclinée de 30° vers le sud (+z), sinon un vitrail nord-sud ne serait jamais traversé
		double sx = -Math.sin(a), sy = Math.cos(a) * Math.cos(INCLINAISON), sz = Math.cos(a) * Math.sin(INCLINAISON);
		if (sy < 0.08) return;
		float force = (float) Math.min(1, (sy - 0.08) * 4) * (1 - l.getRainLevel(pt) * 0.8f);
		// côté du soleil : la normale avant du vitrail regarde vers celui qui l'a posé (vue opposée)
		Direction avant = vue.getOpposite();
		double dot = avant.getStepX() * sx + avant.getStepZ() * sz;
		if (Math.abs(dot) < 0.05) return;                              // soleil presque dans le plan du vitrail : pas de tache
		Direction cote = dot > 0 ? avant : vue;                        // côté ensoleillé
		Direction droite = vue.getClockWise();
		var o = be.getBlockPos();
		// le ciel doit être visible devant le haut du vitrail, côté soleil
		if (!l.canSeeSky(o.relative(droite, w / 2).above(h - 1).relative(cote))) return;
		// sol : premier bloc plein sous la baie, côté ombre, au milieu
		var p = o.relative(droite, w / 2).relative(cote.getOpposite());
		int sol = Integer.MIN_VALUE;
		for (int d = 0; d <= 8; d++) {
			var q = p.below(d);
			if (!l.getBlockState(q).getCollisionShape(l, q).isEmpty() && d > 0) { sol = q.getY() + 1; break; }
			if (d == 0 && !l.getBlockState(q).getCollisionShape(l, q).isEmpty()) return;
		}
		if (sol == Integer.MIN_VALUE) return;
		// rayon de lumière (du soleil vers le sol)
		double dx = -sx, dy = -sy, dz = -sz;
		// coins du vitrail dans le monde, relatifs au bloc rendu (plan au milieu du panneau)
		double[][] coins = new double[4][];
		double[][] locaux = {{0, 0}, {w, 0}, {w, h}, {0, h}};
		for (int c = 0; c < 4; c++) {
			double lx = locaux[c][0], ly = locaux[c][1];
			// le coin gauche du bloc d'origine est à -0,5 le long de « droite » depuis son centre ; plan au milieu du panneau
			double bx = 0.5 + droite.getStepX() * (lx - 0.5), bz = 0.5 + droite.getStepZ() * (lx - 0.5), by = ly;
			double t = (sol - o.getY() + 0.01 - by) / dy;
			coins[c] = new double[] {bx + t * dx, sol - o.getY() + 0.01, bz + t * dz};
		}
		// longueur de tache bornée (soleil bas) : au-delà de 24 blocs on ne dessine pas
		for (double[] c : coins) if (Math.abs(c[0] - 0.5) > 24 || Math.abs(c[2] - 0.5) > 24) return;
		int alpha = (int) (255 * 0.55f * force);
		if (alpha < 8) return;
		VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucentEmissive(texture(be.dessin)));
		var pose = ms.last();
		float[][] uv = {{0, 1}, {1, 1}, {1, 0}, {0, 0}};
		// dessus du sol, vu d'en haut : ordre des sommets selon le sens de la projection
		int[] ordre = cote == avant ? new int[] {0, 1, 2, 3} : new int[] {3, 2, 1, 0};
		for (int s : ordre) vc.addVertex(pose, (float) coins[s][0], (float) coins[s][1], (float) coins[s][2]).setColor(255, 255, 255, alpha)
			.setUv(uv[s][0], uv[s][1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 1, 0);
		// et l'autre face, pour être vue quel que soit l'ordre (sol en pente de la projection)
		for (int k = ordre.length - 1; k >= 0; k--) { int s = ordre[k]; vc.addVertex(pose, (float) coins[s][0], (float) coins[s][1], (float) coins[s][2]).setColor(255, 255, 255, alpha)
			.setUv(uv[s][0], uv[s][1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 1, 0); }
	}

	@Override public boolean shouldRenderOffScreen(GrandVitrail.BE be) { return be.i == 0 && be.k == 0; }
	@Override public int getViewDistance() { return 96; }
	/** NeoForge : boîte de rendu élargie pour le coin d'origine (la tache peut tomber loin). */
	public net.minecraft.world.phys.AABB getRenderBoundingBox(GrandVitrail.BE be) {
		return be.i == 0 && be.k == 0 ? new net.minecraft.world.phys.AABB(be.getBlockPos()).inflate(26) : new net.minecraft.world.phys.AABB(be.getBlockPos());
	}
}

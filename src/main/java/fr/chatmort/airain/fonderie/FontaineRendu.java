package fr.chatmort.airain.fonderie;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.AABB;

/**
 * 1.89 : la fontaine d'airain dessinée en code (maquette lot35/fontaine.py, validée par Liam le 4 déc. 2026).
 * Tout est octogonal : socle de marbre noir, margelle de marbre blanc cerclée d'airain, fond fermé, eau qui suit la forme,
 * colonne cannelée, vasque et ses quatre filets d'eau. Repère : pixels, centre de la fontaine en (0, 0), sol en y = 0.
 * Les textures ne sont jamais étirées : les dessus sont découpés selon la grille des blocs (uv = position dans le bloc),
 * les côtés en carreaux de 16 pixels au plus ; aucune face n'en recouvre une autre.
 */
public class FontaineRendu implements BlockEntityRenderer<Fontaine.BE> {
	public FontaineRendu(BlockEntityRendererProvider.Context c) {}

	static TextureAtlasSprite sp(String id) { return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.parse(id)); }

	@Override
	public void render(Fontaine.BE be, float pt, PoseStack ms, MultiBufferSource buf, int lum, int ov) {
		boolean coule = be.getBlockState().getValue(Fontaine.COULE);
		int eau = be.getLevel() != null ? BiomeColors.getAverageWaterColor(be.getLevel(), be.getBlockPos()) : 0x3F76E4;
		TextureAtlasSprite noir = sp("airain:block/polished_black_marble"), blanc = sp("airain:block/polished_white_marble"),
			dalles = sp("airain:block/marble_tiles"), bande = sp("airain:block/airain_band"), cannele = sp("airain:block/airain_fluted"),
			airain = sp("airain:block/airain_block"), still = sp("minecraft:block/water_still"), flow = sp("minecraft:block/water_flow");
		ms.pushPose();
		ms.translate(0.5, 0, 0.5);
		ms.scale(1 / 16f, 1 / 16f, 1 / 16f);
		var p = ms.last();
		VertexConsumer vc = buf.getBuffer(RenderType.cutout());
		final int B = 0xFFFFFF;
		// socle de marbre noir (2 px), bordé d'un listel autour de la margelle
		cotes(vc, p, noir, 24, 0, 2, true, B, lum);
		anneau(vc, p, noir, 24, 23.5, 2, B, lum);
		// fond du bassin, fermé, en dalles de marbre
		anneau(vc, p, dalles, 20.5, 3.5, 2, B, lum);
		// margelle : marbre blanc, intérieur et extérieur, couronnée d'une bande d'airain
		cotes(vc, p, blanc, 23.5, 2, 9, true, B, lum);
		cotes(vc, p, blanc, 20.5, 2, 9, false, B, lum);
		cotes(vc, p, bande, 23.5, 9, 10, true, B, lum);
		cotes(vc, p, bande, 20.5, 9, 10, false, B, lum);
		anneau(vc, p, bande, 23.5, 20.5, 10, B, lum);
		// colonne cannelée
		cotes(vc, p, cannele, 3.5, 2, 21, true, B, lum);
		// vasque : pied évasé, fond, paroi ; bouton du jet
		cotes(vc, p, airain, 6, 19, 22, true, B, lum);
		dessous(vc, p, airain, 6, 3.5, 19, B, lum);
		cotes(vc, p, airain, 11, 22, 26, true, B, lum);
		dessous(vc, p, airain, 11, 6, 22, B, lum);
		cotes(vc, p, airain, 9.5, 23, 26, false, B, lum);
		anneau(vc, p, bande, 11, 9.5, 26, B, lum);
		anneau(vc, p, airain, 9.5, 1.5, 23, B, lum);
		cotes(vc, p, bande, 1.5, 23, 28, true, B, lum);
		anneau(vc, p, bande, 1.5, 0, 28, B, lum);
		// l'eau, translucide, teintée comme celle du biome
		VertexConsumer vt = buf.getBuffer(RenderType.translucent());
		anneau(vt, p, still, 20.5, 3.5, 7, eau, lum);
		anneau(vt, p, still, 9.5, 1.5, 25, eau, lum);
		if (coule)
			for (int k = 0; k < 4; k++) filet(vt, p, flow, k * Math.PI / 2, 11.6, 25, 7, eau, lum);
		ms.popPose();
	}

	// ------------------------------------------------------------------ géométrie
	/** Sommet k de l'octogone d'apothème a (côtés face aux axes). */
	static double[] sommet(double a, int k) {
		double c = a / Math.cos(Math.PI / 8), ang = Math.PI / 8 + k * Math.PI / 4;
		return new double[] {c * Math.cos(ang), c * Math.sin(ang)};
	}

	/** Les huit faces verticales d'un octogone, de y0 à y1, tournées vers l'extérieur (ou l'intérieur). */
	static void cotes(VertexConsumer vc, PoseStack.Pose p, TextureAtlasSprite s, double a, double y0, double y1, boolean dehors, int col, int lum) {
		for (int k = 0; k < 8; k++) {
			double[] q0 = sommet(a, k), q1 = sommet(a, k + 1);
			if (!dehors) { double[] t = q0; q0 = q1; q1 = t; }
			double L = Math.hypot(q1[0] - q0[0], q1[1] - q0[1]);
			double nx = (q0[1] - q1[1]) / L, nz = (q1[0] - q0[0]) / L;   // normale (sens des aiguilles vu de dessus)
			if (nx * (q0[0] + q1[0]) + nz * (q0[1] + q1[1]) < 0 == dehors) { nx = -nx; nz = -nz; }
			int nu = (int) Math.ceil(L / 16 - 1e-6), nv = (int) Math.ceil((y1 - y0) / 16 - 1e-6);
			for (int i = 0; i < nu; i++)
				for (int j = 0; j < nv; j++) {
					double t0 = (double) i / nu, t1 = (double) (i + 1) / nu;
					double ya = y0 + (y1 - y0) * j / nv, yb = y0 + (y1 - y0) * (j + 1) / nv;
					double xa = q0[0] + (q1[0] - q0[0]) * t0, za = q0[1] + (q1[1] - q0[1]) * t0, xb = q0[0] + (q1[0] - q0[0]) * t1, zb = q0[1] + (q1[1] - q0[1]) * t1;
					float u0 = 0, u1 = (float) (L / nu), v0 = (float) (16 - (yb - ya)), v1 = 16;
					float o = (float) (0.75 + 0.25 * Math.abs(nz));   // ombrage doux selon l'orientation
					// les deux sens de parcours : visible quel que soit le côté (pas de face cachée par erreur)
					for (int f = 0; f < 2; f++) {
						double[][] q = {{xa, ya, za, u0, v1}, {xb, ya, zb, u1, v1}, {xb, yb, zb, u1, v0}, {xa, yb, za, u0, v0}};
						for (int m = 0; m < 4; m++) { double[] w = q[f == 0 ? m : 3 - m]; v(vc, p, s, w[0], w[1], w[2], (float) w[3], (float) w[4], col, o, lum, nx, 0, nz); }
					}
				}
		}
	}

	/** Dessus horizontal entre deux octogones (a1 = 0 : plein), découpé selon la grille des blocs. */
	static void anneau(VertexConsumer vc, PoseStack.Pose p, TextureAtlasSprite s, double a0, double a1, double y, int col, int lum) { plat(vc, p, s, a0, a1, y, true, col, lum); }
	static void dessous(VertexConsumer vc, PoseStack.Pose p, TextureAtlasSprite s, double a0, double a1, double y, int col, int lum) { plat(vc, p, s, a0, a1, y, false, col, lum); }

	static void plat(VertexConsumer vc, PoseStack.Pose p, TextureAtlasSprite s, double a0, double a1, double y, boolean haut, int col, int lum) {
		for (int k = 0; k < 8; k++) {
			// trapèze (convexe) du secteur k ; plein : triangle (centre répété)
			double[] e0 = sommet(a0, k), e1 = sommet(a0, k + 1), i0 = a1 > 0 ? sommet(a1, k) : new double[] {0, 0}, i1 = a1 > 0 ? sommet(a1, k + 1) : new double[] {0, 0};
			List<double[]> poly = new ArrayList<>(List.of(i0, e0, e1, i1));
			// découpe par les blocs : lignes x = -24, -8, 8, 24 et z de même
			for (int bx = -24; bx < 24; bx += 16)
				for (int bz = -24; bz < 24; bz += 16) {
					List<double[]> c = couper(poly, bx, bz, bx + 16, bz + 16);
					if (c.size() < 3) continue;
					emettre(vc, p, s, c, y, bx, bz, haut, col, lum);
				}
		}
	}

	/** Polygone convexe découpé par un rectangle (Sutherland–Hodgman). */
	static List<double[]> couper(List<double[]> P, double x0, double z0, double x1, double z1) {
		List<double[]> r = P;
		for (int c = 0; c < 4; c++) {
			List<double[]> o = new ArrayList<>();
			for (int i = 0; i < r.size(); i++) {
				double[] a = r.get(i), b = r.get((i + 1) % r.size());
				boolean ia = dedans(a, c, x0, z0, x1, z1), ib = dedans(b, c, x0, z0, x1, z1);
				if (ia) o.add(a);
				if (ia != ib) {
					double lim = c == 0 ? x0 : c == 1 ? x1 : c == 2 ? z0 : z1;
					int ax = c < 2 ? 0 : 1;
					double t = (lim - a[ax]) / (b[ax] - a[ax]);
					o.add(new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t});
				}
			}
			r = o;
			if (r.isEmpty()) break;
		}
		return r;
	}
	static boolean dedans(double[] a, int c, double x0, double z0, double x1, double z1) {
		return switch (c) { case 0 -> a[0] >= x0; case 1 -> a[0] <= x1; case 2 -> a[1] >= z0; default -> a[1] <= z1; };
	}

	/** Un polygone convexe émis en éventail de quadrilatères (un sommet répété pour finir). */
	static void emettre(VertexConsumer vc, PoseStack.Pose p, TextureAtlasSprite s, List<double[]> c, double y, double bx, double bz, boolean haut, int col, int lum) {
		// sens : vers le haut, les sommets doivent tourner dans le sens inverse vu de dessus
		double aire = 0;
		for (int i = 0; i < c.size(); i++) { double[] a = c.get(i), b = c.get((i + 1) % c.size()); aire += a[0] * b[1] - b[0] * a[1]; }
		List<double[]> q = new ArrayList<>(c);
		if ((aire > 0) == haut) java.util.Collections.reverse(q);
		float ny = haut ? 1 : -1, o = haut ? 1f : 0.55f;
		for (int i = 1; i + 1 < q.size(); i += 2) {
			double[] a = q.get(0), b = q.get(i), d = q.get(i + 1), e = q.get(Math.min(i + 2, q.size() - 1));
			double[][] four = {a, b, d, e};
			for (int f = 0; f < 2; f++)
				for (int m = 0; m < 4; m++) { double[] w = four[f == 0 ? m : 3 - m]; v(vc, p, s, w[0], y, w[1], (float) (w[0] - bx), (float) (w[1] - bz), col, o, lum, 0, ny, 0); }
		}
	}

	/** Un filet d'eau de la vasque au bassin : lame mince vue des deux côtés, à l'angle donné. */
	static void filet(VertexConsumer vc, PoseStack.Pose p, TextureAtlasSprite s, double ang, double r, double ya, double yb, int col, int lum) {
		double cx = Math.cos(ang) * r, cz = Math.sin(ang) * r, tx = -Math.sin(ang) * .8, tz = Math.cos(ang) * .8;
		for (int j = 0; j < 2; j++) {
			double y0 = yb + (ya - yb) * j / 2, y1 = yb + (ya - yb) * (j + 1) / 2;
			float h = (float) (y1 - y0);
			for (int f = 0; f < 2; f++) {
				double sx = f == 0 ? 1 : -1;
				double x0 = cx - tx * sx, z0 = cz - tz * sx, x1 = cx + tx * sx, z1 = cz + tz * sx;
				float nx = (float) (Math.cos(ang) * sx), nz = (float) (Math.sin(ang) * sx);
				v(vc, p, s, x0, y0, z0, 0, h, col, 1, lum, nx, 0, nz);
				v(vc, p, s, x1, y0, z1, 1.6f, h, col, 1, lum, nx, 0, nz);
				v(vc, p, s, x1, y1, z1, 1.6f, 0, col, 1, lum, nx, 0, nz);
				v(vc, p, s, x0, y1, z0, 0, 0, col, 1, lum, nx, 0, nz);
			}
		}
	}

	static void v(VertexConsumer vc, PoseStack.Pose p, TextureAtlasSprite s, double x, double y, double z, float u, float w, int col, float o, int lum, float nx, float ny, float nz) {
		u = Math.max(0, Math.min(16, u)); w = Math.max(0, Math.min(16, w));
		int r = (int) ((col >> 16 & 255) * o), g = (int) ((col >> 8 & 255) * o), b = (int) ((col & 255) * o);
		vc.addVertex(p, (float) x, (float) y, (float) z).setColor(r, g, b, 255).setUv(s.getU(u / 16f), s.getV(w / 16f)).setLight(lum).setNormal(p, nx, ny, nz);
	}
	static void v(VertexConsumer vc, PoseStack.Pose p, TextureAtlasSprite s, double x, double y, double z, float u, float w, int col, float o, int lum, double nx, double ny, double nz) {
		v(vc, p, s, x, y, z, u, w, col, o, lum, (float) nx, (float) ny, (float) nz);
	}

	@Override public AABB getRenderBoundingBox(Fontaine.BE be) { return new AABB(be.getBlockPos()).inflate(1.6, 0, 1.6).expandTowards(0, 1, 0); }
	@Override public int getViewDistance() { return 96; }
}

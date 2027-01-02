package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** 2.0 : ce que le jeu seul sait dessiner dans la gravure : les vraies couronnes de Numismatics, au nombre demandé, et les lettres de sa police, en relief. « ps » est déjà dans le repère de la scène. */
final class GravureClient {
	private GravureClient() {}
	private static final float PI = (float) Math.PI;
	/** La même réduction que la plaque du piédestal : le nom, puis le jour. */
	private static float echelle(Font f, String nom) { return Math.min(.0062f, 6 / 16f / Math.max(1, f.width(nom))); }

	/** Place le milieu de chaque lettre, une fois pour toutes. */
	static void preparer(SceneJugement.Etat e, String nom) { Font f = Minecraft.getInstance().font; e.nom = nom; e.lettres = new float[nom.length()]; float s = echelle(f, nom), l = f.width(nom); for (int i = 0; i < nom.length(); i++) e.lettres[i] = -((f.width(nom.substring(0, i)) + f.width(nom.substring(0, i + 1))) / 2f - l / 2) * s; }

	static void dessiner(SceneJugement.Etat e, PoseStack ps, MultiBufferSource.BufferSource buf) {
		float t = e.t; boolean co = SceneGravure.bref(e); if (co && t > SceneGravure.BREF) return; var mc = Minecraft.getInstance(); Vector3f na = SceneGravure.air(e, t);
		// les pièces : elles partent de la main, tournent l'une autour de l'autre et fondent
		float fo = co ? .3f : .9f, f1 = fo + (co ? .12f : .25f), m = S(fo * .7f, f1, t), k = S(co ? 0 : .3f, fo * .8f, t); int n = Math.max(1, Math.round(e.libre));
		if (m < .98f && t > .05f) { var id = ResourceLocation.fromNamespaceAndPath("numismatics", "crown"); ItemStack piece = new ItemStack(BuiltInRegistries.ITEM.containsKey(id) ? BuiltInRegistries.ITEM.get(id) : Items.SUNFLOWER); float dx = -e.lanceur.x, dz = SceneGravure.Z0 - e.lanceur.z, d = Math.max(.1f, (float) Math.hypot(dx, dz));
			for (int i = 0; i < n; i++) { float a = t * (co ? 16 : 9) + i * 2 * PI / n, r = .24f * (1 - m); ps.pushPose(); ps.translate(L(e.lanceur.x + dx / d * .5f, na.x + cos(a) * r, k), L(e.lanceur.y + 1.15f, na.y + sin(a) * r, k) + .25f * sin(k * PI), L(e.lanceur.z + dz / d * .5f, na.z, k)); ps.mulPose(com.mojang.math.Axis.YP.rotation(t * 14 * (i % 2 == 1 ? -1 : 1))); float s = .42f * (1 - .6f * m); ps.scale(s, s, s);
				mc.getItemRenderer().renderStatic(piece, ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ps, buf, mc.level, 0); ps.popPose(); }
			buf.endBatch(); }
		if (e.nom.isEmpty()) return;
		// les lettres : elles naissent de la goutte, attendent en grand dans l'air, puis claquent à plat
		Font f = mc.font; int l = e.nom.length(); float s = echelle(f, e.nom), nA = co ? .38f : 1.35f, nB = co ? .55f : 2.15f, haut = e.pente + 6 * s, ff = SceneGravure.eclat(e, t);
		for (int i = 0; i < l; i++) { String c = e.nom.substring(i, i + 1); if (c.isBlank()) continue; float mi = (l - 1) / 2f, d = mi < .5f ? 0 : Math.abs(i - mi) / mi, g = S(nA + d * (nB - nA) * .45f, nA + (.55f + d * .45f) * (nB - nA), t); if (g < .02f) continue;
			float h = SceneGravure.frappe(e, i, l), du = co ? .13f : .16f, z = cl((t - h + du) / du), re = S(h - du - .22f, h - du, t) * (1 - z), q = z * (2 - z), ech = L(SceneGravure.EA * (.15f + .85f * g), 1, q), rb = z >= 1 ? .25f * exp(-(t - h) * 14) * Math.abs(cos((t - h) * 30)) : 0;
			Vector3f p = new Vector3f(na).lerp(new Vector3f(na.x + e.lettres[i] * SceneGravure.EA, na.y + .02f * sin(t * 3 + i * .8f), na.z), g); p.z -= .12f * re; p.y += .03f * re; p.set(L(p.x, e.lettres[i], q), L(p.y, haut, q), L(p.z, SceneGravure.PZ, z * z * z * z));
			float ch = cl(z < 1 ? 1 : .1f + .9f * exp(-(t - h) * 2.2f) + .5f * ff), x = -f.width(c) / 2f; Matrix4f b = new Matrix4f(ps.last().pose()).translate(p).rotateX(-.35f * re).rotateY((1 - g) * 2.5f + PI).scale(ech * s * (1 + rb), -ech * s * (1 + rb), ech * s);
			int fond = teinte(.5f + .3f * ch, .3f + .2f * ch, .08f, g), face = teinte(L(.94f, 1, ch), L(.8f, .95f, ch), L(.48f, .72f, ch), g);
			for (int j = 0; j < 5; j++) f.drawInBatch(c, x, -3.5f, j < 4 ? fond : face, false, new Matrix4f(b).translate(0, 0, j * .3f), buf, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT); }
		buf.endBatch();
	}
	private static int teinte(float r, float g, float b, float a) { return Math.max(26, (int) (cl(a) * 255)) << 24 | (int) (cl(r) * 255) << 16 | (int) (cl(g) * 255) << 8 | (int) (cl(b) * 255); }
}

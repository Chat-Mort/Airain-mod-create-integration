package fr.chatmort.airain.effets.scene;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.chatmort.airain.effets.scene.Toile.M;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** 2.0 : les trois Cœurs (vif, éteint, brisé) rendus en relief partout où l'objet se voit : en main, au sol, dans un cadre, dans l'inventaire. Le vif bat. */
public final class CoeurClient {
	private CoeurClient() {}
	private static final String[] NOMS = {"coeur_d_airain", "coeur_eteint", "coeur_brise"};
	private static final Toile T = new Toile();
	private static final class Rendu extends BlockEntityWithoutLevelRenderer {
		private final int etat;
		Rendu(int etat) { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); this.etat = etat; }
		@Override public void renderByItem(ItemStack s, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buf, int lumiere, int overlay) {
			if (etat == Coeur.VIF && ctx != ItemDisplayContext.GUI && SceneClient.battement()) return;
			boolean ecran = ctx == ItemDisplayContext.GUI; float t = Util.getMillis() % 1_000_000L / 1000f; ps.pushPose(); ps.translate(.5f, .5f, .5f); ps.scale(.8f, .8f, .8f); Matrix4f inv = new Matrix4f(ps.last().pose()).invert(); T.vider();
			// d'où l'on regarde, dans le repère de l'objet : la caméra est à l'origine, ou loin devant l'écran
			if (ecran) { Vector3f o = ps.last().pose().transformPosition(0, 0, 0, new Vector3f()); inv.transformPosition(o.x, o.y, o.z + 5000, T.oeil); } else inv.transformPosition(0, 0, 0, T.oeil);
			var cam = Minecraft.getInstance().gameRenderer.getMainCamera();
			if (ecran) { T.droite.set(1, 0, 0); T.haut.set(0, -1, 0); } else if (ctx.firstPerson()) { T.droite.set(1, 0, 0); T.haut.set(0, 1, 0); } else { cam.getLeftVector().negate(T.droite); T.haut.set(cam.getUpVector()); }
			inv.transformDirection(T.droite).normalize(); inv.transformDirection(T.haut).normalize();
			Coeur.dessiner(T, new Matrix4f(), etat, t, etat == Coeur.VIF ? Coeur.pouls(t) : 0, 1, null);
			float j = ecran ? 1 : clarte(lumiere);
			for (M m : M.values()) { int n = T.n[m.ordinal()]; if (n == 0) continue; float[] d = T.d[m.ordinal()]; var type = Lumieres.type(m); VertexConsumer vc = buf.getBuffer(type); boolean nu = Lumieres.nu(m), ec = Lumieres.eclat(m), de = Lumieres.decalque(m);
				float h = ecran && m == M.HALO_B ? .62f : 1;                                                // dans une case, la lueur ne déborde pas sur les voisines
				for (int i = 0; i < n; i += 9) { float a = d[i + 8], k = ec ? a : j; vc.addVertex(ps.last(), d[i] * h, d[i + 1] * h, d[i + 2] * h); vc.setColor(d[i + 5] * k, d[i + 6] * k, d[i + 7] * k, ec ? 1 : a); if (!nu) vc.setUv(d[i + 3], d[i + 4]); if (de) vc.setLight(15728880).setNormal(0, 1, 0); }
				if (buf instanceof MultiBufferSource.BufferSource b) b.endBatch(type); }
			ps.popPose();
		}
		/** Le jour du lieu ; le Cœur vif garde son propre feu dans le noir. */
		private float clarte(int l) { var mc = Minecraft.getInstance(); float ciel = mc.level == null ? 1 : mc.level.getSkyDarken(1), q = Math.max(l >> 4 & 15, (l >> 20 & 15) * ciel) / 15f; return etat == Coeur.VIF ? .62f + .38f * q : .28f + .72f * q; }
	}
	public static void extensions(RegisterClientExtensionsEvent e) {
		for (int i = 0; i < 3; i++) { final int k = i; e.registerItem(new IClientItemExtensions() { private Rendu r; @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { if (r == null) r = new Rendu(k); return r; } }, BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("kubejs", NOMS[i]))); }
	}
}

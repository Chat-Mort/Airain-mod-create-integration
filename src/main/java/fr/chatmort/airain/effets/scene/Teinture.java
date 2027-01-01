package fr.chatmort.airain.effets.scene;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.network.chat.contents.TranslatableContents;

/** 2.0 : la bête du Chœur des Égarés garde le modèle et la texture de la Chimère, mais sa peau a pris la couleur de la nuit, comme dans l'aperçu. */
public record Teinture(MultiBufferSource b) implements MultiBufferSource {
	/** De combien la peau blanchit (0 à 1), texture et transparence comprises ; réglé par la scène juste avant de dessiner. */
	static float blanc;
	private static final float R = .56f, V = .43f, B = .86f;
	/** Le Chœur se reconnaît à son nom, que le serveur envoie à tous. */
	public static boolean choeur(Entity e) { return e instanceof LivingEntity && e.getCustomName() != null && e.getCustomName().getContents() instanceof TranslatableContents c && c.getKey().equals("airain.boss.choeur"); }
	@Override public VertexConsumer getBuffer(RenderType t) { VertexConsumer v = b.getBuffer(t); return t.toString().startsWith("RenderType[entity") ? new Peau(v) : v; }
	private record Peau(VertexConsumer v) implements VertexConsumer {
		@Override public VertexConsumer addVertex(float x, float y, float z) { v.addVertex(x, y, z); return this; }
		@Override public VertexConsumer setColor(int r, int g, int b, int a) { v.setColor((int) (r * (R + (1 - R) * blanc)), (int) (g * (V + (1 - V) * blanc)), (int) (b * (B + (1 - B) * blanc)), a); return this; }
		@Override public VertexConsumer setUv(float x, float y) { v.setUv(x, y); return this; }
		@Override public VertexConsumer setUv1(int x, int y) { if (blanc > .01f) v.setUv1(Math.round(15 * Math.min(1, blanc)), 10); else v.setUv1(x, y); return this; }
		@Override public VertexConsumer setUv2(int x, int y) { v.setUv2(x, y); return this; }
		@Override public VertexConsumer setNormal(float x, float y, float z) { v.setNormal(x, y, z); return this; }
	}
}

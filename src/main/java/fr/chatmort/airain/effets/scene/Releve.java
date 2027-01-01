package fr.chatmort.airain.effets.scene;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/** 2.0 : se fait passer pour l'écran pendant qu'une créature se dessine, et retient où sont les facettes de son corps (fissures et visages du Chœur). */
final class Releve implements MultiBufferSource, VertexConsumer {
	float[] q = new float[SceneChoeur.FACE * 512];
	int n;
	private final float[] c = new float[12];
	private int k;
	private boolean note;
	private RenderType corps;

	void vider() { n = 0; k = 0; corps = null; note = false; }
	/** Seulement la première couche du corps : ni le nom au-dessus de la tête, ni les lueurs posées par-dessus. */
	@Override public VertexConsumer getBuffer(RenderType t) { note = t.toString().startsWith("RenderType[entity") && (corps == null || corps == t); if (note) corps = t; k = 0; return this; }
	@Override public VertexConsumer addVertex(float x, float y, float z) { if (note) { c[k * 3] = x; c[k * 3 + 1] = y; c[k * 3 + 2] = z; } return this; }
	@Override public VertexConsumer setNormal(float x, float y, float z) {
		if (!note || ++k < 4) return this; k = 0; if (n > SceneChoeur.FACE * 4000) return this;
		if (n + SceneChoeur.FACE > q.length) q = java.util.Arrays.copyOf(q, q.length * 2);
		float l = (float) Math.sqrt(x * x + y * y + z * z); if (l < 1e-4f) return this;
		System.arraycopy(c, 0, q, n, 12); q[n + 12] = x / l; q[n + 13] = y / l; q[n + 14] = z / l; n += SceneChoeur.FACE; return this;
	}
	@Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
	@Override public VertexConsumer setUv(float u, float v) { return this; }
	@Override public VertexConsumer setUv1(int u, int v) { return this; }
	@Override public VertexConsumer setUv2(int u, int v) { return this; }
}

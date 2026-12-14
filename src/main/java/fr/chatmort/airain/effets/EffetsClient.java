package fr.chatmort.airain.effets;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Rendu des particules du mod (côté client). */
public final class EffetsClient {
	private EffetsClient() {}

	public static void fournisseurs(RegisterParticleProvidersEvent e) {
		e.registerSpriteSet(Effets.ETINCELLE.get(), s -> new Fabrique(s, Genre.ETINCELLE));
		e.registerSpriteSet(Effets.VAPEUR.get(), s -> new Fabrique(s, Genre.VAPEUR));
		e.registerSpriteSet(Effets.GOUTTE.get(), s -> new Fabrique(s, Genre.GOUTTE));
		e.registerSpriteSet(Effets.BULLE.get(), s -> new Fabrique(s, Genre.BULLE));
	}

	enum Genre { ETINCELLE, VAPEUR, GOUTTE, BULLE }

	record Fabrique(SpriteSet sprites, Genre genre) implements ParticleProvider<SimpleParticleType> {
		@Override
		public Particle createParticle(SimpleParticleType t, ClientLevel l, double x, double y, double z, double vx, double vy, double vz) {
			return new Eclat(l, x, y, z, vx, vy, vz, sprites, genre);
		}
	}

	static class Eclat extends TextureSheetParticle {
		private final SpriteSet sprites;
		private final Genre genre;
		private final float taille0;

		Eclat(ClientLevel l, double x, double y, double z, double vx, double vy, double vz, SpriteSet s, Genre g) {
			super(l, x, y, z, 0, 0, 0);
			this.sprites = s; this.genre = g;
			xd = vx; yd = vy; zd = vz;
			switch (g) {
				case ETINCELLE -> { lifetime = 10 + random.nextInt(12); gravity = 0.9f; friction = 0.94f; quadSize = 0.06f + random.nextFloat() * 0.05f; hasPhysics = true; }
				case VAPEUR -> { lifetime = 28 + random.nextInt(20); gravity = -0.04f; friction = 0.92f; quadSize = 0.18f + random.nextFloat() * 0.12f; hasPhysics = false; }
				case GOUTTE -> { lifetime = 20 + random.nextInt(10); gravity = 1.1f; friction = 0.98f; quadSize = 0.07f; hasPhysics = true; }
				case BULLE -> { lifetime = 18 + random.nextInt(16); gravity = -0.35f; friction = 0.9f; quadSize = 0.05f + random.nextFloat() * 0.04f; hasPhysics = false; }
			}
			taille0 = quadSize;
			setSpriteFromAge(s);
		}

		@Override
		public void tick() {
			super.tick();
			if (removed) return;
			setSpriteFromAge(sprites);
			float t = (float) age / lifetime;
			switch (genre) {
				case ETINCELLE -> { quadSize = taille0 * (1 - t * 0.8f); if (onGround) { xd *= 0.6; zd *= 0.6; } }
				case VAPEUR -> { quadSize = taille0 * (1 + t * 2.2f); alpha = 0.75f * (1 - t); }
				case GOUTTE -> { if (onGround) remove(); }
				case BULLE -> { xd += (random.nextFloat() - 0.5f) * 0.01f; zd += (random.nextFloat() - 0.5f) * 0.01f; }
			}
		}

		/** Étincelles, gouttes et bulles brillent dans le noir ; la vapeur prend la lumière du lieu, un peu éclaircie. */
		@Override
		public int getLightColor(float pt) {
			if (genre == Genre.VAPEUR) return Math.max(super.getLightColor(pt), 0x00A000A0);
			return 0x00F000F0;
		}

		@Override
		public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
	}
}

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
		e.registerSpriteSet(Effets.PAILLETTE.get(), s -> new Fabrique(s, Genre.PAILLETTE));
		e.registerSpriteSet(Effets.FUMEE_ECHO.get(), s -> new Fabrique(s, Genre.FUMEE_ECHO));
		e.registerSpriteSet(Effets.AUBE.get(), s -> new Fabrique(s, Genre.AUBE));
	}

	/** 2.0 : au repos, en main : paillettes d'or autour des armes impériales et des sceptres, fumée cyan autour de celles de l'Écho. */
	public static void auras(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
		var mc = net.minecraft.client.Minecraft.getInstance();
		if (mc.level == null || mc.isPaused()) return;
		var r = mc.level.random;
		for (var p : mc.level.players()) {
			var it = p.getMainHandItem().getItem();
			fr.chatmort.airain.armure.Lignee l = null;
			if (it instanceof fr.chatmort.airain.armure.ArmeItem a && a.palier == 2) l = a.lignee;
			else if (it instanceof fr.chatmort.airain.armure.PiocheItem a && a.palier == 2) l = a.lignee;
			else if (it instanceof fr.chatmort.airain.armure.SceptreItem a) l = a.lignee;
			if (l == null || p.isInvisible() || p == mc.player && mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() == p) continue;   // pas devant ses propres yeux
			if (r.nextInt(l == fr.chatmort.airain.armure.Lignee.ECHO ? 4 : 5) != 0) continue;
			// à hauteur de la main droite, un peu devant et sur le côté
			double a = Math.toRadians(p.yBodyRot);
			double x = p.getX() - Math.cos(a) * 0.4 - Math.sin(a) * 0.2, z = p.getZ() - Math.sin(a) * 0.4 + Math.cos(a) * 0.2;
			double y = p.getY() + p.getBbHeight() * 0.5;
			if (l == fr.chatmort.airain.armure.Lignee.ECHO)
				mc.level.addParticle(Effets.FUMEE_ECHO.get(), x + (r.nextDouble() - .5) * .3, y + r.nextDouble() * .6, z + (r.nextDouble() - .5) * .3, 0, 0.01, 0);
			else
				mc.level.addParticle(Effets.PAILLETTE.get(), x + (r.nextDouble() - .5) * .5, y + r.nextDouble() * .8, z + (r.nextDouble() - .5) * .5, 0, 0.005, 0);
		}
	}

	enum Genre { ETINCELLE, VAPEUR, GOUTTE, BULLE, PAILLETTE, FUMEE_ECHO, AUBE }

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
				case PAILLETTE -> { lifetime = 24 + random.nextInt(20); gravity = -0.01f; friction = 0.9f; quadSize = 0.03f + random.nextFloat() * 0.025f; hasPhysics = false; }
				case FUMEE_ECHO -> { lifetime = 22 + random.nextInt(16); gravity = -0.02f; friction = 0.9f; quadSize = 0.08f + random.nextFloat() * 0.06f; hasPhysics = false; setColor(0.25f, 0.9f, 0.95f); }
				case AUBE -> { lifetime = 16 + random.nextInt(14); gravity = 0.15f; friction = 0.93f; quadSize = 0.05f + random.nextFloat() * 0.05f; hasPhysics = false;
					if (random.nextBoolean()) setColor(1f, 0.62f, 0.72f); else setColor(1f, 0.72f, 0.42f); }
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
				case PAILLETTE -> alpha = 0.5f + 0.5f * (float) Math.sin(age * 0.9f);          // scintille
				case FUMEE_ECHO -> { quadSize = taille0 * (1 + t * 1.5f); alpha = 0.8f * (1 - t); }
				case AUBE -> { alpha = 1 - t; xd += (random.nextFloat() - 0.5f) * 0.006f; }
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

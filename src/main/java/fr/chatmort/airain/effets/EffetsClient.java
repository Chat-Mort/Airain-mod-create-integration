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
		e.registerSpriteSet(Effets.SUIE.get(), s -> new Fabrique(s, Genre.SUIE));
		e.registerSpriteSet(Effets.COPEAU.get(), s -> new Fabrique(s, Genre.COPEAU));
		e.registerSpriteSet(Effets.FLAMMECHE.get(), s -> new Fabrique(s, Genre.FLAMMECHE));
		e.registerSpriteSet(Effets.RUNE.get(), s -> new Fabrique(s, Genre.RUNE));
		e.registerSpriteSet(Effets.PHALENE.get(), s -> new Fabrique(s, Genre.PHALENE));
		e.registerSpriteSet(Effets.ECLAT_LUNE.get(), s -> new Fabrique(s, Genre.ECLAT_LUNE));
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

	enum Genre { ETINCELLE, VAPEUR, GOUTTE, BULLE, PAILLETTE, FUMEE_ECHO, AUBE, SUIE, COPEAU, FLAMMECHE, RUNE, PHALENE, ECLAT_LUNE }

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
		/** 1.99.26 : variante (rouage ou limaille, langue ou braise, signe de la rune), phase du mouvement, et trajet de la rune qui vole. */
		private int sorte; private final float phase = random.nextFloat() * 6.28f; private double[] vol;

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
				case SUIE -> { lifetime = 36 + random.nextInt(24); gravity = -0.05f; friction = 0.94f; quadSize = 0.12f + random.nextFloat() * 0.07f; hasPhysics = false; }
				case COPEAU -> { sorte = random.nextInt(4) == 0 ? 0 : 1; lifetime = sorte == 0 ? 18 + random.nextInt(10) : 8 + random.nextInt(8); gravity = 0.8f; friction = 0.94f; quadSize = sorte == 0 ? 0.09f + random.nextFloat() * 0.04f : 0.1f; hasPhysics = true; yd += 0.06 + random.nextDouble() * 0.08; xd += (random.nextDouble() - .5) * .06; zd += (random.nextDouble() - .5) * .06; }
				case FLAMMECHE -> { sorte = random.nextInt(3) == 0 ? 1 : 0; lifetime = sorte == 0 ? 14 + random.nextInt(7) : 24 + random.nextInt(14); gravity = sorte == 0 ? -0.01f : -0.06f; friction = 0.93f; quadSize = sorte == 0 ? 0.13f + random.nextFloat() * 0.05f : 0.15f; hasPhysics = false; }
				case RUNE -> { sorte = random.nextInt(6); lifetime = 34 + random.nextInt(16); gravity = -0.01f; friction = 0.92f; quadSize = 0.13f + random.nextFloat() * 0.04f; hasPhysics = false;
					if (vx * vx + vy * vy + vz * vz > .06) { vol = new double[] {x + vx, y + vy, z + vz, x, y, z}; xd = yd = zd = 0; gravity = 0; setPos(vol[0], vol[1], vol[2]); xo = vol[0]; yo = vol[1]; zo = vol[2]; } else yd += .012; }
				case PHALENE -> { lifetime = 50 + random.nextInt(25); gravity = 0; friction = 0.9f; quadSize = 0.13f + random.nextFloat() * 0.05f; hasPhysics = false; }
				case ECLAT_LUNE -> { lifetime = 26 + random.nextInt(20); gravity = -0.01f; friction = 0.91f; quadSize = 0.08f + random.nextFloat() * 0.05f; hasPhysics = false; }
			}
			taille0 = quadSize;
			image();
		}
		/** L'image de l'instant : selon l'âge, ou selon le mouvement (rouage, ailes, cristal). */
		private void image() {
			float t = (float) age / lifetime;
			switch (genre) {
				case COPEAU -> setSprite(sprites.get(sorte == 1 ? 4 : new int[] {0, 1, 2, 3, 2, 1}[Math.floorMod(age + (int) phase, 6)], 4));
				case FLAMMECHE -> setSprite(sprites.get(sorte == 1 ? 6 : Math.min(5, (int) (t * 6)), 6));
				case RUNE -> setSprite(sprites.get(sorte * 5 + Math.min(4, (int) (t / .09f)), 29));
				case PHALENE -> setSprite(sprites.get(Math.min(3, (int) (4 * Math.abs(Math.sin(age * .45f + phase)))), 3));
				case ECLAT_LUNE -> setSprite(sprites.get((age / 2 + (int) phase) % 6, 5));
				default -> setSpriteFromAge(sprites);
			}
		}

		@Override
		public void tick() {
			super.tick();
			if (removed) return;
			image();
			float t = (float) age / lifetime;
			switch (genre) {
				case ETINCELLE -> { quadSize = taille0 * (1 - t * 0.8f); if (onGround) { xd *= 0.6; zd *= 0.6; } }
				case VAPEUR -> { quadSize = taille0 * (1 + t * 2.2f); alpha = 0.75f * (1 - t); }
				case GOUTTE -> { if (onGround) remove(); }
				case BULLE -> { xd += (random.nextFloat() - 0.5f) * 0.01f; zd += (random.nextFloat() - 0.5f) * 0.01f; }
				case PAILLETTE -> alpha = 0.5f + 0.5f * (float) Math.sin(age * 0.9f);          // scintille
				case FUMEE_ECHO -> { quadSize = taille0 * (1 + t * 1.5f); alpha = 0.8f * (1 - t); }
				case AUBE -> { alpha = 1 - t; xd += (random.nextFloat() - 0.5f) * 0.006f; }
				case SUIE -> { quadSize = taille0 * (1 + 1.9f * t); alpha = t < .1f ? t * 10 : 1 - (float) Math.pow(t, 1.6); xd += Math.sin(age * .2f + phase) * .0012; }
				case COPEAU -> { alpha = 1 - t * t * t; if (onGround) { xd *= .6; zd *= .6; } }
				case FLAMMECHE -> { if (sorte == 1) { float c = .7f + .3f * (float) Math.sin(age * .9f + phase); setColor(c, c * (1 - .6f * t), c * (1 - .6f * t)); alpha = 1 - t * t; xd += Math.sin(age * .3f + phase) * .002; } else alpha = t > .7f ? (1 - t) / .3f : 1; }
				case RUNE -> { alpha = t > .7f ? (1 - t) / .3f : 1; if (vol != null) { double k = t * t * (3 - 2 * t); setPos(vol[0] + (vol[3] - vol[0]) * k, vol[1] + (vol[4] - vol[1]) * k + .25 * Math.sin(k * Math.PI), vol[2] + (vol[5] - vol[2]) * k); } }
				case PHALENE -> { alpha = Math.min(1, Math.min(t / .12f, (1 - t) / .25f)); xd += Math.cos(age * .16f + phase) * .004; zd += Math.sin(age * .13f + phase * 2) * .004; yd += .0025 + Math.sin(age * .45f + phase) * .002; }
				case ECLAT_LUNE -> { alpha = Math.min(1, (1 - t) * 3); quadSize = taille0 * (float) Math.sin(Math.min(1, t * 1.3f) * Math.PI * .9 + .1) + .01f; }
			}
		}

		/** Étincelles, gouttes et bulles brillent dans le noir ; la vapeur prend la lumière du lieu, un peu éclaircie. */
		@Override
		public int getLightColor(float pt) {
			if (genre == Genre.VAPEUR || genre == Genre.SUIE && age > lifetime * .35f) return Math.max(super.getLightColor(pt), 0x00A000A0);
			return 0x00F000F0;
		}

		@Override
		public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
	}
}

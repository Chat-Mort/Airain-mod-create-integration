package fr.chatmort.airain.fonderie;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.chatmort.airain.AirainPartials;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** 1.76 : globe du voyant, teinté de la couleur de l'état, avec son effet (fixe, clignotant lent ou rapide, pulsé). */
public class VoyantRendu implements BlockEntityRenderer<Voyant.BE> {
	public VoyantRendu(BlockEntityRendererProvider.Context c) {}

	/** Éclat de l'effet à l'instant t (en ticks), de 0 (éteint) à 1. */
	public static float eclat(int effet, double t) {
		return switch (effet) {
			case Voyant.ETEINT -> 0;
			case Voyant.LENT -> carre(t % 40, 20, 3);
			case Voyant.RAPIDE -> carre(t % 12, 6, 1.5);
			case Voyant.PULSE -> (float) (0.3 + 0.7 * (0.5 + 0.5 * Math.sin(t * Math.PI * 2 / 40)));
			default -> 1;
		};
	}
	/** 2.0 : créneau aux bords adoucis (le filament monte et descend en « montee » ticks). */
	private static float carre(double t, double haut, double montee) {
		double a = Math.min(t / montee, (haut - t) / montee);
		if (t >= haut) a = -Math.min((t - haut) / montee, 1);
		return (float) Math.max(0, Math.min(1, a));
	}

	/** Couleur du globe : allumé à l'éclat donné, ou verre sombre éteint. */
	public static int teinte(int couleur, float e) {
		int c = Voyant.COULEURS[couleur], r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
		float k = 0.22f + 0.78f * e;
		return (int) (r * k) << 16 | (int) (g * k) << 8 | (int) (b * k);
	}

	@Override
	public void render(Voyant.BE be, float pt, PoseStack ms, MultiBufferSource buf, int lum, int ov) {
		if (be.getLevel() == null) return;
		BlockState s = be.getBlockState();
		int k = Math.max(0, Math.min(2, be.etat));
		float e = eclat(be.effet[k], fr.chatmort.airain.effets.Temps.fluide(be.getLevel(), pt));
		int c0 = teinte(be.couleur[k], e);
		// 2.0 : changement d'état en fondu (la couleur passe, ne saute pas)
		int c = (int) fr.chatmort.airain.effets.Ressort.fondu(be, 0, c0 >> 16 & 255, 14) << 16 | (int) fr.chatmort.airain.effets.Ressort.fondu(be, 1, c0 >> 8 & 255, 14) << 8
			| (int) fr.chatmort.airain.effets.Ressort.fondu(be, 2, c0 & 255, 14);
		ms.pushPose();
		ControleRendu.tourner(ms, s);
		CachedBuffers.partial(Voyant.Bloc.mural(s) ? AirainPartials.GLOBE_MUR : AirainPartials.GLOBE_SOL, s)
			.light(e > 0.05f ? LightTexture.FULL_BRIGHT : lum).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255)
			.renderInto(ms, buf.getBuffer(RenderType.cutout()));
		ms.popPose();
		// 1.89 : pastille du curseur lié, au coin de la platine
		if (be.lienPupitre != null) {
			ms.pushPose();
			ControleRendu.tourner(ms, s);
			if (Voyant.Bloc.mural(s)) ms.translate(11.8f / 16, 12.2f / 16, 15.4f / 16);
			else { ms.translate(11.8f / 16, 0, 11.8f / 16); ms.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90)); ms.translate(0, 0, -0.5f / 16); }
			ControleRendu.pastille(ms, buf, be.lienPupitre.getInt("curseur"), lum);
			ms.popPose();
		}
	}
}

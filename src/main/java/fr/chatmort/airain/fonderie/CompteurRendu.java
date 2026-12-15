package fr.chatmort.airain.fonderie;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fr.chatmort.airain.AirainPartials;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** 1.77 : compteur de cadence : total et cadence écrits dans la fenêtre (côté est du modèle), aiguille du cadran (côté ouest). */
public class CompteurRendu implements BlockEntityRenderer<Compteur.BE> {
	public CompteurRendu(BlockEntityRendererProvider.Context c) {}

	/** Repère du modèle (avant au nord) : même rotation que l'état du bloc (y puis x). */
	static void tourner(PoseStack ms, BlockState s) {
		Direction f = s.getValue(Compteur.FACING);
		ms.translate(0.5, 0.5, 0.5);
		switch (f) {
			case EAST -> ms.mulPose(Axis.YP.rotationDegrees(-90));
			case SOUTH -> ms.mulPose(Axis.YP.rotationDegrees(-180));
			case WEST -> ms.mulPose(Axis.YP.rotationDegrees(-270));
			case UP -> ms.mulPose(Axis.XP.rotationDegrees(-270));
			case DOWN -> ms.mulPose(Axis.XP.rotationDegrees(-90));
			default -> {}
		}
		ms.translate(-0.5, -0.5, -0.5);
	}

	@Override
	public void render(Compteur.BE be, float pt, PoseStack ms, MultiBufferSource buf, int lum, int ov) {
		BlockState s = be.getBlockState();
		boolean f = be.fluideAffiche();
		long total = f ? be.fluide : be.objets, cad = f ? be.cadenceF : be.cadenceO;
		ms.pushPose();
		tourner(ms, s);
		// aiguille : de -135° (rien) à +135° (10 000 par minute et plus), échelle logarithmique
		float a = -135 + 270 * fr.chatmort.airain.effets.Ressort.aiguille(be, 0, (float) Math.min(1, Math.log10(1 + cad) / 4));   // 2.0 : aiguille amortie
		ms.pushPose();
		// vu de l'ouest, l'angle positif tourne dans le sens horaire
		ms.translate(1.25 / 16, 8 / 16f, 8 / 16f); ms.mulPose(Axis.XP.rotationDegrees(a)); ms.translate(-1.25 / 16, -8 / 16f, -8 / 16f);
		CachedBuffers.partial(AirainPartials.AIGUILLE_COMPTEUR, s).light(lum).renderInto(ms, buf.getBuffer(RenderType.cutout()));
		ms.popPose();
		// fenêtre : face est (x = 14,5), centre (y 7, z 8) ; texte lisible de l'est
		Font font = Minecraft.getInstance().font;
		String l1 = Compteur.nombre(total) + (f ? " mB" : ""), l2 = Compteur.nombre(cad) + "/min";
		ms.translate(14.52 / 16, 9.0 / 16, 8 / 16f);
		ms.mulPose(Axis.YP.rotationDegrees(90));
		float largeur = 6.0f / 16, haut = 4.2f / 16;
		float sc = Math.min(haut / 19f, largeur / Math.max(font.width(l1), font.width(l2)));
		ms.scale(sc, -sc, sc);
		int l = LightTexture.FULL_BRIGHT;
		font.drawInBatch(l1, -font.width(l1) / 2f, 1, 0xFFECE6D6, false, ms.last().pose(), buf, Font.DisplayMode.POLYGON_OFFSET, 0, l);
		font.drawInBatch(l2, -font.width(l2) / 2f, 11, 0xFFE8B84A, false, ms.last().pose(), buf, Font.DisplayMode.POLYGON_OFFSET, 0, l);
		ms.popPose();
	}
}

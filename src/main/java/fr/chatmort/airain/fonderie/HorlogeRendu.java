package fr.chatmort.airain.fonderie;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fr.chatmort.airain.AirainPartials;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** 1.76 : aiguilles de l'horloge de gare, sur les deux cadrans, à l'heure du jeu (mouvement continu). */
public class HorlogeRendu implements BlockEntityRenderer<Horloge.BE> {
	public HorlogeRendu(BlockEntityRendererProvider.Context c) {}
	@Override
	public void render(Horloge.BE be, float pt, PoseStack ms, MultiBufferSource buf, int lum, int ov) {
		if (be.getLevel() == null) return;
		BlockState s = be.getBlockState();
		// figée : les aiguilles restent sur l'heure gravée dans le gabarit (4 h 12 dans la cité)
		double h = be.figee >= 0 ? be.figee : Horloge.heures(be.getLevel().getDayTime()) + pt / 1000.0;
		float aH = (float) ((h % 12) * 30), aM = (float) ((h % 1) * 360);
		VertexConsumer vc = buf.getBuffer(RenderType.cutout());
		for (int face = 0; face < 2; face++) {
			ms.pushPose();
			ControleRendu.tourner(ms, s);
			// la seconde face : demi-tour autour de l'axe vertical du bloc
			if (face == 1) { ms.translate(0.5, 0, 0.5); ms.mulPose(Axis.YP.rotationDegrees(180)); ms.translate(-0.5, 0, -0.5); }
			aiguille(ms, vc, s, lum, AirainPartials.HEURE_GARE, aH);
			aiguille(ms, vc, s, lum, AirainPartials.MINUTE_GARE, aM);
			ms.popPose();
		}
	}
	/** Rotation autour de l'axe du cadran (pivot 8 ; 7), dans le sens horaire vu de face. */
	private static void aiguille(PoseStack ms, VertexConsumer vc, BlockState s, int lum, dev.engine_room.flywheel.lib.model.baked.PartialModel p, float a) {
		ms.pushPose();
		ms.translate(8 / 16f, 7 / 16f, 0); ms.mulPose(Axis.ZP.rotationDegrees(a)); ms.translate(-8 / 16f, -7 / 16f, 0);
		CachedBuffers.partial(p, s).light(lum).renderInto(ms, vc);
		ms.popPose();
	}
}

package fr.chatmort.airain.armure;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * Les armures sacrée et runique en relief : l'armure peinte d'origine, et par-dessus de vraies pièces en volume
 * (épaulières, col, ceinture, tassettes). Un modèle par pièce, sur une seule texture de 128 x 128.
 */
public final class ReliefModele {
	private ReliefModele() {}
	/** Sacrée 1 à 3, puis runique 1 à 3 : plastron, jambières, bottes. */
	public static final ModelLayerLocation[] COUCHES = new ModelLayerLocation[6];
	static {
		for (int i = 0; i < 6; i++)
			COUCHES[i] = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("airain", (i < 3 ? "sacree_" : "runique_") + new String[] {"plastron", "jambieres", "bottes"}[i % 3]), "main");
	}

	public static LayerDefinition creer(int k) {
		int piece = k % 3 + 1;
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition r = mesh.getRoot();
		CubeDeformation un = new CubeDeformation(1f), demi = new CubeDeformation(.5f), pied = new CubeDeformation(.9f);
		Map<String, CubeListBuilder> c = new HashMap<>();
		for (String n : new String[] {"head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"}) c.put(n, CubeListBuilder.create());
		switch (piece) {
			case 1 -> {
				c.get("body").texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4, un);
				c.get("right_arm").texOffs(40, 16).addBox(-3, -2, -2, 4, 12, 4, un);
				c.get("left_arm").texOffs(40, 16).mirror().addBox(-1, -2, -2, 4, 12, 4, un).mirror(false);
			}
			case 2 -> {
				c.get("body").texOffs(16, 48).addBox(-4, 0, -2, 8, 12, 4, demi);
				c.get("right_leg").texOffs(0, 48).addBox(-2, 0, -2, 4, 12, 4, demi);
				c.get("left_leg").texOffs(0, 48).mirror().addBox(-2, 0, -2, 4, 12, 4, demi).mirror(false);
			}
			default -> {
				c.get("right_leg").texOffs(0, 16).addBox(-2, 0, -2, 4, 12, 4, pied);
				c.get("left_leg").texOffs(0, 16).mirror().addBox(-2, 0, -2, 4, 12, 4, pied).mirror(false);
			}
		}
		Map<String, PartDefinition> p = new HashMap<>();
		c.forEach((n, b) -> p.put(n, r.addOrReplaceChild(n, b, switch (n) {
			case "right_arm" -> PartPose.offset(-5, 2, 0);
			case "left_arm" -> PartPose.offset(5, 2, 0);
			case "right_leg" -> PartPose.offset(-1.9f, 12, 0);
			case "left_leg" -> PartPose.offset(1.9f, 12, 0);
			default -> PartPose.ZERO;
		})));
		int i = 0;
		for (ReliefGeo.Piece q : k < 3 ? ReliefGeo.SACRED : ReliefGeo.RUNIC) {
			if (q.piece() != piece) continue;
			float[] v = q.v();
			p.get(q.partie()).addOrReplaceChild("relief_" + i++, CubeListBuilder.create().texOffs((int) v[6], (int) v[7]).addBox(v[0], v[1], v[2], v[3], v[4], v[5]),
				PartPose.offsetAndRotation(v[8], v[9], v[10], v[11], v[12], v[13]));
		}
		return LayerDefinition.create(mesh, 128, 128);
	}

	public static IClientItemExtensions extension(int k) {
		return new IClientItemExtensions() {
			private HumanoidModel<LivingEntity> modele;

			@Override
			public HumanoidModel<?> getHumanoidArmorModel(LivingEntity e, ItemStack pile, EquipmentSlot emplacement, HumanoidModel<?> original) {
				if (modele == null) modele = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(COUCHES[k]));
				return modele;
			}
		};
	}
}

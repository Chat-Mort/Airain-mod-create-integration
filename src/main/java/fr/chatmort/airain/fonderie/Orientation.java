package fr.chatmort.airain.fonderie;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Rotation et miroir génériques pour les blocs du mod qui n'en définissent pas (retour du test en jeu, 3 déc. 2026 :
 * dans les structures tournées, appliques, rambardes, horloges, plaques... gardaient leur orientation d'origine).
 * Tourne : les propriétés de direction (FACING...), les axes x/z, les propriétés nommées par un côté (north, frame_east...)
 * et les flèches à 8 directions des poteaux indicateurs.
 */
public final class Orientation {
	private Orientation() {}
	private static final String[] COTES = {"north", "east", "south", "west"};

	// ------------------------------------------------------------------ rotation
	public static BlockState tourner(BlockState s, Rotation r) {
		if (r == Rotation.NONE) return s;
		BlockState t = s;
		for (Property<?> p : s.getProperties()) {
			if (p instanceof DirectionProperty dp) {
				Direction d = s.getValue(dp);
				if (d.getAxis().isHorizontal() && dp.getPossibleValues().contains(r.rotate(d))) t = t.setValue(dp, r.rotate(d));
			} else if (p.getValueClass() == Direction.Axis.class && r != Rotation.CLOCKWISE_180) {
				t = axe(t, s, p);
			} else if (p.getValueClass() == fr.chatmort.airain.atelier.Borne.Dir8.class) {
				t = fleche(t, s, p, rang -> (rang + 2 * r.ordinal()) & 7);
			}
		}
		// propriétés nommées par un côté : la valeur du côté d part vers le côté tourné
		return cotes(t, s, d -> r.rotate(d));
	}

	// ------------------------------------------------------------------ miroir
	public static BlockState refleter(BlockState s, Mirror m) {
		if (m == Mirror.NONE) return s;
		BlockState t = s;
		for (Property<?> p : s.getProperties()) {
			if (p instanceof DirectionProperty dp) {
				Direction d = s.getValue(dp);
				if (d.getAxis().isHorizontal() && dp.getPossibleValues().contains(m.mirror(d))) t = t.setValue(dp, m.mirror(d));
			} else if (p.getValueClass() == fr.chatmort.airain.atelier.Borne.Dir8.class) {
				// LEFT_RIGHT : nord <-> sud ; FRONT_BACK : est <-> ouest
				t = fleche(t, s, p, rang -> m == Mirror.LEFT_RIGHT ? (4 - rang) & 7 : (8 - rang) & 7);
			}
		}
		return cotes(t, s, m::mirror);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static BlockState axe(BlockState t, BlockState s, Property p) {
		Direction.Axis a = (Direction.Axis) s.getValue(p);
		Direction.Axis b = a == Direction.Axis.X ? Direction.Axis.Z : a == Direction.Axis.Z ? Direction.Axis.X : a;
		return p.getPossibleValues().contains(b) ? t.setValue(p, (Comparable) b) : t;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static BlockState fleche(BlockState t, BlockState s, Property p, java.util.function.IntUnaryOperator f) {
		fr.chatmort.airain.atelier.Borne.Dir8 v = (fr.chatmort.airain.atelier.Borne.Dir8) s.getValue(p);
		if (v == fr.chatmort.airain.atelier.Borne.Dir8.AUCUNE) return t;
		return t.setValue(p, (Comparable) fr.chatmort.airain.atelier.Borne.Dir8.values()[1 + f.applyAsInt(v.rang())]);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static BlockState cotes(BlockState t, BlockState s, java.util.function.UnaryOperator<Direction> f) {
		// regroupe les propriétés par gabarit : "frame_north" -> "frame_%s"
		Map<String, Property<?>> parNom = new HashMap<>();
		for (Property<?> p : s.getProperties()) parNom.put(p.getName(), p);
		for (Property<?> p : s.getProperties()) {
			String n = p.getName();
			for (String c : COTES) {
				int i = indexMot(n, c);
				if (i < 0) continue;
				String gabarit = n.substring(0, i) + "%s" + n.substring(i + c.length());
				Direction d = Direction.byName(c);
				Property q = parNom.get(String.format(gabarit, f.apply(d).getName()));
				if (q != null && q.getValueClass() == p.getValueClass()) t = t.setValue(q, (Comparable) s.getValue(p));
				break;
			}
		}
		return t;
	}

	// le côté doit être un mot entier du nom (séparé par « _ »)
	private static int indexMot(String n, String mot) {
		int i = n.indexOf(mot);
		while (i >= 0) {
			boolean debut = i == 0 || n.charAt(i - 1) == '_', fin = i + mot.length() == n.length() || n.charAt(i + mot.length()) == '_';
			if (debut && fin) return i;
			i = n.indexOf(mot, i + 1);
		}
		return -1;
	}
}

package fr.chatmort.airain.armure;

/** Pièces en relief des armures sacrée et runique, tirées de la maquette validée. */
final class ReliefGeo {
	private ReliefGeo() {}
	/** piece : 1 plastron, 2 jambières, 3 bottes. v : x, y, z, largeur, hauteur, profondeur, u, v, pivot (3), rotation (3). */
	record Piece(int piece, String partie, float[] v) {}
	/** Armure sacrée : épaulières à deux lames, col, garde en croix, ceinture, tassettes, genouillères. */
	static final Piece[] SACRED = {
		new Piece(1, "left_arm", new float[] {-3.3f, -2.6f, -3.8f, 5.9f, 4.4f, 7.6f, 66, 2, 3, -1, 0, 0, 0, 0.244f}),
		new Piece(1, "left_arm", new float[] {-3.1f, 1.5f, -4.1f, 6.1f, 0.9f, 8.2f, 70, 22, 3, -1, 0, 0, 0, 0.244f}),
		new Piece(1, "left_arm", new float[] {-1.2f, -0.7f, -3.5f, 3.5f, 2.7f, 7, 86, 1, 3, 2, 0, 0, 0, 0.14f}),
		new Piece(1, "left_arm", new float[] {-1, 1.9f, -3.8f, 3.6f, 0.7f, 7.6f, 88, 18, 3, 2, 0, 0, 0, 0.14f}),
		new Piece(1, "left_arm", new float[] {-1.6f, -3.6f, -0.8f, 3.5f, 1.2f, 1.6f, 96, 24, 3, -1, 0, 0, 0, 0.244f}),
		new Piece(2, "left_leg", new float[] {-2.6f, -0.6f, -0.5f, 4, 4.8f, 0.9f, 102, 2, 1.1f, 1, -3.5f, 0.14f, 0, 0}),
		new Piece(2, "left_leg", new float[] {-2.8f, 3.9f, -0.7f, 4.4f, 0.8f, 1.2f, 99, 28, 1.1f, 1, -3.5f, 0.14f, 0, 0}),
		new Piece(3, "left_leg", new float[] {-1.5f, 5.7f, -4.1f, 3.4f, 2.7f, 1.3f, 95, 7, 0, 0, 0, 0, 0, 0}),
		new Piece(3, "left_leg", new float[] {-0.5f, 6.3f, -4.4f, 1.4f, 1.4f, 0.4f, 102, 24, 0, 0, 0, 0, 0, 0}),
		new Piece(1, "left_arm", new float[] {2.8f, 5.6f, -3.4f, 1.7f, 4.2f, 6.8f, 108, 0, 0, 0, 0, 0, 0, 0}),
		new Piece(1, "left_arm", new float[] {2.6f, 5.3f, -3.6f, 2.1f, 0.8f, 7.2f, 75, 20, 0, 0, 0, 0, 0, 0}),
		new Piece(1, "right_arm", new float[] {-2.6f, -2.6f, -3.8f, 5.9f, 4.4f, 7.6f, 83, 2, -3, -1, 0, 0, 0, -0.244f}),
		new Piece(1, "right_arm", new float[] {-3, 1.5f, -4.1f, 6.1f, 0.9f, 8.2f, 85, 22, -3, -1, 0, 0, 0, -0.244f}),
		new Piece(1, "right_arm", new float[] {-2.3f, -0.7f, -3.5f, 3.5f, 2.7f, 7, 106, 1, -3, 2, 0, 0, 0, -0.14f}),
		new Piece(1, "right_arm", new float[] {-2.6f, 1.9f, -3.8f, 3.6f, 0.7f, 7.6f, 68, 18, -3, 2, 0, 0, 0, -0.14f}),
		new Piece(1, "right_arm", new float[] {-1.9f, -3.6f, -0.8f, 3.5f, 1.2f, 1.6f, 106, 24, -3, -1, 0, 0, 0, -0.244f}),
		new Piece(2, "right_leg", new float[] {-1.4f, -0.6f, -0.5f, 4, 4.8f, 0.9f, 72, 2, -1.1f, 1, -3.5f, 0.14f, 0, 0}),
		new Piece(2, "right_leg", new float[] {-1.6f, 3.9f, -0.7f, 4.4f, 0.8f, 1.2f, 71, 28, -1.1f, 1, -3.5f, 0.14f, 0, 0}),
		new Piece(3, "right_leg", new float[] {-1.9f, 5.7f, -4.1f, 3.4f, 2.7f, 1.3f, 116, 7, 0, 0, 0, 0, 0, 0}),
		new Piece(3, "right_leg", new float[] {-0.9f, 6.3f, -4.4f, 1.4f, 1.4f, 0.4f, 123, 24, 0, 0, 0, 0, 0, 0}),
		new Piece(1, "right_arm", new float[] {-4.5f, 5.6f, -3.4f, 1.7f, 4.2f, 6.8f, 85, 0, 0, 0, 0, 0, 0, 0}),
		new Piece(1, "right_arm", new float[] {-4.7f, 5.3f, -3.6f, 2.1f, 0.8f, 7.2f, 99, 20, 0, 0, 0, 0, 0, 0}),
		new Piece(1, "body", new float[] {-4.6f, -1.2f, -4, 9.2f, 2.2f, 8.2f, 92, 4, 0, 0, 0, 0, 0, 0}),
		new Piece(1, "body", new float[] {-4.8f, -1.5f, -4.2f, 9.6f, 0.7f, 8.6f, 73, 16, 0, 0, 0, 0, 0, 0}),
		new Piece(2, "body", new float[] {-5.3f, 11.2f, -3.5f, 10.6f, 1.6f, 7, 83, 22, 0, 0, 0, 0, 0, 0}),
		new Piece(2, "body", new float[] {-1, 11, -3.9f, 2, 2, 0.5f, 73, 40, 0, 0, 0, 0, 0, 0}),
		new Piece(1, "body", new float[] {-0.6f, 1.2f, -3.5f, 1.2f, 8.8f, 0.5f, 83, 16, 0, 0, 0, 0, 0, 0}),
		new Piece(1, "body", new float[] {-1.8f, 3.4f, -3.6f, 3.6f, 1.3f, 0.5f, 97, 24, 0, 0, 0, 0, 0, 0}),
	};
	/** Armure runique : éclats flottants, écharpe de velours, losange, pans de tissu, brassards. */
	static final Piece[] RUNIC = {
		new Piece(1, "left_arm", new float[] {-3.2f, -2, -3.6f, 5.6f, 3.6f, 7.2f, 64, 0, 3, -1, 0, 0, 0, 0.175f}),
		new Piece(1, "left_arm", new float[] {-3, 1.4f, -3.8f, 5.6f, 0.7f, 7.6f, 65, 17, 3, -1, 0, 0, 0, 0.175f}),
		new Piece(1, "left_arm", new float[] {-0.8f, -3, -0.8f, 1.6f, 4.5f, 1.6f, 106, 33, 6.8f, -5, 0, 0, 0, 0.419f}),
		new Piece(1, "left_arm", new float[] {-0.5f, -1.6f, -0.6f, 1, 3, 1, 97, 36, 8.3f, -1, -1, 0, 0, 0.593f}),
		new Piece(1, "left_arm", new float[] {-0.4f, -2, -0.4f, 0.9f, 2.8f, 0.9f, 104, 36, 5.7f, -7, 2, 0, 0, 0.209f}),
		new Piece(2, "left_leg", new float[] {-1.2f, 0, -0.3f, 2.9f, 8.4f, 0.6f, 90, 54, 1.1f, 0.2f, -3.4f, 0.087f, 0, 0}),
		new Piece(2, "left_leg", new float[] {-1.4f, 8.1f, -0.5f, 3.3f, 0.8f, 0.9f, 88, 21, 1.1f, 0.2f, -3.4f, 0.087f, 0, 0}),
		new Piece(1, "left_arm", new float[] {2.8f, 6, -3.4f, 1.7f, 3.8f, 6.8f, 108, 0, 0, 0, 0, 0, 0, 0}),
		new Piece(1, "left_arm", new float[] {4.3f, 7, -0.7f, 0.6f, 1.6f, 1.4f, 113, 44, 0, 0, 0, 0, 0, 0}),
		new Piece(1, "right_arm", new float[] {-2.4f, -2, -3.6f, 5.6f, 3.6f, 7.2f, 78, 0, -3, -1, 0, 0, 0, -0.175f}),
		new Piece(1, "right_arm", new float[] {-2.6f, 1.4f, -3.8f, 5.6f, 0.7f, 7.6f, 80, 17, -3, -1, 0, 0, 0, -0.175f}),
		new Piece(1, "right_arm", new float[] {-0.8f, -3, -0.8f, 1.6f, 4.5f, 1.6f, 64, 33, -6.8f, -5, 0, 0, 0, -0.419f}),
		new Piece(1, "right_arm", new float[] {-0.5f, -1.6f, -0.6f, 1, 3, 1, 112, 36, -8.3f, -1, -1, 0, 0, -0.593f}),
		new Piece(1, "right_arm", new float[] {-0.5f, -2, -0.4f, 0.9f, 2.8f, 0.9f, 120, 36, -5.7f, -7, 2, 0, 0, -0.209f}),
		new Piece(2, "right_leg", new float[] {-1.7f, 0, -0.3f, 2.9f, 8.4f, 0.6f, 66, 54, -1.1f, 0.2f, -3.4f, 0.087f, 0, 0}),
		new Piece(2, "right_leg", new float[] {-1.9f, 8.1f, -0.5f, 3.3f, 0.8f, 0.9f, 65, 21, -1.1f, 0.2f, -3.4f, 0.087f, 0, 0}),
		new Piece(1, "right_arm", new float[] {-4.5f, 6, -3.4f, 1.7f, 3.8f, 6.8f, 85, 0, 0, 0, 0, 0, 0, 0}),
		new Piece(1, "right_arm", new float[] {-4.9f, 7, -0.7f, 0.6f, 1.6f, 1.4f, 70, 44, 0, 0, 0, 0, 0, 0}),
		new Piece(1, "body", new float[] {-5, -1.2f, -4.2f, 10, 2.6f, 8.6f, 68, 48, 0, 0, 0, 0, 0, 0}),
		new Piece(1, "body", new float[] {-5.2f, -1.3f, -4.4f, 10.4f, 0.7f, 9, 76, 16, 0, 0, 0, 0, 0, 0}),
		new Piece(2, "body", new float[] {-5.3f, 11.4f, -3.5f, 10.6f, 1.4f, 7, 83, 22, 0, 0, 0, 0, 0, 0}),
		new Piece(1, "body", new float[] {-0.9f, -1.6f, -0.6f, 1.8f, 3.2f, 1.1f, 93, 42, 0, 5, -3.5f, 0, 0, 0.785f}),
		new Piece(1, "body", new float[] {-1.8f, -2.5f, -0.2f, 3.6f, 5, 0.5f, 89, 0, 0, 5, -3.4f, 0, 0, 0.785f}),
	};
}

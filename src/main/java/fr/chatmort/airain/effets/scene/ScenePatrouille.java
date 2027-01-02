package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.V;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.ex;
import static fr.chatmort.airain.effets.scene.SceneTrone.halo;

import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/** 2.0 : la patrouille à pied (aperçu validé) : une fusée rouge monte derrière elle, éclate et l'éclaire de dos. Ni caméra ni blocage. Origine : le joueur, tourné vers la patrouille. */
public final class ScenePatrouille implements Scene {
	public static final float D = 6.4f, TE = 1.5f;
	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return D; }
	@Override public float voile(float t) { return .2f * S(0, 1.5f, t) * (1 - S(D - 1.2f, D, t)); }
	@Override public float secousse(float t) { return .06f * ex(t, TE, 5); }
	private static final float Z = 34; private static final Eclat[] E = new Eclat[90];
	static { Random R = new Random(43); for (int i = 0; i < 90; i++) { Vector3f v = V(R.nextFloat() - .5f, R.nextFloat() - .5f, R.nextFloat() - .5f).normalize().mul(5 + R.nextFloat() * 6); E[i] = new Eclat(TE, 0, 0, 0, 0, v.x, v.y, v.z, -3, 1 + R.nextFloat() * .8f, .1f, 1.2f); } }
	private static void fusee(float t, float b, Vector3f o) { if (t < TE) o.set(1 + .12f * sin(t * 9), b + L(1, 21, out(t / TE)), Z); else o.set(1 + .5f * sin(t), b + 21 - (t - TE) * 1.5f, Z); }
	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, k = ex(t, TE, 2.5f), al = S(TE, TE + .1f, t) * (1 - .35f * S(4, 5.2f, t)) * (1 - S(D - 1, D, t)), b0 = e.loin.y(1, Z), b = Float.isNaN(b0) ? 0 : b0; Vector3f p = new Vector3f(); fusee(t, b, p); float fin = 1 - S(D - 1, D, t);
		for (int i = -1; i < 2; i++) nappe(e, w, i * 12, 13, 15, 1, .165f, .1f, .3f * al + .3f * k); nappe(e, w, 0, 2, 15, 1, .165f, .1f, .16f * al + .2f * k);
		float l = t < TE ? 2 : 8 + 12 * k + .9f * sin(t * 31); halo(w, p.x, p.y, p.z, l, 1, .25f, .19f, .9f * fin); halo(w, p.x, p.y, p.z, l * 2.4f, 1, .2f, .12f, .22f * al); halo(w, p.x, p.y, p.z, t < TE ? .6f : 1.4f + 3 * k, 1, .94f, .88f, fin);
		trainee(w, (u, o) -> fusee(u, b, o), Math.max(0, t - (t < TE ? .9f : 1.4f)), t, 18, .28f, 1, .35f, .25f, .7f * fin);
		Vector3f A = new Vector3f(), B = new Vector3f(); for (Eclat q : E) { float a = t - q.t(); if (a <= 0 || a > q.vie()) continue; for (int i = 0; i < 2; i++) { float s = Math.max(0, a - i * .12f), d = (1 - exp(-q.f() * s)) / q.f(); (i == 0 ? A : B).set(1 + q.vx() * d, b + 21 + q.vy() * d - 1.5f * s * s, Z + q.vz() * d); } float g = 1 - a / q.vie(); w.ruban(B, A, .03f, .1f * (.4f + g), .3f * g, .06f * g, .03f * g, g, .8f * g, .7f * g); }
		SceneLargage.yeux(e, w, t, 2.6f, .15f);
	}
}

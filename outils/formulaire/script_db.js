// Enregistrement : une fiche par ligne dans la base du formulaire (collection « retours »), lue directement par Claude.
// Captures : stockées comme fichiers du formulaire, leurs identifiants rangés dans la fiche.
const ANCIEN = "inspection-airain-1.72.1";   // ancien enregistrement local (avant la base), repris au premier chargement
const LOCAL = "inspection-airain-local";      // secours si la base n'est pas joignable
const esc = s => String(s).replace(/[&<>"']/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
const id = (i, j) => "s" + i + "-" + j;
// clé stable d'une ligne (ne dépend pas de l'ordre des sections)
const cle = (i, j) => (S[i].t + "--" + S[i].l[j][0]).normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase()
 .replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "").slice(0, 150);
const IDS = {}; S.forEach((s, i) => s.l.forEach((l, j) => IDS[cle(i, j)] = id(i, j)));
const bonId = x => typeof x === "string" && /^[A-Za-z0-9_.:~@+-]{1,200}$/.test(x);
let etat = {}; let filtre = "all"; let db = null, assets = null;
try { etat = JSON.parse(localStorage.getItem(LOCAL) || "{}"); } catch (e) { etat = {}; }
let ancien = {}; try { ancien = JSON.parse(localStorage.getItem(ANCIEN) || "{}"); } catch (e) { ancien = {}; }
for (const k in ancien) if (!etat[k] && (ancien[k].v || ancien[k].n)) etat[k] = {v: ancien[k].v, n: ancien[k].n, photos: []};
const garderLocal = () => { try { localStorage.setItem(LOCAL, JSON.stringify(etat)); } catch (e) {} };

document.getElementById("sections").innerHTML = S.map((s, i) => `
 <details class="sec" ${i === 0 ? "open" : ""} data-s="${i}">
  <summary><span class="vis"></span><span class="plaque">${esc(s.t)}</span><span class="etat" id="et${i}"></span></summary>
  ${s.n ? `<p class="note-sec">${esc(s.n)}</p>` : ""}
  ${s.l.map((l, j) => `
  <div class="item" id="${id(i, j)}">
   <div><h3>${esc(l[0])}</h3>${l[1] ? `<p>${esc(l[1])}</p>` : ""}</div>
   <div class="choix" role="group" aria-label="${esc(l[0])}">
    <button class="ok" data-v="ok" aria-pressed="false">OK</button>
    <button class="ko" data-v="ko" aria-pressed="false">À revoir</button>
    <button class="nv" data-v="nv" aria-pressed="false">Pas vu</button>
   </div>
   <textarea aria-label="Note : ${esc(l[0])}" placeholder="Ce qui ne va pas, où, comment le reproduire… (Ctrl+V pour coller une capture)"></textarea>
   <div class="pj"><div class="vignettes" style="display:contents"></div>
    <label class="ajout" hidden><input type="file" accept="image/*" multiple style="position:absolute;opacity:0;width:1px;height:1px">📎 Ajouter une capture</label>
    <span class="pjmsg" role="status"></span></div>
  </div>`).join("")}
 </details>`).join("");

const grad = document.getElementById("grad");
grad.innerHTML = Array.from({length: 11}, (_, k) => { const a = (-225 + k * 27) * Math.PI / 180;
 return `<line x1="${85 + 52 * Math.cos(a)}" y1="${85 + 52 * Math.sin(a)}" x2="${85 + 60 * Math.cos(a)}" y2="${85 + 60 * Math.sin(a)}"/>`; }).join("");

function vignettes(el, e) {
 const v = el.querySelector(".vignettes"); const ph = (e.photos || []).filter(bonId);
 const sig = ph.join(",");
 if (v.dataset.sig === sig) return; v.dataset.sig = sig;
 v.innerHTML = ph.map(p => `<span class="vignette"><a href="/_blob/${esc(p)}" target="_blank" rel="noopener"><img src="/_blob/${esc(p)}" alt="Capture"></a><button data-suppr="${esc(p)}" aria-label="Retirer la capture">×</button></span>`).join("");
}
function maj() {
 let total = 0, vus = 0, ko = 0;
 S.forEach((s, i) => {
  let v = 0, k = 0;
  s.l.forEach((l, j) => {
   total++; const e = etat[id(i, j)] || {}; const el = document.getElementById(id(i, j));
   if (e.v) { vus++; v++; } if (e.v === "ko") { ko++; k++; }
   el.classList.toggle("ko", e.v === "ko"); el.classList.toggle("note", !!e.n);
   el.classList.toggle("photos", !!(e.photos && e.photos.length));
   el.querySelectorAll(".choix button").forEach(b => b.setAttribute("aria-pressed", String(b.dataset.v === e.v)));
   const ta = el.querySelector("textarea"); if (document.activeElement !== ta) ta.value = e.n || "";
   el.querySelector(".ajout").hidden = !assets;
   vignettes(el, e);
   el.classList.toggle("cache", filtre === "todo" ? !!e.v : filtre === "ko" ? e.v !== "ko" : false);
  });
  document.getElementById("et" + i).textContent = `${v} / ${s.l.length}` + (k ? ` · ${k} à revoir` : "");
 });
 document.getElementById("compte").textContent = `${vus} / ${total} vus` + (ko ? ` · ${ko} à revoir` : "");
 const p = total ? vus / total : 0;
 document.getElementById("pct").textContent = Math.round(p * 100) + " %";
 document.getElementById("aiguille").style.transform = `rotate(${-135 + p * 270}deg)`;
 const a0 = -225 * Math.PI / 180, a1 = (-225 + p * 270) * Math.PI / 180, r = 56;
 document.getElementById("arc").setAttribute("d", p > 0.001 ? `M${85 + r * Math.cos(a0)} ${85 + r * Math.sin(a0)} A${r} ${r} 0 ${p * 270 > 180 ? 1 : 0} 1 ${85 + r * Math.cos(a1)} ${85 + r * Math.sin(a1)}` : "");
}

// ---- enregistrement dans la base : une écriture à la fois par fiche, regroupée après une pause de frappe
const sync = document.getElementById("sync");
const statut = (t, c) => { sync.textContent = t; sync.className = "sync" + (c ? " " + c : ""); };
const enCours = {}, aRefaire = {}, minuteries = {};
async function ecrire(eid) {
 garderLocal();
 if (!db) return;
 if (enCours[eid]) { aRefaire[eid] = true; return; }
 enCours[eid] = true; statut("Enregistrement…");
 const [i, j] = eid.slice(1).split("-").map(Number); const e = etat[eid] || {};
 try {
  await db.collection("retours").doc(cle(i, j)).set({section: S[i].t, ligne: S[i].l[j][0], v: e.v || null, n: e.n || "",
   photos: (e.photos || []).filter(bonId), maj: new Date().toISOString()});
  statut("Enregistré ✓", "ok");
 } catch (err) { statut(err && err.code === "quota_exceeded" ? "Base pleine" : "Non enregistré", "err"); }
 enCours[eid] = false;
 if (aRefaire[eid]) { aRefaire[eid] = false; ecrire(eid); }
}
const plusTard = eid => { clearTimeout(minuteries[eid]); minuteries[eid] = setTimeout(() => ecrire(eid), 700); };

// ---- captures
async function ajouter(it, fichiers) {
 const imgs = [...fichiers].filter(f => f && f.type && f.type.startsWith("image/"));
 if (!imgs.length) return;
 const m = it.querySelector(".pjmsg");
 if (!assets) { m.textContent = "Captures indisponibles ici."; return; }
 const e = etat[it.id] || (etat[it.id] = {}); e.photos = e.photos || [];
 for (const f of imgs) {
  if (f.size > 20 * 1024 * 1024) { m.textContent = "Image trop lourde (20 Mo max)."; continue; }
  m.textContent = "Envoi de la capture…";
  try { const r = await assets.upload(f); if (bonId(r.id)) e.photos.push(r.id); m.textContent = ""; }
  catch (err) { m.textContent = "Envoi refusé."; }
 }
 maj(); ecrire(it.id);
}
const zone = document.getElementById("sections");
zone.addEventListener("change", ev => { if (ev.target.type === "file") { ajouter(ev.target.closest(".item"), ev.target.files); ev.target.value = ""; } });
zone.addEventListener("paste", ev => {
 const it = ev.target.closest && ev.target.closest(".item"); if (!it || !ev.clipboardData) return;
 const f = [...ev.clipboardData.items].filter(x => x.kind === "file").map(x => x.getAsFile());
 if (f.length) { ev.preventDefault(); ajouter(it, f); }
});
zone.addEventListener("dragover", ev => { const it = ev.target.closest(".item"); if (it && assets) { ev.preventDefault(); it.classList.add("survol"); } });
zone.addEventListener("dragleave", ev => { const it = ev.target.closest(".item"); if (it) it.classList.remove("survol"); });
zone.addEventListener("drop", ev => {
 const it = ev.target.closest(".item"); if (!it) return; ev.preventDefault(); it.classList.remove("survol");
 const e = etat[it.id] || (etat[it.id] = {}); if (!e.v) e.v = "ko";
 ajouter(it, ev.dataTransfer.files);
});

zone.addEventListener("click", ev => {
 const sup = ev.target.closest("button[data-suppr]");
 if (sup) {
  const it = sup.closest(".item"), e = etat[it.id] || {}, p = sup.dataset.suppr;
  e.photos = (e.photos || []).filter(x => x !== p); maj(); ecrire(it.id);
  if (assets) assets.delete(p).catch(() => {});
  return;
 }
 const b = ev.target.closest(".choix button"); if (!b) return;
 const it = b.closest(".item"), e = etat[it.id] || (etat[it.id] = {});
 e.v = e.v === b.dataset.v ? undefined : b.dataset.v;
 maj(); ecrire(it.id);
 if (e.v === "ko") it.querySelector("textarea").focus();
});
zone.addEventListener("input", ev => {
 if (ev.target.tagName !== "TEXTAREA") return;
 const it = ev.target.closest(".item"); (etat[it.id] || (etat[it.id] = {})).n = ev.target.value;
 it.classList.toggle("note", !!ev.target.value); plusTard(it.id);
});
const filtres = {fAll: "all", fTodo: "todo", fKo: "ko"};
Object.keys(filtres).forEach(k => document.getElementById(k).addEventListener("click", () => {
 filtre = filtres[k]; Object.keys(filtres).forEach(x => document.getElementById(x).setAttribute("aria-pressed", String(x === k)));
 if (filtre !== "all") document.querySelectorAll("details.sec").forEach(d => d.open = true);
 maj();
}));
document.getElementById("ouvrir").addEventListener("click", ev => {
 const tous = [...document.querySelectorAll("details.sec")], ouvrir = tous.some(d => !d.open);
 tous.forEach(d => d.open = ouvrir); ev.target.textContent = ouvrir ? "Tout replier" : "Tout déplier";
});
let armer = false;
document.getElementById("raz").addEventListener("click", async ev => {
 if (!armer) { armer = true; ev.target.textContent = "Confirmer l'effacement"; setTimeout(() => { armer = false; ev.target.textContent = "Tout effacer"; }, 4000); return; }
 armer = false; ev.target.textContent = "Tout effacer";
 const cles = Object.keys(etat); etat = {}; garderLocal(); maj();
 if (db) for (const eid of cles) { const [i, j] = eid.slice(1).split("-").map(Number); if (S[i] && S[i].l[j]) { try { await db.collection("retours").doc(cle(i, j)).delete(); } catch (e) {} } }
});
maj();

// ---- connexion à la base et aux fichiers
(async () => {
 const minuterie = setTimeout(() => statut("Base injoignable : gardé dans ce navigateur", "err"), 10000);
 try { db = await claude.use("db"); } catch (e) { db = null; }
 try { assets = await claude.use("assets"); } catch (e) { assets = null; }
 maj();
 if (!db) { clearTimeout(minuterie); statut("Gardé dans ce navigateur seulement", "err"); return; }
 let premier = true;
 db.collection("retours").onSnapshot(snap => {
  if (!snap.metadata.fromCache) { clearTimeout(minuterie); if (sync.textContent === "Connexion…") statut("Enregistré ✓", "ok"); }
  const vus = new Set();
  snap.docs.forEach(d => {
   const eid = IDS[d.id]; if (!eid) return; vus.add(eid);
   if (enCours[eid] || minuteries[eid] && document.activeElement && document.activeElement.closest && document.activeElement.closest("#" + eid)) return;
   const x = d.data() || {};
   etat[eid] = {v: ["ok", "ko", "nv"].includes(x.v) ? x.v : undefined, n: typeof x.n === "string" ? x.n : "",
    photos: Array.isArray(x.photos) ? x.photos.filter(bonId) : []};
  });
  // première connexion : les réponses gardées dans ce navigateur et absentes de la base y sont envoyées
  if (premier && !snap.metadata.fromCache) {
   premier = false;
   for (const eid in etat) if (!vus.has(eid) && (etat[eid].v || etat[eid].n || (etat[eid].photos || []).length)) ecrire(eid);
  }
  garderLocal(); maj();
 }, () => statut("Connexion perdue : gardé dans ce navigateur", "err"));
})();

# Lecture minimale d'un fichier de structure .nbt (gzip) -> {"size": [x,y,z], "blocks": {"x,y,z": "id[props]"}} (format d'apercu_iso.py)
import gzip, struct, sys, json
def lire(f):
    d = gzip.open(f).read(); i = [0]
    def u(fmt, n): v = struct.unpack_from(">" + fmt, d, i[0]); i[0] += n; return v[0]
    def chaine(): n = u("H", 2); s = d[i[0]:i[0] + n].decode("utf-8", "replace"); i[0] += n; return s
    def charge(t):
        if t == 1: return u("b", 1)
        if t == 2: return u("h", 2)
        if t == 3: return u("i", 4)
        if t == 4: return u("q", 8)
        if t == 5: return u("f", 4)
        if t == 6: return u("d", 8)
        if t == 7: n = u("i", 4); v = d[i[0]:i[0] + n]; i[0] += n; return v
        if t == 8: return chaine()
        if t == 9: tt = u("b", 1); n = u("i", 4); return [charge(tt) for _ in range(n)]
        if t == 10:
            o = {}
            while True:
                tt = u("b", 1)
                if tt == 0: return o
                k = chaine(); o[k] = charge(tt)
        if t == 11: n = u("i", 4); return [u("i", 4) for _ in range(n)]
        if t == 12: n = u("i", 4); return [u("q", 8) for _ in range(n)]
    t = u("b", 1); chaine(); return charge(t)
def vers_json(f):
    r = lire(f); pal = r["palette"] if "palette" in r else r["palettes"][0]
    noms = []
    for p in pal:
        n = p["Name"]
        if "Properties" in p: n += "[" + ",".join(f"{k}={v}" for k, v in sorted(p["Properties"].items())) + "]"
        noms.append(n)
    return {"size": r["size"], "blocks": {f"{b['pos'][0]},{b['pos'][1]},{b['pos'][2]}": noms[b["state"]] for b in r["blocks"]}}
if __name__ == "__main__":
    json.dump(vers_json(sys.argv[1]), open(sys.argv[2], "w"))

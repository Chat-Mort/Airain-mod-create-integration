import json, glob, collections, sys
R=[]
for f in glob.glob('src/main/resources/**/recipe/**/*.json', recursive=True):
    if '/build/' in f: continue
    try: d=json.load(open(f))
    except: continue
    t=d.get('type','')
    def ids(x):
        if isinstance(x,list): return [i for y in x for i in ids(y)]
        if isinstance(x,dict):
            if 'item' in x: return [x['item']]
            if 'tag' in x: return ['#'+x['tag']]
            if 'fluid' in x: return ['~'+x['fluid']]
        if isinstance(x,str): return [x]
        return []
    ing=[]; cnt=collections.Counter()
    if t.endswith('crafting_shaped') or t.endswith('mechanical_crafting'):
        for row in d['pattern']:
            for ch in row:
                if ch!=' ': 
                    i=ids(d['key'][ch]); cnt[i[0] if i else '?']+=1
    elif t.endswith('crafting_shapeless'):
        for x in d['ingredients']: i=ids(x); cnt[i[0] if i else '?']+=1
    elif t.endswith('stonecutting'):
        i=ids(d['ingredient']); cnt[i[0]]+=1
    else: continue
    res=d.get('result',{}); rid=res.get('id') or res.get('item'); n=res.get('count',1)
    if rid: R.append((rid,n,cnt,t.split(':')[-1],f))
VAL={'airain:airain_ingot':1,'airain:airain_nugget':1/9,'airain:airain_block':9,'#c:ingots/airain':1,'#c:nuggets/airain':1/9,'#c:storage_blocks/airain':9,'#c:plates/airain':1,'airain:airain_sheet':1}
for r in R:
    if r[0]=='airain:airain_sheet': print('SHEET',r[2],r[3])
changed=True
while changed:
    changed=False
    for rid,n,cnt,t,f in R:
        if all(k in VAL for k in cnt) and cnt:
            v=sum(VAL[k]*c for k,c in cnt.items())/n
            if rid not in VAL or v<VAL[rid]-1e-9:
                VAL[rid]=v; changed=True
for k,v in sorted(VAL.items(), key=lambda kv: kv[0]):
    if not k.startswith('#'): print(f"{k[7:]:45s} {v:.2f}")

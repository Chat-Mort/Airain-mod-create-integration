"""Dessine les six particules de la 1.99.26, image par image, d'après l'aperçu validé (particules.js)."""
from PIL import Image
import math,json,os
R=os.path.join(os.path.dirname(__file__),'../../src/main/resources/assets/airain/');T=R+'textures/particle/'
cl=lambda v,a=0,b=1:max(a,min(b,v))
def hs(n): q=math.sin(n*127.1)*43758.5453; return q-math.floor(q)
def px(im,x,y,c,w=1,h=1):
    r,g,b,a=[cl(c[0],0,255),cl(c[1],0,255),cl(c[2],0,255),cl(c[3])]
    for j in range(h):
        for i in range(w):
            X,Y=math.floor(x+.5)+i,math.floor(y+.5)+j
            if 0<=X<im.width and 0<=Y<im.height and a>0:
                R_,G,B,A=im.getpixel((X,Y));A/=255;o=a+A*(1-a);im.putpixel((X,Y),(*[round((p*a+q*A*(1-a))/o) for p,q in((r,R_),(g,G),(b,B))],round(o*255)))
def disq(im,x,y,r,c):
    n=math.ceil(r)
    for j in range(-n,n+1):
        for i in range(-n,n+1):
            if i*i+j*j<=r*r: px(im,x+i,y+j,c)
S={}
def image(nom,n,f):
    im=Image.new('RGBA',(n,n),(0,0,0,0));f(im);k=S.get(nom,0);S[nom]=k+1;im.save(f'{T}{nom}_{k}.png')
# la suie : le gonflement et l'effacement viennent du jeu, la braise du coeur s'éteint ici
for k in range(6):
    u=k/5
    def f(im):
        for q in range(5):
            a=q*1.26+u*2;v=26+q*6;disq(im,7.5+math.cos(a)*3.9,7.5+math.sin(a)*3.5,3.9,(v+6,v,v-2,.55))
        if u<.5: disq(im,7.5,7.5,1.7*(1-u*1.6),(255,120,30,1-u*1.9));px(im,7.5,7.5,(255,230,150,1-u*1.9))
    image('soot',16,f)
# le copeau : un petit rouage vu de plus en plus de côté, puis la limaille
PIG=["..1.1..",".11111.","11...11",".1...1.","11...11",".11111.","..1.1.."]
for w in(1,.75,.45,.15):
    def f(im):
        for j,l in enumerate(PIG):
            for i,c in enumerate(l):
                if c=='1': px(im,3.5+(i-3)*w,j,(255,205,105,1) if w>.6 else (200,140,55,1))
    image('brass_chip',8,f)
def f(im):
    for i,c in enumerate(((255,246,200,1),(255,205,110,.9),(255,160,40,.5))): px(im,4-i,3+i,c)
image('brass_chip',8,f)
# la flammèche : la langue de feu qui raccourcit, puis la braise
for k in range(6):
    u=k/6+.08
    def f(im):
        H=(u/.15 if u<.15 else 1-u*.75)*17
        for j in range(int(H)+1):
            t=j/H
            if t>1: break
            w=4.4*math.sin(min(1,t*1.5+.25)*math.pi*.62)*(1-t*t)*(1-u*.4);d=math.sin(t*4+k*1.9)*2.2*t
            for m,c in((1,(214,62,14,.9)),(.66,(255,140,30,1)),(.3,(255,240,170,1))):
                if m>.5 or t<.6: px(im,11.5+d-w*m,20-j,c,max(1,round(w*m*2)))
    image('ember_flame',24,f)
def f(im): px(im,11,11,(255,190,40,1),2,2);px(im,11,11,(255,240,170,1))
image('ember_flame',24,f)
# les runes : six signes, chacun tracé en cinq temps
def trait(im,x,y,l,k,c):
    for i,(a,b,e,g) in enumerate(l):
        q=cl(k*len(l)-i);m=max(abs(e-a),abs(g-b))
        for j in range(int(m*q)+1):
            if q>0: px(im,x+a+(e-a)*j/m,y+b+(g-b)*j/m,c)
for s in range(6):
    v=lambda j:hs((s+1)*3.7*7+j*1.3);l=[(0,0,0,9)]
    for j in range(3):
        a=int(v(j)*3);g=1 if v(j+5)>.5 else -1;l.append((0,a*3+1,g*3,round(cl(a*3+1+(v(j+9)-.5)*6,0,9))))
    for k in(.2,.4,.6,.8,1):
        def f(im):
            for a,b in((-1,0),(1,0),(0,-1),(0,1)): trait(im,8+a,3+b,l,k,(110,80,255,.22))
            trait(im,8,3,l,k,(255-55*k,255-75*k,255,1))
        image('echo_rune',16,f)
# la phalène : quatre battements d'aile
for b in(1,.66,.33,.05):
    def f(im):
        w=1+5*b
        for s in(-1,1):
            for j,q in enumerate((.7,1,1,.75,.45)):
                W=w*q
                for i in range(1,int(W)+1): px(im,8+s*i,5+j+(1 if j>2 else 0),(240,250,255,1) if i>W-1 else (120,200-20*j,255,.75))
        px(im,8,4,(255,255,255,1),1,7);px(im,7,2,(200,230,255,1));px(im,9,2,(200,230,255,1))
        for k in(1,2,3): px(im,8+(k%2),11+k,(150,190,255,.5-k*.13))
    image('moon_moth',16,f)
# l'éclat de lune : le cristal tourne, puis étincelle
for k in range(6):
    a=k/6*math.pi;w=abs(math.cos(a))*3.2+.6
    def f(im):
        for j in range(-6,7):
            q=w*(1-abs(j)/6.01)
            if q<=0: continue
            px(im,8-q,8+j,(140,120,235,.95),max(1,round(q)));px(im,8,8+j,(235,240,255,1),max(1,round(q)))
        if k==0: px(im,1,8,(220,235,255,.8),15);px(im,8,0,(220,235,255,.8),1,16)
    image('moon_shard',16,f)
for n,k in S.items(): json.dump({'textures':[f'airain:{n}_{i}' for i in range(k)]},open(R+f'particles/{n}.json','w'),indent=1)
pl=Image.new('RGBA',(24*30*3,6*26*3),(74,84,112,255))
for y,(n,k) in enumerate(S.items()):
    for i in range(k): im=Image.open(f'{T}{n}_{i}.png');im=im.resize((im.width*3,im.height*3),0);pl.alpha_composite(im,(i*26*3,y*26*3))
pl.crop((0,0,min(pl.width,1600),pl.height)).save('/tmp/ap/part26.png')

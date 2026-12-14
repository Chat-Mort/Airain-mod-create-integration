import sys; sys.path.insert(0,'/tmp/tex')
from objets import *
from PIL import ImageDraw, ImageFont
T='/home/user/airain-mod-create-integration/src/main/resources/assets/airain/textures/item/'
names=list(OBJ); lab={'airain_ingot':'Lingot','airain_nugget':'Pépite','airain_sheet':'Plaque','airain_wire':"Fil",'airain_cable':'Câble'}
S=112; G=14
try: F=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',15); Fb=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',17)
except Exception: F=Fb=ImageFont.load_default()
LW=150
W=Image.new('RGBA',(LW+len(names)*(S+G)+G,3*(S+G)+60+190),(40,33,28,255));d=ImageDraw.Draw(W)
for i,nm in enumerate(names):
    x=LW+i*(S+G); d.text((x,14),lab[nm],font=Fb,fill=(240,228,206))
    for j,im in enumerate([Image.open(T+nm+'.png').convert('RGBA').crop((0,0,16,16)),OBJ[nm](16),OBJ[nm](32)]):
        b=im.resize((S,S),Image.NEAREST);W.paste(b,(x,44+j*(S+G)),b)
for j,l in enumerate(['Actuel','Nouveau 16 px','Nouveau 32 px']): d.text((14,44+j*(S+G)+S//2-8),l,font=F,fill=(224,169,68))
# rangée « en jeu » : cases d'inventaire à l'échelle d'interface 3 (48 px), objets du jeu de base et de Create à côté
y0=44+3*(S+G)+20; d.text((14,y0),"En jeu, interface ×3 :",font=Fb,fill=(240,228,206))
refs=[('/tmp/ref/v_gold_ingot.png','Or'),('/tmp/ref/c_brass_ingot.png','Laiton'),(None,'16'),(None,'32'),('/tmp/ref/v_gold_nugget.png','Or'),(None,'16'),(None,'32'),('/tmp/ref/c_brass_sheet.png','Laiton'),(None,'16'),(None,'32')]
gen=[OBJ['airain_ingot'](16),OBJ['airain_ingot'](32),OBJ['airain_nugget'](16),OBJ['airain_nugget'](32),OBJ['airain_sheet'](16),OBJ['airain_sheet'](32)]
gi=0
for k,(p,l) in enumerate(refs):
    x=14+k*58; y=y0+34
    d.rectangle([x,y,x+53,y+53],fill=(139,139,139,255),outline=(55,55,55,255),width=2)
    im=Image.open(p).convert('RGBA') if p else gen[gi]
    if not p: gi+=1
    b=im.resize((48,48),Image.NEAREST); W.paste(b,(x+3,y+3),b)
    d.text((x,y+60),l,font=F,fill=(200,190,170))
d.text((14,y0+130),"Or : jeu de base. Laiton : Create. Les cases 16 et 32 sont les nouveaux objets d'airain.",font=F,fill=(170,160,140))
W.save('/tmp/tex/planche2.png')

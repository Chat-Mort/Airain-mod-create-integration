float h(float n){return fract(sin(n*127.1+11.7)*43758.5453);}
vec3 cl=vec3(0.);float al=0.;
void pose(vec3 c,float a){a=clamp(a,0.,1.);cl=cl*(1.-a)+c*a;al=al*(1.-a)+a;}
void lum(vec3 c,float a){cl+=c*max(a,0.);}
float lu(vec2 p,vec2 c,float r){return max(0.,1.-length(p-c)/r);}
float el(vec2 p,vec2 c,vec2 r){return step(length((p-c)/r),1.);}
float bo(vec2 p,vec2 a,vec2 t){return step(a.x,p.x)*step(p.x,a.x+t.x)*step(a.y,p.y)*step(p.y,a.y+t.y);}
void dirigeable(vec2 P,float t){
 float u=fract(t/46.+.3);vec2 o=vec2(340.+u*760.,252.+sin(t*.5)*4.-u*16.);float s=.62+.14*u;vec2 p=(P-o)/s;
 if(abs(p.x)>80.||abs(p.y)>62.)return;
 float a=-sin(t*.4)*.015;p=vec2(p.x*cos(a)-p.y*sin(a),p.x*sin(a)+p.y*cos(a));
 pose(vec3(.294,.173,.2),el(p,vec2(0.),vec2(62.,17.)));pose(vec3(.549,.298,.22),el(p,vec2(2.,-4.),vec2(57.,11.)));pose(vec3(.851,.541,.306),el(p,vec2(10.,-7.),vec2(42.,5.)));
 for(int i=0;i<4;i++){float k=i==0?-34.:i==1?-12.:i==2?12.:34.;float q=16.*sqrt(1.-k*k/3844.);vec2 e=(p-vec2(k,0.))/vec2(4.,q);pose(vec3(.788,.604,.282),step(k,p.x)*step(abs(length(e)-1.),.27));}
 float f=clamp((-50.-p.x)/22.,0.,1.);pose(vec3(.227,.133,.188),step(-72.,p.x)*step(p.x,-50.)*step(abs(p.y),19.*f)*step(max(0.,(-62.-p.x)*1.9),abs(p.y)));
 pose(vec3(.173,.106,.149),bo(p,vec2(-20.,20.),vec2(40.,9.)));
 for(int i=0;i<3;i++)pose(vec3(.173,.106,.149),bo(p,vec2(-17.5+17.*float(i),14.),vec2(1.,7.)));
 for(int i=0;i<5;i++)pose(vec3(1.,.776,.416),bo(p,vec2(-16.+7.*float(i),22.),vec2(4.)));
 float b=abs(sin(t*14.))*9.+1.;pose(vec3(.173,.106,.149),bo(p,vec2(-27.,24.-b),vec2(2.,2.*b)));
 lum(vec3(1.,.667,.314),.35*lu(p,vec2(0.,24.),34.));
}
void fumee(vec2 p,vec2 c,float s,float i,float t){
 if(p.x<c.x-66.*s||p.x>c.x+124.*s||p.y>c.y+60.*s||p.y<c.y-164.*s)return;
 for(int j=0;j<13;j++){float n=float(j),a=fract(t*.11+n/13.+h(i)*3.),r=(9.+46.*a)*s;vec2 q=c+vec2(a*58.*s+sin(a*7.+n+i)*7.*a,-a*104.*s);float d=length(p-q)/r;if(d>1.)continue;
  float v=d<.5?mix(.8,.26,d*2.):mix(.26,0.,d*2.-1.);pose(mix(vec3(.91,.8,.8),vec3(.66,.54,.62),d),v*min(1.,a*6.)*(1.-a)*.95);}
}
void feu(vec2 p,vec2 c,float r,float i,float t){
 if(abs(p.x-c.x)>50.||abs(p.y-c.y)>56.)return;
 float a=.6+.25*sin(t*9.+i*3.)+.15*sin(t*23.+i);lum(vec3(1.,.549,.196),.3*a*lu(p,c,r*2.4));
 for(int j=0;j<6;j++){float n=float(j),b=fract(t*.42+h(n+i*9.));lum(vec3(1.,(170.-80.*b)/255.,.275),(1.-b)*.9*bo(p,c+vec2(sin(b*9.+n*2.)*7.+(h(n*3.+i)-.5)*12.,-b*46.),vec2(1.8)));}
}
void cristal(vec2 p,vec2 c,float r,float i,float t){float a=.5+.5*sin(t*1.3+i*1.9);lum(vec3(.667,.353,1.),(.16+.36*a)*lu(p,c,r*(1.5+.7*a)));}
void mainImage(out vec4 fragColor, in vec2 fragCoord){
 vec2 p=vec2(fragCoord.x/iResolution.x*1280.,(1.-fragCoord.y/iResolution.y)*720.);float t=iTime+5.;cl=vec3(0.);al=0.;
 dirigeable(p,t);
 fumee(p,vec2(178.,58.),1.1,0.,t);fumee(p,vec2(126.,146.),.9,1.,t);fumee(p,vec2(258.,98.),.8,2.,t);fumee(p,vec2(430.,136.),.8,3.,t);fumee(p,vec2(20.,40.),1.,4.,t);fumee(p,vec2(453.,246.),.45,5.,t);fumee(p,vec2(996.,498.),.6,6.,t);
 cristal(p,vec2(1108.,532.),34.,0.,t);cristal(p,vec2(1126.,376.),20.,1.,t);cristal(p,vec2(903.,402.),18.,2.,t);cristal(p,vec2(958.,340.),16.,3.,t);cristal(p,vec2(1216.,258.),18.,4.,t);cristal(p,vec2(1262.,484.),16.,5.,t);cristal(p,vec2(1015.,662.),20.,6.,t);cristal(p,vec2(1033.,466.),12.,7.,t);
 feu(p,vec2(997.,498.),15.,0.,t);feu(p,vec2(1108.,572.),20.,1.,t);feu(p,vec2(111.,464.),16.,2.,t);feu(p,vec2(194.,594.),12.,3.,t);feu(p,vec2(405.,512.),10.,4.,t);feu(p,vec2(1222.,576.),13.,5.,t);feu(p,vec2(1062.,324.),8.,6.,t);
 lum(vec3(1.,.588,.235),.2*lu(p,vec2(767.,260.),110.+5.*sin(t*.6)));
 if(p.x>590.&&p.x<830.&&p.y>476.&&p.y<672.)for(int j=0;j<70;j++){float n=float(j),v=h(n*3.3),y=478.+v*190.;if(abs(p.y-y)>2.)continue;float c=v<.35?700.-v*120.:v<.7?690.+sin(v*9.)*26.:760.,l=14.+v*46.;lum(vec3(1.,(180.+40.*h(n))/255.,.47),.42*max(0.,sin(t*(1.+h(n))*1.6+n*2.))*bo(p,vec2(c+(h(n*7.1)-.5)*l*2.,y),vec2(3.+6.*h(n*5.),1.2)));}
 if(p.x>850.&&p.y>280.)for(int j=0;j<26;j++){float n=float(j),a=t*.25+n*2.4;lum(vec3(.784,.549,1.),.9*max(0.,sin(t*1.4+n*1.7))*bo(p,vec2(880.+h(n)*390.+sin(a)*22.,300.+h(n*2.)*380.+cos(a*1.3)*16.),vec2(2.)));}
 float a=clamp(max(al,max(cl.r,max(cl.g,cl.b))),0.,1.);fragColor=a<.002?vec4(0.):vec4(clamp(cl/a,0.,1.),a);
}

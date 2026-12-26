#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
uniform float uSpin, uPhase, uMoon;
uniform vec2 uR;      // size in pixels
uniform float uT;     // seconds
uniform float uMorn;  // 0 evening sky, 1 sunrise from orbit
uniform float uLimb;  // 0 planet below the screen, 1 planet in place
uniform float uNeb;   // nebula strength
uniform float uKind;  // 1 star 2 rocky 3 bands 4 rings 5 nebula 6 galaxy 7 comet 8 black hole 9 milky way 10 craft (drawn in Canvas)
uniform vec3 uA;      // bright colour of the place
uniform vec3 uB;      // dark colour of the place
uniform vec3 uN1;     // inner colour of the home nebula
uniform vec3 uN2;     // outer colour of the home nebula
uniform vec4 uP;      // settings for each kind, see SCENES in universe.js
uniform float uSeed;  // from the fact id, so no two look the same
uniform vec3 uFrom;   // x, y, radius of the small far-off version
uniform float uMini;  // strength of the small version
uniform float uClose; // 0 home, 1 beside the body
uniform float uSun;   // 0..1, where we are in this edition
float h(vec2 p){p=fract(p*vec2(123.34,456.21));p+=dot(p,p+45.32);return fract(p.x*p.y);}
float n(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h(i),h(i+vec2(1.,0.)),f.x),mix(h(i+vec2(0.,1.)),h(i+vec2(1.,1.)),f.x),f.y);}
float fbm(vec2 p){float a=.5,s=0.;for(int i=0;i<5;i++){s+=a*n(p);p=mat2(1.6,1.2,-1.2,1.6)*p+3.1;a*=.5;}return s;}
float h3(vec3 p){p=fract(p*vec3(.1031,.1130,.0973));p+=dot(p,p.yzx+33.33);return fract((p.x+p.y)*p.z);}
float n3(vec3 p){vec3 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);
  return mix(mix(mix(h3(i),h3(i+vec3(1.,0.,0.)),f.x),mix(h3(i+vec3(0.,1.,0.)),h3(i+vec3(1.,1.,0.)),f.x),f.y),
             mix(mix(h3(i+vec3(0.,0.,1.)),h3(i+vec3(1.,0.,1.)),f.x),mix(h3(i+vec3(0.,1.,1.)),h3(i+vec3(1.,1.,1.)),f.x),f.y),f.z);}
float f3(vec3 p){float a=.5,s=0.;for(int i=0;i<5;i++){s+=a*n3(p);p=p*2.03+7.1;a*=.5;}return s;}
float craters(vec2 p){vec2 i=floor(p),f=fract(p);float v=0.;for(int y=-1;y<2;y++)for(int x=-1;x<2;x++){vec2 g=vec2(float(x),float(y)),k=i+g;float r=.12+.34*h(k+3.7);float d=length(f-g-.5-.38*(vec2(h(k),h(k+9.1))-.5)*2.)/r;v+=(smoothstep(1.25,1.,d)*smoothstep(.72,1.,d)*.9-smoothstep(1.,.2,d)*.55)*step(.35,h(k+5.3));}return v;}
float dot2(vec2 v){return dot(v,v);}
void main(){
  vec2 p=vec2(gl_FragCoord.x,uR.y-gl_FragCoord.y)*390./uR.x;
  float H=uR.y*390./uR.x;
  float away=1.-uClose;
  vec3 c=mix(vec3(.006,.009,.016),vec3(.006,.016,.036),uMorn);
  c+=vec3(.05,.10,.17)*pow(fbm(p/170.+vec2(uT*.004,2.)),3.)*.9;
  c+=uMorn*uLimb*(1.-uClose)*vec3(.012,.055,.15)*smoothstep(H*.10,H*.72,p.y);
  // The nebula has two wings, like the real one
  if(uNeb>.001){
    vec2 q=(p-vec2(195.,H*.262))/195.; vec2 w=vec2(abs(q.x),q.y);
    float blob=uKind>4.5&&uKind<5.5&&uP.x>.5?uClose:0.;
    float m=exp(-dot2((w-vec2(.62,-.34))*vec2(1.55,2.3)))+.85*exp(-dot2((w-vec2(.46,.24))*vec2(2.1,2.7)));
    m=mix(m,2.3*exp(-dot2(q*vec2(.72,.86)))*(.35+1.1*fbm(q*1.3+uSeed*9.)),blob);
    vec2 s=q*2.1; float a=fbm(s+uT*.010+uSeed*13.),b=fbm(s*1.3+a*2.2-uT*.008);
    float fil=pow(1.-abs(2.*b-1.),3.);
    vec3 teal=uN1,rust=uN2;
    vec3 g=mix(teal,rust,smoothstep(.30,.72,.55*fbm(q*1.7+9.)+.50*length(q*vec2(.9,1.25))));
    c+=g*(pow(b,2.)*1.25+fil*.50)*m*uNeb*mix(1.,.34,uMorn);
    c-=c*.55*smoothstep(.5,.7,fbm(s*1.7+4.))*m*uNeb;
  }
  // The planet we orbit
  float top=mix(H+90.,H*.712,uLimb)+uClose*300.; vec2 C=vec2(195.,top+700.);
  float d=length(p-C)-700.;
  float sx=mix(46.,344.,uSun); vec2 S=vec2(sx,C.y-sqrt(700.*700.-(sx-195.)*(sx-195.))-3.);
  float k=exp(-abs(p.x-S.x)/135.);
  if(d<0.){
    vec3 night=vec3(.006,.009,.015);
    vec2 g=vec2(p.x,(p.y-top)*2.6);
    float land=smoothstep(.47,.6,fbm(g/95.+vec2(uT*.006,0.)));
    float city=pow(n(g/2.6+vec2(uT*.22,0.)),14.)*land*smoothstep(-150.,-6.,d);
    vec3 ev=night+vec3(1.,.70,.34)*city*1.1+vec3(.05,.16,.26)*exp(d/9.);
    float cl=fbm(g/vec2(46.,30.)+vec2(uT*.01,3.));
    vec3 mo=night+vec3(.10,.22,.42)*exp(d/42.)*k*(.35+1.5*cl*cl)+vec3(1.,.52,.22)*exp(d/9.)*k*.75;
    c=mix(ev,mo,uMorn);
  }else{
    vec3 ev=vec3(.16,.50,.78)*exp(-d/5.)*.95+vec3(.05,.20,.36)*exp(-d/24.)*.7+vec3(.45,.60,.25)*exp(-dot2(vec2(d-13.,0.))/14.)*.13;
    vec3 mo=vec3(.36,.68,1.)*exp(-d/9.)*(k*1.5+.10)+vec3(.09,.26,.62)*exp(-d/44.)*(k*.95+.06)+vec3(1.,.50,.18)*exp(-d/3.)*k*.9;
    c+=mix(ev,mo,uMorn);
  }
  float e=length(p-S);
  c+=uMorn*uLimb*away*(vec3(1.,.95,.86)*exp(-e*e/70.)*2.2+vec3(1.,.70,.40)*exp(-e/20.)*.55+vec3(.8,.9,1.)*exp(-abs(p.y-S.y)/1.6)*exp(-abs(p.x-S.x)/70.)*.55);
  // The place we travel to. Far off it hangs over the horizon; closer, it fills the sky.
  float o=mix(uMini,1.,smoothstep(0.,.7,uClose));
  if(o>.002&&uKind<8.5&&(uKind<4.5||uKind>5.5)){
    float e2=uClose*uClose; vec2 T=vec2(195.,H*.255); float TR=86.;
    if(uKind<1.5){float k=fract(uSeed*5.);if(k<.34){T=vec2(195.,H*.028);TR=252.;}else if(k<.67){T=vec2(uSeed>.5?318.:72.,H*.10);TR=232.;}else{T=vec2(195.,H*.245);TR=108.;}}
    else if(uKind<3.5){T=vec2(195.+70.*(uSeed-.5),H*(.13+.05*fract(uSeed*7.)));TR=172.+30.*fract(uSeed*3.);}
    else if(uKind>5.5&&uKind<6.5)TR=235.;
    else if(uKind>6.5&&uKind<7.5){T=vec2(104.,H*.345);TR=100.;}
    else if(uKind>7.5&&uKind<8.5)TR=50.;
    vec2 B=mix(uFrom.xy,T,uClose); float R=mix(uFrom.z,TR,e2); vec2 r=(p-B)/R; float l=length(r);
    vec3 L=normalize(vec3(-.62+.5*(fract(uSeed*11.)-.5),-.30,.62));
    if(uMoon>.5)L=vec3(sin(uPhase),0.,-cos(uPhase));
    if(uKind<1.5){
      float an=atan(r.y,r.x),ll=max(l,1.); float ray=fbm(vec2(an*3.2,ll*1.6-uT*.03)+uSeed*5.);
      c+=o*(mix(uB,uA,.45)*exp(-(ll-1.)*5.2)*(.45+1.1*ray)+uA*exp(-(ll-1.)*34.)*.8);
      if(l<1.){
        float z=sqrt(1.-l*l); vec2 u=r/(.5+.6*z)+uSeed*17.;
        float a=fbm(u*4.+uT*.02),b=fbm(u*30.+a*5.-uT*.05),g=1.-abs(2.*fbm(u*11.-uT*.03)-1.);
        float cell=clamp(.30+.42*b+.38*g*g+uP.x*(a-.5),0.,1.);
        vec3 sf=mix(uB,uA,smoothstep(.30,.86,cell))*(.30+1.25*pow(z,.6));
        sf+=uA*uA*pow(max(cell,0.),3.)*.9*z+uA*pow(1.-z,4.)*.8;
        c=mix(c,sf,o*smoothstep(1.,1.-2./R,l));
      }
    }else if(uKind<3.5){
      float at=uP.z*o*smoothstep(.2,1.,.45+dot(normalize(vec3(r,.25)),L));
      if(l>=1.)c+=mix(uA,vec3(.45,.72,1.),step(uP.w,1.5)*step(.5,uP.w))*at*(exp(-(l-1.)*26.)*.75+exp(-(l-1.)*7.)*.16);
      else{
        float z=sqrt(1.-l*l),li=max(0.,dot(vec3(r,z),L)); float sp=uT*.012+uSeed*40.+uSpin;
        vec3 N=vec3(r.x*cos(sp)+z*sin(sp),r.y,z*cos(sp)-r.x*sin(sp)); vec3 sf;
        if(uKind<2.5){
          float a=f3(N*2.1+uSeed*31.),b=f3(N*8.5+4.);
          if(uP.w>.5){
            float land=smoothstep(.655,.68,a*.82+b*.18);
            vec3 gr=mix(vec3(.13,.25,.10),vec3(.46,.38,.22),smoothstep(.40,.62,b));
            sf=mix(uB*(.75+.5*b),gr,land); sf=mix(sf,vec3(.92),smoothstep(.80,.88,abs(N.y)+.12*(b-.5)));
            float cl=smoothstep(.43,.68,f3(N*vec3(2.6,5.2,2.6)+vec3(uT*.01,3.,a*1.5)));
            sf=mix(sf,vec3(.96,.98,1.),cl*.88);
            sf+=vec3(.9,.95,1.)*pow(max(0.,dot(vec3(r,z),normalize(L+vec3(0.,0.,1.)))),60.)*.5*(1.-land)*(1.-cl);
          }else{
            sf=mix(uB,uA,smoothstep(.34,.64,a*.72+b*.28)); sf*=.82+.36*b;
            vec2 cu=vec2(atan(N.x,N.z)*1.0,asin(clamp(N.y,-1.,1.)));
            float cr=craters(cu*4.2+uSeed*20.)+.7*craters(cu*9.5+3.)+.45*craters(cu*21.);
            sf*=1.+uP.x*cr*.42*smoothstep(1.35,.9,abs(cu.y)); sf=mix(sf,vec3(.95,.93,.90),uP.y*smoothstep(.88,.93,-N.y+.10*(b-.5)));
          }
          sf*=pow(li,.62)*1.35;
        }else{
          float y=r.y*.96+r.x*.17*(uSeed>.5?1.:-1.); vec2 u=vec2(N.x*1.5+N.z*.6,y);
          float w=fbm(vec2(u.x*1.3,y*5.)+uSeed*8.); float bd=.5+.5*sin(y*uP.x+w*uP.y+uSeed*6.);
          float fine=fbm(vec2(u.x*3.,y*34.)+w*2.);
          sf=mix(uB,uA,clamp(bd*.8+fine*.45-.12,0.,1.));
          vec2 sq=(r-vec2(.30,.33))/vec2(.23,.115); float sd=length(sq);
          sf=mix(sf,vec3(.72,.27,.13)*(.8+.5*fbm(sq*2.+vec2(atan(sq.y,sq.x)*1.5,sd*4.))),uP.z>.65?smoothstep(1.,.75,sd):0.);
          sf+=vec3(1.)*uP.w*smoothstep(.62,.80,fbm(vec2(u.x*2.,y*17.)+9.))*.55;
          sf*=pow(li,.72)*1.25;
        }
        sf+=mix(uA,vec3(.45,.72,1.),step(uP.w,1.5)*step(.5,uP.w))*uP.z*pow(1.-z,3.)*smoothstep(-.1,.6,li)*.7;
        c=mix(c,sf+.004+uMoon*.032,o*smoothstep(1.,1.-1.8/R,l));
      }
    }else if(uKind<4.5){
      float tl=-.36+.5*(uSeed-.5)+.08*sin(uSpin); float cs=cos(tl),sn=sin(tl); vec2 q=mat2(cs,sn,-sn,cs)*r;
      vec2 g=vec2(q.x,q.y/.285); float rr=length(g);
      float band=.55+.45*n(vec2(rr*26.,1.)); band*=.72+.5*n(vec2(rr*74.,4.));
      float ring=smoothstep(1.24,1.30,rr)*(1.-smoothstep(2.20,2.25,rr))*mix(.42,1.,smoothstep(1.50,1.56,rr))*(1.-.93*smoothstep(1.93,1.95,rr)*(1.-smoothstep(2.00,2.02,rr)));
      vec2 K=vec2(-.74,.67); float shade=1.-.95*smoothstep(1.03,.93,abs(g.x*K.y-g.y*K.x))*smoothstep(.0,-.2,dot(g,K));
      vec3 rc=vec3(.93,.81,.62)*band*ring*shade; float front=step(0.,q.y);
      c=mix(c,rc,ring*.88*o*(1.-front));
      if(l<1.){
        float z=sqrt(1.-l*l); float y=q.y*.955+z*.285;
        float st=.5+.5*sin(y*23.+1.4*n(vec2(q.x*1.5+uT*.03,y*7.)));
        vec3 sf=mix(uB,uA,st*.55+.32*n(vec2(y*31.,2.)));
        sf*=pow(max(0.,dot(vec3(r,z),normalize(vec3(-.62,-.26,.62)))),.8)*1.12+.012;
        sf*=1.-.5*smoothstep(.055,.0,abs(q.y-.05-.18*z*.3));
        c=mix(c,sf,o*smoothstep(1.,1.-1.6/R,l));
      }
      c=mix(c,rc,ring*.90*o*front);
    }else if(uKind<6.5){
      float t2=.5+1.1*uSeed; vec2 q=mat2(cos(t2),sin(t2),-sin(t2),cos(t2))*r; q.y/=.46; float rr=length(q)+.0001,th=atan(q.y,q.x);
      float tw=th*2.-log(rr)*5.2+uT*.02; float cl=fbm(q*6.+vec2(cos(tw*.5),sin(tw*.5))+uSeed*7.);
      float arm=pow(.5+.5*cos(tw+cl*1.6),1.8); float fall=exp(-rr*3.1)*smoothstep(1.25,.5,rr);
      c+=o*(uA*fall*(.16+2.3*arm*cl)+mix(uA,vec3(1.,.45,.60),.6)*fall*pow(arm*cl,3.)*3.4+uB*(exp(-rr*rr*34.)*1.5+exp(-rr*7.)*.55));
      c*=1.-o*.45*fall*smoothstep(.35,.0,abs(arm-.32))*smoothstep(.4,.7,cl);
      float sg=h(floor(p*1.4)+uSeed); c+=o*uA*step(.972-.05*arm,sg)*fall*2.2*fract(sg*91.);
    }else if(uKind<7.5){
      vec2 d1=normalize(vec2(.83,-.56)); vec2 q=(p-B)*100./R; float sA=dot(q,d1),wA=q.x*d1.y-q.y*d1.x; float up=step(0.,sA);
      float fl=.55+.8*fbm(vec2(sA*.012-uT*.10,wA*.09/(1.+max(sA,0.)*.012))+uSeed*6.);
      c+=o*uA*up*exp(-abs(wA+sA*sA*.0007)/(3.+max(sA,0.)*.135))*exp(-max(sA,0.)/150.)*fl*.95;
      vec2 d2=normalize(vec2(.70,-.71)); float sB=dot(q,d2),wB=q.x*d2.y-q.y*d2.x;
      c+=o*uB*step(0.,sB)*exp(-abs(wB)/(2.+max(sB,0.)*.035))*exp(-max(sB,0.)/190.)*(.4+.9*fbm(vec2(sB*.03-uT*.25,wB*.4)))*.75;
      float cd=length(q); c+=o*(vec3(1.,.98,.92)*exp(-cd*cd/26.)*2.2+mix(uA,uB,.35)*exp(-cd/15.)*.85);
    }else{
      float t3=-.20+.3*(uSeed-.5); vec2 q=mat2(cos(t3),sin(t3),-sin(t3),cos(t3))*r; vec2 g=vec2(q.x,q.y/.20); float rr=length(g),th=atan(g.y,g.x);
      float dop=1.+.62*(-q.x/max(rr,1.)); float gas=.35+.95*fbm(vec2(rr*4.5-uT*.05,th*2.2+7./rr-uT*.22)); 
      float dk=smoothstep(1.55,1.95,rr)*exp(-(rr-1.6)*.95)*smoothstep(4.4,3.,rr);
      vec3 dc=mix(uB,uA,clamp(1.5-rr*.38,0.,1.))*gas*dk*dop*1.9;
      float bk=step(q.y,0.); c+=o*dc*bk;
      float arc=exp(-pow((l-1.42)/.17,2.))*(.55+.6*fbm(vec2(atan(q.y,q.x)*3.-uT*.2,l*6.)))*(.45+.55*smoothstep(.5,-.6,q.y));
      c+=o*mix(uB,uA,.6)*arc*dop*.95; c+=o*uB*exp(-max(l-1.,0.)*1.5)*.06;
      c=mix(c,vec3(0.),o*smoothstep(1.10,1.02,l)); c+=o*uA*exp(-abs(l-1.09)/.022)*.8*dop;
      c+=o*dc*(1.-bk);
    }
  }
  if(uKind>8.5&&uKind<9.5){
    float mw=mix(.34*uMini,1.,uClose); float t4=-.62+.35*(uSeed-.5); vec2 q=mat2(cos(t4),sin(t4),-sin(t4),cos(t4))*(p-vec2(195.,H*.24))/195.;
    float a=fbm(q*vec2(2.2,4.)+uSeed*9.),wd=q.y+.22*(a-.5); float bn=exp(-wd*wd*9.);
    float rift=smoothstep(.42,.66,fbm(q*vec2(2.6,5.5)+3.+a))*exp(-wd*wd*42.);
    float dn=smoothstep(H*.50,H*.30,p.y);
    c+=mw*dn*bn*(mix(uB,uA,smoothstep(.0,.55,exp(-wd*wd*22.)*.7+a*.4))*(.22+1.15*a*a))*(1.-.86*rift);
    vec2 cell=floor(p*1.7); float sg=h(cell+uSeed); c+=mw*dn*vec3(.95,.97,1.)*step(.985-.055*bn*(1.-.7*rift),sg)*(.25+1.1*fract(sg*77.));
  }
  c=1.-exp(-max(c,0.)*1.35);
  c+=(h(gl_FragCoord.xy+fract(uT))-.5)/200.;
  gl_FragColor=vec4(c,1.);
}

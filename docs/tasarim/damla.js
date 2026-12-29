// Keys like drops of coloured water: the light enters above, gathers at the foot and shines on the ground.
const SHAPE={
 yuvarlak:(g,x,y,s,q=0)=>{const n=72,r=s/2;g.beginPath();for(let i=0;i<=n;i++){const a=T2*i/n,c=Math.cos(a),v=Math.sin(a),k=2.55,m=Math.pow(Math.pow(Math.abs(c),k)+Math.pow(Math.abs(v),k),-1/k),w=1+.018*Math.sin(3*a+q)+.012*Math.sin(2*a-q*1.7);g.lineTo(x+c*r*m*w*1.03,y+v*r*m*w*(v>0?.97:.98))}g.closePath()},
 damla:(g,x,y,s)=>{const r=s*.47,cy=y+s*.10,t=y-s*.68;g.beginPath();g.moveTo(x,t);g.bezierCurveTo(x+r*.20,t+r*.52,x+r,cy-r*.72,x+r,cy);g.arc(x,cy,r,0,Math.PI);g.bezierCurveTo(x-r,cy-r*.72,x-r*.20,t+r*.52,x,t);g.closePath()}};
const drop1=(g,kind,x,y,s,a,b,on,c,q)=>{const P=(k=s,dy=0)=>SHAPE[kind](g,x,y+dy,k,q),cy=kind=='damla'?y+s*.10:y,r=s/2;
 // shadow, and the coloured light that falls through it
 g.save();g.globalAlpha=.9;g.fillStyle=rad(g,0,0,0,1,[[0,'rgba(0,0,0,.62)'],[1,'rgba(0,0,0,0)']]);g.translate(x+2,cy+r*1.02);g.scale(r*1.25,r*.32);g.fillRect(-1,-1,2,2);g.restore();
 g.save();g.globalCompositeOperation='lighter';g.translate(x+3,cy+r*1.00);g.scale(r*.95,r*.24);g.fillStyle=rad(g,0,0,0,1,[[0,al(a,.95)],[.5,al(a,.35)],[1,al(a,0)]]);g.fillRect(-1,-1,2,2);g.restore();
 if(on)lit(g,al(mixc(a,.35,255),1),26,()=>{P();g.fillStyle=a;g.fill()});
 g.save();P();g.clip();g.fillStyle=lin(g,0,y-r*1.4,0,cy+r,[[0,mixc(b,.12)],[.42,b],[.78,a],[1,mixc(a,.45,255)]]);g.fillRect(x-s,y-s,2*s,2*s);
 // gathered light at the foot
 g.globalCompositeOperation='screen';g.save();g.translate(x+r*.12,cy+r*.60);g.scale(r*.95,r*.62);g.fillStyle=rad(g,0,0,0,1,[[0,al(mixc(a,.75,255),.95)],[.45,al(a,.55)],[1,al(a,0)]]);g.fillRect(-1,-1,2,2);g.restore();g.globalCompositeOperation='source-over';
 // dark skin of the water, thin and soft
 g.save();g.filter=`blur(${s*.035*(g.getTransform().a||1)}px)`;P();g.lineWidth=s*.085;g.strokeStyle=al(mixc(b,.55),.80);g.stroke();g.restore();
 // sky in the upper half
 g.save();g.beginPath();if(kind=='damla'){g.ellipse(x-r*.02,cy-r*.42,r*.66,r*.40,0,0,T2)}else g.ellipse(x,y-r*.50,r*.80,r*.40,0,0,T2);g.fillStyle=lin(g,0,cy-r*.92,0,cy-r*.08,[[0,'rgba(255,255,255,.80)'],[.55,'rgba(255,255,255,.18)'],[1,'rgba(255,255,255,0)']]);g.fill();g.restore();
 // window of light and its answer below
 g.save();g.filter=`blur(${.7*(g.getTransform().a||1)}px)`;g.fillStyle='rgba(255,255,255,.96)';g.beginPath();g.ellipse(x-r*.50,cy-r*.56,r*.20,r*.105,-.62,0,T2);g.fill();g.beginPath();g.arc(x-r*.71,cy-r*.26,r*.052,0,T2);g.fill();g.strokeStyle='rgba(255,255,255,.62)';g.lineCap='round';g.lineWidth=s*.026;g.beginPath();g.arc(x,cy,r*.83,Math.PI*.17,Math.PI*.40);g.stroke();g.restore();g.restore();
 P();g.lineWidth=1.1;g.strokeStyle='rgba(255,255,255,.50)';g.stroke();if(on){P(s*1.13);g.lineWidth=2.6;lit(g,'#fff',10,()=>{g.strokeStyle='rgba(255,255,255,.95)';g.stroke()})}};
const signOn=(g,n,x,y,s,b)=>{g.save();g.shadowColor=al(mixc(b,.6),.9);g.shadowBlur=7*(g.getTransform().a||1);g.shadowOffsetY=2.5*(g.getTransform().a||1);put(g,n,x,y,s,'#ffffff');g.restore()};
const damlaBar=(g,kind,sel,c)=>{const x0=106,w=1160,k=w/9,D1=kind=='damla';g.fillStyle=lin(g,0,262,0,450,[[0,'rgba(3,8,10,0)'],[.5,'rgba(3,8,10,.50)'],[1,'rgba(3,8,10,.88)']]);g.fillRect(0,262,1280,188);KK.forEach(([n,t,a,b],i)=>{const x=x0+k*(i+.5),on=i==sel,s=on?90:82,y=D1?366:364;drop1(g,kind,x,y-(on?3:0),s,a,b,on,c,i*1.9);signOn(g,n,x,(D1?y+s*.10:y)-(on?3:0)+1,s*(D1?.50:.55),b);num(g,t,x,440,18.5,'#fff',on?700:600)});const mc=mixc(c,.45);drop1(g,kind,52,D1?392:396,D1?92:88,mixc(c,.12,255),mc,false,c,1);g.save();g.shadowColor='rgba(0,0,0,.55)';g.shadowBlur=7;icon(g,'mic',52,D1?401:396,42,'#fff');g.restore()};

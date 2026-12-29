// Matte tiles in the manner of the owner's phone: smooth corners, one calm colour, a plain sign, no gloss.
const MAT={0:['#2f9e83','#268871'],1:['#e8964a','#d98238'],2:['#e5534b','#d4433c'],3:['#d9628f','#c94f7e'],4:['#22242a','#17181c'],5:['#3f86d8','#3176c8'],6:['#2c3440','#222934'],7:['#7a5cc0','#6b4db0'],8:['#4fa46a','#41925b']};
const sq=(g,x,y,s)=>{const r=s/2,n=96,k=4.6;g.beginPath();for(let i=0;i<=n;i++){const a=T2*i/n,c=Math.cos(a),v=Math.sin(a);g.lineTo(x+Math.sign(c)*r*Math.pow(Math.abs(c),2/k),y+Math.sign(v)*r*Math.pow(Math.abs(v),2/k))}g.closePath()};
const tile=(g,x,y,s,a,b,on,im)=>{const q=g.getTransform().a||1;g.save();g.shadowColor='rgba(0,0,0,.34)';g.shadowBlur=12*q;g.shadowOffsetY=4*q;sq(g,x,y,s);g.fillStyle=lin(g,0,y-s/2,0,y+s/2,[[0,a],[1,b]]);g.fill();g.restore();if(im){g.save();sq(g,x,y,s);g.clip();g.drawImage(im,x-s/2,y-s/2,s,s);g.restore()}
 if(on){sq(g,x,y,s+13);g.lineWidth=3.2;g.strokeStyle='#fff';g.stroke()}};
const matBar=(g,sel,c,own)=>{const x0=112,k=1156/9,s=86,y=372;g.fillStyle=lin(g,0,270,0,450,[[0,'rgba(6,10,12,0)'],[.55,'rgba(6,10,12,.42)'],[1,'rgba(6,10,12,.80)']]);g.fillRect(0,270,1280,180);
 KK.forEach(([n,t],i)=>{const x=x0+k*(i+.5),on=i==sel,im=own&&own[i];tile(g,x,y,s,...MAT[i],on,im);if(!im)put(g,n,x,y,s*.56,'#fff');num(g,t,x,440,18.5,'#fff',on?700:500)});
 tile(g,58,384,96,'#f4f6f7','#e6eaec',false);icon(g,'mic',58,384,50,mixc(c,.30))};

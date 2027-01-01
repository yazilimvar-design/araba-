import sys,base64,math,subprocess
from playwright.sync_api import sync_playwright
JS="""async()=>{await Promise.all([500,600,700].map(w=>document.fonts.load(w+' 20px Saat')));await K.load('out/');window.C=document.getElementById('c');window.G=C.getContext('2d');G.imageSmoothingQuality='high';
window.TIN={celik:'#ff7a1e',spor:'#ff3a2c',akis:'#35b6ff',halka:'#ff8a2a',ufuk:'#35d6c8',fildisi:'#d8241a'};
window.DRV=t=>{const k=[[0,0],[2.2,0],[5.5,88],[7,96],[8.6,58],[11,122],[13,128],[15.4,40],[20,40]];let i=0;while(i<k.length-2&&k[i+1][0]<t)i++;const[a,x]=k[i],[b,y]=k[i+1],u=Math.max(0,Math.min(1,(t-a)/(b-a))),s=u*u*(3-2*u);return x+(y-x)*s};
window.ST=(n,t,dt,mus,c)=>{const v=DRV(t),a=(DRV(t+.05)-DRV(t-.05))/.1/3.6;let B=null;if(mus){const p=(t*2.1)%1,bt=Math.exp(-p*5);B=Array.from({length:24},(_,i)=>Math.min(1,Math.max(0,(i<4?bt:.35+.3*Math.sin(t*9+i*1.7)+.3*Math.sin(t*5.3+i*.9))*(1-i/40))))}const o={v,a,b:20+50*Math.sin(t*.45),c:c||TIN[n],km:'48 km',deg:'6°',time:'19:24',way:'Kuzeydoğu',bands:B,fine:1};K.step(dt,o);return o};
window.RUN=(n,t,mus,c)=>{K.M.name='';for(let x=0;x<t;x+=1/30){const o=ST(n,x,1/30,mus,c);K.draw(G,n,o);window.O=o}}; window.SHOT=()=>C.toDataURL('image/jpeg',.95).split(',')[1]}"""
def page(p):
    b=p.chromium.launch(executable_path='/usr/bin/google-chrome',args=['--no-sandbox','--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--allow-file-access-from-files']); q=b.new_page(viewport={'width':1168,'height':465}); q.on('pageerror',lambda e:print('ERR',str(e)[:400])); q.on('console',lambda m:print('LOG',m.text[:300]) if m.type in('error','warning') else None); q.goto('file:///home/claude/kadran2/sayfa.html'); q.evaluate(JS); return b,q
if __name__=='__main__':
    with sync_playwright() as p:
        b,q=page(p)
        for n in sys.argv[2:]:
            q.evaluate("([n,t,m])=>RUN(n,t,m)",[n,float(sys.argv[1]),True]); open(f'/tmp/n/z_{n}.jpg','wb').write(base64.b64decode(q.evaluate('SHOT()')))
        b.close()

import subprocess,base64,sys
from dene import *
O=sys.argv[1]; L=['celik','spor','akis','halka','ufuk','fildisi']; C=['#55e6b3','#35b6cf','#7fc8ff','#b48cff','#ff6fa8','#ff4b3e','#f2cf7a','#eef3f6']
with sync_playwright() as p:
    b,q=page(p); ff=subprocess.Popen(['ffmpeg','-v','error','-y','-f','image2pipe','-c:v','mjpeg','-framerate','30','-i','-','-vf','scale=1168:464,format=yuv420p','-c:v','libx264','-crf','17','-preset','veryfast','-movflags','+faststart',O],stdin=subprocess.PIPE)
    for n in L:
        q.evaluate("K.M.name='';K.M.hist=[]")
        for i in range(30*10): ff.stdin.write(base64.b64decode(q.evaluate("([n,t,m])=>{const o=ST(n,t,1/30,m);K.draw(G,n,o);return SHOT()}",[n,1.0+i/30,i>150])))
    for j,c in enumerate(C):
        n=L[j%6]; q.evaluate("([n,c])=>{K.M.name='';RUN(n,6,false,c)}",[n,c])
        for i in range(30): ff.stdin.write(base64.b64decode(q.evaluate("([n,t,c])=>{const o=ST(n,t,1/30,false,c);K.draw(G,n,o);return SHOT()}",[n,6+i/30,c])))
    ff.stdin.close(); print(ff.wait()); b.close()

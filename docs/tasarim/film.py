from playwright.sync_api import sync_playwright
import subprocess,base64
with sync_playwright() as p:
    b=p.chromium.launch(executable_path='/usr/bin/google-chrome',args=['--no-sandbox','--allow-file-access-from-files']); q=b.new_page(); q.on('pageerror',lambda e:print('ERR',str(e)[:300])); q.goto('file:///home/claude/cine/kadran/sheet.html')
    q.evaluate("(async()=>{"+open('keys.js').read()+"window.icon=icon;await document.fonts.load('700 20px Inter');await document.fonts.load('800 20px Inter');await loadPlates();window.C=document.createElement('canvas');C.width=1600;C.height=562;window.L=[['klasik','turuncu'],['cubuk','mercan'],['spor','kirmizi'],['retro','kirmizi'],['neon','mercan'],['sade','beyaz'],['halka','turuncu'],['ucak','altin'],['bronz','altin']];window.F=t=>{const g=C.getContext('2d'),i=Math.min(8,Math.floor(t/3)),u=t-i*3,[n,c]=L[i];const v=i%2?128*(1-(1-Math.cos(Math.PI*u/3))/2):128*(1-Math.cos(Math.PI*u/3))/2;g.setTransform(1.25,0,0,1.25,0,0);live(g,n,{...D,v,b:32+14*Math.sin(t*.8),c:TONE[c],pos:t});micx(g,3,TONE[c]);return C.toDataURL('image/jpeg',.93).split(',')[1]}})()")
    ff=subprocess.Popen(['ffmpeg','-v','error','-y','-f','image2pipe','-c:v','mjpeg','-framerate','30','-i','-','-vf','format=yuv420p','-c:v','libx264','-crf','20','-preset','veryfast','-movflags','+faststart','/tmp/v/k.mp4'],stdin=subprocess.PIPE)
    for i in range(810): ff.stdin.write(base64.b64decode(q.evaluate(f'F({i/30})')))
    ff.stdin.close(); print(ff.wait()); b.close()

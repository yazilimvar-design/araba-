from playwright.sync_api import sync_playwright
import sys,base64
js=open(sys.argv[1]).read(); out=sys.argv[2]
with sync_playwright() as p:
    b=p.chromium.launch(executable_path='/usr/bin/google-chrome',args=['--no-sandbox','--allow-file-access-from-files']); q=b.new_page(); q.on('pageerror',lambda e:print('ERR',str(e)[:500])); q.goto('file:///home/claude/cine/kadran/sheet.html'); q.evaluate("document.fonts.load('800 20px Roboto')")
    r=q.evaluate("(async()=>{"+js+"})()"); open(out,'wb').write(base64.b64decode(r.split(',')[1])); b.close()

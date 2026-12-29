import cv2,numpy as np
D='/home/claude/cine/gemini/'; O='/home/claude/cine/kadran/plates/'
L=lambda f:cv2.imread(D+f+'.png')
Y,X=np.mgrid[0:640,0:1493].astype(np.float32)
def M(): return np.zeros((640,1493),np.uint8)
def box(m,*b):
    for x0,y0,x1,y1 in b: m[y0:y1,x0:x1]=255
    return m
def letters(a,b,thr=16,grow=4):
    "what stands out from its surroundings inside the boxes"
    m=M(); g=a.astype(np.int16)
    for x0,y0,x1,y1 in b:
        c=a[y0:y1,x0:x1]; bl=cv2.medianBlur(c,min(61,(min(c.shape[:2])//2)*2-1)); d=np.abs(c.astype(int)-bl).max(2); k=(d>thr).astype(np.uint8)*255; m[y0:y1,x0:x1]=np.maximum(m[y0:y1,x0:x1],cv2.dilate(k,np.ones((grow*2+1,)*2,np.uint8)))
    return m
def fill(a,m,r=5): return cv2.inpaint(a,m,r,cv2.INPAINT_TELEA)
def smooth(a,region,hide,deg=5,noise=1.0):
    "replace what is hidden in the region by a soft surface through the rest"
    x0,y0,x1,y1=region; x=(X[y0:y1,x0:x1]-x0)/(x1-x0)*2-1; y=(Y[y0:y1,x0:x1]-y0)/(y1-y0)*2-1; B=np.stack([x**i*y**j for i in range(deg+1) for j in range(deg+1-i)],-1); h=hide[y0:y1,x0:x1]>0; out=a.copy(); rs=np.random.RandomState(1)
    k=~h; idx=rs.choice(np.flatnonzero(k.ravel()),min(40000,k.sum()),replace=False); P=B.reshape(-1,B.shape[-1])
    w=cv2.GaussianBlur((h*1.).astype(np.float32),(0,0),2.5); w=np.maximum(w,h*1.)[...,None]
    s=np.stack([(P@np.linalg.lstsq(P[idx],a[y0:y1,x0:x1,c].reshape(-1)[idx].astype(float),rcond=None)[0]).reshape(h.shape) for c in range(3)],-1)+rs.normal(0,noise,h.shape)[...,None]
    out[y0:y1,x0:x1]=np.clip(a[y0:y1,x0:x1]*(1-w)+s*w,0,255); return out
mir=lambda a:a[:,::-1]
def polar(a,cx,cy,r0,r1,a0,a1,q=50):
    "each ring gets the usual colour of itself between two angles"
    R=np.hypot(X-cx,Y-cy); T=np.degrees(np.arctan2(Y-cy,X-cx))%360; sel=(T>=a0%360)&(T<=a1%360) if a0%360<a1%360 else (T>=a0%360)|(T<=a1%360); out=a.astype(np.float32).copy(); tab=np.zeros((int(r1)+2,3))
    for r in range(int(r0),int(r1)+1):
        k=sel&(np.abs(R-r)<.8); tab[r]=np.percentile(a[k],q,axis=0) if k.any() else tab[r-1]
    k=(R>=r0)&(R<=r1); ri=R[k]; f=np.floor(ri).astype(int); t=(ri-f)[:,None]; out[k]=tab[f]*(1-t)+tab[np.minimum(f+1,int(r1))]*t; return np.clip(out,0,255).astype(np.uint8)
def save(n,a,z):
    w=1493/z; h=w*450/1280; x0=746.5-w/2; y0=320-h/2; m=np.float32([[1920/w,0,-x0*1920/w],[0,675/h,-y0*675/h]]); b=cv2.warpAffine(a,m,(1920,675),flags=cv2.INTER_LANCZOS4,borderMode=cv2.BORDER_REPLICATE); g=cv2.GaussianBlur(b,(0,0),1.2); b=cv2.addWeighted(b,1.35,g,-.35,0); cv2.imwrite(O+n+'.png',b); return b

def paint(a,m,col,soft=2.0):
    w=cv2.GaussianBlur((m*1.).astype(np.float32),(0,0),soft)[...,None]; return np.clip(a*(1-w)+col*w,0,255).astype(np.uint8)
def dark(cx,cy,R,c0,c1,sheen=0):
    r=np.clip(np.hypot(X-cx,(Y-cy+R*.3))/(R*1.35),0,1)[...,None]; c=np.array(c0)*(1-r)+np.array(c1)*r; t=np.arctan2(Y-cy,X-cx)
    if sheen: c=c*(1+sheen*(np.cos(2*(t+.7))**8)[...,None])
    return c+np.random.RandomState(2).normal(0,.7,(640,1493,1))
def poly(P): m=M(); cv2.fillPoly(m,[np.int32(P)],1); return m
def rrect(x0,y0,x1,y1,r): dx=np.maximum(np.maximum(x0+r-X,X-(x1-r)),0); dy=np.maximum(np.maximum(y0+r-Y,Y-(y1-r)),0); return (np.hypot(dx,dy)<=r)&(X>=x0)&(X<=x1)&(Y>=y0)&(Y<=y1)
S=[]
a=L('gosterge_01'); R=np.hypot(X-746,Y-320); a=paint(a,R<224,dark(746,320,224,(44,41,38),(17,15,14),.55))
for cx in (286,1206):
    r=np.hypot(X-cx,Y-320); a=paint(a,r<103,dark(cx,320,100,(40,38,36),(18,17,16),.6))
S.append(save('klasik',a,1.0))
a=L('01_klasik_analog'); H=box(M(),(20,170,130,470),(130,270,250,360),(290,185,1200,372),(675,370,900,462),(1270,270,1330,360),(1330,170,1475,470)); a=smooth(a,(0,166,1493,474),H,5,1.1); S.append(save('cubuk',a,1.27))
a=L('02_dijital_cubuk'); cx,cy=746,404.6; R=np.hypot(X-cx,Y-cy); k=(R<259)&(Y<474); k|=poly([(500,455),(990,455),(1003,488),(985,494),(925,494),(880,476),(846,468),(646,468),(612,476),(567,494),(508,494),(490,488)])>0; a=paint(a,k,dark(746,380,255,(40,36,33),(13,11,10)),1.6)
m=letters(a,[(185,280,385,365),(1105,280,1290,365)],16,3); b=a.copy()
for x0,x1 in ((185,385),(1105,1290)): b[280:365,x0:x1]=a[374:459,x0:x1]
a=paint(a,box(M(),(192,288,378,358),(1112,288,1282,358))//255,b,4); S.append(save('spor',a,1.3))
a=L('03_spor_karbon_kirmizi'); r=np.clip(np.hypot((X-746)/520,(Y-300)/190),0,1)[...,None]; cr=np.array((224,240,248))*(1-r**2)+np.array((176,208,226))*r**2+np.random.RandomState(3).normal(0,.6,(640,1493,1)); a=paint(a,rrect(313,204,1179,454,118),cr,5); a[184:204,630:666]=a[184:204,690:726]; S.append(save('retro',a,1.27))
a=L('04_retro_ahsap'); H=box(M(),(120,280,300,360),(355,165,445,460),(585,175,925,376),(1050,165,1138,460),(1190,280,1360,360)); H[Y>380]=0; b=smooth(a,(100,158,1393,380),H,6,1.0)
c=b.copy(); c[374:470,352:448]=a[374:470,448:544]; c[374:470,1045:1141]=a[374:470,949:1045]; b=paint(b,box(M(),(358,379,442,468),(1051,379,1135,468))//255,c,3); S.append(save('neon',b,1.27))
a=L('06_sade_gece'); m=letters(a,[(600,240,890,380)],18,5); a=fill(a,m,6); R=np.hypot(X-746,Y-320)
b=a.copy()
for x0,x1,y0 in ((150,310,196),(150,310,342),(1080,1320,196),(1080,1320,342)):
    c=a[y0:y0+100,x0:x1].copy(); d=(X-0)[y0:y0+100,x0:x1]-(Y[y0:y0+100,x0:x1]*-.45); 
    for yy in range(100): q=a[y0+yy,(x1 if x1<400 else x1):(x1+40 if x1<400 else x1+25)].mean(0); b[y0+yy,x0:x1]=q
    g=b[y0:y0+100,x0:x1].astype(float); base=300 if x0<400 else 1230; w=np.clip((base-.47*(Y[y0:y0+100,x0:x1]-(y0-8))-X[y0:y0+100,x0:x1])/3,0,1)[...,None]; b[y0:y0+100,x0:x1]=np.clip(g+w*np.array((13,12,11))*(1-(Y[y0:y0+100,x0:x1]-y0)/160)[...,None],0,255)
a=paint(a,box(M(),(156,202,306,286),(156,348,306,430),(1086,202,1316,294),(1086,348,1316,430))//255,b,3)
h=(X>746)&(R<241); a[h]=mir(a)[h]; a=fill(a,box(M(),(742,100,751,136)),3); a=paint(a,R<176,dark(746,320,176,(44,33,24),(22,14,9)),2); S.append(save('halka',a,1.0))
a=L('07_halka_amber')
for x0,x1 in ((322,405),(1088,1170)): a=paint(a,rrect(x0,154,x1,486,8),np.broadcast_to(np.array([30.,25,22]),a.shape),1)
a[285:355,85:300]=0; a[285:355,1210:1420]=0; a=paint(a,rrect(669,290,824,351,8),np.broadcast_to(np.array([44.,36,30]),a.shape),1); S.append(save('ucak',a,1.27))
a=L('08_ucak_kokpit'); P=np.array([(313,241),(330,226),(372,215),(450,204),(560,198),(746,195),(932,198),(1042,204),(1120,215),(1162,226),(1179,241),(1158,276),(1120,325),(1078,372),(1040,411),(1008,432),(975,441),(880,445),(746,446),(612,445),(517,441),(484,432),(452,411),(414,372),(372,325),(334,276)])
a=paint(a,poly(P)>0,dark(746,330,440,(38,28,20),(14,9,6)),3); m=letters(a,[(60,350,210,415),(1228,342,1440,420)],14,3); a=fill(a,m,4); c=a.copy(); c[436:470,535:600]=a[436:470,892:957][:,::-1]; a=paint(a,box(M(),(540,440,595,466))//255,c,3); S.append(save('bronz',a,1.22))
cv2.imwrite('/tmp/v/pl.jpg',np.vstack([np.hstack([cv2.resize(x,(960,338),interpolation=cv2.INTER_AREA) for x in S[i:i+2]]) for i in range(0,8,2)]))

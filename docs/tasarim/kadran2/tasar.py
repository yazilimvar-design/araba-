import sys; sys.path.insert(0,'/home/claude/kadran2'); from studio import *
a=sys.argv[1:]; NAME=a[0]; Q=float(a[1]); OUT='/home/claude/kadran2/out/'; R=math.radians
T={ # face, its roughness, ink, glow of the ink, hot ink, rim
 'celik':dict(face=(.013,.0135,.015),ink=(.92,.92,.9),glow=.75,metal=0,fr=.5,inner=(.035,.037,.04),font='barlow-semi-condensed-latin-500'),
 'fildisi':dict(face=(.80,.74,.60),ink=(.018,.014,.012),glow=0,metal=0,fr=.55,inner=(.80,.74,.60),font='barlow-latin-600'),
 'titan':dict(face=(.42,.43,.44),ink=(.012,.013,.015),glow=0,metal=1,fr=.36,inner=(.30,.31,.32),font='barlow-semi-condensed-latin-600'),
 'ufuk':dict(face=(.45,.46,.47),ink=(.012,.013,.015),glow=0,metal=1,fr=.33,inner=(.3,.31,.32),font='barlow-semi-condensed-latin-600'),
 'spor':dict(face=(.010,.010,.011),ink=(.95,.95,.95),glow=.9,metal=0,fr=.45,inner=(.02,.02,.022),font='saira-semi-condensed-latin-600')}
def kit(t):
    k=dict(steel=mat('steel',(.86,.87,.88),1,.13),brush=mat('brush',(.62,.63,.65),1,.26,aniso=.75,bump=spun),well=mat('well',(.012,.012,.013),.5,.35),trim=mat('trim',(.75,.76,.77),1,.18),
     face=mat('face',t['face'],t['metal'],t['fr'],aniso=.8 if t['metal'] else 0,bump=spun if t['metal'] else None),inner=mat('inner',t['inner'],1 if t['metal'] or t['glow'] else 0,.30 if t['glow'] or t['metal'] else .5,aniso=.85 if t['glow'] or t['metal'] else 0,bump=spun if t['glow'] or t['metal'] else None),
     ink=mat('ink',t['ink'],0,.45,emit=(1,.97,.92) if t['glow'] else None,power=t['glow']),dim=mat('dim',tuple(v*.45+.06 for v in t['ink']) if t['glow'] else tuple(v+.10 for v in t['ink']),0,.45,emit=(1,.97,.92) if t['glow'] else None,power=t['glow']*.28),hot=mat('hot',(.75,.02,.012),0,.4,emit=(1,.03,.015),power=.9 if t['glow'] else .0))
    return k
def watch(k,x,r,rim,y=0):
    o=[lathe(ramp(r,rim*.55),k['steel'],(x,y,0)),lathe(rounded([(r-rim*.52,.02),(r-rim,-.06),(r-rim-.01,-.22)],.02),k['brush'],(x,y,0)),lathe(rounded([(r-rim-.005,-.03),(r-rim-.07,-.20),(r-rim-.10,-.20)],.01),k['well'],(x,y,0)),lathe([(r-rim-.06,-.205),(.001,-.205)],k['face'],(x,y,0))]; return o
def speed(k,t,x,y,r,rim,top=240,big=20,mid=10,small=5,a0=225,sweep=270,size=.30,ring=1.08,hot=999,gap=.47,w=1):
    i=r-rim-.11; watch(k,x,r,rim,y); A=lambda v:R(a0-sweep*v/top)
    for v in range(0,top+1,small):
        b=v%big==0; m=v%mid==0; tick((x,y),A(v),i-(.24 if b else .15 if m else .10)*w,i,(.042 if b else .022 if m else .012)*w,k['hot'] if v>=hot and b else k['ink'] if m else k['dim'],-.20)
        if b: text(v,x+math.cos(A(v))*(i-gap),y+math.sin(A(v))*(i-gap),size,k['hot'] if v>=hot else k['ink'],-.19,t['font'])
    if ring: lathe(rounded([(ring+.03,-.20),(ring+.015,-.175),(ring-.01,-.175),(ring-.03,-.20)],.006),k['trim'],(x,y,0)); lathe([(ring-.02,-.196),(.001,-.196)],k['inner'],(x,y,0))
def sub(k,x,r,n,every):
    watch(k,x,r,.13)
    for q in range(n):
        m=q%every==0; tick((x,0),R(90-360*q/n),r-.25-(.12 if m else .05),r-.25,.028 if m else .010,k['ink'] if m else k['dim'],-.20)
clear(); small=NAME.endswith('_k'); key=NAME[:-2] if small else NAME; t=T[key]; k=kit(t)
if small:
    # beside the car: few large numbers, on nothing
    speed(k,t,0,0,1.26,.10,200,40,20,10,225,270,.27,.52,160 if key=='spor' else 999,.37,1.05); rig(); shoot(OUT+NAME+'.png',2.8,2.8,Q,128,0,0,True); sys.exit()
def panel(m,bar,line=True,h=1.18):
    prism([(-6.2,-3),(6.2,-3),(6.2,3),(-6.2,3)],-.7,-.50,m,0); prism([(-6.4,-h),(6.4,-h),(6.4,h),(-6.4,h)],-.5,-.34,bar,.03)
    for y in(-h-.02,h+.02) if line else (): prism([(-6.4,y-.022),(6.4,y-.022),(6.4,y+.022),(-6.4,y+.022)],-.5,-.29,k['trim'],.012)
if key=='celik':
    panel(mat('lea',(.020,.019,.019),0,.55,bump=grain((16,16,16),.02,8)),mat('bar',(.07,.072,.077),1,.34,bump=grain((1.2,160,1),.004,5))); speed(k,t,0,0,2.16,.20); sub(k,-4.25,1.18,60,5); sub(k,4.25,1.18,72,18)
if key=='fildisi':
    panel(mat('lea',(.055,.018,.010),0,.5,bump=grain((14,14,14),.02,8)),mat('lak',(.008,.040,.030),.15,.30,1)); speed(k,t,0,0,2.16,.20,ring=0,size=.33,gap=.50); sub(k,-4.25,1.18,60,5); sub(k,4.25,1.18,72,18)
if key=='titan':
    panel(mat('lea',(.055,.058,.062),0,.5,bump=grain((60,60,60),.006,6)),mat('bar',(.50,.51,.53),1,.30,bump=grain((1.2,170,1),.004,5))); speed(k,t,0,0,2.16,.20,ring=1.06); sub(k,-4.25,1.18,60,5); sub(k,4.25,1.18,72,18)
if key=='ufuk':
    C=(0,-6.30); A=lambda v:R(90+43-86*v/220); prism([(-6.2,-3),(6.2,-3),(6.2,3),(-6.2,3)],-.9,-.62,mat('back',(.010,.011,.013),.4,.34,bump=grain((60,60,60),.005,5)),0)
    lathe(rounded([(8.02,-.9),(8.00,-.02),(7.94,.07),(7.84,.09),(7.76,.02),(7.74,-.3)],.03),k['steel'],(*C,0),1440); lathe(rounded([(7.75,-.02),(7.66,-.24),(6.36,-.24)],.01),k['face'],(*C,0),1440); lathe(rounded([(6.42,-.24),(6.40,-.10),(6.34,-.06),(6.28,-.08),(6.26,-.3)],.02),k['steel'],(*C,0),1440); lathe([(6.27,-.16),(.01,-.16)],mat('low',(.050,.053,.058),1,.30,aniso=.85,bump=spun),(*C,0),1440)
    for v in range(0,221,2):
        b=v%20==0; m=v%10==0; tick(C,A(v),7.60-(.26 if b else .17 if m else .10),7.60,.050 if b else .026 if m else .012,k['hot'] if v>=180 and m else k['ink'] if m else k['dim'],-.235)
        if b: o=text(v,C[0]+math.cos(A(v))*7.05,C[1]+math.sin(A(v))*7.05,.36,k['hot'] if v>=180 else k['ink'],-.225,t['font']); o.rotation_euler[2]=A(v)-R(90)
    pane=mat('pane2',(.004,.0045,.005),.2,.22,1)
if key=='spor':
    c=mat('carbon',(.1,.1,.1),.35,.34,1,bump=picture(carbon(),(2.1,2.1,2.1))); prism([(-6.2,-3),(6.2,-3),(6.2,3),(-6.2,3)],-.7,-.50,c,0); red=mat('red',(.55,.012,.008),1,.22,1)
    speed(k,t,0,0,2.16,.22,hot=200,ring=1.10,size=.32); lathe(rounded([(2.24,-.5),(2.24,-.06),(2.20,-.02),(2.16,-.06)],.015),red)
    for s in(-1,1):
        q=[(s*x,y) for x,y in((2.62,1.02),(5.45,1.02),(5.62,.85),(5.62,-.85),(5.45,-1.02),(2.62,-1.02))]; q=q if s>0 else q[::-1]; prism(q[::-1],-.55,-.38,k['trim'],.03); cx=s*4.12; z=[(cx+(x-cx)*.975,y*.955) for x,y in q]; prism(z[::-1],-.5,-.36,mat('in',(.012,.012,.013),.2,.35,.6),.01)
def slot(x,y,w,h,m,r=.10):
    # a window sunk into the face, for digits that the page draws
    q=[]
    for cx,cy,a0 in((w-r,h-r,0),(-w+r,h-r,90),(-w+r,-h+r,180),(w-r,-h+r,270)): q+=[(x+cx+r*math.cos(R(a0+d*10)),y+cy+r*math.sin(R(a0+d*10))) for d in range(10)]
    p=[(x+(a-x)*(1+.045/w),y+(b-y)*(1+.045/h)) for a,b in q]; prism(p,-.3,-.155,k['trim'],.015); prism(q,-.25,-.150,m,.004)
pane=mat('pane',(.004,.0045,.005),.2,.22,1)
if key=='fildisi': slot(0,-.92,.62,.24,pane,.05)
if key=='ufuk': slot(0,-1.22,1.75,.84,pane,.16)
for m in bpy.data.materials:
    if m.name in('lak','carbon','in'): m.node_tree.nodes['Principled BSDF'].inputs['Coat Roughness'].default_value=.32
rig(); shoot(OUT+NAME+'.png',scale=Q,spp=96)

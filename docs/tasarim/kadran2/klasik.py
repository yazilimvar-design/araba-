import sys; sys.path.insert(0,'/home/claude/kadran2'); from studio import *
Q=float(sys.argv[sys.argv.index('--')+1]) if '--' in sys.argv else .5
clear(); R=math.radians
steel=mat('steel',(.78,.79,.80),1,.16,aniso=.3); dark=mat('dark',(.03,.032,.036),1,.28,bump=turned(160,.0006)); black=mat('black',(.006,.0065,.007),0,.5,bump=turned(200,.0008)); well=mat('well',(.012,.012,.013),.6,.35)
ink=mat('ink',(.9,.9,.88),0,.5,emit=(1,.97,.92),power=.75); dim=mat('dim',(.35,.35,.35),0,.5,emit=(1,.97,.92),power=.16); amber=mat('am',(1,.35,.05),emit=(1,.30,.03),power=1.4)
leather=mat('lea',(.020,.019,.019),0,.55,bump=grain((16,16,16),.02,8)); trim=mat('trim',(.55,.56,.57),1,.22)
# the dashboard: soft skin above and below, a bar of dark brushed metal between two bright lines
prism([(-6,-3),(6,-3),(6,3),(-6,3)],-.7,-.50,leather,0)
bar=mat('bar',(.06,.062,.066),1,.34,bump=grain((1.2,160,1),.004,5)); prism([(-6.2,-1.18),(6.2,-1.18),(6.2,1.18),(-6.2,1.18)],-.5,-.34,bar,.03)
for y in(-1.2,1.2): prism([(-6.2,y-.022),(6.2,y-.022),(6.2,y+.022),(-6.2,y+.022)],-.5,-.29,trim,.012)
def watch(x,r,rim):
    lathe(rounded([(r+.03,-.5),(r+.02,.02),(r-.05,.17),(r-rim*.45,.20),(r-rim*.8,.10),(r-rim,-.02),(r-rim-.02,-.22)],.02),steel,(x,0,0))
    lathe(rounded([(r-rim-.01,.0),(r-rim-.10,-.20),(r-rim-.13,-.20)],.01),dark,(x,0,0)); lathe([(r-rim-.10,-.205),(.001,-.205)],black,(x,0,0))
# speed
r=2.16; watch(0,r,.17); i=r-.30; A=lambda k:R(225-270*k/240)
for k in range(0,241,5):
    big=k%20==0; mid=k%10==0; tick((0,0),A(k),i-(.24 if big else .15 if mid else .10),i,.040 if big else .020 if mid else .011,ink if mid else dim,-.20)
    if big: text(k,math.cos(A(k))*(i-.47),math.sin(A(k))*(i-.47),.30,ink,-.19)
lathe([(1.22,-.20),(1.235,-.188),(1.25,-.20)],trim); lathe([(1.22,-.2),(.001,-.2)],mat('in',(.010,.011,.012),.3,.32,bump=turned(300,.0012)))
text('km/s',0,-1.60,.17,dim,-.19)
for x in(-4.25,4.25): watch(x,1.18,.11)
for k in range(60):
    a=R(90-6*k); m=k%5==0; tick((-4.25,0),a,.93-(.11 if m else .05),.93,.026 if m else .010,ink if m else dim,-.20)
for k in range(72):
    a=R(90-5*k); m=k%18==0; tick((4.25,0),a,.93-(.12 if m else .05),.93,.028 if m else .010,ink if m else dim,-.20)
rig()
shoot('/home/claude/kadran2/out/klasik.png',scale=Q,spp=96 if Q<1 else 160)

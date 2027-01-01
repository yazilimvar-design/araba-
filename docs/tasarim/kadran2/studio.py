# Instruments built and lit as real objects. One unit = 100 px of his car window (1168 x 465).
import bpy, math, sys, os
from mathutils import Vector
W,H=11.68,4.65; F=os.path.dirname(os.path.abspath(__file__))+'/fonts/'
def clear(): bpy.ops.wm.read_factory_settings(use_empty=True)
def mat(n,col=(.5,.5,.5),metal=0,rough=.4,coat=0,emit=None,power=0,bump=None,aniso=0,spec=.5):
    m=bpy.data.materials.new(n); m.use_nodes=True; t=m.node_tree; b=t.nodes['Principled BSDF']; i=b.inputs
    i['Base Color'].default_value=(*col,1); i['Metallic'].default_value=metal; i['Roughness'].default_value=rough; i['Coat Weight'].default_value=coat; i['Coat Roughness'].default_value=.04; i['Anisotropic'].default_value=aniso; i['Specular IOR Level'].default_value=spec
    if emit: i['Emission Color'].default_value=(*emit,1); i['Emission Strength'].default_value=power
    if bump: bump(t,b)
    return m
def grain(scale=(300,300,300),dist=.002,detail=3):
    def f(t,b):
        c=t.nodes.new('ShaderNodeTexCoord'); m=t.nodes.new('ShaderNodeMapping'); m.inputs['Scale'].default_value=scale; n=t.nodes.new('ShaderNodeTexNoise'); n.inputs['Scale'].default_value=1; n.inputs['Detail'].default_value=detail; u=t.nodes.new('ShaderNodeBump'); u.inputs['Distance'].default_value=dist; u.inputs['Strength'].default_value=.6
        t.links.new(c.outputs['Object'],m.inputs[0]); t.links.new(m.outputs[0],n.inputs['Vector']); t.links.new(n.outputs[0],u.inputs['Height']); t.links.new(u.outputs[0],b.inputs['Normal'])
    return f
def turned(rings=90,dist=.0012):
    # fine circles of a lathe: the light runs over them as a cone
    def f(t,b):
        c=t.nodes.new('ShaderNodeTexCoord'); l=t.nodes.new('ShaderNodeVectorMath'); l.operation='LENGTH'; n=t.nodes.new('ShaderNodeTexNoise'); n.noise_dimensions='1D'; n.inputs['Scale'].default_value=rings; n.inputs['Detail'].default_value=4; u=t.nodes.new('ShaderNodeBump'); u.inputs['Distance'].default_value=dist; u.inputs['Strength'].default_value=1
        t.links.new(c.outputs['Object'],l.inputs[0]); t.links.new(l.outputs['Value'],n.inputs['W']); t.links.new(n.outputs[0],u.inputs['Height']); t.links.new(u.outputs[0],b.inputs['Normal'])
    return f
def obj(me,m,loc=(0,0,0)):
    o=bpy.data.objects.new(me.name,me); bpy.context.collection.objects.link(o); o.location=loc
    if m: me.materials.append(m)
    return o
def lathe(p,m,loc=(0,0,0),n=360):
    v=[];f=[];k=len(p)
    for i in range(n):
        a=2*math.pi*i/n
        for r,z in p: v.append((r*math.cos(a),r*math.sin(a),z))
    for i in range(n):
        j=(i+1)%n
        for q in range(k-1): f.append((i*k+q,j*k+q,j*k+q+1,i*k+q+1))
    me=bpy.data.meshes.new('lathe'); me.from_pydata(v,[],f); me.polygons.foreach_set('use_smooth',[True]*len(f)); me.update(); o=obj(me,m,loc)
    e=o.modifiers.new('e','EDGE_SPLIT'); e.split_angle=math.radians(28); return o
def rounded(p,r=.02,n=6):
    # small fillets, so that every edge catches light
    o=[p[0]]
    for a,b,c in zip(p,p[1:],p[2:]):
        a,b,c=Vector(a),Vector(b),Vector(c); q=min(r,(a-b).length*.45,(c-b).length*.45); s=b+(a-b).normalized()*q; e=b+(c-b).normalized()*q
        for i in range(n+1): t=i/n; o.append(tuple(s*(1-t)**2+b*2*t*(1-t)+e*t*t))
    o.append(p[-1]); return o
def prism(pts,z0,z1,m,bev=.006):
    n=len(pts); me=bpy.data.meshes.new('prism'); me.from_pydata([(x,y,z0) for x,y in pts]+[(x,y,z1) for x,y in pts],[],[tuple(range(n))[::-1],tuple(range(n,2*n))]+[(i,(i+1)%n,(i+1)%n+n,i+n) for i in range(n)]); me.update(); o=obj(me,m)
    if bev: b=o.modifiers.new('b','BEVEL'); b.width=bev; b.segments=3; b.limit_method='ANGLE'
    return o
def tick(c,a,r0,r1,w,m,z=.02,h=.012,w2=None):
    w2=w2 or w; d=Vector((math.cos(a),math.sin(a))); n=Vector((-d.y,d.x)); c=Vector(c); q=[c+d*r0-n*w/2,c+d*r1-n*w2/2,c+d*r1+n*w2/2,c+d*r0+n*w/2]; return prism([tuple(v) for v in q],z,z+h,m,.002)
FONT={}
def text(s,x,y,size,m,z=.03,font='barlow-semi-condensed-latin-500',h=.005,al='CENTER'):
    if font not in FONT or FONT[font].name not in bpy.data.fonts: FONT[font]=bpy.data.fonts.load(F+font+'.ttf')
    c=bpy.data.curves.new('t','FONT'); c.body=str(s); c.font=FONT[font]; c.size=size; c.align_x=al; c.align_y='CENTER'; c.extrude=h; c.resolution_u=8; c.materials.append(m); o=bpy.data.objects.new('t',c); o.location=(x,y,z); bpy.context.collection.objects.link(o); return o
def area(x,y,z,w,h,p,col=(1,1,1),to=(0,0,0)):
    l=bpy.data.lights.new('a','AREA'); l.shape='RECTANGLE'; l.size=w; l.size_y=h; l.energy=p; l.color=col; o=bpy.data.objects.new('a',l); o.location=(x,y,z); o.rotation_euler=(Vector(to)-o.location).to_track_quat('-Z','Y').to_euler(); bpy.context.collection.objects.link(o); return o
def world(top=.35,low=.01,col=(.8,.9,1)):
    w=bpy.data.worlds.new('w'); bpy.context.scene.world=w; w.use_nodes=True; t=w.node_tree; g=t.nodes.new('ShaderNodeTexGradient'); c=t.nodes.new('ShaderNodeTexCoord'); m=t.nodes.new('ShaderNodeMapping'); m.inputs['Rotation'].default_value=(0,0,math.pi/2); r=t.nodes.new('ShaderNodeValToRGB'); r.color_ramp.elements[0].position=.35; r.color_ramp.elements[0].color=(low,low,low,1); r.color_ramp.elements[1].position=.95; r.color_ramp.elements[1].color=(top*col[0],top*col[1],top*col[2],1)
    t.links.new(c.outputs['Generated'],m.inputs[0]); t.links.new(m.outputs[0],g.inputs[0]); t.links.new(g.outputs[0],r.inputs[0]); t.links.new(r.outputs[0],t.nodes['Background'].inputs[0])
def shoot(out,w=W,h=H,scale=1,spp=96,cx=0,cy=0,film=False,exposure=0,look='AgX - Medium High Contrast'):
    s=bpy.context.scene; c=bpy.data.cameras.new('c'); c.type='ORTHO'; c.ortho_scale=max(w,h); o=bpy.data.objects.new('c',c); o.location=(cx,cy,20); bpy.context.collection.objects.link(o); s.camera=o
    s.render.engine='CYCLES'; y=s.cycles; y.samples=spp; y.use_denoising=True; y.max_bounces=6; y.use_adaptive_sampling=True; y.adaptive_threshold=.02; s.render.resolution_x=round(w*200*scale); s.render.resolution_y=round(h*200*scale); s.render.film_transparent=film; s.view_settings.view_transform='AgX'; s.view_settings.look=look; s.view_settings.exposure=exposure
    s.render.image_settings.file_format='PNG'; s.render.image_settings.color_mode='RGBA' if film else 'RGB'; s.render.filepath=out; bpy.ops.render.render(write_still=True)

def rig(k=1,warm=(1,.95,.88),cool=(.78,.89,1)):
    # one large window above, a long low one behind, a faint cool rim from below
    world(.55,.03,(.9,.95,1)); area(-3,7,3.2,11,2.2,620*k,warm); area(7.5,3,2.2,2,6,260*k,(1,1,1)); area(-8.5,-1,2.4,1.5,6,200*k,cool); area(3,-7,2.6,9,1.2,230*k,cool); area(0,1,10,16,1,110*k)
def pointer(out,l,tail,w,col,hub,glow=0,Q=1,box=None):
    # needle and hub alone, pointing to the right, on nothing; the page turns it
    clear(); m=mat('n',col,0,.35,1,emit=col if glow else None,power=glow); b=mat('b',(.02,.02,.022),.5,.3); q=[(-tail,-w*.62),(-tail,w*.62),(0,w*.55),(l-.12,w*.16),(l,0),(l-.12,-w*.16),(0,-w*.55)]; prism(q[::-1],.10,.15,m,.018)
    rig(.8); shoot(out+'_ibre.png',l+tail+.4,.8,Q,128,(l-tail)/2,0,True)
    clear(); s=mat('s',(.78,.79,.80),1,.17); b=mat('b',(.012,.012,.013),.3,.3,1); lathe(rounded([(hub,.0),(hub,.20),(hub*.86,.27),(hub*.74,.25)],.02),s); lathe(rounded([(hub*.76,.24),(hub*.70,.30),(hub*.3,.33),(.0005,.335)],.03),b); rig(.8); shoot(out+'_gobek.png',hub*2+.3,hub*2+.3,Q,128,0,0,True)
def spun(t,b):
    # brushed in circles: two bright cones of light, as on a good watch
    n=t.nodes.new('ShaderNodeTangent'); n.direction_type='RADIAL'; n.axis='Z'; t.links.new(n.outputs[0],b.inputs['Tangent'])
def picture(path,scale):
    def f(t,b):
        c=t.nodes.new('ShaderNodeTexCoord'); m=t.nodes.new('ShaderNodeMapping'); m.inputs['Scale'].default_value=scale
        a=t.nodes.new('ShaderNodeTexImage'); a.image=bpy.data.images.load(path+'_c.png'); n=t.nodes.new('ShaderNodeTexImage'); n.image=bpy.data.images.load(path+'_n.png'); n.image.colorspace_settings.name='Non-Color'; q=t.nodes.new('ShaderNodeNormalMap'); q.inputs[0].default_value=.8
        t.links.new(c.outputs['Object'],m.inputs[0]); [t.links.new(m.outputs[0],x.inputs[0]) for x in(a,n)]; t.links.new(a.outputs[0],b.inputs['Base Color']); t.links.new(n.outputs[0],q.inputs[1]); t.links.new(q.outputs[0],b.inputs['Normal'])
    return f
def ramp(r,rim,z=0,hi=.10): return rounded([(r+.05,z-.5),(r+.02,z),(r-.02,z+hi*.55),(r-rim*.5,z+hi),(r-rim*.92,z+hi*.5),(r-rim,z-.03),(r-rim-.02,z-.22)],.03,8)
def carbon(path='/tmp/twill',n=512,q=8):
    import numpy as np
    from PIL import Image
    y,x=np.mgrid[:n,:n]; s=n//q; i=x//s; j=y//s; over=((i+j)%4)<2; u=(x%s)/s-.5; v=(y%s)/s-.5; nx=np.where(over,u*1.1,0.0); ny=np.where(over,0.0,v*1.1); fib=np.where(over,np.sin(x*2*np.pi/ (s/10)),np.sin(y*2*np.pi/(s/10)))*.10
    nx=nx+np.where(over,fib,0); ny=ny+np.where(over,0,fib); Image.fromarray((np.dstack([.5+nx*.5,.5-ny*.5,np.ones_like(nx)*.95]).clip(0,1)*255).astype('uint8')).save(path+'_n.png'); g=np.where(over,.17,.11); Image.fromarray((np.dstack([g,g,g*1.03])*255).astype('uint8')).save(path+'_c.png'); return path

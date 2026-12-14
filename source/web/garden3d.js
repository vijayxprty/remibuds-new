// The garden is a small, self-contained Three.js scene. No network, sensors or audio.
import * as T from './vendor/three.module.js';
const pi=Math.PI,tau=2*pi,clamp=(n,a,b)=>Math.max(a,Math.min(b,n));
const palette={leaf:0x65bf52,lime:0xb1e553,forest:0x249b6f,sun:0xffd040,orange:0xff8747,pot:0xf39457,eye:0x392029,teal:0x00879c};
const {leaf,lime,forest,sun,orange,pot,eye,teal}=palette;
function group(parent,x=0,y=0,z=0){
 const g=new T.Group();parent.add(g);g.position.set(x,y,z);return g;
}
function buildWorld(root,night,ratio,mini){
 const mats=new Map(),sphere=new T.SphereGeometry(1,18,12),small=new T.SphereGeometry(1,9,7);
 const flat=new T.CircleGeometry(1,32);
 function material(color){
   if(color.isMaterial)return color;
   if(!mats.has(color))mats.set(color,new T.MeshStandardMaterial({color,roughness:.81}));
   return mats.get(color);
 }
 function mesh(g,geo,c,x,y,z){
   const o=new T.Mesh(geo,material(c));o.position.set(x,y,z);g.add(o);return o;
 }
 function ball(g,c,x,y,z,w,h=w,d=w){
   const o=mesh(g,w<.115?small:sphere,c,x,y,z);o.scale.set(w,h,d);return o;
 }
 function cylinder(g,c,x,y,z,a,b,h,n=24){
   return mesh(g,new T.CylinderGeometry(a,b,h,n),c,x,y,z);
 }
 function arc(g,c,list,r){
   const path=new T.CatmullRomCurve3(list.map(p=>new T.Vector3(...p)));
   return mesh(g,new T.TubeGeometry(path,14,r,6,false),c,0,0,0);
 }
 function glow(c){return new T.MeshBasicMaterial({color:c})}
 function stamp(draw,w=128,h=w){
   const image=document.createElement('canvas');image.width=w;image.height=h;
   draw(image.getContext('2d'),w,h);
   const map=new T.CanvasTexture(image);map.colorSpace=T.SRGBColorSpace;
   return new T.MeshBasicMaterial({map,transparent:true,depthWrite:false});
 }
 const shade=stamp((ctx,w)=>{
   const grad=ctx.createRadialGradient(w/2,w/2,0,w/2,w/2,w/2);
   grad.addColorStop(0,'rgba(25,41,22,.55)');grad.addColorStop(.5,'rgba(21,56,28,.27)');grad.addColorStop(1,'rgba(23,45,16,0)');
   ctx.fillStyle=grad;ctx.fillRect(0,0,w,w);
 });
 function shadow(g,x,y,z,w,d){
   const o=mesh(g,flat,shade,x,y,z);o.scale.set(w,d,1);o.rotation.x=-pi/2;return o;
 }
 function smile(g,y,z,s){
   const pts=[[-.13,.012,0],[-.08,-.038,.009],[0,-.052,.014],[.08,-.038,.009],[.13,.012,0]];
   const a=group(g,0,y,z);a.scale.setScalar(s);arc(a,eye,pts,.022);
   for(const x of [-.13,.13])ball(a,eye,x,.012,0,.022);
 }
 function petal(g,c,x,y,z,s,angle){
   const o=ball(g,c,x,y,z,s*.45,s,s*.315);o.rotation.z=angle;return o;
 }
 function daisy(g,x,y,z,size,c){
   const f=group(g,x,y,z);f.scale.setScalar(size);
   for(let i=0;i<8;i++){
     const a=i*pi/4;petal(f,c,Math.sin(a)*.62,Math.cos(a)*.62,0,.46,-a);
   }
   ball(f,c===sun?0xad5123:sun,0,0,.125,.43,.43,.26);return f;
 }
 const potStand=group(root,mini?0:1.08,0,mini?0:.57);
 const plant=group(potStand);
 shadow(potStand,0,.01,0,.84,.63);
 if(!mini)potStand.rotation.y=-.23;
 const p=group(plant);
 cylinder(p,pot,0,.38,0,.57,.425,.73,36);
 ball(p,pot,0,.039,0,.43,.06,.43);
 cylinder(p,0xffac6b,0,.71,0,.626,.626,.16,36);
 for(const y of [.64,.79]){
   const rim=mesh(p,new T.TorusGeometry(.574,.052,8,38),0xffac6b,0,y,0);
   rim.rotation.x=pi/2;
 }
 ball(p,0x63392a,0,.796,0,.54,.088,.54);
 for(const d of [-1,1]){
   ball(p,eye,.177*d,.426,.491,.043,.054,.032);
   ball(p,0xff7455,.28*d,.367,.426,.066,.035,.028);
 }
 smile(p,.338,.495,.78);
 const shoot=group(plant,0,.84,0);
 // Use a single stem and show the bud or flower in place. Creating a new
 // renderer for each drink can leave a blank frame and reset the camera.
 const stem=1.19;
 const stalk=group(shoot);
 arc(stalk,0x379451,[[0,0,0],[-.035,.26*stem,.02],[.05,.76*stem,0],[0,stem,0]],.043);
 const blades=[];
 for(let i=0;i<4;i++){
   const sign=i%2?1:-1;
   const blade=petal(shoot,[leaf,lime,0x55bc52,0x89d446][i],sign*(i<2?.29:.21),0,.024,i<2?.413:.299,sign*-.94);
   blade.rotation.x=-.25;blades.push(blade);
 }
 const flower=daisy(shoot,0,stem+.18,0,.46,sun);
 const bud=ball(shoot,0xff875b,0,stem+.065,0,.113,.17,.117);
 function grow(next){
   const height=.5+clamp(next,0,1)*.69;
   stalk.scale.y=height/stem;
   blades.forEach((blade,i)=>{
     blade.visible=i<2||next>=.5;
     blade.position.y=height*(i<2?.56:.92)+(i%2?.13:.025);
   });
   bud.visible=next>=.5&&next<1;
   bud.position.y=height+.065;
   flower.visible=next>=1;
 }
 grow(ratio);
 if(mini)return {plant,shoot};
 const ground=group(root);
 // Rounded turf, rich soil and a meandering path leading to the plant.
 cylinder(ground,0x9c6043,0,-.52,0,3.02,2.66,.72,64);
 ball(ground,0xa56643,0,-.74,0,2.77,.39,2.77);
 cylinder(ground,0x71c450,0,-.164,0,2.93,3.045,.31,64);
 const edge=mesh(ground,new T.TorusGeometry(2.947,.165,9,64),0x75c74e,0,-.167,0);edge.rotation.x=pi/2;
 ball(ground,0x85d458,0,-.09,0,3.04,.097,3.04);
 const pebble=[0xffdda3,0xffe4b4,0xffeac4];
 for(let i=0;i<6;i++){
   const z=.79+i*.38,x=.51*Math.sin(1.6*z+.1);
   const o=ball(ground,pebble[i%3],x,.015,z,.33,.052,.159);o.rotation.y=Math.cos(i)*.41;
 }
 let seed=398;
 function random(){seed=(seed*16807)%2147483647;return seed/2147483647}
 for(let i=0;i<62;i++){
   const a=tau*i/62,r=2.9+.12*random(),x=r*Math.sin(a),z=r*Math.cos(a);
   ball(ground,[forest,0x55b957,leaf,0x94d448][i%4],x,-.21-random()*.08,z,.14+random()*.16,.17+.12*random(),.2);
   if(i%3===0)ball(ground,0xc6875e,x*.937,-.56,z*.937,.087,.067,.093);
 }
 function tree(x,z,h,c){
   const t=group(ground,x,0,z);t.scale.setScalar(h);
   shadow(t,0,.011,0,.9,.58);
   cylinder(t,0x9e583a,0,.48,0,.112,.165,.96,12);
   ball(t,c,0,1.2,0,.56,.697,.51);
   ball(t,c,-.32,1.071,.071,.37,.438,.378);ball(t,c,.35,1.11,.022,.39,.416,.378);
   ball(t,c,.095,1.57,-.038,.4,.47,.411);
   for(const [u,v] of [[-.37,1.25],[.19,1.46],[.43,1]]){
     ball(t,orange,u,v,.426,.102);
     petal(t,0xb6da44,u+.051,v+.11,.447,.074,-.8);
   }
 }
 tree(-1.996,-1.01,1.24,0x23aa72);tree(1.84,-1.31,1.05,0x43b660);
 tree(.96,-2.03,1.32,0x268e74);
 for(let i=-3;i<=3;i++){
   const x=i*.29,z=-2.63+x*x*.13;
   cylinder(ground,0xffdbab,x,.36,z,.082,.086,.73,9);
   ball(ground,0xffe4bb,x,.724,z,.088,.092,.088);
 }
 for(const y of [.224,.54])arc(ground,0xffdfb4,[[-1.12,y,-2.455],[0,y,-2.616],[1.12,y,-2.455]],.057);
 const blossoms=[];
 for(let i=0;i<29;i++){
   const angle=i/29*tau;
   if(Math.abs(Math.sin(angle))<.212&&Math.cos(angle)>0)continue;
   const r=2.32+random()*.435,x=r*Math.sin(angle),z=r*Math.cos(angle),s=.16+.13*random();
   const mound=group(ground,x,0,z);
   shadow(mound,0,.013,0,.46,.35);
   for(let j=-1;j<=1;j++)petal(mound,[0x299b66,0x69b536,0x449e46][j+1],j*.13,.102,0,s,-j*.93);
   if(i%3!==2){
     const f=daisy(ground,x,.26+s*.46,z,.113+random()*.094,[0xff6f88,0xffde54,0xff9bd1,0xffffed,0xc8a9fa][i%5]);
     f.rotation.x=-.49;f.rotation.y=-x*.17;blossoms.push(f);
   }
 }
 // The VMS buddy has separate articulated limbs, head, hood, eyes and feet.
 const base=group(root,-.76,0,.33);base.rotation.y=.18;
 shadow(base,0,.012,0,1.2,.69);
 const buddy=group(base);
 for(const d of [-1,1])ball(buddy,0xffb52e,d*.26,.174,.116,.25,.174,.33);
 ball(buddy,teal,0,.685,0,.677,.615,.518);
 ball(buddy,0x057086,0,.36,.005,.596,.095,.445);
 ball(buddy,0x13768a,0,.52,.387,.382,.158,.113);
 const hood=mesh(buddy,new T.TorusGeometry(.618,.13,10,40),0x009cb0,0,1.043,.004);
 hood.rotation.x=pi/2;hood.scale.y=.83;
 const arms=[];
 for(const d of [-1,1]){
   const arm=group(buddy,d*.504,.948,.032);arms.push(arm);
   arm.rotation.z=d*.55;
   ball(arm,0x008399,0,-.241,0,.188,.332,.19);
   ball(arm,0xffc537,0,-.544,.017,.174,.205,.183);
 }
 const letters=stamp((ctx,w,h)=>{
   ctx.font='900 78px "Noto Sans",sans-serif';ctx.textAlign='center';ctx.textBaseline='middle';
   ctx.fillStyle='#fffdf1';ctx.fillText('vms',w/2,h*.432);
 },210,112);
 mesh(buddy,new T.PlaneGeometry(.74,.397),letters,0,.739,.55);
 const head=group(buddy,0,1.634,0),eyes=[];
 ball(head,sun,0,0,0,.809,.788,.741);
 ball(head,0xffb42b,.076,.798,.087,.216,.123,.128).rotation.z=-.35;
 for(const d of [-1,1]){
   const e=group(head,d*.342,.019,.672);eyes.push(e);
   e.rotation.y=d*.37;
   ball(e,0x2e1724,0,0,0,.087,.119,.048);
   ball(e,glow(0xffffff),.021,.044,.045,.022);
   ball(head,0xff824f,d*.46,-.141,.586,.105,.074,.057).rotation.y=d*.52;
 }
 for(const d of [-1,1]){
   arc(head,eye,[[d*.284,.254,.646],[d*.35,.273,.604],[d*.407,.247,.581]],.019);
 }
 ball(head,0x551e23,0,-.13,.722,.151,.092,.041);
 arc(head,0x551e23,[[-.147,-.087,.731],[-.082,-.129,.744],[.082,-.129,.744],[.147,-.087,.731]],.025);
 ball(head,0xff6f50,0,-.17,.75,.081,.041,.024);
 head.rotation.x=-.17;
 // Dappled, low-cost baked geometry reduces draw calls on mobile GPUs.
 function batch(g){
   g.updateWorldMatrix(true,true);
   const inv=g.matrixWorld.clone().invert(),buckets=new Map();
   g.traverse(m=>{
     if(!m.isMesh||m.material.transparent)return;
     const geo=m.geometry.index?m.geometry.toNonIndexed():m.geometry.clone();
     geo.applyMatrix4(new T.Matrix4().multiplyMatrices(inv,m.matrixWorld));
     if(!buckets.has(m.material.type))buckets.set(m.material.type,{p:[],n:[],c:[],sources:[]});
     const b=buckets.get(m.material.type);b.sources.push(m);
     const {position,normal}=geo.attributes;
     for(let i=0;i<position.array.length;i+=3){
       b.p.push(position.array[i],position.array[i+1],position.array[i+2]);
       b.n.push(normal.array[i],normal.array[i+1],normal.array[i+2]);
       b.c.push(m.material.color.r,m.material.color.g,m.material.color.b);
     }
     geo.dispose();
   });
   for(const b of buckets.values()){
     b.sources.forEach(o=>o.removeFromParent());
     const geo=new T.BufferGeometry();
     for(const [name,arr] of [['position',b.p],['normal',b.n],['color',b.c]])geo.setAttribute(name,new T.Float32BufferAttribute(arr,3));
     mesh(g,geo,new T.MeshStandardMaterial({vertexColors:true,roughness:.82}),0,0,0);
   }
 }
 batch(ground);
 const butterflies=[];
 for(let i=0;i<2;i++){
   const fly=group(root);
   const wings=[];
   for(const d of [-1,1]){
     const wing=group(fly);wings.push(wing);
     ball(wing,i?0xff8d49:0xe885ff,d*.105,.044,0,.112,.122,.04);
     ball(wing,i?0xffbf5e:0xb597ff,d*.079,-.068,0,.08,.068,.033);
   }
   ball(fly,eye,0,0,0,.024,.104,.02);butterflies.push({fly,wings});
 }
 const sparks=[];
 const light=glow(night?0xffef9f:0xfffbb5);
 for(let i=0;i<16;i++)sparks.push(ball(root,light,0,0,0,.024));
 return {buddy,head,arms,eyes,plant,shoot,sparks,butterflies,grow};
}

export function renderGarden(canvas,{night=false,ratio=0,mini=false,still=false,done=false}={}){
 const gl=canvas.getContext('webgl2',{alpha:true,antialias:true,preserveDrawingBuffer:still,powerPreference:'low-power'});
 if(!gl)throw new Error('WebGL2 unavailable');
 const renderer=new T.WebGLRenderer({canvas,context:gl,alpha:true,antialias:true});
 const scene=new T.Scene(),root=group(scene);
 const camera=new T.OrthographicCamera(-1,1,1,-1,.01,55);
 const target=mini?(ratio>=1?1.35:ratio>=.5?1.09:.888):.885;
 camera.position.set(0,target+(mini?3.6:6.85),17);
 camera.lookAt(0,target,0);
 const key=new T.DirectionalLight(night?0xffeed9:0xfff0d1,2.22);key.position.set(-4,7,5);
 const rim=new T.DirectionalLight(night?0x99e9ff:0xfff8b7,1.92);rim.position.set(2,5,-5);
 scene.add(key,rim,new T.HemisphereLight(night?0xdcefff:0xfffcfa,night?0xbc98a9:0xffc29e,night?1.68:1.72));
 const world=buildWorld(root,night,ratio,mini);
 let last=0,t=0,yaw=0,turn=0,drag=null,burst=-10,complete=done,disposed=false;
 const motion=matchMedia('(prefers-reduced-motion: reduce)');
 function size(){
   const width=canvas.clientWidth||480,height=canvas.clientHeight||420;
   renderer.setPixelRatio(still?2:Math.min(1.7,window.devicePixelRatio||1));
   renderer.setSize(width,height,false);
   const aspect=width/height,span=mini?(ratio>=1?3.02:ratio>=.5?2.41:2.06):Math.max(7.12,6.02*aspect);
   camera.left=-span/2;camera.right=span/2;camera.top=span/(aspect*2);camera.bottom=-camera.top;
   camera.updateProjectionMatrix();
 }
 function draw(){
   const {plant,shoot,head,buddy,arms,eyes,sparks,butterflies}=world;
   const jump=clamp((t-burst)/.82,0,1),happy=Math.sin(jump*pi);
   yaw+=(turn-yaw)*(motion.matches?1:.22);
   root.rotation.y=yaw+Math.sin(t*.69)*.038;
   plant.position.y=happy*.11;
   shoot.rotation.z=.065*Math.sin(1.8*t)+.18*happy;
   if(!mini){
     buddy.position.y=happy*.32-.012+.011*Math.sin(t*2);
     head.rotation.z=Math.sin(t*1.6)*.064+happy*.18;
     head.rotation.y=Math.sin(t*.85)*.1;
     for(const e of eyes)e.scale.y=1-.93*Math.pow(Math.max(0,Math.sin(t*1.6)),50);
     arms[0].rotation.z=-1.85+.29*Math.sin(3.3*t)-happy*.64;
     arms[1].rotation.z=.46+.19*Math.cos(2*t)+happy*.88;
     butterflies.forEach(({fly,wings},i)=>{
       const s=i?1:-1,k=t*(i?.94:.73);
       fly.position.set(s*(1.76+.48*Math.cos(k)),1.95+.27*Math.sin(k*2)+.28*happy,.74+.72*Math.sin(k));
       fly.rotation.z=.47*Math.cos(k*2);
       wings[1].rotation.y=-.88*Math.sin(10*t);wings[0].rotation.y=-wings[1].rotation.y;
     });
     sparks.forEach((p,i)=>{
       const a=i*2.4+t*.18,rad=2.6-happy*1.1;
       p.position.set(Math.sin(a)*rad,.51+(i%6)*.29+.23*Math.sin(i+t*1.5)+happy,Math.cos(a)*rad);
       p.scale.setScalar((night||complete?.026:.017)*(1.18+Math.sin(t*2+i))+.042*happy);
     });
   }
   renderer.render(scene,camera);
 }
 function frame(now){
   if(disposed||document.hidden||motion.matches)return;
   if(now-last>=32){
     t+=Math.min(.08,(now-last)/1000);last=now;draw();
   }
   raf=requestAnimationFrame(frame);
 }
 let raf;
 function restart(){cancelAnimationFrame(raf);last=performance.now();draw();if(!still)frame(last)}
 function react(won){complete=won;burst=t;draw()}
 function down(e){if(e.isPrimary){canvas.setPointerCapture?.(e.pointerId);drag={x:e.clientX,from:turn}}}
 function move(e){if(drag&&e.isPrimary)turn=clamp(drag.from+(e.clientX-drag.x)/canvas.clientWidth*1.6,-.76,.76);if(motion.matches)draw()}
 function up(e){if(drag&&Math.abs(e.clientX-drag.x)<7)react(complete);drag=null}
 function resize(){size();draw()}
 size();restart();
 const observer=new ResizeObserver(resize);
 if(!still){
   observer.observe(canvas);
   canvas.addEventListener('pointerdown',down);canvas.addEventListener('pointermove',move);
   canvas.addEventListener('pointerup',up);canvas.addEventListener('pointercancel',()=>drag=null);
   document.addEventListener('visibilitychange',restart);
   motion.addEventListener('change',restart);
 }
 return {react,updateWater(next){
   world.grow(next);
   react(complete);
 },dispose(){
   if(disposed)return;
   disposed=true;cancelAnimationFrame(raf);observer.disconnect();
   document.removeEventListener('visibilitychange',restart);
   motion.removeEventListener('change',restart);
   scene.traverse(o=>{o.geometry?.dispose();if(o.material){o.material.map?.dispose();o.material.dispose()}});
   renderer.dispose();renderer.forceContextLoss();
 }};
}

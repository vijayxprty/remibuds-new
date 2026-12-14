import {dayKey} from './core.js';
import {hydration, waterTotal, addWater, undoWater} from './hydration.js';
import {icon} from './icons.js';

export const previewPlant=(total,goal)=>total>=goal?'bloom':total*2>=goal?'leaves':'sprout';
export function gardenProgress(state,day=dayKey()){
 const garden=state.garden||{};
 return garden.sunDate===day?7:garden.playDate===day?(garden.suns&7):0;
}
export function collectSun(state,index,day=dayKey()){
 if(!Number.isInteger(index)||index<0||index>2)return false;
 const progress=gardenProgress(state,day);
 if(progress&(1<<index))return false;
 const suns=progress|(1<<index), garden={...state.garden,playDate:day,suns};
 if(suns===7){
   garden.sunDate=day;
   garden.visits=(Number.isSafeInteger(garden.visits)&&garden.visits>0?garden.visits:0)+1;
 }
 state.garden=garden;
 return true;
}

const sunFace=`<svg viewBox="0 0 60 60" aria-hidden="true">
 <g fill="#ffb839">${Array.from({length:10},(_,i)=>`<path transform="rotate(${i*36} 30 30)" d="M23 11L28 3Q30 0 32 3L37 11Z"/>`).join('')}</g>
 <circle cx="30" cy="30" r="21" fill="#ffa831"/><circle cx="30" cy="29" r="20" fill="#ffda4d"/>
 <path d="M15 23Q19 14 28 14" fill="none" stroke="#fff3a5" stroke-width="3" stroke-linecap="round"/>
 <g fill="#603c1c"><ellipse cx="23" cy="29" rx="2" ry="2.6"/><ellipse cx="37" cy="29" rx="2" ry="2.6"/></g>
 <path d="M27 34Q30 38 33 34" fill="none" stroke="#603c1c" stroke-width="2" stroke-linecap="round"/>
 <g fill="#ff9b42"><ellipse cx="19" cy="33" rx="3" ry="2"/><ellipse cx="41" cy="33" rx="3" ry="2"/></g>
</svg>`;
function gardenBody(){
 const points=Array.from({length:27},(_,i)=>`<i style="left:${(i*37+3)%99}%;top:${i*i*31%94}%;animation-delay:-${i*.37}s"></i>`).join('');
 return `<div class="garden-visit">
  <div class="garden-visual">
   <div aria-hidden="true" class="garden-sky">${points}<b></b><b></b><b></b></div>
   <div class="garden-suns">${[0,1,2].map(i=>`<button type="button" data-sun="${i}" aria-label="Collect sunshine ${i+1}"><span class="btn-label">${sunFace}</span></button>`).join('')}</div>
   <div id="garden-scene" role="img" aria-label="Your buddy and a potted plant on a floating island"></div>
  </div>
  <div class="garden-sheet">
   <section class="sun-task">
    <div><h3 id="garden-message" role="status"></h3><p id="garden-tip"></p></div>
    <span class="sun-count">${icon('sun')}<strong></strong></span>
    <button type="button" id="garden-replay" hidden>Play again</button>
   </section>
   <section class="garden-water">
    <div><h3>Water today</h3><strong id="garden-total"></strong></div>
    <progress aria-label="Water goal progress" max="100"></progress>
    <div><button class="primary" type="button" id="garden-drink"><span class="btn-label"></span></button>
    <button type="button" class="ghost" id="garden-undo">Undo last drink</button></div>
   </section>
  </div>
 </div>`;
}

export function openGarden(modal,getState,save,render){
 modal('Your buddy garden',gardenBody());
 const dialog=document.querySelector('#modal'), $=sel=>dialog.querySelector(sel);
 const scene=$('#garden-scene'),title=$('#garden-message'),tip=$('#garden-tip');
 const buttons=[...dialog.querySelectorAll('[data-sun]')], replay=$('#garden-replay'),counter=$('.sun-count');
 let day=dayKey(),mask=gardenProgress(getState(),day),view,active=true,frameKey='',token=0;
 const reduced=matchMedia('(prefers-reduced-motion: reduce)');
 const signal=new AbortController();
 const live=()=>active&&dialog.open&&scene.isConnected;
 function dispose(){
   active=false;signal.abort();view?.dispose();view=null;
   clearInterval(tick);
 }
 function setScene(ratio){
   const night=document.documentElement.dataset.theme==='night';
   const key=night+'-'+ratio;
   if(key===frameKey)return;
   const stage=previewPlant(ratio,1);
   const src='art/island-'+(night?'night':'day')+(stage==='sprout'?'':'-'+stage)+'.png';
   scene.setAttribute('aria-label','Your buddy with '+({sprout:'a sprout',leaves:'a budding plant',bloom:'a blooming sunflower'})[stage]+' in the garden');
   if(frameKey.startsWith(night+'-')&&view){
     frameKey=key;
     scene.querySelector('img').src=src;
     view.updateWater(ratio);
     return;
   }
   frameKey=key;const current=++token;
   view?.dispose();view=null;
   const c=document.createElement('canvas'),poster=document.createElement('img');
   poster.src=src;poster.alt='';
   scene.dataset.engine='poster';scene.replaceChildren(poster,c);
   c.addEventListener('webglcontextlost',()=>{if(current===token&&live()){scene.dataset.engine='poster';view?.dispose();view=null}},{once:true});
   import('./garden3d.js').then(({renderGarden})=>{
     if(!live()||current!==token)return;
     view=renderGarden(c,{night,ratio,done:mask===7});
     scene.dataset.engine='3d';
   }).catch(()=>{if(live()&&current===token)scene.dataset.engine='poster'});
 }
 function display(){
   const state=getState(),h=hydration(state),total=waterTotal(state),ratio=Math.min(1,total/h.goalMl);
   const count=buttons.filter((b,i)=>mask&(1<<i)).length;
   buttons.forEach((b,i)=>{
     b.disabled=Boolean(mask&(1<<i));
     b.setAttribute('aria-label',(b.disabled?'Collected sunshine ':'Collect sunshine ')+(i+1));
   });
   const won=mask===7;
   $('.garden-visit').classList.toggle('garden-won',won);
   title.textContent=['Catch the sunshine','Two suns left','One more sun!','Sunshine collected!'][count];
   tip.textContent=won?'Tap your buddy to celebrate.':'Tap the suns above your buddy.';
   counter.hidden=won;replay.hidden=!won;
   $('.sun-count strong').textContent=count+' / 3';
   $('#garden-total').textContent=total.toLocaleString()+' / '+h.goalMl.toLocaleString()+' ml';
   $('.garden-water progress').value=ratio*100;
   $('#garden-drink .btn-label').textContent='Log '+h.cupMl+' ml';
   $('#garden-undo').disabled=!total;
   setScene(ratio);
 }
 function refresh(){
   if(!live())return;
   if(day!==dayKey()){day=dayKey();mask=gardenProgress(getState(),day)}
   display();
 }
 function celebrate(){
   if(!reduced.matches){
     const stage=$('.garden-visual');
     for(let i=0;i<20;i++){
       const dot=document.createElement('i');dot.className='twinkle';
       dot.style.setProperty('--dx',Math.cos(i*2.4)*(88+i*4)+'px');
       dot.style.setProperty('--dy',-100-Math.sin(i*2.4)*110+'px');
       dot.style.background=['#ffaf75','#f9dc64','#fff','#82efc1'][i%4];
       stage.append(dot);setTimeout(()=>dot.remove(),1200);
     }
   }
 }
 function failure(){
   title.textContent='Couldn’t save that change';
   tip.textContent='Please try again.';mask=gardenProgress(getState());
 }
 buttons.forEach((b,i)=>b.onclick=()=>{
   refresh();
   if(mask&(1<<i))return;
   if(collectSun(getState(),i,day)){
     try{save()}catch{failure();return}
   }
   mask|=1<<i;
   display();view?.react(mask===7);if(mask===7)celebrate();
 });
 replay.onclick=()=>{mask=0;display();buttons[0].focus({preventScroll:true})};
 scene.onclick=()=>{if(mask===7)celebrate()};
 function drink(undo){
   const state=getState();
   if(undo){if(!undoWater(state))return}
   else addWater(state,hydration(state).cupMl);
   try{save()}catch{failure();return}
   render();refresh();
   $('#garden-total').setAttribute('role','status');
 }
 $('#garden-drink').onclick=()=>drink(false);
 $('#garden-undo').onclick=()=>drink(true);
 const tick=setInterval(()=>{if(live()&&day!==dayKey())refresh()},15000);
 document.addEventListener('visibilitychange',()=>{if(!document.hidden)refresh()},{signal:signal.signal});
 dialog.addEventListener('close',dispose,{once:true});
 display();
}

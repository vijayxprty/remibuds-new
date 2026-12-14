import {dayKey} from './core.js';
import {icon} from './icons.js';

// Dates are civil calendar days. Use UTC only for arithmetic to avoid DST
// transitions. "Today" always comes from the device's local clock.
const pad=n=>String(n).padStart(2,'0');
const instant=key=>new Date(key+'T12:00:00Z');
const keyOf=d=>d.toISOString().slice(0,10);
const monthOf=key=>key.slice(0,7)+'-01';
const lower='0001-01-01', upper='9999-12-31';
const weekdayFormat=new Intl.DateTimeFormat(undefined,{weekday:'short',timeZone:'UTC'});
const dateFormat=new Intl.DateTimeFormat(undefined,{dateStyle:'full',calendar:'gregory',timeZone:'UTC'});
const monthFormat=new Intl.DateTimeFormat(undefined,{month:'long',year:'numeric',calendar:'gregory',timeZone:'UTC'});
const weekdays=Array.from({length:7},(_,i)=>weekdayFormat.format(instant('2023-01-0'+(i+1))));

export function stepDay(key,delta){
 const d=instant(key);
 d.setUTCDate(d.getUTCDate()+delta);
 return d.getUTCFullYear()<1?lower:d.getUTCFullYear()>9999?upper:keyOf(d);
}
export function monthGrid(key){
 const first=monthOf(key), last=instant(first);
 last.setUTCMonth(last.getUTCMonth()+1,0);
 const days=Array.from({length:last.getUTCDate()},(_,i)=>first.slice(0,8)+pad(i+1));
 return {first,offset:instant(first).getUTCDay(),days};
}
export function adjacentMonth(key,step,min=lower,max=upper){
 const d=instant(monthOf(key));
 d.setUTCMonth(d.getUTCMonth()+step);
 if(d.getUTCFullYear()<1||d.getUTCFullYear()>9999)return null;
 const first=keyOf(d);
 return first<monthOf(min)||first>monthOf(max)?null:first;
}
export function dateLabel(key){
 const format={weekday:'long',day:'numeric',month:'long',calendar:'gregory',timeZone:'UTC'};
 if(key.slice(0,4)!==dayKey().slice(0,4))format.year='numeric';
 return instant(key).toLocaleDateString([],format);
}
const closers=new WeakMap();
export function closeCalendar(scope=document,refocus=true){
 const button=scope.querySelector('[aria-expanded="true"][data-calendar-toggle]');
 const close=closers.get(button);
 if(!close)return false;
 close(refocus);
 return true;
}
function reveal(panel){
 // Leave the current month clear of the fixed tabs, Add and sticky form title.
 const dialog=panel.closest('dialog');
 const rect=panel.getBoundingClientRect();
 let bottom=dialog?dialog.getBoundingClientRect().bottom:innerHeight;
 if(!dialog)for(const control of document.querySelectorAll('.day-fab, .star-nav')){
   if(control.offsetHeight&&getComputedStyle(control).position==='fixed')
     bottom=Math.min(bottom,control.getBoundingClientRect().top);
 }
 const top=dialog?dialog.querySelector('.dialoghead').getBoundingClientRect().bottom:0;
 const delta=Math.min(rect.bottom-bottom+10,rect.top-top-6);
 if(delta>0)(dialog||window).scrollBy(0,Math.ceil(delta));
}
function mount(toggle,panel,selection,onPick,field=null){
 const scope=panel.closest('dialog')||document;
 const min=field?.min||lower, max=field?.max||upper;
 const fit=key=>key<min?min:key>max?max:key;
 let month, cursor;
 function close(focus=true){
   panel.hidden=true;
   panel.replaceChildren();
   toggle.setAttribute('aria-expanded','false');
   if(focus){
     toggle.focus({preventScroll:true});
     const bounds=toggle.getBoundingClientRect();
     const top=field?scope.querySelector('.dialoghead').getBoundingClientRect().bottom:0;
     if(bounds.top<top||bounds.bottom>innerHeight)toggle.scrollIntoView({block:'center'});
   }
 }
 closers.set(toggle,close);
 function paint(focusSelector){
   const selected=selection(),today=dayKey();
   const {first,offset,days}=monthGrid(month);
   const prev=adjacentMonth(first,-1,min,max),next=adjacentMonth(first,1,min,max);
   const trim=field?.name==='start'&&selected;
   if(!cursor||!days.includes(cursor))cursor=fit(days.includes(selected)?selected:days.includes(today)?today:first);
   const arrow=(step,enabled)=>'<button type="button" data-month="'+step+'" aria-label="'+(step<0?'Previous':'Next')+' month"'+(enabled?'':' disabled')+'>'+icon(step<0?'previous':'next')+'</button>';
   panel.innerHTML='<div class="month-head">'+arrow(-1,prev)+'<strong aria-live="polite" aria-atomic="true"></strong>'+arrow(1,next)+'</div>'+
    '<div class="month-grid">'+weekdays.map(()=>'<span class="weekday" aria-hidden="true"></span>').join('')+
    days.map((day,i)=>'<button type="button" data-pick="'+day+'" aria-pressed="'+(day===selected)+'"'+
     (day===today?' aria-current="date"':'')+(day<min||day>max?' disabled':'')+
     ' tabindex="'+(day===cursor?0:-1)+'"'+(i===0?' style="grid-column-start:'+(offset+1)+'"':'')+
     '><span class="btn-label">'+(i+1)+'</span></button>').join('')+'</div>'+
    (trim?'<button type="button" data-clear-date><span class="btn-label">Clear date</span></button>':'');
   panel.querySelector('strong').textContent=monthFormat.format(instant(first));
   panel.querySelectorAll('.weekday').forEach((el,i)=>el.textContent=weekdays[i]);
   panel.querySelectorAll('[data-pick]').forEach(el=>el.setAttribute('aria-label',dateFormat.format(instant(el.dataset.pick))));
   if(focusSelector){
     const target=panel.querySelector(focusSelector+':not(:disabled)')||panel.querySelector('[tabindex="0"]');
     target?.focus({preventScroll:true});
   }
   reveal(panel);
 }
 function expand(event){
   if(!panel.hidden){close();return;}
   closeCalendar(scope,false);
   cursor=fit(selection()||dayKey());
   month=monthOf(cursor);
   toggle.setAttribute('aria-expanded','true');
   panel.hidden=false;
   paint(event?.detail===0?'[tabindex="0"]':null);
 }
 toggle.addEventListener('click',expand);
 if(field){
   // Keep native date entry for keyboards. A touch opens the same inline grid.
   field.addEventListener('click',e=>{e.preventDefault();expand(e)});
   field.addEventListener('input',()=>{if(!panel.hidden)close(false)});
 }
 panel.onclick=e=>{
   const button=e.target.closest('button');
   if(!button||button.disabled)return;
   if(button.dataset.month){
     const step=Number(button.dataset.month),target=adjacentMonth(month,step,min,max);
     if(target){month=target;paint('[data-month="'+step+'"]')}
     return;
   }
   const choice=button.dataset.pick;
   if(choice||button.hasAttribute('data-clear-date')){
     close();
     onPick(choice||'');
   }
 };
 panel.onkeydown=e=>{
   const key=e.target.dataset.pick;
   if(!key)return;
   const move={ArrowLeft:-1,ArrowRight:1,ArrowUp:-7,ArrowDown:7,Home:-instant(key).getUTCDay(),End:6-instant(key).getUTCDay()};
   let next;
   if(e.key in move)next=stepDay(key,move[e.key]);
   else if(e.key==='PageUp'||e.key==='PageDown'){
     const offset=(e.key==='PageUp'?-1:1)*(e.shiftKey?12:1);
     const target=adjacentMonth(key,offset,min,max);
     if(target){
       const days=monthGrid(target).days;
       next=days[Math.min(Number(key.slice(-2)),days.length)-1];
     }
   }else return;
   e.preventDefault();
   if(next){
     cursor=fit(next);month=monthOf(cursor);
     paint('[tabindex="0"]');
   }
 };
}
export function bindPageCalendar(selection,onPick){
 const toggle=document.getElementById('date-toggle');
 if(toggle)mount(toggle,document.getElementById('date-calendar'),selection,onPick);
}
export function bindDateFields(dialog){
 dialog.querySelectorAll('input[type=date]').forEach(field=>{
   const label=field.closest('label'),name=field.id||field.name;
   const row=document.createElement('div');
   row.className='date-field-row';
   label.after(row);
   field.id ||= 'date-field-'+name;
   label.htmlFor=field.id;
   const panel=document.createElement('div');
   panel.className='month-panel';
   panel.id='month-'+name;
   panel.hidden=true;
   panel.setAttribute('role','group');
   panel.setAttribute('aria-label',label.textContent.trim()+' calendar');
   const toggle=document.createElement('button');
   toggle.type='button';toggle.dataset.dateField=name;toggle.dataset.calendarToggle='';
   toggle.setAttribute('aria-controls',panel.id);toggle.setAttribute('aria-expanded','false');
   toggle.setAttribute('aria-label','Calendar for '+label.textContent.trim());
   toggle.innerHTML='<span class="btn-label">'+icon('calendar')+'</span>';
   row.append(field,toggle);
   row.after(panel);
   mount(toggle,panel,()=>field.value,day=>{
      field.value=day;
      field.dispatchEvent(new Event('input',{bubbles:true}));
      field.dispatchEvent(new Event('change',{bubbles:true}));
   },field);
 });
}

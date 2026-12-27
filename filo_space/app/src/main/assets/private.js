'use strict'
const $=id=>document.getElementById(id)
const native=window.Device, encoder=new TextEncoder(), decoder=new TextDecoder()
const random=n=>crypto.getRandomValues(new Uint8Array(n))
const bytes=s=>Uint8Array.from(atob(s),c=>c.charCodeAt(0))
function b64(v){
 let s=''
 for(let i=0;i<v.length;i+=16384)s+=String.fromCharCode(...v.subarray(i,i+16384))
 return btoa(s)
}
async function derive(pass,salt){
 const raw=await crypto.subtle.importKey('raw',encoder.encode(pass),'PBKDF2',false,['deriveBits'])
 return new Uint8Array(await crypto.subtle.deriveBits({name:'PBKDF2',hash:'SHA-256',salt:bytes(salt),iterations:600000},raw,256))
}
const importKey=raw=>crypto.subtle.importKey('raw',raw,'AES-GCM',false,['encrypt','decrypt'])
async function seal(key,obj){
 const iv=random(12)
 return b64(iv)+'.'+b64(new Uint8Array(await crypto.subtle.encrypt({name:'AES-GCM',iv},key,encoder.encode(JSON.stringify(obj)))))
}
async function unseal(key,blob){
 const [iv,body]=blob.split('.')
 return JSON.parse(decoder.decode(await crypto.subtle.decrypt({name:'AES-GCM',iv:bytes(iv)},key,bytes(body))))
}
async function request(payload){
 if(native){
  if(!payload)return JSON.parse(native.load())
  if(!native.save(String(payload.rev),JSON.stringify(payload.box)))throw Error('conflict')
  return {rev:payload.rev+1}
 }
 const result=await fetch('/v1/private',{method:payload?'PUT':'GET',headers:{'X-Folio-Key':'desktop','Content-Type':'application/json'},body:payload?JSON.stringify(payload):undefined,cache:'no-store'})
 if(!result.ok)throw Error(result.status===409?'conflict':'offline')
 return result.json()
}
let current,key,rawKey,pages={},selected,dirty=false,running,timer,idle,locked=false
const status=txt=>{ $('status').textContent=txt;const inner=document.querySelector('iframe')?.contentDocument?.getElementById('state');if(inner)inner.textContent=txt }
function show(id){
 if(id!=='library')native?.browse?.('')
 for(const v of ['gate','library','editor','organize'])$(v).hidden=v!==id
 $('lock').hidden=id==='gate'
 $('msg').textContent=''
}
function resetIdle(){clearTimeout(idle);if(key)idle=setTimeout(lockNow,180000)}
for(const e of ['pointerdown','keydown','input'])addEventListener(e,resetIdle)
async function init(){
 try{
  current=await request()
  const setup=!current.box
  $('title').textContent=setup?'Set up Private':'Unlock Private'
  $('info').textContent=setup?'Set a long passcode of at least six characters. Set up on one device, then let it sync before unlocking on the other. A lost passcode cannot be reset.':'Your private notes and drawings are encrypted. Enter your passcode to open them.'
  $('confirm').hidden=!setup
  $('unlock').textContent=setup?'Create private library':'Unlock'
  $('bio').hidden=setup||!native?.enrolled()
 }catch{$('msg').textContent='Could not load Private. Open it again after reconnecting.'}
}
async function unlock(raw){
 const k=await importKey(raw)
 if(current.box){
  if(await unseal(k,current.box.proof)!=='Folio Private 1')throw Error()
 }else{
  const box={salt:current.salt,proof:await seal(k,'Folio Private 1'),items:{}}
  const {rev}=await request({box,rev:current.rev})
  current={box,rev}
 }
 key=k;rawKey=raw
 $('pin').value=$('confirm').value=''
 $('enable').hidden=!native?.supported()||native.enrolled()
 resetIdle();await list()
}
document.querySelector('form').onsubmit=async ev=>{
 ev.preventDefault()
 if(!current||$('unlock').disabled)return
 const pass=$('pin').value
 if(!current.box&&pass!==$('confirm').value){$('msg').textContent='Passcodes do not match.';return}
 $('unlock').disabled=true;status('Checking…')
 try{
  current.salt=current.box?.salt||b64(random(16))
  await unlock(await derive(pass,current.salt))
 }catch{$('msg').textContent=current.box?'Could not unlock. Check your passcode.':'Could not create Private. Reopen to check for a synced library.'}
 finally{$('unlock').disabled=false;status('')}
}
$('bio').onclick=()=>native.auth('')
$('enable').onclick=()=>native.auth(b64(rawKey))
window.bioResult=async value=>{
 if(value==='enabled'){$('enable').hidden=true;render();status('Biometrics enabled');return}
 try{await unlock(bytes(value))}catch{$('msg').textContent='Biometric unlock unavailable. Use the passcode.'}
}
const ui=window.FolioUI
const options=JSON.parse(native?native.appearance():localStorage.getItem('folio.ui')||'{}')
ui.configure(options)
const accent=/^#[a-f0-9]{6}$/i.test(options.accent)?options.accent:'#6656ae'
document.documentElement.style.setProperty('--accent',accent)
if(options.font==='Apple Style')document.body.style.fontFamily='-apple-system,BlinkMacSystemFont,Inter,system-ui'
const mode=options.mode?.toLowerCase()
const dark=['dark','oled'].includes(mode)||((!mode||mode==='system')&&matchMedia('(prefers-color-scheme:dark)').matches)
if(dark)document.body.classList.add('dark')
if(mode==='custom'&&/^#[a-f0-9]{6}$/i.test(options.paper)){
 document.body.style.setProperty('--paper',options.paper)
 const [r,g,b]=options.paper.slice(1).match(/../g).map(v=>parseInt(v,16))
 document.body.classList.toggle('dark',r*.299+g*.587+b*.114<151)
}
for(const [id,k] of Object.entries({back:'back',lock:'lock',newStack:'stack',newTag:'tag',note:'plus',canvas:'canvas'}))$(id).insertAdjacentHTML('afterbegin',ui.icon(k))
let scope='',filter='',epoch=0,draft=null,committing=false,rendered=-1
const active=(id,kind)=>pages[id]?.kind===kind&&!pages[id].removed
const records=kind=>Object.keys(pages).filter(id=>active(id,kind)).sort((a,b)=>pages[a].created-pages[b].created||a.localeCompare(b))
const tagsFor=s=>records('tag').filter(id=>pages[id].stackId===s)
const named=(tag,name)=>{const el=document.createElement(tag);el.textContent=name;return el}
function button(label,action,tone,cls=''){
 const el=named('button',label)
 el.onclick=action;el.className=cls;el.style.setProperty('--tone',ui.hex(tone));return el
}
function editControl(id){
 const e=button('',()=>organize(pages[id].kind,id))
 e.setAttribute('aria-label','Edit '+pages[id].name);e.innerHTML=ui.icon('edit')
 return e
}
function stackRow(id,hero){
 const row=named('div',''),s=pages[id],ts=tagsFor(id)
 row.className='stackRow'+(hero?' hero':'');row.style.setProperty('--tone',ui.hex(s.color))
 const open=button('',()=>{scope=hero?'':id;filter='';render()})
 open.innerHTML=ui.stack(ts.map(t=>pages[t].color),s.color)
 const title=named('span',s.name)
 title.append(named('small',ts.length+' tag'+(ts.length===1?'':'s')))
 open.append(title);row.append(open,editControl(id))
 if(!hero){
  const add=button('',()=>{scope=id;filter='';$('note').click()},null,'quickAdd')
  add.setAttribute('aria-label','Add to '+s.name);add.innerHTML=ui.icon('plus');row.append(add)
 }
 return row
}
let visibleScope=''
for(const mode of ui.sortModes)$('vaultSort').add(new Option(mode,mode))
$('vaultSort').onchange=render
$('vaultQuery').oninput=render
const includesQuery=s=>(s||'').toLowerCase().includes($('vaultQuery').value.trim().toLowerCase())
function render(){
 if(locked)return
 if(!active(scope,'stack'))scope=''
 if(!scope||!tagsFor(scope).includes(filter))filter=''
 const entering=$('library').hidden||visibleScope!==scope
 show('library')
 if(native?.browse){
  tintPage(null,null)
  const rows=Object.entries(pages).filter(([,o])=>!o.removed).map(([id,o])=>({
    id,kind:o.kind||'',name:o.name||'',created:o.created||o.time,time:o.time,pinned:!!o.pinned,
    stackId:o.stackId||'',tagIds:o.tagIds||[],color:o.color||'#777777',text:(o.text||'').slice(0,260),drawing:!!o.board
  })).sort((a,b)=>a.created-b.created||a.id.localeCompare(b.id))
  native.browse(JSON.stringify({rows,scope,bio:!$('enable').hidden}))
  return
 }
 if(scope!==visibleScope){$('vaultQuery').value='';visibleScope=scope}
 $('vaultQuery').placeholder=scope?'Search this stack':'Search Private'
 $('newStack').hidden=!!scope;$('newTag').hidden=!scope
 const stacks=$('stackList')
 stacks.replaceChildren()
 $('tagList').replaceChildren()
 if(scope){
  stacks.append(stackRow(scope,true))
  $('tagList').append(button('All',()=>{filter='';renderNotes()},accent))
  for(const id of tagsFor(scope)){
   const t=pages[id],group=named('span','')
   group.style.setProperty('--tone',ui.hex(t.color))
   group.append(button(t.name,()=>{filter=filter===id?'':id;renderNotes()},t.color),editControl(id))
   group.dataset.tag=id;$('tagList').append(group)
  }
 }else{
  stacks.append(named('h1','Private pages'))
  for(const id of records('stack').filter(k=>includesQuery(pages[k].name)).sort((a,b)=>ui.compare(pages[a],pages[b],$('vaultSort').value)))stacks.append(stackRow(id,false))
 }
 if(entering)ui.arrive(stacks)
 renderNotes()
}
function renderNotes(){
 tintPage(pages[filter],pages[scope])
 for(const el of $('tagList').children)(el.querySelector('button')||el).setAttribute('aria-pressed',String((el.dataset.tag||'')===filter))
 const list=$('list')
 list.replaceChildren()
 for(const [id,p] of Object.entries(pages).filter(([,p])=>!p.kind&&!p.removed&&(includesQuery(p.name)||includesQuery(p.text))).sort((a,b)=>ui.compare(a[1],b[1],$('vaultSort').value))){
  if((scope?p.stackId!==scope:active(p.stackId,'stack'))||filter&&!p.tagIds?.includes(filter))continue
  const s=active(p.stackId,'stack')?pages[p.stackId]:null
  const tags=s?tagsFor(p.stackId).filter(t=>p.tagIds?.includes(t)).map(t=>pages[t]):[]
  const row=named('div','')
  row.className='pageRow'
  row.style.setProperty('--tone',ui.hex((filter&&pages[filter].color)||tags[0]?.color||'#909098'))
  const b=button('',()=>edit(id))
  b.append(named('small','#'+(list.childElementCount+1)+(p.pinned?' · Pinned':'')),named('strong',p.name||'Untitled'))
  if(p.text&&!p.board)b.append(named('span',p.text.slice(0,220)))
  b.append(named('small',[p.board?'Canvas':'Note',s&&!scope?s.name:'',...tags.map(t=>t.name),new Date(p.time).toLocaleDateString()].filter(Boolean).join(' · ')))
  row.append(b)
  for(const [op,label,k] of [['pin',p.pinned?'Unpin':'Pin','pin'],['delete','Delete','trash']]){
    const action=button('',()=>window.vaultAction(JSON.stringify({op,id,scope})))
    action.setAttribute('aria-label',label+' '+(p.name||'Untitled'))
    action.title=label;action.innerHTML=ui.icon(k);row.append(action)
  }
  list.append(row)
 }
 if(!list.children.length)list.append(named('p',$('vaultQuery').value||filter?'No matching pages.':'No pages here yet.'))
}
async function list(refresh=false){
 const token=++epoch
 const next=await request()
 if(!key||locked||token!==epoch||refresh&&next.rev===rendered)return
 if(next.box?.salt!==current.box.salt)throw Error()
 const items={}
 for(const [id,cipher] of Object.entries(next.box.items)){
  if(locked||token!==epoch)return
  items[id]=await unseal(key,cipher)
 }
 if(locked||token!==epoch)return
 current=next;rendered=next.rev;pages=items;selected=null;draft=null
 render()
}
function tintPage(tag,stack){
 const tone=tag?.color||stack?.color
 const dark=document.body.classList.contains('dark')
 const base=dark?'var(--paper)':'color-mix(in srgb,white 56%,var(--paper))'
 document.body.style.backgroundColor=tone?'color-mix(in srgb,'+ui.hex(tone)+' '+(tag?(dark?13.5:6.2):6)+'%,'+base+')':''
 document.body.style.backgroundImage=tone?'linear-gradient('+(dark?'#ffffff0c':'#ffffff3b')+',transparent)':''
}
function paintPicker(v){
 $('tint').value=v
 $('hex').value=v.toUpperCase()
 for(const b of $('swatches').children)b.setAttribute('aria-pressed',String(b.title===v.toUpperCase()))
}
for(const c of ['#E63232','#13B785','#B03B98','#D19A19','#4C76CF','#9051C4','#FB7842','#EA477E','#AA65ED','#4354C6','#00A2BF','#14856F','#AB473B','#B47F23','#83AC42','#326291','#725488','#656979']){
 const b=button('',()=>paintPicker(c),c)
 b.type='button';b.title=c;b.setAttribute('aria-label','Choose '+c)
 $('swatches').append(b)
}
$('tint').oninput=()=>paintPicker($('tint').value)
$('hex').oninput=()=>{if(/^#?[0-9a-f]{6}$/i.test($('hex').value))paintPicker('#'+$('hex').value.slice(-6))}
function organize(kind,id){
 epoch++;draft={kind,id}
 show('organize')
 $('organizerTitle').textContent=(id?'Edit ':'New ')+kind
 $('label').value=pages[id]?.name||'';paintPicker(pages[id]?.color||accent)
 $('removeLabel').hidden=!id
 $('explain').textContent=id?(kind==='stack'?'Removing a stack removes its tags. All its pages stay in Private.':'Removing this tag keeps all its pages.'):''
 $('label').focus()
}
async function commit(remove){
 if(committing||!draft)return
 const {kind,id}=draft,name=$('label').value.trim()
 if(!remove&&!name){$('label').focus();return}
 if(remove&&!confirm('Remove this '+kind+'? Your pages will stay in Private.'))return
 committing=true
 try{
  const now=Date.now()
  selected=id||b64(random(18))
  pages[selected]={kind,name:remove?'':name,removed:remove,color:$('tint').value,created:pages[id]?.created??now,time:now,...(kind==='tag'?{stackId:scope}:{})}
  if(kind==='stack'&&!id&&!remove){
    const tagId=b64(random(18))
    pages[tagId]={kind:'tag',stackId:selected,name:'General',color:ui.fresh(records('tag').map(k=>pages[k].color)),created:now,time:now}
    await writeGroup([selected,tagId])
    selected=null;draft=null;await list();return
  }
  dirty=true
  if(await flush())await list()
 }catch{selected=null;status('Save failed. Reopen Private and try again.')}finally{committing=false}
}
$('modify').onsubmit=e=>{e.preventDefault();commit(false)}
$('cancelLabel').onclick=()=>window.goBack()
$('removeLabel').onclick=()=>commit(true)
$('newStack').onclick=()=>organize('stack')
$('newTag').onclick=()=>organize('tag')
function assignment(p){
 const sel=$('assignment')
 sel.replaceChildren(new Option('No stack',''))
 for(const id of records('stack'))sel.add(new Option(pages[id].name,id))
 sel.value=active(p.stackId,'stack')?p.stackId:''
 const ids=p.tagIds||[]
 tintPage(pages[ids.slice().reverse().find(id=>active(id,'tag')&&pages[id].stackId===sel.value)],pages[sel.value])
 sel.onchange=()=>{p.stackId=sel.value;p.tagIds=[];assignment(p);change()}
 $('assignTags').replaceChildren()
 if(!sel.value)return
 for(const id of tagsFor(sel.value)){
  const picked=p.tagIds?.includes(id),t=pages[id]
  const chip=button(t.name,()=>{
   p.tagIds=picked?p.tagIds.filter(v=>v!==id):[...(p.tagIds||[]),id]
   assignment(p);change()
  },t.color,picked?'prismPicked':'')
  chip.setAttribute('aria-pressed',String(!!picked));$('assignTags').append(chip)
 }
}
function edit(id){
 epoch++;assignment(pages[id])
 selected=id
 show('editor')
 const p=pages[id]
 $('name').value=p.name;$('text').value=p.text
 $('text').hidden=!!p.board;$('draw').hidden=!p.board
 if(!p.name)$('name').focus()
}
function change(){
 const p=pages[selected]
 p.name=$('name').value;p.text=$('text').value;p.time=Date.now()
 dirty=true;status('Saving…');clearTimeout(timer);timer=setTimeout(flush,140)
}
async function save(){
 while(dirty){
  dirty=false
  try{
   const encrypted=await seal(key,pages[selected])
   for(let i=0;i<4;i++){
    const next=await request()
    if(next.box.salt!==current.box.salt)throw Error()
    if(next.box.items[selected]!==current.box.items[selected]){
     const id=b64(random(18));pages[id]=pages[selected];selected=id
    }
    next.box.items[selected]=encrypted
    try{
     const {rev}=await request(next)
     current={rev,box:next.box};break
    }catch(e){if(i===3||e.message!=='conflict')throw e}
   }
   status('Saved')
  }catch{dirty=true;status('Save failed');$('msg').textContent='Reconnect or reduce the drawing size before leaving.';return false}
 }
 return true
}
function flush(){
 clearTimeout(timer)
 if(!running)running=save().finally(()=>running=null)
 return running
}
$('name').oninput=$('text').oninput=change
for(const kind of ['note','canvas'])$(kind).onclick=()=>{
 const id=b64(random(18))
 pages[id]={created:Date.now(),stackId:scope,tagIds:filter?[filter]:[],name:'',text:'',board:kind==='canvas'?{x:0,y:0,z:1,objects:[]}:null}
 edit(id);change()
}
$('draw').onclick=()=>{
 const frame=document.createElement('iframe')
 const exit=async()=>{if(await flush()){frame.remove();delete window.folioBoard}}
 window.folioBoard={
  load:()=>JSON.stringify({title:pages[selected].name||'Private canvas',colors:['#faf9fe','#272232','#9580eb','#face67'],reduced:options.motion==='Reduced',quick:options.motion==='Quick',boardData:pages[selected].board}),
  store:data=>{pages[selected].board=JSON.parse(data);change();return true},exit,manage:exit
 }
 frame.src=native?'/private-studio.html':'/studio.html';document.body.append(frame)
}
window.goBack=async()=>{
 const f=document.querySelector('iframe')
 if(f){f.contentWindow.androidBack();return}
 if(committing)return
 if(selected){if(await flush())await list();return}
 if(draft){draft=null;render();return}
 if(scope){scope=filter='';render();return}
 await lockNow()
}
async function lockNow(){
 if(locked)return
 locked=true
 native?.browse?.('');document.body.style.visibility='hidden'
 if(!await flush()){locked=false;document.body.style.visibility='';return}
 clearTimeout(idle);key=null;rawKey?.fill(0);rawKey=null;pages={}
 document.body.replaceChildren()
 if(native)native.close();else location.replace('/')
}
window.lockNow=lockNow
$('back').onclick=window.goBack;$('lock').onclick=lockNow
addEventListener('beforeunload',e=>{if(dirty||running){e.preventDefault();e.returnValue=''}})
document.addEventListener('visibilitychange',()=>{if(document.hidden&&key)lockNow()})
setInterval(()=>{if(key&&!selected&&!locked&&!draft&&!committing)list(true).catch(()=>status('Offline'))},5000)
init()
addEventListener('pagehide',()=>{
 key=null;rawKey?.fill(0);rawKey=null;pages={};delete window.folioBoard
 document.body.replaceChildren()
})
addEventListener('pageshow',event=>{if(event.persisted)location.reload()})

// All members are sealed independently, then committed together at one revision.
async function writeGroup(ids){
 const base=current, payload={}
 for(const id of ids)payload[id]=await seal(key,pages[id])
 for(let retry=0;retry<4;retry++){
  const next=await request()
  if(locked||!key||next.box.salt!==base.box.salt||ids.some(id=>base.box.items[id]!==next.box.items[id]))throw Error('changed')
  Object.assign(next.box.items,payload)
  try{const {rev}=await request(next);current={rev,box:next.box};return}
  catch(e){if(e.message!=='conflict')throw e}
 }
 throw Error('conflict')
}
window.vaultActive=resetIdle
window.vaultAction=async raw=>{
 if(!key||locked||draft||selected||committing||$('library').hidden)return
 const {op,id,value,color,scope:origin}=JSON.parse(raw)
 if(origin!==scope)return
 resetIdle();epoch++
 if(op==='lock')return lockNow()
 if(op==='openStack'){scope=id;filter='';render();return}
 if(op==='createStack')return organize('stack')
 if(op==='manage'&&active(id,'stack'))return organize('stack',id)
 if(op==='bio')return $('enable').click()
 if(op==='edit'&&pages[id]&&!pages[id].kind)return edit(id)
 if(op==='note'||op==='canvas'){
   scope=id;filter=value;$(op).click();return
 }
 const now=Date.now(),ids=[]
 if(op==='label'&&active(scope,'stack')&&value.trim()&&(!id||tagsFor(scope).includes(id))){
   const k=id||b64(random(18))
   pages[k]={kind:'tag',stackId:scope,name:value.trim(),color,created:pages[k]?.created||now,time:now}
   ids.push(k)
 }else if(op==='removeTag'&&tagsFor(scope).includes(id)){
   pages[id]={kind:'tag',removed:true,stackId:scope,time:now};ids.push(id)
 }else if(op==='swap'&&tagsFor(scope).includes(id)&&tagsFor(scope).includes(value)){
   const order=tagsFor(scope),i=order.indexOf(id),j=order.indexOf(value)
   order[i]=value;order[j]=id
   order.forEach((v,i)=>{pages[v].created=now-order.length+i;ids.push(v)})
 }else if(op==='pin'&&pages[id]&&!pages[id].kind){
   pages[id].pinned=!pages[id].pinned;ids.push(id)
 }else if(op==='delete'&&pages[id]&&!pages[id].kind&&confirm('Delete this private page?')){
   pages[id]={removed:true,time:now};ids.push(id)
 }
 if(!ids.length)return
 committing=true
 try{await writeGroup(ids);await list()}
 catch{await list();alert('Change could not be saved. Please try again.')}
 finally{committing=false}
}

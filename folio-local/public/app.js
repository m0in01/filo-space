import {merge,joinBoard,caption,newOffset} from './merge.js'
const classic=window.FolioUI,M=window.Motion
const $=s=>document.querySelector(s)
const icon=classic.icon
const esc=v=>String(v??'').replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;').replaceAll("'",'&#39;')
const color=v=>/^#[a-fA-F0-9]{6}$/.test(v)?v:'#686B74'
const contrast=v=>{const [r,g,b]=color(v).slice(1).match(/../g).map(x=>parseInt(x,16));return r*.299+g*.587+b*.114>151?'#142820':'#fff'}
const bind=(id,fn)=>{$('#'+id).onclick=fn}
const each=(sel,fn)=>document.querySelectorAll(sel).forEach(b=>b.onclick=()=>fn(b.dataset.id,b))
for(const i of document.querySelectorAll('[data-icon]'))i.outerHTML=icon(i.dataset.icon)
let toastTimer,pairTimer
let phoneLabel='Saved on PC'
function phoneStatus(s){
  if(s.rev!==rev)return 'Refreshing PC library…'
  if(!s.paired)return 'Saved on PC'
  if(!s.online)return 'Saved on PC · Phone offline'
  return s.caughtUp?'PC + phone synced':'Saved on PC · Syncing phone'
}
async function updatePhone(){
 if(!ready||document.hidden)return
 try{
  const status=await api('status')
  if(status.rev!==rev&&!working&&!dirty&&!saving&&!blocked&&!dlg.open&&!composing)await sync()
  const next=phoneStatus(status)
  if(!dirty&&!working&&!blocked&&$('#state').textContent===phoneLabel)state(next)
  phoneLabel=next
  if($('#connections'))$('#connections').textContent=next
 }catch{}
}
setInterval(updatePhone,6000)
const dlg=$('#popup')
dlg.onclose=()=>{clearInterval(pairTimer);if(pending)queue(0)}
function toast(txt){const box=$('#message');box.textContent=txt;box.hidden=false;clearTimeout(toastTimer);toastTimer=setTimeout(()=>box.hidden=true,3800)}
function modal(title,body){
  clearInterval(pairTimer)
  dlg.innerHTML='<header><h2>'+esc(title)+'</h2><button id="close" aria-label="Close">'+icon('close')+'</button></header>'+body+'<div role="alert" class="error" id="warn"></div>'
  if(!dlg.open)dlg.showModal()
  bind('close',()=>dlg.close())
}
function fail(error){const msg=error.message||'Connection failed. Start Folio on this PC and try again.';if(dlg.open)$('#warn').textContent=msg;else toast(msg)}
const action=(id,txt,ico,cls='')=>'<button id="'+id+'" class="'+cls+'">'+(ico?icon(ico):'')+txt+'</button>'
const main=(id,txt)=>action(id,txt,'','primary')
function download(file,txt){
  const a=document.createElement('a')
  a.href=URL.createObjectURL(new Blob([txt],{type:'application/octet-stream'}));a.download=file;a.click()
  setTimeout(()=>URL.revokeObjectURL(a.href),2000)
}
function confirmed(title,msg,txt,fn){
  modal(title,'<p>'+esc(msg)+'</p>'+main('confirm',txt))
  bind('confirm',async()=>{try{await fn();dlg.close()}catch(e){fail(e)}})
}

const defaults={mode:'Custom',paper:'#f5f3fc',accent:'#6648a1',font:'Rubik',size:18,motion:'Smooth'}
let prefs={...defaults,...JSON.parse(localStorage.getItem('folio.ui')||'{}')}
function paper(){
 return ({System:matchMedia('(prefers-color-scheme:dark)').matches?'#15191d':'#f6f7f5',Light:'#f6f7f5',Dark:'#15191d',OLED:'#000000'})[prefs.mode]||prefs.paper
}
matchMedia('(prefers-color-scheme:dark)').addEventListener?.('change',()=>applyPrefs())
function applyPrefs(){
 const root=document.documentElement,css=root.style
 css.setProperty('--paper',paper())
 root.classList.toggle('dark-paper',ink(paper())==='#ffffff')
 css.setProperty('--ink',ink(paper())==='#ffffff'?'#fcfafc':'#252233')
 css.setProperty('--accent',prefs.accent)
 css.setProperty('--button-text',ink(prefs.accent))
 css.setProperty('--body-size',prefs.size+'px')
 css.setProperty('--font',prefs.font==='Apple Style'?'-apple-system, BlinkMacSystemFont, Inter':prefs.font)
 classic.configure(prefs)
 localStorage.setItem('folio.ui',JSON.stringify(prefs))
}
function ink(hex){
 const [r,g,b]=hex.slice(1).match(/../g).map(h=>Number.parseInt(h,16)/255).map(v=>v<=.04045?v/12.92:((v+.055)/1.055)**2.4)
 return r*.2126+g*.7152+b*.0722>.179?'#15141a':'#ffffff'
}
applyPrefs()
function appearance(){
 const select=(key,label,values)=>'<label>'+label+'<select id="'+key+'">'+values.map(v=>'<option '+(v===prefs[key]?'selected':'')+'>'+v+'</option>').join('')+'</select></label>'
 modal('Appearance',select('mode','Theme',['System','Light','Dark','OLED','Custom'])+

 field('paper','Background',prefs.paper,'color')+field('accent','Accent',prefs.accent,'color')+select('font','Font',['Rubik','DM Sans','Apple Style','system-ui','Georgia','monospace'])+select('size','Text size',[14,16,17,18,20,22,24,26,28])+select('motion','Motion',['Smooth','Quick','Reduced'])+action('reset','Reset appearance')+main('done','Done'))

 for(const key of Object.keys(defaults)){
  const el=$('#'+key)||dlg.querySelector('[name='+key+']')
  el.oninput=()=>{if(key==='paper'){prefs.mode='Custom';$('#mode').value='Custom'}prefs[key]=key==='size'?Number(el.value):el.value;applyPrefs()}
 }
 bind('reset',()=>{prefs={...defaults};applyPrefs();appearance()})
 bind('done',()=>dlg.close())
}
function pulse(el,name){
 if(!el?.animate||prefs.motion==='Reduced'||matchMedia('(prefers-reduced-motion: reduce)').matches)return
 const motion={back:'translateX(-6px)',plus:'rotate(45deg) scale(1.21)',undo:'rotate(-70deg)',redo:'rotate(70deg)',search:'scale(1.29)',book:'perspective(80px) rotateY(-82deg)'}[name]||'scale(.9)'
 el.animate([{transform:'none'},{transform:motion,offset:.32},{transform:'scale(1.04)',offset:.76},{transform:'none'}],{duration:prefs.motion==='Quick'?M.shortSection:M.section,easing:'cubic-bezier(.25,.78,.3,1)'})
}
document.addEventListener('pointerdown',ev=>{
 const b=ev.target.closest('button,.search')
 if(!b)return
 const svg=b.querySelector('svg')
 pulse(svg||b,svg?.dataset.glyph)
},true)
function tagOrder(a,b){return a.position-b.position||a.createdAt-b.createdAt||a.id-b.id}
function stackCards(){
 const counts=new Map(),colors=new Map()
 for(const item of [...all('entries'),...all('bundles')]){
  const id=item.bundleId??item.parentId
  if(id&&!item.archived)counts.set(id,(counts.get(id)||0)+1)
 }
 for(const tag of all('tags').sort(tagOrder)){
  if(!colors.has(tag.bundleId))colors.set(tag.bundleId,[])
  colors.get(tag.bundleId).push(color(tag.color))
 }
 const glyph=b=>classic.stack(colors.get(b.id)||[],color(b.color))
 
 const root=$('#stacks')
 const ui=stacks().map((b,i)=>{
  const count=counts.get(b.id)||0
  return '<div class="deck"><button data-id="stack/'+b.id+'">'+glyph(b)+'<span class="ellipsis">'+esc(b.title)+'</span></button><button type="button" class="quickAdd" aria-label="Add to '+esc(b.title)+'" data-stack="'+b.id+'">'+icon('plus')+'</button></div>'
 }).join('')
 const opening=!!ui&&!root.dataset.last
 if(root.dataset.last!==ui){root.innerHTML=ui;root.dataset.last=ui}
 if(opening)classic.arrive(root)
 for(const b of root.querySelectorAll('button'))b.classList.toggle('on',b.dataset.id===view)
 for(const b of root.querySelectorAll('[data-stack]'))b.onclick=()=>{go('stack/'+b.dataset.stack);newMenu()}
 const header=$('.browser header'),hero=$('#heroIcon'),active=stack()
 const html=active?glyph(active):''
 header.className=active?'hero':''


 hero.hidden=!active
 if(hero.dataset.last!==html||hero.dataset.view!==view){
  const entering=hero.dataset.view!==view
  hero.innerHTML=html;hero.dataset.last=html;hero.dataset.view=view
  if(active&&entering)classic.arrive(hero)
 }
}
const tools=[
 ['bold','Bold','B'],['italic','Italic',icon('italic')],['sizeUp','Large text',icon('sizeUp')],['strikeThrough','Strikethrough',icon('strikeThrough')],['bullet','Bullet list',icon('list')],['mark','Annotation',icon('mark')],['code','Brackets',icon('code')],['undo','Undo',icon('undo')],['redo','Redo',icon('redo')],['book','Reading mode',icon('book')]
]
function lineHTML(s){
 return esc(s).replace(/&lt;(\/)?(i|s|big|mark|code)&gt;/g,'<$1$2>').replace(/\*\*([^\n]+?)\*\*/g,'<b>$1</b>')
}
function encodeRich(node,style={}){
 if(node.nodeType===3){
  let v=node.data
  for(const k of ['b','i','big','s','mark','code'])if(style[k])v=v.replace(/[^\n]+/g,x=>k==='b'?'**'+x+'**':'<'+k+'>'+x+'</'+k+'>')
  return v
 }
 const tag=node.nodeName
 const st=node.style
 style={...style}
 if(tag==='B'||tag==='STRONG'||st?.fontWeight)style.b=st?.fontWeight!=='normal'
 if(tag==='I'||tag==='EM'||st?.fontStyle)style.i=st?.fontStyle!=='normal'
 if(tag==='S'||tag==='STRIKE'||st?.textDecoration?.includes('line-through'))style.s=true
 if(tag==='BIG'||node.size||st?.fontSize)style.big=tag==='BIG'||node.size==='5'||st?.fontSize==='x-large'
 if(tag==='CODE'||node.face||st?.fontFamily)style.code=tag==='CODE'||node.face==='monospace'||st?.fontFamily==='monospace'
 if(tag==='MARK'||st?.backgroundColor)style.mark=tag==='MARK'||st?.backgroundColor==='rgb(255, 224, 122)'
 if(node.nodeName==='BR')return '\n'
 let v=''
 for(const child of node.childNodes){
   if(child!==node.firstChild&&/^(LI|DIV|P|UL)$/.test(child.nodeName)&&!v.endsWith('\n'))v+='\n'
   v+=encodeRich(child,style)
 }
 if(tag==='LI'){
  if(v==='\n')v=''
  return (node.parentElement.nodeName==='UL'?'• ':'')+v
 }
 return v
}
function toolbar(box,numbered){
 $('#editor .rich')?.remove()

 const bar=document.createElement('div')
 bar.className='rich'
 bar.innerHTML=tools.map(([id,title,glyph])=>'<button id="'+id+'" title="'+title+'" aria-label="'+title+'">'+glyph+'</button>').join('')
 $('#editor .entry').append(bar)
 const state=k=>document.queryCommandState?.(k)
 const value=k=>document.queryCommandValue?.(k)
 const active=k=>{
   if(k==='sizeUp')return value('fontSize')==='5'
   if(k==='mark')return value('backColor')==='rgb(255, 224, 122)'
   if(k==='code')return value('fontName')==='monospace'
   if(k==='bullet')return state('insertUnorderedList')
   if(k==='book')return box.contentEditable==='false'
   return state(k)
 }
 function refresh(){
  for(const [id] of tools){
   const on=!['undo','redo'].includes(id)&&!!active(id)
   $('#'+id).classList.toggle('on',on)
   $('#'+id).setAttribute('aria-pressed',String(on))
  }
 }
 for(const [id] of tools){
  const b=$('#'+id)
  b.onmousedown=ev=>ev.preventDefault()
  b.onclick=()=>{
   if(id==='bullet'&&!numbered){
    box.focus()
    const selection=getSelection(),r=selection.getRangeAt(0)
    if(r.collapsed&&r.startContainer.nodeType===3&&r.startContainer.data.startsWith('• ')){
      const start=r.startContainer,pos=r.startOffset
      start.deleteData(0,2);selection.collapse(start,Math.max(0,pos-2));box.oninput();refresh();return
    }
   }
   if(id==='book'){
    box.contentEditable=box.contentEditable==='false'?'true':'false'
    bar.classList.toggle('reading',box.contentEditable==='false')
    box.classList.toggle('reading',box.contentEditable==='false')
   }else{
    box.focus()
    const on=active(id)
    const [cmd,arg]=({sizeUp:['fontSize',on?'3':'5'],mark:['backColor',on?paper():'#ffe07a'],code:['fontName',on?prefs.font:'monospace'],bullet:['insertUnorderedList']})[id]||[id]
    document.execCommand(cmd,false,arg)
   }
   refresh()
  }
 }
 box.onkeyup=ev=>{if(ev.key.length>1)refresh()};box.onmouseup=refresh
}

const token='desktop'
let rows={},base={},rev=-1,dirty=false,working=false,blocked=false,ready=false,saveTimer,pending=false,conflict=null
let tagFilter=0,stackSort='Newest'
let view='notes',selected=null,studio=null
const names={notes:'All notes',tasks:'Tasks',pin:'Pinned',pulse:'Trackers',archive:'Archive'}
const types={note:'Note',checklist:'Checklist',numbered_list:'Numbered list',canvas:'Canvas'}
const ix={note:'notes',checklist:'tasks',numbered_list:'numbered',canvas:'canvas'}
const get=(kind,id)=>rows[kind+'/'+id]
const all=kind=>Object.keys(rows).filter(k=>k.startsWith(kind+'/')).map(k=>rows[k])
function uid(){
  const used=Object.values(rows).map(v=>v.id).filter(v=>v>2**47&&v<2**48)
  let next=2**48-(Date.now()-1704067200000)*128-Math.floor(128*Math.random())
  for(const id of used)next=Math.min(next,id-1)
  return next
}
function state(txt,bad=false){
  $('#state').textContent=txt;$('#sync').classList.toggle('error',bad)
  const status=$('iframe')?.contentDocument?.getElementById('state')
  if(status){status.textContent=txt;status.classList.toggle('bad',bad)}
}
async function api(path,method='GET',payload,key=token,version=-1){
  const headers={'X-Folio-Key':key}
  if(version>=0)headers['X-Revision']=String(version)
  if(payload)headers['Content-Type']='application/json'
  const r=await fetch('/v1/'+path,{method,headers,body:payload?JSON.stringify(payload):undefined,cache:'no-store',signal:AbortSignal.timeout(22000)})
  if(r.status===304)return null
  if(!r.ok)throw Object.assign(Error(({401:'Pairing code expired.',400:'The file contains invalid Folio records.',403:'Open Folio from the PC shortcut.',409:'The library changed. Try again.',413:'Library too large. Reduce it below 16 MiB.',429:'Sync is busy. Please try again in a minute.'})[r.status]||'Keep Folio running on this PC. Retrying automatically.'),{status:r.status})
  return r.json()
}
let typingTimer
function changed(entry,typing=false){
  if(entry)entry.updatedAt=Date.now()
  dirty=true;state('Saving…')
  queue(150)
  // Save immediately on the existing schedule. Rebuilding a filtered list for
  // every keystroke can otherwise block editable text and the dock animation.
  clearTimeout(typingTimer)
  if(!studio){
   if(typing)typingTimer=setTimeout(()=>{if(!studio)list()},M.shortPulse)
   else list()
  }
}
function setSnapshot(data){
  // Retain unchanged row objects. A focused editor may still hold references
  // to them while a different note is refreshed in the sidebar.
  const next={}
  for(const [key,value] of Object.entries(data.rows)){
    const old=rows[key]
    next[key]=old&&Object.keys(old).length===Object.keys(value).length&&Object.keys(value).every(k=>old[k]===value[k]) ? old : {...value}
  }
  base=data.rows;rows=next;rev=data.rev;dirty=false;pending=false
}
function editingContext(data){
  const active=data[selected]
  if(!active)return []
  return Object.entries(data).filter(([key,row])=>key===selected||
    (active.type && row.entryId===active.id) ||
    (!active.type && row.trackerId===active.id)||
    (active.bundleId && (key==='bundles/'+active.bundleId||key.startsWith('tags/')&&row.bundleId===active.bundleId)))
}
function conflictDialog(){
  const {remote,problem}=conflict
  const item=rows[problem.clashes[0]]||remote.rows[problem.clashes[0]]||{}
  modal('Review changes','<p>Another device changed '+esc(item.title||item.name||item.text||'the same item')+'. Download a copy before resolving.</p>'+action('snapshot','Save browser copy','download','soft')+(problem.invalid?'<p>A linked item was removed on another device. Replacing the browser copy discards all pending browser edits.</p>':main('local','Keep my conflicting edits'))+action('remote','Use saved changes'))
  bind('snapshot',()=>download('Folio-draft.json',JSON.stringify(rows)))
  function resolve(choice){
    const merged=merge(base,rows,remote.rows,choice)
    setSnapshot(remote)
    if(!merged.invalid){rows=merged.rows;dirty=true}
    conflict=null;blocked=false;dlg.close();render();sync()
  }
  if(!problem.invalid)bind('local',()=>resolve('local'))
  bind('remote',()=>resolve('online'))
}
// Preserve the current caret when rendering a remote edit. Node offsets in
// contenteditable do not include line breaks, so explicitly count BRs/list rows.
function captureCursor(){
  const el=document.activeElement
  if(!el||!$('#editor').contains(el))return null
  if(el.matches('input[type=text],#title,#taskText')){
    return {selector:el.id?'#'+el.id:'.row[data-id="'+el.closest('[data-id]')?.dataset.id+'"] input[type=text]',text:el.value,start:el.selectionStart,end:el.selectionEnd}
  }
  if(el.matches('.task-copy')&&window.getSelection()?.rangeCount){
    const r=window.getSelection().getRangeAt(0).cloneRange()
    r.selectNodeContents(el);r.setEnd(getSelection().focusNode,getSelection().focusOffset)
    return {selector:'.row[data-id="'+el.closest('[data-id]').dataset.id+'"] .task-copy',text:el.textContent,start:r.toString().length}
  }
  if(!el.matches('.writing')||!window.getSelection()?.rangeCount)return null
  const selection=window.getSelection()
  const r=selection.getRangeAt(0).cloneRange()
  r.selectNodeContents(el);r.setEnd(selection.focusNode,selection.focusOffset)
  const prefix=r.cloneContents()
  const count=prefix.textContent.length+prefix.querySelectorAll('br').length+Math.max(0,prefix.querySelectorAll('li').length-1)
  return {selector:'.writing',text:el.innerText||el.textContent,start:count}
}
function restoreCursor(cursor){
  if(!cursor)return
  const el=$(cursor.selector)
  if(!el)return
  el.focus({preventScroll:true})
  if(!el.matches('.writing,.task-copy')){
    el.setSelectionRange(newOffset(cursor.text,el.value,cursor.start),newOffset(cursor.text,el.value,cursor.end))
    return
  }
  let pos=newOffset(cursor.text,el.innerText||el.textContent,cursor.start)
  const walker=document.createTreeWalker(el,NodeFilter.SHOW_ELEMENT|NodeFilter.SHOW_TEXT)
  for(let n=walker.nextNode();n;n=walker.nextNode()){
    if(n.nodeType===3){
      if(pos<=n.length){getSelection().collapse(n,Math.max(0,pos));return}
      pos-=n.length
    }else if(n.nodeName==='BR'||n.nodeName==='LI'&&n.previousSibling)pos--
  }
  getSelection().collapse(el,el.childNodes.length)
}
function absorb(remote,integrated=null){
  const old=editingContext(rows),id=selected
  const task=$('#taskText')?.value
  const cursor=captureCursor(),top=$('#editor').scrollTop
  setSnapshot({rows:integrated?.rows||remote.rows,rev:remote.rev})
  base=remote.rows
  dirty=!!integrated
  if(integrated?.copies)toast('Both versions saved. Look for the other copy.')
  const current=editingContext(rows)
  if(studio){
    sidebar();list();studio.refresh()
  }else if(selected&&old.length===current.length&&old.every(([k,value])=>rows[k]===value)){
    sidebar();list()
  }else{
    render()
    if(id===selected){
      if(task&&$('#taskText'))$('#taskText').value=task
      if(!dlg.open)restoreCursor(cursor)
      $('#editor').scrollTop=top
    }
  }
}
let composing=false,queued=false,saving=false
document.addEventListener('compositionstart',()=>{composing=true})
document.addEventListener('compositionend',()=>{composing=false;queue(450)})
function queue(ms=300){
  clearTimeout(saveTimer)
  saveTimer=setTimeout(()=>sync(),ms)
}
async function sync(force=false){
  if(!ready)return
  if(working){queued=true;return}
  if(blocked){if(force)conflictDialog();return}
  if(composing)return
  working=true
  let failed=false
  try{
    if(!dirty){
      const data=await api('library','GET',null,token,rev)
      if(!data)pending=false
      if(data&&!dirty){
        if(composing||(dlg.open&&!$('#qr'))){pending=true;state('Update waiting');return}
        absorb(data)
      }
    }
    for(let retry=0;dirty&&retry<4&&!composing;retry++){
      const copy=structuredClone(rows)
      dirty=false;saving=true;state('Saving…')
      try{
        const result=await api('library','PUT',{rows:copy,rev})
        base=copy;rev=result.rev;if(phoneLabel==='PC + phone synced')phoneLabel='Saved on PC · Syncing phone'
        break
      }catch(e){
        dirty=true
        if(e.status!==409)throw e
        const remote=await api('library')
        if(composing)return
        const problem=merge(base,rows,remote.rows,'',true)
        if(problem.clashes.length){
          conflict={remote,problem};blocked=true;state('Review changes',true)
          if(!studio)conflictDialog()
          return
        }
        absorb(remote,problem)
      }finally{saving=false}
    }
    if(!dirty)state(phoneLabel)
  }catch(e){
    failed=true;state(dirty?'Unsaved · Retry':'Offline · Retry',true)
    if(force||e.status===413||e.status===401)fail(e)
  }finally{
    working=false
    if(!failed&&!blocked&&(dirty||queued))queue(100)
    queued=false
  }
}
// Wait in a separate request. Edits never wait for the change listener.
async function listen(){
  let delay=50
  try{
    if(!blocked&&!pending&&!composing){
      // Retry queued saves before waiting for another device to write.
      if($('#sync').classList.contains('error')){
        await sync()
        if($('#sync').classList.contains('error'))delay=1500
        return
      }
      const known=rev
      const event=await api('wait','GET',null,token,known)
      if((event&&event.rev!==rev)||dirty||$('#sync').classList.contains('error'))await sync()
    }else delay=500
  }catch{
    state(dirty?'Unsaved · Reconnecting':'Reconnecting…',true)
    delay=1500
    if(dirty&&!working)await sync()
  }finally{setTimeout(listen,delay)}
}
addEventListener('online',()=>sync())
document.addEventListener('visibilitychange',()=>{if(!document.hidden||dirty)sync()})
addEventListener('beforeunload',e=>{if(dirty||blocked||saving){e.preventDefault();e.returnValue=''}})
bind('sync',()=>sync(true))
const developer=fetch('/author.json').then(r=>r.json()).catch(()=>({}))
async function about(first=false){
 const profile=await developer
 if(first&&dlg.open)return
 const link=profile.github?'<a href="'+esc(profile.github)+'" rel="noopener noreferrer" target="_blank">My GitHub ↗</a>':''
 const portrait=profile.portrait?'<img src="/'+esc(profile.portrait)+'" alt="Developer portrait">':''
 modal(first?'Welcome to Folio':'About us',
   '<div class="author">'+portrait+'<div><strong>m0in.01</strong><br>Developer of Folio</div></div>'+
   '<p>I started Folio as a personal project. I wanted one place for quick notes, sketches and lists that I could use on my phone and my PC.</p>'+
   '<p>I decided to share Folio as a free, open-source app so you can use it, read the code and make it your own.</p>'+
   '<p>Folio was inspired by <a target="_blank" rel="noopener noreferrer" href="https://play.google.com/store/apps/details?id=com.xaviertobin.noted">Bundled Notes on Google Play</a>. It’s an independent project.</p>'+link+
   (profile.coffee?'<details class="coffee"><summary>Buy me a coffee</summary><img alt="UPI QR code" src="/'+esc(profile.coffee)+'"></details>':'')+
   main('startFolio',first?'Start using Folio':'Done'))
 bind('startFolio',()=>dlg.close())
 if(first)localStorage.setItem('folio.introSeen','1')
}
async function enter(){
  try{
    setSnapshot(await api('library'))
    $('#app').hidden=false;$('#busy').hidden=true;ready=true
    state(phoneLabel);render();listen();updatePhone();if(location.hash==='#settings')$('#settings').click()
    else if(location.hash.startsWith('#widget/')){
      const key=location.hash.slice(8),row=rows[key]
      history.replaceState(null,'',location.pathname)
      if(key.startsWith('bundles/')&&row&&!hideStack(row.id))go('stack/'+row.id)
      else if(key.startsWith('entries/')&&row&&!row.archived&&!hideStack(row.bundleId)&&['note','checklist'].includes(row.type)){
        selected=key;view=row.bundleId?'stack/'+row.bundleId:'notes'
        $('#app').classList.add('detail');render()
      }else $('#settings').click()
    }else if(!localStorage.getItem('folio.introSeen'))await about(true)
  }catch{
    $('#opening').textContent='Start Folio on this PC. Reconnecting automatically…'
    setTimeout(enter,1800)
  }
}
async function copy(text){try{await navigator.clipboard.writeText(text);$('#warn').textContent='Copied'}catch{fail(Error('Your browser blocked clipboard access.'))}}
async function pair(){
  modal('Pair phone','<p>Checking your local network…</p>')
  try{
    const {invite,expires,pin,adapters,port}=await api('invite','POST')
    if(!dlg.open)return
    if(!adapters.length){
      modal('Join a network','<p>Connect both devices to the same private Wi-Fi or hotspot, then try again.</p>'+main('again','Check again'))
      bind('again',pair);return
    }
    const options=adapters.map(a=>'<option value="'+esc(a.ip)+'">'+esc(a.name)+' · '+esc(a.ip)+'</option>').join('')
    modal('Pair phone','<p>Join the same Wi-Fi or hotspot. On Android, open <strong>Settings → Connect PC → Photograph QR code</strong>.</p><div id="qr"></div><label>PC network<select id="network">'+options+'</select></label><p id="expires"></p>'+action('clip','Copy pairing link','copy','soft')+'<p>Keep this code private. Pairing replaces previous phone access. Both devices keep offline notes and merge them on reconnect.</p><details><summary>Phone can’t connect?</summary><p>Choose the adapter shared with the phone above. For a Windows hotspot try 192.168.137.1. Allow this copy of Folio.exe through Windows Firewall on your trusted private network (TCP 37842, optional discovery UDP 37842). Guest Wi-Fi may isolate devices. Try connecting the PC to your phone’s hotspot.</p></details><p></p>')
    const link=()=>'https://'+$('#network').value+':'+port+'/#'+pin+'.'+invite
    const draw=()=>{
      const qr=qrcode(0,'M');qr.addData(link());qr.make()
      $('#qr').innerHTML=qr.createSvgTag({scalable:true,cellSize:5,margin:22})
    }
    draw();$('#network').onchange=draw
    bind('clip',()=>copy(link()))
    const tick=()=>{
      const left=Math.max(0,Math.ceil((expires-Date.now())/1000))
      $('#expires').textContent='One-time code · '+Math.floor(left/60)+':'+String(left%60).padStart(2,'0')+' remaining'
    }
    tick()
    pairTimer=setInterval(async()=>{
      if(!dlg.open||!$('#qr'))return
      tick()
      if(Date.now()>=expires){modal('Code expired',main('again','Make another code'));bind('again',pair);return}
      try{
        const status=await api('status')
        if(!dlg.open||!$('#qr'))return
        if(status.paired&&!status.expires){
          dlg.close();if(!dirty&&!working&&!blocked&&!studio)go('notes');toast(status.caughtUp&&status.rev===rev?'PC + phone synced':'Paired. Waiting for library sync…');updatePhone();sync(true)
        }else if(status.expires!==expires){
          modal('Code replaced',main('again','Make another code'));bind('again',pair)
        }
      }catch{}
    },1000)
  }catch(e){fail(e)}
}
bind('pair',pair)
bind('settings',async()=>{
  modal('Library settings',action('about','About us','book')+action('private','Private','lock','soft')+action('look','Appearance','settings')+'<button hidden id="desktopPrefs">Global shortcut &amp; desktop widget</button><button hidden id="startup"></button><p id="connections">Saved on this PC</p>'+action('export','Export synced records','download')+action('import','Import a Folio export','notes')+'<input type="file" id="backup" accept=".json,application/json" hidden>'+action('unpair','Revoke phone access','phone')+'<p>Your library is stored in the Folio Local folder on this computer. Only the paired phone can sync over Wi-Fi. Files, reminders and appearance stay on Android. Synced records have a 16 MiB limit.</p>')
  bind('private',async()=>{
    await sync()
    if(dirty||working||blocked){fail(Error('Wait for local edits to finish saving.'));return}
    location.assign('/private.html')
  })
  bind('about',()=>about())
  bind('look',appearance)
  api('desktop').then(info=>{
    const b=$('#desktopPrefs')
    if(b&&info.supported){b.hidden=false;b.onclick=()=>desktopSettings(info)}
  }).catch(()=>{})
  api('startup').then(info=>{
    const b=$('#startup')
    if(!info.supported||!b)return
    b.hidden=false
    const label=()=>{b.textContent='Start at sign-in · '+(info.enabled?'On':'Off');b.setAttribute('aria-pressed',String(info.enabled))}
    label()
    b.onclick=async()=>{
      try{info=await api('startup?enable='+(info.enabled?'0':'1'),'POST');label()}catch{fail(Error('Windows could not change startup settings.'))}
    }
  }).catch(()=>{})
  bind('export',()=>download('Folio-library.json',JSON.stringify({rows,rev})))
  bind('unpair',()=>confirmed('Revoke phone access?','This also cancels any open pairing code. Your data stays on the phone.','Revoke access',async()=>{await api('revoke','POST');toast('Access revoked')}))
  bind('import',()=>$('#backup').click())
  $('#backup').onchange=async e=>{
    const file=e.target.files[0]
    if(!file)return
    try{
      if(file.size>16*1024*1024)throw Error('The import must be under 16 MiB.')
      const imported=JSON.parse(await file.text()).rows
      if(!imported||typeof imported!=='object'||Array.isArray(imported)||!Object.keys(imported).length)throw Error('Choose a Folio synced records export.')
      const count=Object.keys(imported).filter(k=>k.startsWith('entries/')).length
      confirmed('Import a copy?', 'This adds the whole export ('+count+' entries) as separate copies. If these notes are on your phone, pair it instead to avoid duplicates.', 'Add copies',async()=>{
        if(dirty||working||blocked)throw Error('Wait for your changes to save, then try again.')
        const target=remap(imported)
        const updated=await api('library','PUT',{rev,rows:target})
        absorb({rows:target,rev:updated.rev});toast('Import complete')
      })
    }catch(e){fail(e instanceof SyntaxError?Error('Choose a valid Folio export.'):e)}
  }
  try{
    const status=await api('status')
    if($('#connections'))$('#connections').textContent=phoneStatus(status)
  }catch(e){fail(e)}
})
// Import using the PC ID range so a first phone sync cannot replace the export.
function remap(imported){
  const out={...rows},ids=new Map()
  let next=uid()
  const fields={entryId:'entries',parentId:'bundles',bundleId:'bundles',trackerId:'trackers',tagId:'tags',workflowTagId:'tags',completionTagId:'tags'}
  for(const [k,row] of Object.entries(imported)){
    if(!/^[a-z_]+\/[0-9]+(\/[0-9]+)?$/.test(k)||!row||typeof row!=='object')throw Error('Invalid export.')
    if(row.id!=null)ids.set(k,next--)
  }
  for(const [k,row] of Object.entries(imported)){
    const table=k.split('/')[0]
    const value={...row}
    if(row.id!=null)value.id=ids.get(k)
    for(const [field,ref] of Object.entries(fields)){
      if(row[field]!=null)value[field]=ids.get(ref+'/'+row[field])??null
    }
    const name=table+'/'+(table==='entry_tags'?value.entryId+'/'+value.tagId:table==='canvases'?value.entryId:value.id)
    if(out[name])throw Error('Duplicate records in export.')
    out[name]=value
  }
  return out
}
const items=id=>all('checklist_items').filter(i=>i.entryId===id).sort((a,b)=>a.isComplete-b.isComplete||a.position-b.position)
const stackId=()=>view.startsWith('stack/')?Number(view.split('/')[1]):null
const stack=()=>get('bundles',stackId())
const date=n=>new Date(n).toLocaleDateString(undefined,{month:'short',day:'numeric'})
function hideStack(id){
  const visited=new Set()
  while(id){
    const b=get('bundles',id)
    if(!b||b.archived||visited.has(id))return true
    visited.add(id);id=b.parentId
  }
  return false
}
const stacks=()=>all('bundles').filter(b=>!hideStack(b.id)).sort((a,b)=>b.pinned-a.pinned||a.title.localeCompare(b.title))
function filter(){
  const q=$('#find').value.toLowerCase()
  const trackers=view==='pulse'
  return all(trackers?'trackers':'entries').filter(e=>{
    if(!trackers){
      if(view==='archive')return (e.archived||hideStack(e.bundleId))&&(e.title+' '+e.body).toLowerCase().includes(q)
      if(stackId()&&tagFilter&&!rows['entry_tags/'+e.id+'/'+tagFilter])return false
      if(e.archived||hideStack(e.bundleId))return false
      if((view==='tasks'&&e.type!=='checklist')||(view==='pin'&&!e.pinned)||(stackId()&&stackId()!==e.bundleId))return false
    }
    return !q || [e.title,e.name,e.body,...items(e.id).map(i=>i.text)].join(' ').toLowerCase().includes(q)
  }).sort((a,b)=>classic.compare(a,b,stackId()?stackSort:'Edited recently'))
}
function go(name){
  tagFilter=0
  $('#results').scrollTop=0
  $('.browser').classList.remove('away')
  if(name.startsWith('stack/')&&motionOK()){
   const list=$('#results')
   list.classList.add('switching')
   clearTimeout(list.timer)
   list.timer=setTimeout(()=>list.classList.remove('switching'),M.quick)
  }
  selected=null;view=name;$('#find').value='';$('#app').classList.remove('detail','open');render()
}
function sidebar(){
  $('#views').innerHTML=Object.entries(names).map(([k,v])=>'<button title="'+v+'" aria-label="'+v+'" aria-pressed="'+(k===view)+'" data-id="'+k+'" class="'+(k===view?'on':'')+'">'+icon(k)+'</button>').join('')
  stackCards()
  each('nav [data-id],#views button',go);indicate()
  $('#filter').textContent=stack()?.title||names[view]||'All notes'
  $('#rename').hidden=!stack()
}
function stackControls(){
 const holder=$('#stackControls'),id=stackId()
 $('.browser').style.removeProperty('--tag-paper')
 holder.hidden=!id
 if(!id){holder.replaceChildren();return}
 const labels=all('tags').filter(t=>t.bundleId===id).sort(tagOrder)
 if(!labels.some(t=>t.id===tagFilter))tagFilter=0
 const currentTag=labels.find(t=>t.id===tagFilter)
 if(currentTag)$('.browser').style.setProperty('--tag-paper',color(currentTag.color))
 const oldScroll=holder.firstChild?.scrollLeft||0
 holder.innerHTML='<div class="flatFilter">'+[{id:0,name:'All'},...labels].map(t=>'<button data-filter="'+t.id+'" aria-pressed="'+(t.id===tagFilter)+'" style="--tone:'+(t.id?color(t.color):'var(--ink)')+'">'+esc(t.name)+'</button>').join('')+'</div><div class="sortRow"><select aria-label="Sort notes" id="noteSort">'+classic.sortModes.map(v=>'<option '+(v===stackSort?'selected':'')+'>'+v+'</option>').join('')+'</select>'+action('manageTags','Tags','tag')+'</div>'
 holder.firstChild.scrollLeft=oldScroll
 for(const el of holder.querySelectorAll('[data-filter]'))el.onclick=()=>{tagFilter=Number(el.dataset.filter);selected=null;render()}
 $('#noteSort').onchange=e=>{stackSort=e.target.value;list()}
 bind('manageTags',()=>{
  modal('Manage tags',labels.map(t=>action('tagEdit'+t.id,esc(t.name),'edit','soft')).join('')+action('tagNew','New tag','plus'))
  function manage(t){
   form(t?'Edit tag':'New tag',field('name','Name',t?.name,'text','required')+field('color','Colour',t?.color||classic.fresh(labels.map(x=>x.color)),'color'),'Save',v=>{
    const key=t?.id||uid()
    rows['tags/'+key]={...(t||{id:key,bundleId:id,position:labels.length,createdAt:Date.now()}),name:v.name.trim(),color:v.color}
    changed();render()
   })
   if(t){
    dlg.insertAdjacentHTML('beforeend',action('tagDelete','Remove tag','trash'))
    bind('tagDelete',()=>confirmed('Remove tag?',t.name,'Remove',()=>{
     delete rows['tags/'+t.id]
     for(const [k,r] of Object.entries(rows))if(k.startsWith('entry_tags/')&&r.tagId===t.id)delete rows[k]
     const b=stack()
     for(const key of ['workflowTagId','completionTagId'])if(b[key]===t.id)b[key]=null
     tagFilter=0;changed();render()
    }))
   }
  }
  labels.forEach(t=>bind('tagEdit'+t.id,()=>manage(t)))
  bind('tagNew',()=>manage())
 })
}
function list(){
  const saved=all('entries')
  const activeCount=saved.reduce((count,e)=>count+(!e.archived&&!hideStack(e.bundleId)?1:0),0)
  $('#savedCount').textContent=String(activeCount)
  $('#allSaved').title=activeCount+' active · '+(saved.length-activeCount)+' archived'
  stackControls()
  const trackers=view==='pulse'
  const pickedTones=new Map()
  for(const link of all('entry_tags')){
   const t=get('tags',link.tagId)
   if(t && (t.id===tagFilter || !pickedTones.has(link.entryId)||pickedTones.get(link.entryId).id!==tagFilter&&tagOrder(t,pickedTones.get(link.entryId))<0))pickedTones.set(link.entryId,t)
  }
  $('#results').innerHTML=filter().map((e,index)=>{
    const k=(trackers?'trackers/':'entries/')+e.id
    const b=get('bundles',e.bundleId)
    const tasks=e.type==='checklist'?items(e.id):[]
    const sub=trackers?(e.goal?'Goal of '+e.goal+' '+e.unit:'Track progress'):e.type==='checklist'?tasks.filter(i=>i.isComplete).length+' of '+tasks.length+' done · '+(tasks[0]?.text||''):(e.body||types[e.type]).replaceAll('**','').replace(/<\/?(big|i|s|code|mark)>/g,'')
    const ops=trackers?'':'<div class="quick"><button class="fastPin" title="'+(e.pinned?'Unpin':'Pin')+'">'+icon('pin')+'</button><button class="fastDelete" title="Delete">'+icon('trash')+'</button></div>'
    return '<div class="cardShell"><button class="card '+(selected===k?'selected':'')+'" data-id="'+k+'" style="--tone:'+(pickedTones.has(e.id)?color(pickedTones.get(e.id).color):'var(--wash)')+'">'+(stackId()?'<small>#'+(index+1)+'</small>':'')+(e.pinned?icon('pin'):'')+'<strong>'+esc(e.title||e.name||'Untitled')+'</strong><p>'+esc(sub.slice(0,160))+'</p><small>'+esc(b?.title||types[e.type]||'Tracker')+' · '+date(e.updatedAt||e.createdAt)+'</small></button>'+ops+'</div>'
  }).join('')||'<p style="padding:14px;font-size:14px">'+($('#find').value?'No matching entries.':'Nothing here yet.')+'</p>'
  if(!$('#results .card')&&saved.length){
    const reset=document.createElement('button')
    reset.className='soft'
    reset.textContent=activeCount?'Show all notes ('+activeCount+')':'Show archive ('+saved.length+')'
    reset.onclick=()=>go(activeCount?'notes':'archive')
    $('#results').append(reset)
  }
  each('.card',(k,el)=>{
    const rect=el.getBoundingClientRect()
    selected=k;$('#app').classList.add('detail');list();editor()
    morph({getBoundingClientRect:()=>rect},true)
  })
  if(!trackers)for(const el of document.querySelectorAll('.card'))cardActions(el.dataset.id,el)
}
function render(){
  if(!rows[selected])selected=null
  if(!selected&&!matchMedia('(max-width:720px)').matches){
    const first=filter()[0]
    if(first)selected=(view==='pulse'?'trackers/':'entries/')+first.id
  }
  sidebar();list();editor()
}
$('#find').oninput=()=>{selected=null;render()}
bind('menu',()=>{$('#app').classList.add('open');classic.arrive($('#stacks'))})
bind('hideMenu',()=>$('#app').classList.remove('open'))
$('#app').addEventListener('click',e=>{if(!e.target.closest('nav,#menu'))$('#app').classList.remove('open')})
function newEntry(kind){
  const id=uid(),now=Date.now()
  const e={id,bundleId:stackId(),title:'',type:kind,body:'',pinned:Number(view==='pin'),archived:0,createdAt:now,updatedAt:now,textSizeSp:17}
  if(view==='archive'||view==='pulse'||view==='tasks'&&kind!=='checklist')view='notes'
  selected='entries/'+id;rows[selected]=e;$('#find').value=''
  if(tagFilter&&e.bundleId)rows['entry_tags/'+id+'/'+tagFilter]={entryId:id,tagId:tagFilter}
  changed(e);dlg.close();$('#app').classList.remove('open');$('#app').classList.add('detail');render()
  $('#title').focus()
}
function newMenu(){
  if(view==='pulse'){newTracker();return}
  modal('New entry',Object.keys(types).map(k=>action(k,types[k],ix[k],'soft')).join('')+action('addTracker','Tracker','pulse')+action('addStack','Stack','stack'))
  for(const kind of Object.keys(types))bind(kind,()=>newEntry(kind))
  bind('addTracker',newTracker);bind('addStack',()=>editStack())
}
bind('new',newMenu);bind('add',newMenu)
function form(title,fields,label,done){
  modal(title,'<form>'+fields+main('commit',label)+'</form>')
  const f=dlg.querySelector('form')
  f.onsubmit=ev=>{ev.preventDefault();const fields=Object.fromEntries(new FormData(f));if(fields.name!==undefined&&!fields.name.trim())return;dlg.close();done(fields)}
  f.querySelector('input')?.focus()
}
const field=(name,title,value='',type='text',extra='')=>'<label>'+esc(title)+'<input name="'+name+'" type="'+type+'" value="'+esc(value)+'" '+extra+'></label>'
function editStack(b){
  form(b?'Edit stack':'New stack',field('name','Stack name',b?.title,'text','required maxlength="180"')+field('description','Description',b?.description)+field('color','Stack colour',color(b?.color),'color'),b?'Save changes':'Create stack',v=>{
    const id=b?.id||uid(),now=Date.now()
    rows['bundles/'+id]={...(b||{id,parentId:null,createdAt:now,workflowTagId:null,completionTagId:null,pinned:0,archived:0}),title:v.name.trim(),color:v.color,description:v.description,updatedAt:now}
    if(!b){
      const key=uid()
      rows['tags/'+key]={id:key,bundleId:id,name:'General',color:classic.fresh(all('tags').map(t=>t.color)),position:0,createdAt:now}
    }
    changed();go('stack/'+id)
  })
}
bind('stack',()=>editStack());bind('rename',()=>editStack(stack()))
function newTracker(){
  form('New tracker',field('name','Name','','text','required')+field('unit','Unit')+field('goal','Goal',0,'number','min="0" step="any"')+field('color','Colour',prefs.accent,'color'),'Create tracker',v=>{
    const id=uid();selected='trackers/'+id
    rows[selected]={id,bundleId:stackId(),kind:'number',name:v.name.trim(),unit:v.unit,goal:Number(v.goal),color:v.color,createdAt:Date.now()}
    view='pulse';$('#find').value='';$('#app').classList.remove('open');$('#app').classList.add('detail');changed();render()
  })
}
function tracker(t){
  const logs=all('tracker_logs').filter(l=>l.trackerId===t.id).sort((a,b)=>b.loggedAt-a.loggedAt)
  const total=logs.reduce((s,i)=>s+i.value,0)
  $('#editor').innerHTML='<div class="toolbar">'+action('toList','Back','back','narrow')+'<div class="space"></div>'+action('log','Log progress','plus','primary')+'</div><h2>'+esc(t.name)+'</h2><p style="margin:12px 0 34px">'+Number(total.toFixed(4))+(t.goal?' / '+t.goal:'')+' '+esc(t.unit)+' recorded</p>'+logs.map(i=>'<div class="row"><span class="small">'+date(i.loggedAt)+'</span><span class="stackname">'+esc(i.note)+'</span>'+i.value+' '+esc(t.unit)+'<button data-id="'+i.id+'" class="delete" aria-label="Delete log">'+icon('close')+'</button></div>').join('')
  bind('toList',back)
  bind('log',()=>form('Log progress',field('value',t.unit||'Value',1,'number','required step="any"')+field('note','Note'),'Add log',v=>{
    const id=uid();rows['tracker_logs/'+id]={id,trackerId:t.id,note:v.note,value:Number(v.value),loggedAt:Date.now()};changed();editor()
  }))
  each('.delete',id=>confirmed('Remove log?','This removes the log on both devices.','Remove',()=>{delete rows['tracker_logs/'+id];changed();editor()}))
}
function back(){
 const card=$('.card.selected'),id=selected
 const finish=()=>{if(selected!==id)return;selected=null;$('#app').classList.remove('detail','closing');list();editor()}
 $('#app').classList.add('closing')
 const a=morph(card,false)
 if(a){a.onfinish=finish;a.oncancel=finish}else finish()
}
function tagInk(hex){
 const channels=h=>color(h).slice(1).match(/../g).map(v=>parseInt(v,16))
 const light=rgb=>rgb.reduce((sum,x,i)=>sum+[.2126,.7152,.0722][i]*(x<=10?x/3294.6:((x/255+.055)/1.055)**2.4),0)
 const base=light(channels(paper())),edge=base>.18?0:255
 const tag=channels(hex)
 for(let i=0;i<=20;i++){
  const rgb=tag.map(v=>Math.round(v+(edge-v)*i/20)),lum=light(rgb)
  if((Math.max(base,lum)+.05)/(Math.min(base,lum)+.05)>=2.25)return 'rgb('+rgb.join(',')+')'
 }
 return ink(paper())
}
function tags(e,preferred=tagFilter){
  const box=$('#tags')
  const available=all('tags').filter(t=>t.bundleId===e.bundleId).sort(tagOrder)
  box.innerHTML=available.map(t=>{
    const active=!!rows['entry_tags/'+e.id+'/'+t.id]
    return '<button class="tag '+(active?'picked':'')+'" aria-pressed="'+active+'" data-id="'+t.id+'" style="--tone:'+color(t.color)+';--fg:'+contrast(t.color)+'">'+esc(t.name)+'</button>'
  }).join('')+(e.bundleId?action('addTag','Tag','plus','soft'):'')+'<span>Edited '+date(e.updatedAt)+'</span>'
  const assigned=available.filter(t=>rows['entry_tags/'+e.id+'/'+t.id])
  const picked=assigned.find(t=>t.id===preferred)||assigned[0]
  if(picked)$('#editor').style.setProperty('--tag-paper',color(picked.color));else $('#editor').style.removeProperty('--tag-paper')
  $('#editor').style.setProperty('--marker-ink',tagInk(picked?.color||get('bundles',e.bundleId)?.color||prefs.accent))
  $('#editor').style.setProperty('--tone',color(picked?.color||get('bundles',e.bundleId)?.color))
  each('.tag',id=>{
    const key='entry_tags/'+e.id+'/'+id
    if(rows[key])delete rows[key];else rows[key]={entryId:e.id,tagId:Number(id)}
    changed(e);tags(e,Number(id))
  })
  if(e.bundleId)bind('addTag',()=>form('New tag',field('name','Tag name','','text','required')+field('color','Colour',prefs.accent,'color'),'Add tag',v=>{
    const id=uid();rows['tags/'+id]={id,name:v.name.trim(),color:v.color,bundleId:e.bundleId,position:available.length,createdAt:Date.now()}
    rows['entry_tags/'+e.id+'/'+id]={entryId:e.id,tagId:id};changed(e);tags(e,id);sidebar()
  }))
}
function taskEditor(e){
  $('#editor .rich')?.remove()
  const tasks=items(e.id)
  $('#body').innerHTML=tasks.map(t=>'<div class="row '+(t.isComplete?'done':'')+'" data-id="'+t.id+'"><input type="checkbox" aria-label="Complete task" '+(t.isComplete?'checked':'')+'><div class="task-copy" spellcheck="true" contenteditable="true" role="textbox" aria-label="Task">'+lineHTML(t.text)+'</div><button class="icon" aria-label="Delete task">'+icon('close')+'</button></div>').join('')+'<form class="row" id="task">'+icon('plus')+'<input id="taskText" type="text" placeholder="Add a task" aria-label="New task" required><button class="soft">Add</button></form>'
  for(const row of document.querySelectorAll('#body [data-id]')){
    const key='checklist_items/'+row.dataset.id,t=rows[key]
    const [check,text,del]=row.children
    check.onchange=()=>{t.isComplete=Number(check.checked);t.completedAt=t.isComplete?Date.now():null;changed(e);taskEditor(e)}
    text.onfocus=()=>toolbar(text,false)
    text.oninput=()=>{t.text=encodeRich(text);changed(e,true)}
    text.onpaste=ev=>{ev.preventDefault();document.execCommand('insertText',false,ev.clipboardData.getData('text/plain'))}
    text.ondrop=ev=>ev.preventDefault()
    text.onkeydown=ev=>{if(ev.key==='Enter'){ev.preventDefault();$('#taskText').focus()}}
    del.onclick=()=>confirmed('Remove task?',t.text,'Remove',()=>{delete rows[key];changed(e);taskEditor(e)})
  }
  $('#taskText').onfocus=()=>$('#editor .rich')?.remove()
  $('#task').onsubmit=ev=>{
    ev.preventDefault()
    const text=$('#taskText').value.trim()
    if(!text)return
    const id=uid()
    rows['checklist_items/'+id]={id,entryId:e.id,text,isComplete:0,position:tasks.reduce((n,x)=>Math.max(n,x.position+1),0),createdAt:Date.now(),completedAt:null,dueAt:null}
    changed(e);taskEditor(e);$('#taskText').focus()
  }
}
// Color literal prefixes without changing the editable DOM, selection or saved text.
function colorPrefixes(box){
 if(!window.Highlight||!CSS.highlights)return
 const ranges=new Highlight()
 const nodes=document.createTreeWalker(box,NodeFilter.SHOW_ELEMENT|NodeFilter.SHOW_TEXT)
 let start=true,node
 while((node=nodes.nextNode())){
  if(node.nodeType===1){
   if(['BR','DIV','P','LI'].includes(node.tagName))start=true
   continue
  }
  if(!node.length)continue
  for(const match of node.data.matchAll(/^(?:[0-9]{1,8}\. |[-•] )/gm)){
   if(!match.index&&!start)continue
   const range=new Range()
   range.setStart(node,match.index);range.setEnd(node,match.index+match[0].length-1)
   ranges.add(range)
  }
  start=node.data.endsWith('\n')
 }
 CSS.highlights.set('folio-list',ranges)
}
function writing(e){
  const numbered=e.type==='numbered_list'
  const line=lineHTML
  const parts=e.body.split('\n')
  const html=numbered?'<ol class="writing" contenteditable="true">'+parts.map(s=>'<li>'+(line(s)||'<br>')+'</li>').join('')+'</ol>':'<div class="writing" contenteditable="true" data-tip="Start writing…">'+parts.map(line).join('<br>')+'</div>'
  $('#body').innerHTML=html
  const box=$('.writing')
  box.setAttribute('aria-label',numbered?'Numbered list':'Note text')
  colorPrefixes(box)
  box.oninput=()=>{colorPrefixes(box);e.body=encodeRich(box);changed(e,true)}
  box.ondrop=ev=>ev.preventDefault()
  box.onpaste=ev=>{ev.preventDefault();document.execCommand('insertText',false,ev.clipboardData.getData('text/plain'))}
  box.onkeydown=ev=>{
    if(ev.key==='Enter'&&!ev.isComposing&&!numbered&&document.queryCommandState('insertUnorderedList'))return
    if(ev.key==='Enter'&&!ev.isComposing&&!numbered){
      const selection=getSelection()
      const range=selection.getRangeAt(0).cloneRange()
      range.selectNodeContents(box);range.setEnd(selection.focusNode,selection.focusOffset)
      const temp=document.createElement('div');temp.append(range.cloneContents())
      const line=encodeRich(temp).split('\n').at(-1)
      if(line.startsWith('• ')||line.startsWith('- ')){
        ev.preventDefault()
        if(line.length===2){document.execCommand('delete');document.execCommand('delete')}
        else{document.execCommand('insertLineBreak');document.execCommand('insertText',false,line.slice(0,2))}
        return
      }
    }
    if(ev.key==='Enter'&&!ev.isComposing&&!numbered){ev.preventDefault();document.execCommand('insertLineBreak')}
    if(numbered&&ev.key==='Enter'&&!ev.isComposing){
      const cursor=getSelection().anchorNode
      const li=(cursor?.nodeType===3?cursor.parentElement:cursor)?.closest('li')
      if(li&&!li.textContent){
        ev.preventDefault()
        const next=document.createElement('li');next.append(document.createElement('br'));li.after(next)
        getSelection().collapse(next,0);box.oninput()
      }
    }
  }
  toolbar(box,numbered)

}
function editor(){
  const e=rows[selected],el=$('#editor')
  if(el.dataset.view!==String(selected)){el.scrollTop=0;el.classList.remove('away');el.dataset.view=selected}
  window.CSS?.highlights?.delete('folio-list')
  el.style.removeProperty('--tone');el.style.removeProperty('--tag-paper');el.style.removeProperty('--marker-ink')
  if(!e){
    const first=!all('entries').length&&!all('trackers').length
    el.innerHTML='<div class="center">'+icon(first?'phone':'notes')+'<h2>'+(first?'Connect your phone':'Choose an entry')+'</h2><p>'+(first?'Pair once over Wi-Fi or a hotspot. Your notes and drawings update automatically while both apps are open.':'Select an item on the left or start something new.')+'</p>'+(first?main('connect','Pair phone'):'')+action('fresh','New entry','plus',first?'soft':'primary')+'</div>'
    if(first)bind('connect',pair)
    bind('fresh',newMenu);return
  }
  if(view==='pulse'){tracker(e);return}
  const text=['note','numbered_list'].includes(e.type)
  el.innerHTML='<div class="entry"><div class="toolbar">'+action('toList','','back','narrow')+'<select id="parent" aria-label="Stack"><option value="">No stack</option>'+stacks().map(b=>'<option value="'+b.id+'" '+(e.bundleId===b.id?'selected':'')+'>'+esc(b.title)+'</option>').join('')+'</select><div class="space"></div>'+'<button id="pin" title="'+(e.pinned?'Unpin':'Pin')+'" class="'+(e.pinned?'on':'')+'">'+icon('pin')+'</button><button id="archive" title="'+(e.archived?'Restore':'Archive')+'" class="'+(e.archived?'on':'')+'">'+icon('archive')+'</button></div><input id="title" aria-label="Title" placeholder="Untitled" value="'+esc(e.title)+'"><div class="meta" id="tags"></div><div id="body"></div></div>'
  bind('toList',back)
  $('#title').oninput=ev=>{e.title=ev.target.value;changed(e,true)}
  $('#title').onkeydown=ev=>{if(ev.key==='Enter')$('.writing,#taskText,#draw')?.focus()}
  $('#parent').onchange=ev=>{
    e.bundleId=Number(ev.target.value)||null
    for(const k in rows)if(k.startsWith('entry_tags/'+e.id+'/'))delete rows[k]
    if(stackId())view=e.bundleId?'stack/'+e.bundleId:'notes'
    changed(e);sidebar();tags(e)
  }
  bind('pin',()=>noteAction(selected,false))
  bind('archive',()=>flip(()=>{e.archived=1-e.archived;changed(e);selected=null;render();$('#app').classList.remove('detail')}))
  tags(e)
  if(text)writing(e)
  if(e.type==='checklist')taskEditor(e)
  if(e.type==='canvas'){
    $('#body').innerHTML=action('draw','Open canvas','canvas','primary')+'<p style="margin-top:20px;white-space:pre-wrap"></p>'
    $('#body p').textContent=e.body
    bind('draw',()=>draw(e))
  }
}
function draw(e){
  let board=JSON.parse(get('canvases',e.id)?.objectsJson||'[]')
  if(Array.isArray(board)){
    if(board.length){toast('Open and save this legacy drawing on Android first.');return}
    board={x:0,y:0,z:1,objects:[]}
  }
  let shown=get('canvases',e.id)?.objectsJson||null
  const iframe=document.createElement('iframe')
  iframe.title='Canvas'
  const exit=()=>{iframe.remove();studio=null;delete window.folioBoard;render();if(blocked)conflictDialog();else sync()}
  function refresh(){
    const w=iframe.contentWindow
    if(!w)return
    const label=w.document.getElementById('title')
    if(label)label.textContent=get('entries',e.id)?.title||'Canvas'
    w.receiveBoard?.()
  }
  studio={load:()=>JSON.stringify({title:e.title||'Canvas',colors:[paper(),ink(paper()),prefs.accent,ink(prefs.accent)],reduced:prefs.motion==='Reduced',quick:prefs.motion==='Quick',boardData:board}),
    refresh,ready:refresh,
    pull:()=>{
      const raw=get('canvases',e.id)?.objectsJson
      if(!raw||raw===shown||!raw.startsWith('{'))return ''
      shown=raw
      return raw
    },
    store:(data,body)=>{
      const entry=get('entries',e.id)
      if(!entry)return false
      const remote=get('canvases',e.id)?.objectsJson
      const objectsJson=remote&&remote!==shown?joinBoard(shown,data,remote):data
      if(new TextEncoder().encode(objectsJson).length>12000000)return false
      shown=data
      entry.body=data===objectsJson?body.slice(0,60000):caption(objectsJson)
      rows['canvases/'+entry.id]={entryId:entry.id,objectsJson,viewportX:0,viewportY:0,zoom:1,updatedAt:Date.now()}
      changed(entry)
      if(objectsJson!==shown)queueMicrotask(refresh)
      return true
    },exit,manage:exit}
  window.folioBoard=studio
  iframe.src='/studio.html';document.body.append(iframe)

}
function desktopSettings(info){
 const state={...info.settings}
 const labels={32:'Space',13:'Enter',37:'Left',38:'Up',39:'Right',40:'Down',186:';',187:'=',188:',',189:'−',190:'.',191:'/',192:'`',219:'[',220:'\\',221:']',222:"'"}
 const label=()=>{
   const k=state.key
   return k?[state.mods&2?'Ctrl':'',state.mods&1?'Alt':'',state.mods&4?'Shift':'',state.mods&8?'Win':'',labels[k]||(k>=112?'F'+(k-111):k>=96?'Num '+(k-96):String.fromCharCode(k))].filter(Boolean).join(' + '):'No shortcut'
 }
 modal('Windows settings','<label>Global shortcut<input id="recorder" readonly aria-describedby="keyhint"></label><p id="keyhint">Click the field, then press a combination such as Ctrl + Alt + N. Keep Folio running in the tray.</p>'+action('clearKey','Clear shortcut','close')+
 '<label class="checkline"><input type="checkbox" id="showWidget"> Show desktop widget</label><label>Source<select id="widgetSource"></select></label><div id="createWidgetItem" hidden><label>Title<input id="widgetTitle" maxlength="120"></label><label>Create in<select id="widgetFolder"></select></label></div><p>Drag to move. Right-click to open the linked item. Anyone viewing your desktop can see it.</p><label>Background opacity · <output id="level"></output><input type="range" min="0" max="100" id="opacity"></label><div class="widgetSample">Folio　/　Recent notes</div>'+main('saveDesktop','Save changes'))
 const rec=$('#recorder'),slider=$('#opacity'),show=$('#showWidget')
 const error=s=>{$('#warn').textContent=s}
 rec.value=label()
 rec.onfocus=()=>{rec.value='Press shortcut…'}
 rec.onclick=rec.onfocus
 rec.onblur=()=>rec.value=label()
 rec.onkeydown=e=>{
  if(['Tab','Escape'].includes(e.key))return
  e.preventDefault()
  if(e.repeat||['Shift','Control','Alt','Meta'].includes(e.key))return
  const m=Number(e.altKey)+2*Number(e.ctrlKey)+4*Number(e.shiftKey)+8*Number(e.metaKey)
  const k=e.keyCode
  if(!(m&11)||!((k>=48&&k<=57)||(k>=65&&k<=90)||(k>=96&&k<=105)||(k>=112&&k<=135)||(k>=186&&k<=192)||(k>=219&&k<=222)||(k>=37&&k<=40)||[13,32].includes(k))||k===123||m===1&&k===115||k===32&&[1,2].includes(m)){
    rec.value=label();error('Use Ctrl, Alt or Win with a non-reserved key.');return
  }
  state.mods=m;state.key=k;rec.value=label();error('')
 }
 bind('clearKey',()=>{state.mods=state.key=0;rec.value=label();error('')})
 const src=$('#widgetSource'),dest=$('#widgetFolder')
 src.add(new Option('Recent notes',''))
 src.add(new Option('Create new note','note'))
 src.add(new Option('Create new checklist','checklist'))
 dest.add(new Option('Home',''))
 const visible=all('entries').filter(e=>!e.archived&&!hideStack(e.bundleId)&&['note','checklist'].includes(e.type))
 for(const stack of [{id:0,title:'Home'},...stacks()]){
   if(stack.id){
     dest.add(new Option(stack.title,stack.id))
     src.add(new Option(stack.title+' / All notes','bundles/'+stack.id))
   }
   for(const e of visible.filter(x=>(x.bundleId||0)===stack.id)){
     src.add(new Option(stack.title+' / '+(e.title||'Untitled')+' · '+types[e.type],'entries/'+e.id))
   }
 }
 src.value=state.source||''
 if(src.selectedIndex<0){src.add(new Option('Unavailable · choose another source','missing'));src.value='missing'}
 src.onchange=()=>{
   $('#createWidgetItem').hidden=!['note','checklist'].includes(src.value)
   $('.widgetSample').textContent='Folio　/　'+(src.value?'Linked':'Recent notes')
 }
 src.onchange()
 show.checked=state.widget
 slider.value=state.opacity
 slider.oninput=()=>{
   state.opacity=Number(slider.value)
   $('#level').textContent=state.opacity+'%'
   $('.widgetSample').style.backgroundColor='rgb(29 27 40 / '+state.opacity+'%)'
 }
 slider.oninput();error(info.warning||'')
 bind('saveDesktop',async()=>{
  if(src.value==='missing'&&show.checked){error('Choose another source.');return}
  let created
  state.source=src.value==='missing'?'':src.value
  if(['note','checklist'].includes(src.value)){
    const title=$('#widgetTitle').value.trim(),bundleId=Number(dest.value)||null
    if(!title||hideStack(bundleId)){error('Choose an available stack and enter a title.');return}
    const id=uid(),now=Date.now()
    created={id,bundleId,title,type:src.value,body:'',pinned:0,archived:0,createdAt:now,updatedAt:now,textSizeSp:17}
    state.source='entries/'+id
  }
  state.widget=show.checked
  const save=$('#saveDesktop')
  save.disabled=true
  try{
   const data=await api('desktop','POST',state)
   if(data.warning){error(data.warning);return}
   dlg.close()
   if(created){
     rows[state.source]=created;selected=state.source;view=created.bundleId?'stack/'+created.bundleId:'notes'
     tagFilter=0;$('#find').value='';changed(created);render()
   }
   toast('Windows settings saved')
  }catch{error('Could not apply the Windows settings. Check the shortcut and try again.')}
  finally{save.disabled=false}
 })
}
const motionOK=()=>prefs.motion!=='Reduced'&&!matchMedia('(prefers-reduced-motion: reduce)').matches
const time=()=>prefs.motion==='Quick'?M.quick:M.normal
function barScroll(el,host){
 let last=0,total=0
 el.addEventListener('scroll',()=>{
  const next=el.scrollTop,dy=next-last
  last=next
  if(dy*total<0)total=0
  total+=dy
  if(Math.abs(total)>=10||next<2){
   host.classList.toggle('away',next>=2&&total>0)
   total=0
  }
 },{passive:true})
}
barScroll($('#results'),$('.browser'))
barScroll($('#editor'),$('#editor'))
let dockIndex=0,velocity=0,frame=null,goal=0
function indicate(){
 goal=Math.max(0,Object.keys(names).indexOf(view))
 const marker=$('#marker')
 function move(){
  marker.style.transform='translateX('+(dockIndex*100)+'%) scaleX('+(1+Math.min(.43,Math.abs(velocity)*.013))+')'
 }
 if(!motionOK()||!window.requestAnimationFrame){dockIndex=goal;velocity=0;move();return}
 if(frame!==null)return
 let last=performance.now()
 function step(now){
  let dt=Math.min(.04,(now-last)/1000)*(prefs.motion==='Quick'?M.rapid:1)
  last=now
  while(dt>0){
   const h=Math.min(.004,dt)
   velocity+=(M.stiffness*(goal-dockIndex)-2*M.damping*Math.sqrt(M.stiffness)*velocity)*h
   dockIndex+=velocity*h;dt-=h
  }
  if(Math.abs(goal-dockIndex)<.002&&Math.abs(velocity)<.03){dockIndex=goal;velocity=0;frame=null}
  else frame=requestAnimationFrame(step)
  move()
 }
 frame=requestAnimationFrame(step)
}
function flip(change){
 if(!motionOK()){change();return}
 const positions=new Map([...document.querySelectorAll('.card')].map(c=>[c.dataset.id,c.getBoundingClientRect().top]))
 change()
 for(const card of document.querySelectorAll('.card')){
  const dy=positions.get(card.dataset.id)-card.getBoundingClientRect().top
  if(dy)card.animate?.([{transform:'translateY('+dy+'px)'},{transform:'none'}],{duration:time(),easing:'cubic-bezier(.2,.88,.35,1.08)'})
 }
}
function noteAction(k,remove){
 const e=rows[k]
 if(!e)return
 if(remove)confirmed('Delete note?', 'This removes the note and its tasks or canvas from both devices.','Delete',()=>flip(()=>{
  for(const [key,row] of Object.entries(rows))if(key===k||row.entryId===e.id)delete rows[key]
  if(selected===k){selected=null;$('#app').classList.remove('detail')}
  changed();render()
 }))
 else flip(()=>{e.pinned=1-e.pinned;if(!e.pinned&&selected===k&&view==='pin')selected=null;changed(e);render()})
}
function cardActions(k,el){
 const shell=el.parentElement
 shell.querySelector('.fastPin').onclick=()=>noteAction(k,false)
 shell.querySelector('.fastDelete').onclick=()=>noteAction(k,true)
 let start=null,drag=false,dx=0
 el.onpointerdown=e=>{
  if(e.button!==0)return
  start=[e.clientX,e.clientY];drag=false;dx=0
 }
 el.onpointermove=e=>{
  if(!start||!e.buttons)return
  dx=e.clientX-start[0]
  if(!drag&&Math.abs(e.clientY-start[1])>10){start=null;return}
  if(!drag&&Math.abs(dx)<10)return
  drag=true;el.setPointerCapture(e.pointerId)
  shell.dataset.swipe=dx>0?(rows[k]?.pinned?'Unpin':'Pin'):'Delete'
  const x=Math.sign(dx)*(Math.abs(dx)<68?Math.abs(dx):68+32*(1-Math.exp((68-Math.abs(dx))/50)))
  el.style.transform='translateX('+x+'px)'
 }
 el.onpointercancel=el.onpointerup=e=>{
   start=null
   if(!drag)return
   drag=false;delete shell.dataset.swipe
   const from=el.style.transform
   el.style.transform=''
   if(motionOK())el.animate?.([{transform:from},{transform:'none'}],{duration:time(),easing:'cubic-bezier(.16,1.36,.33,1)'})
   if(e.type==='pointerup'){
    el.addEventListener('click',ev=>ev.stopImmediatePropagation(),{capture:true,once:true,signal:AbortSignal.timeout(320)})
    if(Math.abs(dx)>=68)noteAction(k,dx<0)
   }
 }
}
function morph(card,opening){
 const paper=$('#editor .entry')
 if(!card||!paper||!motionOK()||!paper.animate)return
 const a=card.getBoundingClientRect(),b=$('#editor').getBoundingClientRect()
 if(!a.width||!b.width)return
 const start={transform:'translate('+(a.x-b.x)+'px,'+(a.y-b.y)+'px) scale('+(a.width/b.width)+','+(a.height/b.height)+')',opacity:.32,borderRadius:'28px'}
 const end={transform:'none',opacity:1,borderRadius:'0'}
 const anim=$('#editor').animate(opening?[start,end]:[end,start],{duration:time(),easing:'cubic-bezier(.18,.85,.26,1)',fill:'none'})
 return anim
}

enter()

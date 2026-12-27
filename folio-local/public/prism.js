'use strict';
window.FolioUI=(()=>{
 const m=window.Motion,root=document.documentElement
 const varSet=(k,v)=>root.style.setProperty('--'+k,v)
 function configure(options){
  const factor=(options.durationScale??1)/(options.motion==='Quick'?m.rapid:1)
  root.dataset.motion=options.motion||'Smooth'
  for(const k of ['tint','selected','highlight','ambient','neutral'])varSet(k,m[k]*100+'%')
  for(const k of ['press','relax','normal','quick','expand','shimmer','focus','navigation','entrance','pulse','toggle','section'])varSet(k,m[k]*factor+'ms')
  varSet('pressScale',m.buttonScale)
  varSet('stagger',factor*m.layerDelay+'ms')
  root.style.setProperty('--tempo',factor)
 }
 configure({})
 function icon(k){
  const path=window.ClassicIcons[k]||window.ClassicIcons.more
  return '<i aria-hidden="true"><svg data-glyph="'+k+'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-linejoin="round" stroke-linecap="round" stroke-width="2"><path d="'+path+'"/></svg></i>'
 }
 const hex=v=>/^#[a-f0-9]{6}$/i.test(v)?v:'var(--ink)'
 function fresh(used){
  const existing=new Set(used.map(x=>String(x).toLowerCase()))
  const pool=['#31c678','#ed4389','#8b40da','#ee542c','#e2aa15','#139dcc','#42d32b','#3667ef','#db3257','#00b7a3'].filter(c=>!existing.has(c))
  if(pool.length)return pool[Math.floor(Math.random()*pool.length)]
  let c
  do{c='#'+Array.from(crypto.getRandomValues(new Uint8Array(3)),i=>(30+i%181).toString(16)).join('')}while(existing.has(c))
  return c
 }
 function stack(colors){
  const palette=[...new Set(colors.map(c=>hex(c).toLowerCase()))]
  if(!palette.length)palette.push('var(--ink)')
  const step=100/palette.length
  return '<svg viewBox="0 0 32 32" class="pile" aria-hidden="true">'+palette.map((c,i)=>
    '<circle pathLength="100" cx="16" cy="16" r="12" stroke-width="7" fill="none" stroke="'+c+'" stroke-dasharray="'+step+' '+(100-step)+'" transform="rotate('+(360*i/palette.length-90)+' 16 16)"/>').join('')+'</svg>'
 }
 function spring(z,k,t){
  const w=Math.sqrt(k),wd=w*Math.sqrt(1-z*z)
  return Math.exp(-z*w*t)*(Math.cos(wd*t)+z*w/wd*Math.sin(wd*t))
 }
 const sortModes=['Newest','Created oldest','Edited recently','Title A–Z']
 function compare(a,b,mode){
  const pin=Number(!!b.pinned)-Number(!!a.pinned)
  if(pin)return pin
  const t=x=>x.createdAt||x.created||x.time||0
  if(mode==='Created oldest')return t(a)-t(b)
  if(mode==='Title A–Z')return (a.title||a.name||'').localeCompare(b.title||b.name||'')
  if(mode==='Edited recently')return (b.updatedAt||b.time||t(b))-(a.updatedAt||a.time||t(a))
  return t(b)-t(a)
 }
 // Only animate a newly opened view. Saving a note or changing a filter
 // on the same page must not start another entrance.
 function arrive(container){
  const motion=root.dataset.motion
  if(motion==='Reduced'||matchMedia('(prefers-reduced-motion: reduce)').matches)return
  const factor=Number(root.style.getPropertyValue('--tempo')||1)
  if(factor<=0)return
  const total=(motion==='Quick'?m.normal:m.dropTime)*factor
  const bounds=container.getBoundingClientRect()
  const icons=container.querySelectorAll('.pile')
  const visible=[...icons].filter(el=>{
    const r=el.getBoundingClientRect()
    return r.height&&r.bottom>Math.max(0,bounds.top)&&r.top<Math.min(innerHeight,bounds.bottom)
  })
  const frames=Array.from({length:31},(_,i)=>{
    const rest=i===30?0:spring(m.dropDamping,m.dropForce,i*m.dropTime/30000)
    return {transform:'translateY('+(14*rest)+'px) scale('+(1-.13*rest)+') rotate('+(-2.4*rest)+'deg)',opacity:Math.max(.12,1-rest)}
  })
  visible.forEach((el,i)=>{
    const delay=Math.min(i,6)*m.cardDelay/m.dropTime*total
    const duration=total-delay
    const row=el.closest('.deck,.stackRow')||el
    row.animate?.(frames,{delay,duration,fill:'backwards'})
    const arcs=[...el.querySelectorAll('circle')]
    const span=100/arcs.length
    arcs.forEach((arc,j)=>{
      // Each colored arc draws only after the preceding one has finished.
      const start=1-Math.sqrt(1-j/arcs.length)
      const end=1-Math.sqrt(1-(j+1)/arcs.length)
      arc.animate?.([{strokeDasharray:'0 100'},{strokeDasharray:span+' '+(100-span)}],
        {delay:delay+duration*start,duration:duration*(end-start),fill:'backwards'})
    })
  })
 }
 return {arrive,icon,stack,fresh,configure,spring,hex,sortModes,compare}
})()

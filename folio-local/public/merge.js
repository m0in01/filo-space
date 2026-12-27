// Three-way merge. Independent fields, edits and strokes can cross in flight.
// Revision ordering is authoritative. Device clocks only supply display dates.
const same=(a,b)=>a===b || !!(a&&b&&typeof a==='object'&&Object.keys(a).length===Object.keys(b).length&&Object.keys(a).every(k=>a[k]===b[k]))
function delta(old,now){
  let i=0,j=old.length,k=now.length
  while(i<j&&i<k&&old[i]===now[i])i++
  if(i>0&&/[\uD800-\uDBFF]/.test(old[i-1]))i--
  while(j>i&&k>i&&old[j-1]===now[k-1]){j--;k--}
  if(j<old.length&&/[\uDC00-\uDFFF]/.test(old[j])){j++;k++}
  return {start:i,end:j,added:now.slice(i,k)}
}
export function newOffset(old,now,offset){
  const d=delta(old,now)
  return offset<=d.start?offset:offset>=d.end?offset+now.length-old.length:d.start+d.added.length
}
export function joinText(old,local,remote){
  if(local===remote||old===remote)return local
  if(old===local)return remote
  const a=delta(old,local),b=delta(old,remote)
  if(a.start===b.start&&a.start===a.end&&b.start===b.end){
    const sep=b.added.endsWith('\n')||a.added.startsWith('\n')?'':'\n'
    return old.slice(0,a.start)+b.added+sep+a.added+old.slice(a.end)
  }
  const combine=(x,y)=>old.slice(0,x.start)+x.added+old.slice(x.end,y.start)+y.added+old.slice(y.end)
  if(a.end<=b.start)return combine(a,b)
  if(b.end<=a.start)return combine(b,a)
  return null
}
const parse=v=>v&&v!=='[]'?JSON.parse(v):{objects:[]}
function index(board,base){
  const entries=new Map()
  for(const [i,obj] of board.objects.entries()){
    if(!obj.fid){
      const legacy='old-'+i
      const {fid,...original}=base?.get(legacy)||{}
      obj.fid=!base||same(original,obj)?legacy:crypto.randomUUID()
    }
    if(entries.has(obj.fid))throw Error('Duplicate drawing ID')
    entries.set(obj.fid,obj)
  }
  return entries
}
export function joinBoard(old,local,remote){
  if(local===remote||old===remote)return local
  if(local===old)return remote
  const base=parse(old),left=parse(local),right=parse(remote)
  const a=index(base),b=index(left,a),c=index(right,a)
  const shared=map=>[...map.keys()].filter(k=>a.has(k)&&b.has(k)&&c.has(k))
  const peers=shared(a)
  const order=same(shared(c),peers)&&!same(shared(b),peers)?[...b.keys(),...c.keys()]:[...c.keys(),...b.keys()]
  const items=[]
  for(const id of new Set(order)){
    const x=a.get(id),y=b.get(id),z=c.get(id)
    if(!y){if(z&&!same(x,z))items.push(z)}
    else if(!z){if(!same(x,y))items.push(y)}
    else if(same(x,y)||same(y,z))items.push(z)
    else if(same(x,z))items.push(y)
    else items.push(z,{...y,fid:crypto.randomUUID()})
  }
  right.objects=items
  if(left.paper&&base.paper!==left.paper)right.paper=left.paper
  return JSON.stringify(right)
}
export const caption=raw=>parse(raw).objects.filter(o=>o.kind==='Text').map(o=>o.text).join('\n').slice(0,60000)
export function merge(old,local,online,choice='',live=false){
  const out={},clashes=[],copies=new Set(),drawings=[]
  for(const key of new Set([...Object.keys(old),...Object.keys(local),...Object.keys(online)])){
    const a=old[key],b=local[key],c=online[key]
    function pick(w,x,y,field){
      if(same(x,y)||same(w,y))return x
      if(same(w,x))return y
      if(live&&key.startsWith('entries/')&&['title','body'].includes(field)){
        if(field==='body'&&b.type==='canvas')return x
        const combined=field==='body'?joinText(w,x,y):null
        if(combined!==null)return combined
        copies.add(b.id)
        return x
      }
      clashes.push(key)
      return choice==='online'?y:x
    }
    if(live&&key.startsWith('canvases/')&&b&&c&&!same(b,c)&&!same(a,b)&&!same(a,c)){
      try{
        out[key]={...c,objectsJson:joinBoard(a?.objectsJson,b.objectsJson,c.objectsJson),updatedAt:Math.max(b.updatedAt,c.updatedAt)}
        drawings.push(b.entryId)
      }catch{clashes.push(key);out[key]={...b}}
    }else if(a&&b&&c){
      const row={}
      for(const field of Object.keys(a)){
        row[field]=field==='updatedAt'?Math.max(b[field],c[field]):pick(a[field],b[field],c[field],field)
      }
      out[key]=row
    }else{
      const row=pick(a,b,c)
      if(row)out[key]={...row}
    }
  }
  for(const id of drawings){
    const e=out['entries/'+id]
    if(e)e.body=caption(out['canvases/'+id].objectsJson)
  }
  function newId(table){
    let id
    do{id=2**49+Math.floor(Math.random()*2**49)}while(out[table+'/'+id])
    return id
  }
  for(const source of copies){
    const original=online['entries/'+source]
    const id=newId('entries')
    out['entries/'+id]={...original,id,title:(original.title||'Untitled')+' · Other copy'}
    const board=online['canvases/'+source]
    if(board)out['canvases/'+id]={...board,entryId:id}
    if(original.type==='checklist')for(const [k,item] of Object.entries(online)){
      if(k.startsWith('checklist_items/')&&item.entryId===source){
        const task=newId('checklist_items')
        out['checklist_items/'+task]={...item,id:task,entryId:id}
      }
    }
  }
  for(const [key,row] of Object.entries(out)){
    for(const [field,table] of Object.entries({entryId:'entries',bundleId:'bundles',parentId:'bundles',trackerId:'trackers',tagId:'tags'})){
      if(row[field]!=null && !out[table+'/'+row[field]])return {invalid:true,clashes:[key]}
    }
  }
  return {rows:out,clashes:[...new Set(clashes)],...(copies.size?{copies:copies.size}:{})}
}

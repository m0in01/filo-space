"""Drive the shipping studio files using synthetic ink and a local persistence adapter."""
from pathlib import Path
from playwright.sync_api import sync_playwright
import os
pc=Path(__file__).resolve().parents[1]/'public'
android=Path(os.environ.get('FOLIO_ASSETS',str(pc.parents[1]/'filo_space/app/src/main/assets')))
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.getenv('CHROMIUM'),headless=True)
 for path in [pc/'studio.html',android/'studio.html',android/'private-studio.html']:
  if not path.exists():continue
  p=b.new_page(viewport={'width':390,'height':844})
  p.set_default_timeout(3000)
  errors=[]
  p.on('pageerror',lambda e:errors.append(str(e)))
  p.route('**/*',lambda r:r.fulfill(path=path))
  p.add_init_script("""window.folioBoard=window.Board={
   load:()=>JSON.stringify({title:'Canvas',colors:['#fff','#121212','#682269','#fff'],boardData:window.saved||{objects:[],x:0,y:0,z:1}}),
   store:s=>{window.saved=JSON.parse(s);return true},ready:()=>{},exit:()=>{},manage:()=>{}
  }""")
  p.goto('http://127.0.0.1/studio.html')
  print(path.name,errors,flush=True)
  p.wait_for_selector('#modes button')
  def drag(x,y,x1,y1):
   p.mouse.move(x,y);p.mouse.down();p.mouse.move(x1,y1);p.mouse.up()
  def objs():return p.evaluate('saved.objects')
  drag(40,300,340,300)
  p.click('#lockBoard')
  assert objs()[0]['locked']
  base=objs()[0]
  drag(40,330,340,330)
  assert len(objs())==2
  p.get_by_role('button',name='Erase',exact=True).click()
  p.locator('input[type=range]').evaluate("(e)=>{e.value=30;e.dispatchEvent(new Event('input'));e.dispatchEvent(new Event('change'))}")
  assert p.locator('#eraserCursor').is_visible()
  drag(180,240,180,420)
  assert len(objs())==3 and objs()[0]==base,objs()
  assert len({o['fid'] for o in objs()})==3
  assert p.evaluate("saved.eraser")==30
  # The newly rounded end caps should leave exactly the dragged diameter clear.
  left,right=objs()[1:]
  end=left['x']+float(left['d'].split('L')[-1].split()[0])+left['size']/2
  start=right['x']+float(right['d'][1:].split()[0])-right['size']/2
  assert abs(start-end-30)<0.01,(start,end)
  assert abs((start+end)*0.5-180)<0.01,(start,end)
  p.click('#undoBtn');assert len(objs())==2
  p.click('#redoBtn');assert len(objs())==3
  p.get_by_role('button',name='Move',exact=True).click()
  drag(160,300,220,410)
  assert objs()[0]==base
  p.click('#lockBoard');p.click('#releaseAll');assert not any(o.get('locked') for o in objs())
  assert not errors,errors
  print('PASS',path,flush=True)
  p.close()
 b.close()

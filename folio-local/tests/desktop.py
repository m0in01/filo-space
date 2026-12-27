"""Run in a Linux test environment with ports 37841 and 37842 free.
Build and start an isolated host. Only the Windows settings adapter is simulated.
"""
from pathlib import Path
import tempfile, subprocess, os, contextlib, time
from playwright.sync_api import sync_playwright

@contextlib.contextmanager
def host():
 root=Path(__file__).resolve().parents[1]
 with tempfile.TemporaryDirectory() as tmp:
  exe=Path(tmp)/'test-host'
  subprocess.run(['go','build','-o',exe,'.'],cwd=root,check=True)
  proc=subprocess.Popen([exe,'-no-browser','-data',tmp],stdout=subprocess.PIPE,text=True)
  try:
   while True:
    line=proc.stdout.readline()
    if not line:raise RuntimeError('Test host could not start. Check that both ports are free.')
    if 'Library folder' in line and tmp in line:break
   yield tmp
  finally:
   proc.terminate()
   proc.wait(timeout=5)
with host() as tmp,sync_playwright() as p:
 b=p.chromium.launch(executable_path=os.getenv('CHROMIUM'),headless=True,args=['--disable-background-networking'])
 t=b.new_page(viewport={'width':1360,'height':870})
 errors=[]
 t.on("pageerror",lambda e:(print(e),errors.append(str(e))))
 t.on("response",lambda r:print("invalid",r.request.post_data[:680]) if r.status==400 and r.request.post_data else None)
 t.on('response',lambda r:print('Warning',r.status,r.url.split('/')[-1]) if r.status>=400 else None)
 t.set_default_timeout(25000)
 t.add_init_script("""window.draws=0
 const original=Element.prototype.animate
 Element.prototype.animate=function(frames,options){
   if(this.matches('#heroIcon circle')&&frames[0].strokeDasharray)window.draws++
   return original.call(this,frames,options)
 }""")
 t.goto('http://127.0.0.1:37841/')
 def click(q): t.locator(q).first.click()
 def fill(q,x): t.locator(q).first.fill(x)
 t.wait_for_selector('#startFolio')
 assert 'm0in.01' in t.inner_text('#popup')
 click('#startFolio');t.reload();t.wait_for_selector('#new')
 assert not t.locator('#popup').is_visible()
 click('#settings');click('#about');click('#startFolio')
 for title,color,items in [('Reading list','#714dcd',['A room of one’s own','Book club']),('Entertainment','#da443c',['Weekend watchlist']),('Garden','#255749',['Seeds to order','Planting calendar','Herb garden'])]:
  click('#stack');fill('[name=name]',title);fill('[name=color]',color);click('#commit')
  for entry in items:
   click('#new');click('#note');fill('#title',entry);fill('.writing',{'Seeds to order':'Basil, marigolds and sweet peas','Planting calendar':'Start tomatoes indoors in early March.','Herb garden':'Mint, thyme and rosemary'}.get(entry,'Ideas for our next gathering'))
 click('.writing')
 t.keyboard.press('Control+a');click('#bold')
 assert t.locator('.writing b,.writing strong').count()
 t.keyboard.press('ArrowRight');t.keyboard.press('Enter')
 t.keyboard.type('Keep pots close to the kitchen.')
 t.keyboard.press('Control+a');click('#italic')
 t.wait_for_timeout(700)
 print('Selection stored',t.evaluate("""async()=>Object.values((await (await fetch('/v1/library',{headers:{'X-Folio-Key':'desktop'}})).json()).rows).find(e=>e.title==='Herb garden')?.body"""))
 click('#settings');click('#look')
 t.fill('[name=paper]','#eaeef2')
 start=t.evaluate("getComputedStyle(document.body).getPropertyValue('--paper')")
 t.fill('[name=accent]','#bb0022')
 assert start==t.evaluate("getComputedStyle(document.body).getPropertyValue('--paper')")=='#eaeef2'
 t.select_option('#font','Apple Style');click('#done')
 click('#new');click('#note');fill('#title','Balcony garden')
 fill('.writing','Start with the sunny corner.\n\nPlant basil and mint in separate pots.\nLeave room for the tomato seedlings.')
 t.keyboard.press('Control+Home');t.keyboard.press('Shift+End');click('#bold')
 t.keyboard.press('ArrowRight')
 for n,c in [('To plant','#ef4842'),('Outdoors','#26a074'),('Spring','#7453c4'),('Balcony','#eb9427')]:
  click('#addTag');fill('[name=name]',n);fill('[name=color]',c);click('#commit')
 assert t.locator('#heroIcon circle').count()==5
 assert t.locator('#heroIcon circle').evaluate_all('(a)=>a.map(e=>e.getAttribute("stroke"))')[1:]==['#ef4842','#26a074','#7453c4','#eb9427']
 click('#stacks button:has-text("Entertainment")')
 before=t.evaluate("draws")
 click('#stacks button:has-text("Garden")')
 assert t.evaluate("draws")==before+5
 paper=lambda:t.evaluate("getComputedStyle(document.querySelector('.browser')).backgroundColor")
 plain=paper()
 click('#stackControls button:has-text("Spring")')
 assert paper()!=plain
 assert t.evaluate("draws")==before+5
 print("All five arcs drew once on entry and stayed still during filtering.")
 assert t.locator('.card').count()==1
 click('#stackControls button:has-text("All")')
 assert paper()==plain
 click('#manageTags')
 click('#popup button:has-text("Outdoors")')
 fill('[name=color]','#ef4842');click('#commit')
 assert t.locator('#heroIcon circle').count()==4
 click('#manageTags');click('#popup button:has-text("Spring")');click('#tagDelete');click('#confirm')
 assert t.locator('#heroIcon circle').count()==3
 t.wait_for_timeout(900)
 if os.getenv('FOLIO_CAPTURE'):t.screenshot(path=os.environ['FOLIO_CAPTURE'])
 click('#stacks .deck .quickAdd')
 click('#note')
 fill('#title','Notes for the weekend')
 fill('.writing','Pick up a few new books.')
 t.wait_for_timeout(750)
 assert t.locator('#stacks .deck').count()>=3
 state=dict(mods=0,key=0,widget=False,opacity=90,source='')
 def desktop(route):
  if route.request.method=='POST':state.update(route.request.post_data_json)
  route.fulfill(json={'supported':True,'settings':state,'warning':''})
 t.route('**/v1/desktop',desktop)
 click('#settings');click('#desktopPrefs')
 assert t.locator('#widgetSource option').count()>8
 click('#showWidget')
 t.select_option('#widgetSource','checklist')
 fill('#widgetTitle','Packing list')
 t.select_option('#widgetFolder',label='Garden')
 click('#saveDesktop')
 t.wait_for_selector('#popup',state='hidden')
 assert state['source'].startswith('entries/')
 t.locator('#state:text-is("Up to date")').wait_for()
 t.goto('http://127.0.0.1:37841/#widget/'+state['source'])
 t.reload()
 t.wait_for_selector('#title')
 assert t.input_value('#title')=='Packing list'
 click('#settings');click('#desktopPrefs')
 assert t.input_value('#widgetSource')==state['source']
 t.select_option('#widgetSource',label='Garden / All notes');click('#saveDesktop')
 t.wait_for_selector('#popup',state='hidden')
 assert state['source'].startswith('bundles/')
 print('Source picker and widget link opened with simulated Windows preferences')
 click('#settings');click('#private');t.wait_for_selector('#pin');t.wait_for_timeout(550)
 fill('#pin','disposable passphrase')
 if t.locator('#confirm').is_visible():fill('#confirm','disposable passphrase')
 click('#unlock');t.wait_for_selector('#note');click('#note')
 fill('#name','Private sample title');fill('#text','For a test library only')
 click('#back');t.wait_for_selector('#list button')
 click('#lock');t.wait_for_selector('#app')
 print("Errors",errors);assert not errors
 b.close()
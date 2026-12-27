"""Run with Python, playwright and Chromium. All requests use in-memory routing.
No live library or service is read or written. Set CHROMIUM to use a system browser.
"""
import json
import os
from pathlib import Path
from playwright.sync_api import sync_playwright

folder=Path(__file__).resolve().parents[1]/'public'
android=folder.parents[1]/'filo_space/app/src/main/assets'
if android.exists():
    for file in ('motion.js','prism.css','prism.js','private.js','private.css','private.html','unicons.js'):
        assert (android/file).read_bytes()==(folder/file).read_bytes(),file

def route(r):
    name=r.request.url.split('/')[-1]
    if name in ('private.html','private.css','motion.js','prism.css','prism.js','private.js','unicons.js','inter.ttf','mark.svg'):
        r.fulfill(path=folder/name)
    else:
        r.abort()

with sync_playwright() as pw:
    browser=pw.chromium.launch(executable_path=os.getenv('CHROMIUM'),headless=True)
    t=browser.new_page(viewport={'width':360,'height':780})
    errors=[]
    t.on('pageerror',lambda e:errors.append(str(e)))
    t.on('dialog',lambda d:d.accept())
    t.route('**/*',route)
    t.add_init_script("""window.Device={
        load(){return sessionStorage.box||'{"rev":0}'},
        save(rev,data){
            if(Number(rev)!==JSON.parse(this.load()).rev)return false
            sessionStorage.box=JSON.stringify({box:JSON.parse(data),rev:Number(rev)+1})
            return true
        },
        appearance:()=>JSON.stringify({font:'Apple Style',mode:'dark',accent:'#895ecc'}),
        enrolled:()=>false,supported:()=>false,close:()=>{}
    }""")
    t.goto('http://127.0.0.1/private.html')
    click=t.click
    fill=t.fill
    def unlock(setup=False,wrong=False):
        t.wait_for_function("document.getElementById('info').textContent.length > 0")
        fill('#pin','wrong-phrase' if wrong else 'example-only')
        if setup:fill('#confirm','example-only')
        click('#unlock')
        if wrong:
            t.wait_for_selector('#msg:not(:empty)')
            assert not t.is_visible('#library')
        else:t.wait_for_selector('#library')
    def label(name,color):
        fill('#label',name)
        fill('#tint',color)
        click('#saveLabel')
        t.wait_for_selector('#library')
    unlock(setup=True)
    click('#newStack')
    assert t.locator('#swatches button').count()==18
    click('#swatches button:first-child')
    fill('#hex','#bb3344')
    assert t.input_value('#tint')=='#bb3344'
    label('Private sample','#5678ab')
    click('#stackList button')
    assert t.locator('.pile circle').count()==1
    initial=t.locator('.pile circle').first.get_attribute('stroke')
    colors=['#ff3322','#55aa44','#55aa44','#221188']
    for i,color in enumerate(colors):
        click('#newTag')
        label('Label '+str(i),color)
        assert t.locator('.pile circle').evaluate_all('(a)=>a.map(e=>e.getAttribute("stroke"))')==list(dict.fromkeys([initial]+colors[:i+1]))
    click('#note')
    fill('#name','Example page')
    fill('#text','Example confidential content')
    paper=lambda:t.evaluate('getComputedStyle(document.body).backgroundColor')
    base=paper()
    click('#assignTags button:nth-child(3)')
    assigned=paper()
    assert assigned!=base
    click('#back')
    t.wait_for_selector('#list button')
    assert 'Label 1' in t.inner_text('#list')
    click('#tagList button:text-is("Label 1")')
    assert paper()==assigned
    click('#tagList button:text-is("All")')
    assert paper()==base
    assert t.evaluate('document.documentElement.scrollWidth')==360
    serialized=t.evaluate('sessionStorage.box')
    assert len(json.loads(serialized)['box']['items'])==7
    for plaintext in ('Private sample','Label 1','Example page','Example confidential content','#55aa44'):
        assert plaintext not in serialized
    fill('#vaultQuery','confidential')
    assert t.locator('.pageRow').count()==1
    fill('#vaultQuery','unmatched')
    assert t.locator('.pageRow').count()==0
    fill('#vaultQuery','')
    click('#note')
    fill('#name','Another page')
    click('#back')
    t.wait_for_selector('#list button')
    t.select_option('#vaultSort','Created oldest')
    assert 'Example page' in t.locator('.pageRow').first.inner_text()
    t.select_option('#vaultSort','Title A–Z')
    assert 'Another page' in t.locator('.pageRow').first.inner_text()
    click('[aria-label="Pin Example page"]')
    t.wait_for_selector('[aria-label="Unpin Example page"]')
    assert 'Example page' in t.locator('.pageRow').first.inner_text()
    click('[aria-label="Delete Another page"]')
    t.wait_for_selector('[aria-label="Delete Another page"]',state='detached')
    click('#lock')
    t.wait_for_selector('#back',state='detached')
    t.emulate_media(reduced_motion='reduce')
    t.reload()
    unlock(wrong=True)
    unlock()
    assert t.evaluate('document.getAnimations().length')==0
    click('#stackList button')
    click('[aria-label="Edit Label 1"]')
    label('Updated label','#cc2467')
    assert 'Updated label' in t.inner_text('#list')
    click('[aria-label="Edit Private sample"]')
    click('#removeLabel')
    t.wait_for_selector('#library')
    assert not t.locator('.pile circle').count()
    assert 'Example page' in t.inner_text('#list')
    assert not errors,errors
    # Switch to the Android native list protocol at the authenticated boundary.
    t.add_init_script('window.snap=null')
    t.evaluate('Device.browse = v => window.snap=v?JSON.parse(v):null')
    t.evaluate('render()')
    def send(op,id='',value='',color=''):
        t.evaluate('m=>vaultAction(JSON.stringify({...m,scope:snap.scope}))',dict(op=op,id=id,value=value,color=color))
    send('createStack')
    label('Android vault','#123456')
    t.wait_for_function('!!window.snap')
    data=t.evaluate('snap.rows')
    item=next(o for o in data if o['name']=='Android vault')
    sid=item['id']
    assert len([o for o in data if o.get('stackId')==sid])==1
    send('openStack',sid)
    send('label','','Movies','#FF0088')
    tag=next(o for o in t.evaluate('snap.rows') if o['name']=='Movies')
    send('note',sid,tag['id'])
    fill('#name','Protected')
    click('#back')
    t.wait_for_function('!!window.snap')
    note=next(o for o in t.evaluate('snap.rows') if o['name']=='Protected')
    assert note['tagIds']==[tag['id']] and note['stackId']==sid
    send('label',tag['id'],'Games','#FF1122')
    send('removeTag',tag['id'])
    assert not any(o['id']==tag['id'] for o in t.evaluate('snap.rows'))
    send('delete',note['id'])
    assert not any(o['id']==note['id'] for o in t.evaluate('snap.rows'))
    send('lock')
    assert t.evaluate('snap') is None
    assert not errors,errors
    browser.close()
    print('Distinct rings, tag order, encryption, authentication and private organization passed')

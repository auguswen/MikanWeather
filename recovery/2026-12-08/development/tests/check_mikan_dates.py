from playwright.sync_api import sync_playwright
import json
with sync_playwright() as p:
 b=p.chromium.launch(executable_path='/usr/bin/chromium',headless=True,args=['--no-sandbox','--disable-dev-shm-usage'])
 page=b.new_page(viewport={'width':320,'height':740})
 data=json.load(open('/tmp/live.json'))
 data['sources']['open']['code']=61
 page.route('**/api/weather?*',lambda r:r.fulfill(json=data))
 page.clock.set_fixed_time('2026-02-17T12:00:00+08:00')
 page.goto('http://127.0.0.1:3000')
 page.wait_for_selector('.particle.rain')
 assert page.locator('#scene-name').inner_text()=='春節佈景'
 page.locator('#festival').click()
 assert page.locator('.festive-icon').count()==0
 assert page.evaluate('document.documentElement.scrollWidth===innerWidth')
 page.locator('#festival').click()
 page.clock.set_fixed_time('2026-09-25T21:00:00+08:00')
 page.reload();page.wait_for_selector('.at-night')
 assert page.locator('#scene-name').inner_text()=='中秋節佈景'
 print('320px layout, lunar New Year, Mid-Autumn, night rain, holiday switch verified')
 b.close()

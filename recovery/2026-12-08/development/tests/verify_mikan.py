from playwright.sync_api import sync_playwright, expect
from pathlib import Path
with sync_playwright() as p:
 b=p.chromium.launch(executable_path='/usr/bin/chromium',headless=True,args=['--no-sandbox','--disable-dev-shm-usage'])
 page=b.new_page(viewport={'width':1440,'height':1000},device_scale_factor=1)
 errors=[];page.on('pageerror',lambda error:errors.append(str(error)))
 page.goto('http://127.0.0.1:3000');page.wait_for_function("document.querySelector('#net').innerText.includes('已連線')",timeout=25000)
 page.screenshot(path='/tmp/mikan-desktop.png')
 print('desktop live',page.locator('#temp').inner_text(),page.locator('#condition').inner_text(),page.locator('#lunar').inner_text())
 page.locator('#next').click();assert page.locator('#prev').is_enabled();page.locator('#prev').click()
 page.locator('#cat').click();expect(page.locator('.bubble')).to_contain_text('呼嚕')
 page.get_by_role('button',name='資料來源',exact=True).click();expect(page.locator('.source-table')).to_contain_text('MET Norway')
 page.locator('[data-pref=source][data-value=met]').click();expect(page.locator('#modal-body .modal-note')).to_contain_text('使用 MET Norway')
 page.locator('[data-pref=source][data-value=open]').click();page.locator('#close').click()
 page.get_by_role('button',name='顯示設定').click();page.get_by_role('button',name='°F',exact=True).click();expect(page.locator('#unit')).to_have_text('°F')
 page.get_by_role('button',name='°C',exact=True).click();page.locator('#close').click()
 page.locator('#theme-row [data-season=spring]').click();expect(page.locator('#scene-name')).to_have_text('春櫻花園')
 page.get_by_role('button',name='主題圖鑑',exact=True).click();page.locator('[data-auto]').click();page.locator('#close').click()
 page.set_viewport_size({'width':390,'height':844});page.wait_for_timeout(350);page.screenshot(path='/tmp/mikan-mobile.png')
 assert page.evaluate("document.documentElement.scrollWidth===innerWidth")
 assert page.locator('.hour').count()==4
 page.locator('.location').click();page.locator('#search').fill('高雄');expect(page.locator('.citylist button')).to_have_count(1)
 page.locator('[data-city=kaohsiung]').click();page.wait_for_function("document.getElementById('net').textContent.includes('已連線')",timeout=20000)
 assert page.locator('#city').inner_text()=='高雄市'
 page.reload();expect(page.locator('#city')).to_have_text('高雄市')
 print('phone interactions OK, errors',errors);assert not errors;b.close()

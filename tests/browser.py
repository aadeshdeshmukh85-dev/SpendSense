from smoke import run
from playwright.sync_api import sync_playwright
import os
def check(url):
    with sync_playwright() as pw:
        browser=pw.chromium.launch(executable_path=os.getenv('CHROME_PATH'),args=['--no-sandbox'])
        page=browser.new_page(viewport={'width':1366,'height':850})
        page.set_default_timeout(7000)
        errors=[]
        page.on('pageerror',lambda e:errors.append(str(e)))
        page.goto(url)
        def click(name): page.get_by_role('button',name=name,exact=True).click()
        click('Explore demo')
        page.get_by_text('Overview').wait_for()
        if os.getenv('CAPTURE'): page.screenshot(path='../dashboard.png')
        click('New payment')
        page.get_by_label('Merchant').fill('Cafe Demo')
        page.get_by_label('Amount (₹)').fill('320')
        click('Simulate payment')
        page.get_by_text('Included in spending.').wait_for()
        click('Close')
        page.get_by_placeholder('Search payments').fill('Cafe Demo')
        assert page.locator('tbody tr').count()==1
        with page.expect_download() as event: click('CSV')
        assert 'Cafe Demo' in event.value.path().read_text()
        click('Freeze card')
        page.get_by_text('Unfreeze card').wait_for()
        page.set_viewport_size({'width':375,'height':812})
        assert page.evaluate('document.documentElement.scrollWidth <= innerWidth')
        click('Sign out')
        page.get_by_text('Welcome back').wait_for()
        assert not errors, errors
        print('PASS browser payment, search, CSV, freeze, mobile width and logout')
        browser.close()
run(check)

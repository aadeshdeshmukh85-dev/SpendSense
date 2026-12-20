"""Run from project root. Uses only Python's standard library."""
import json, subprocess, time, urllib.request as u, urllib.error, http.cookiejar, concurrent.futures, os, tempfile
from pathlib import Path

base = 'http://127.0.0.1:18880'
def client():
    jar = http.cookiejar.CookieJar()
    opener = u.build_opener(u.ProxyHandler({}),u.HTTPCookieProcessor(jar))
    def call(path, body=None, status=200, key='testkey01'):
        req = u.Request(base+'/api/'+path, data=None if body is None else json.dumps(body).encode(),
                        headers={'Content-Type':'application/json','Idempotency-Key':key},
                        method='PUT' if path=='card' else None)
        try: res=opener.open(req,timeout=10)
        except urllib.error.HTTPError as e: res=e
        data=res.read()
        assert res.code==status,(path,res.code,status,data)
        return json.loads(data or 'null')
    return call

def run(browser=None):
    with tempfile.TemporaryDirectory() as folder:
        env={k:v for k,v in os.environ.items() if not k.upper().startswith(('SPRING_','SERVER_'))}
        proc=subprocess.Popen(['java','-jar',str(Path('SpendSense.jar').resolve()),'--server.port=18880'],cwd=folder,env=env)
        try:
            a,b=client(),client()
            for _ in range(120):
                if proc.poll() is not None: raise RuntimeError('Server stopped')
                try: a('dashboard',status=401);break
                except urllib.error.URLError: time.sleep(1)
            else: raise TimeoutError()
            login=dict(email='sample@example.org',password='demo-test-2026')
            a('auth/register',login)
            b('auth/register',login,409)
            b('auth/login',dict(login,password='wrong-value'),401)
            b('auth/login',login)
            p=dict(merchant='Coffee',amount=450.25,category='Food',abroad=False)
            with concurrent.futures.ThreadPoolExecutor(2) as pool:
                results=list(pool.map(lambda fn:fn('payments',p),[a,b]))
            assert results[0]==results[1] and results[0]['decision']=='Approved'
            assert len(a('dashboard')['entries'])==1 and results[0]['paise']==45025
            a('payments',dict(p,amount=451),409)
            for amount in [-1,0,1.002,100001]: a('payments',dict(p,amount=amount),400)
            print('PASS auth, simultaneous retries, conflict and precision checks',flush=True)
            a('card',dict(frozen=True,budget=1000))
            assert b('payments',p,key='testkey02')['reason'].startswith('Card frozen')
            a('card',dict(frozen=False,budget=1000))
            assert a('payments',dict(p,amount=100000),key='testkey03')['reason'].startswith('Monthly credit')
            alert=a('payments',dict(p,amount=95000,abroad=True),key='testkey04')
            assert alert['score']>=80 and alert['decision']=='Blocked',alert
            a('logout',{})
            a('dashboard',status=401)
            a('auth/demo',{})
            assert len(a('dashboard')['entries'])==24 and len(b('dashboard')['entries'])==4
            print('PASS card controls, limit, high risk, logout, demo and account isolation',flush=True)
            if browser: browser(base)
        finally:
            proc.terminate()
            try: proc.wait(timeout=12)
            except subprocess.TimeoutExpired: proc.kill();proc.wait()
if __name__=='__main__': run()

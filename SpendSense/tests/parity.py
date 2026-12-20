"""Compare the Python endpoint with an embedded-model Java server."""
import json
import urllib.request as u
from smoke import run,client
def compare(base):
    a=client()
    a('auth/register',{'email':'model@example.com','password':'test-matching'})
    for recent,(amount,abroad) in enumerate([(450,False),(50000,True),(95000,True),(100,False)]):
        body=dict(amount=amount,abroad=abroad)
        r=a('payments',dict(body,merchant='Demo',category='Other'),key='modeltest'+str(recent))
        req=u.Request('http://127.0.0.1:8000/score',data=json.dumps(dict(body,recent=recent)).encode(),
                      headers={'Content-Type':'application/json'})
        api=json.load(u.build_opener(u.ProxyHandler({})).open(req,timeout=5))
        assert api['score']==r['score'],(api,r)
    print('PASS Python / Java model parity')
run(compare)

import React,{useState as state,useEffect} from 'react'
import {createRoot} from 'react-dom/client'
import {Activity,ArrowUpRight,ArrowRight,ShieldCheck,ShoppingBag,Plane,Coffee,HeartPulse,Receipt,Layers,Plus,Download,LogOut,Search,Lock,Unlock,X,Wallet,Wifi,Settings2} from 'lucide-react'
import './style.css'

const money=p=>'₹'+(p/100).toLocaleString('en-IN',{maximumFractionDigits:2})
const zone='Asia/Kolkata'
const month=t=>new Date(t).toLocaleDateString('sv-SE',{timeZone:zone}).slice(0,7)
const pretty=m=>new Date(m+'-01T12:00:00Z').toLocaleDateString('en-IN',{timeZone:zone,month:'long',year:'numeric'})
const date=t=>new Date(t).toLocaleString('en-IN',{timeZone:zone,day:'numeric',month:'short',hour:'numeric',minute:'2-digit'})
const total=rows=>rows.reduce((sum,r)=>sum+r.paise,0)
const icons=[Coffee,ShoppingBag,Plane,Receipt,HeartPulse,Layers]
const colors=['#4260ef','#18ac97','#9762df','#ffac41','#ef6682','#8495aa']
async function api(url,body,key){
 const headers={'Content-Type':'application/json'}
 if(key)headers['Idempotency-Key']=key
 const res=await fetch('/api/'+url,{method:body?(url==='card'?'PUT':'POST'):'GET',headers,body:JSON.stringify(body)})
 const data=await res.text()
 const result=data?JSON.parse(data):{}
 if(!res.ok)throw Error(result.message||(res.status===401?'Please sign in again.':'Check the details and try again.'))
 return result
}
function Logo(){return <strong className="brand"><i><Activity/></i>SpendSense</strong>}
function Credit({data,spent}){
 return <section className="credit">
 <div className="row"><b>SpendSense</b><span>{data.frozen?'Frozen':'Virtual card'} <Wifi size={17}/></span></div>
 <div className="number">••••　••••　••••　4829</div>
 <small>Available credit</small><div className="row"><strong>{money(data.limit-spent)}</strong><b>DEMO</b></div>
 <div className="track"><div style={{width:spent/data.limit*100+'%'}}/></div>
 <div className="row"><small>{(100*spent/data.limit).toFixed(1)}% used</small><small>{money(data.limit)} limit</small></div></section>
}
function Login({run,busy,error}){
 const [reg,set]=state(false)
 return <main className="welcome"><div><Logo/><h1>See where your<br/>money goes.</h1><p>Try a virtual card, track purchases and see how unusual payments are scored.</p><Credit data={{limit:10000000}} spent={1864200}/></div>
 <section className="login"><h2>{reg?'Create an account':'Welcome back'}</h2><p>Local sandbox · Simulated payments only</p>
 <form onSubmit={e=>{e.preventDefault();run('auth/'+(reg?'register':'login'),Object.fromEntries(new FormData(e.target)))}}>
 <label>Email<input type="email" required name="email" placeholder="you@example.com"/></label>
 <label>Password<input type="password" required minLength="8" name="password" placeholder="At least 8 characters"/></label>
 {error&&<p role="alert">{error}</p>}
 <button disabled={busy}>{reg?'Register':'Sign in'} <ArrowRight/></button></form>
 <button disabled={busy} className="soft" onClick={()=>run('auth/demo',{})}>Explore demo</button>
 <button className="plain" onClick={()=>set(!reg)}>{reg?'Back to sign in':'Create a local account'}</button></section></main>
}
function download(rows){
 const fields=['id','created','merchant','category','amount_INR','abroad','score','decision','reason']
 const quote=x=>'"'+String(x).replace(/^[\s]*[=+@-]/,"'$&").replaceAll('"','""')+'"'
 const lines=rows.map(r=>[r.id,new Date(r.created).toISOString(),r.merchant,r.category,(r.paise/100).toFixed(2),r.abroad,r.score,r.decision,r.reason].map(quote).join(','))
 const a=document.createElement('a')
 a.href=URL.createObjectURL(new Blob([[fields.join(','),...lines].join('\r\n')],{type:'text/csv'}))
 a.download='SpendSense.csv';a.click();setTimeout(()=>URL.revokeObjectURL(a.href),1000)
}
function App(){
 const [d,set]=state(),[busy,wait]=state(false),[err,error]=state(''),[modal,show]=state(''),[selected,select]=state(''),[filter,filterBy]=state('All'),[query,search]=state(''),[detail,view]=state(null),[key,renew]=state('')
 useEffect(()=>{api('dashboard').then(set).catch(()=>set(null))},[])
 async function run(url,body,k){
  wait(true);error('')
  try{
   const result=await api(url,body,k)
   if(url==='logout'){set(null);select('');filterBy('All');search('');return}
   set(await api('dashboard'))
   if(url==='payments'){select('');filterBy('All');search('');view(result);show('Payment result')}
   else show('')
  }catch(e){error(e.message);if(e.message==='Sign in to continue.'){set(null);show('')}}
  finally{wait(false)}
 }
 if(d===undefined)return <main>Loading SpendSense…</main>
 if(!d)return <Login run={run} busy={busy} error={err}/>
 const current=selected||d.month
 const rows=d.entries.filter(r=>month(r.created)===current)
 const approved=rows.filter(r=>r.decision==='Approved'),spent=total(approved)
 const thisMonth=total(d.entries.filter(r=>month(r.created)===d.month&&r.decision==='Approved'))
 const shown=rows.filter(r=>(filter==='All'||r.decision===filter)&&[r.merchant,r.category].join(' ').toLowerCase().includes(query.toLowerCase()))
 const cats=d.categories.map((name,i)=>({name,color:colors[i],sum:total(approved.filter(r=>r.category===name))})).filter(c=>c.sum).sort((a,b)=>b.sum-a.sum)
 let end=0
 const gradient=cats.map(c=>{const start=end;end+=c.sum/spent*100;return c.color+' '+start+'% '+end+'%'}).join(',')
 function open(name){error('');renew(crypto.randomUUID());show(name)}
 return <><header><div className="row"><Logo/><div className="actions"><span className="tag">Sandbox</span><span className="email">{d.email.startsWith('demo-')?'Demo account':d.email}</span><button className="plain" aria-label="Sign out" title="Sign out" onClick={()=>run('logout',{})}><LogOut/></button></div></div></header>
 <main><div className="row intro"><div><h1>Overview</h1><p>Card activity and risk insights · INR</p></div><div className="actions">
 <select aria-label="Statement month" value={current} onChange={e=>select(e.target.value)}>{[...new Set([d.month,...d.entries.map(r=>month(r.created))])].map(m=><option key={m} value={m}>{pretty(m)}</option>)}</select>
 <button onClick={()=>open('New payment')}><Plus/>New payment</button></div></div>
 {err&&!modal&&<p role="alert">{err}</p>}
 <div className="grid"><div><Credit data={d} spent={thisMonth}/>
 <div className="controls"><button className="white" disabled={busy} onClick={()=>run('card',{frozen:!d.frozen,budget:d.budget/100})}>{d.frozen?<Unlock/>:<Lock/>}{d.frozen?'Unfreeze':'Freeze'} card</button><button className="white" onClick={()=>open('Monthly budget')}><Settings2/>Set budget</button></div></div>
 <section className="summary"><h3><Wallet/>Monthly spending</h3><strong>{money(spent)}</strong><p>of {money(d.budget)} budget</p><div className="track"><div style={{width:Math.min(100,spent/d.budget*100)+'%',background:spent>d.budget?'#ca4855':'#4260ef'}}/></div>
 <p>{money(Math.abs(d.budget-spent))} {spent>d.budget?'over budget':'remaining'}</p>
 <h3><ShieldCheck/>Risk checks</h3><div className="row">{['Approved','Review','Blocked'].map(s=><div key={s}><b>{rows.filter(r=>r.decision===s).length}</b><small>{s}</small></div>)}</div></section>
 <section><h3>Spending by category</h3><div className="split"><div className="ring" style={{background:gradient?'conic-gradient('+gradient+')':'#e7ebf5'}}><div><strong>{approved.length}</strong><small>Purchases</small></div></div>
 <div className="legend">{cats.map(c=><div className="row" key={c.name}><span><em style={{background:c.color}}/>{c.name}</span><b>{money(c.sum)}</b></div>)}{!spent&&<p>No approved payments yet.</p>}</div></div></section></div>
 <section className="history"><div className="row"><h2>Transactions</h2><div className="actions"><div className="search"><Search/><input placeholder="Search payments" value={query} onChange={e=>search(e.target.value)}/></div><select aria-label="Status" value={filter} onChange={e=>filterBy(e.target.value)}>{['All','Approved','Review','Blocked'].map(s=><option key={s} value={s}>{s==='All'?'All statuses':s}</option>)}</select><button className="white" onClick={()=>download(shown)}><Download/>CSV</button></div></div>
 <div className="scroll"><table><thead><tr>{['Merchant','Date · IST','Category','Risk score','Status','Amount',''].map(t=><th key={t}>{t}</th>)}</tr></thead>
 <tbody>{shown.map(r=>{const i=d.categories.indexOf(r.category),Icon=icons[i];return <tr key={r.id} onClick={()=>{view(r);open('Payment details')}}><td><span className="merchant"><i style={{color:colors[i],background:colors[i]+'18'}}><Icon/></i>{r.merchant}</span></td><td>{date(r.created)}</td><td>{r.category}</td><td>{r.score} / 100</td><td><span className={'tag '+r.decision}>{r.decision}</span></td><td><b>{money(r.paise)}</b></td><td><button className="plain" aria-label={'Details for '+r.merchant}><ArrowUpRight/></button></td></tr>})}</tbody></table></div>
 {!shown.length&&<p>No matching transactions.</p>}</section>
 <footer>Simulated data only · Card credit resets monthly in IST · Scores are illustrative</footer>
 </main>
 {modal&&<div className="overlay" onClick={()=>open('')}><section role="dialog" aria-label={modal} onClick={e=>e.stopPropagation()}><div className="row"><h2>{modal}</h2><button aria-label="Close" className="plain" onClick={()=>open('')}><X/></button></div>
 {modal==='New payment'?<form onSubmit={e=>{e.preventDefault();const f=e.target.elements;run('payments',{amount:Number(f.amount.value),category:f.category.value,merchant:f.merchant.value,abroad:f.abroad.checked},key)}}>
 <label>Merchant<input required name="merchant" maxLength="60" placeholder="e.g. Blue Tokai"/></label>
 <label>Amount (₹)<input required type="number" min=".01" max="100000" step=".01" name="amount"/></label>
 <label>Category<select name="category">{d.categories.map(c=><option key={c}>{c}</option>)}</select></label>
 <label className="check"><input type="checkbox" name="abroad"/>International payment</label>
 <button disabled={busy}>Simulate payment</button></form>:modal==='Monthly budget'?<form onSubmit={e=>{e.preventDefault();run('card',{budget:Number(e.target.elements.budget.value),frozen:d.frozen})}}><label>Budget (₹)<input name="budget" type="number" required min=".01" max="100000" step=".01" defaultValue={d.budget/100}/></label><p>This target applies across all statement months.</p><button disabled={busy}>Save budget</button></form>:
 <div className="details"><h1>{money(detail.paise)}</h1><p>{detail.merchant} · {detail.category} · {date(detail.created)} IST</p><span className={'tag '+detail.decision}>{detail.decision}</span><h3>Risk score {detail.score} / 100</h3><p>{detail.reason}</p><small>{detail.decision==='Approved'?'Included in spending.':'No credit used.'}</small></div>}
 {err&&<p role="alert">{err}</p>}</section></div>}</>
}
createRoot(document.getElementById('root')).render(<App/>)

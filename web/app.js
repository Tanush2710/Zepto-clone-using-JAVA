const $ = id => document.getElementById(id);
const icons={
 pin:'M19 10Q19 15 12 22Q5 15 5 10A7 7 0 1 1 19 10ZM14.5 10a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0',
 down:'M5 9l7 7 7-7',search:'M17 10a7 7 0 1 1-14 0a7 7 0 1 1 14 0ZM15 15l6 6',
 bag:'M4 8H20L21 21H3ZM8 10V7a4 4 0 0 1 8 0v3',box:'M12 2L3 7v10l9 5 9-5V7ZM3 7l9 5 9-5M12 12v10M7 5l9 5v4',
 bolt:'M14 2L4 14h7l-1 8 10-13h-7z',download:'M12 3v12m-5-5 5 5 5-5M4 15v5h16v-5',
 sort:'M7 4v16m-4-4 4 4 4-4M17 20V4m-4 4 4-4 4 4',close:'M6 6l12 12M6 18L18 6',
 All:'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',
 Fresh:'M4 20Q8 12 15 9M5 16C0 4 15 6 20 3Q22 21 7 18',
 Dairy:'M8 3h8v4l3 6v8H5v-8l3-6ZM8 7h8M5 14h14',
 Pantry:'M6 3h12v4H6zM7 7Q4 8 4 12v7q0 2 2 2h12q2 0 2-2v-7q0-4-3-5M4 12h16M4 17h16',
 Bakery:'M5 19v-7C-1 6 6 3 12 3s13 3 7 9v7q0 2-2 2H7q-2 0-2-2ZM9 8l-1 3m6-3-1 3',
 Snacks:'M4 3l3 1 3-1 4 1 3-1 3 1-2 6 2 10-4 1-3-1-4 1-5-1 2-10ZM6 8h12M6 17h12',
 Apparel:'M8 3q4 6 8 0l6 4-3 5-2-1v10H7V11l-2 1-3-5z'
};
function icon(key){return '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="'+icons[key]+'"/></svg>'}
document.querySelectorAll('[data-i]').forEach(n=>n.outerHTML=icon(n.dataset.i));
const panel=$('panel'),input=$('query'),sorter=$('sort'),storage='zest-shopping-v1';
const esc=s=>String(s).replace(/[&<>"']/g,c=>'&#'+c.charCodeAt(0)+';');
let items=[],filter='All',timer,toastTimer;
let state={cart:{},addresses:[],orders:[]};
try{state=JSON.parse(localStorage.getItem(storage))||state}catch{}
function save(){
 try{localStorage.setItem(storage,JSON.stringify(state))}catch{toast('Browser storage unavailable. Changes will be temporary.')}
 render();
}
function toast(s){clearTimeout(toastTimer);$('notice').textContent=s;toastTimer=setTimeout(()=>$('notice').textContent='',2400)}
function modal(title,html,form=false){
 clearInterval(timer); $('notice').textContent='';
 panel.innerHTML='<div class="dialoghead between"><h2 id="dialog-title">'+title+'</h2><button class="close" aria-label="Close" onclick="panel.close()">'+icon('close')+'</button></div>'+(form?html:'<div class="content">'+html+'</div>');
 if(!panel.open)panel.showModal();
 panel.scrollTop=0;
}
panel.addEventListener('close',()=>clearInterval(timer));
panel.onclick=e=>{if(e.target===panel){const r=panel.getBoundingClientRect();if(e.clientX<r.left||e.clientX>r.right||e.clientY<r.top||e.clientY>r.bottom)panel.close()}};
function home(){filter='All';sorter.value='';input.value='';render();window.scrollTo(0,0)}
function category(s){filter=s; input.value=''; render();window.scrollTo(0,0)}
function image(p,cls=''){return '<img class="'+cls+'" src="assets/'+p.id+'.png" alt="'+esc(p.name)+'" loading="lazy">'}
function price(p){return '<span class="price">₹'+p.price+'<del>₹'+p.mrp+'</del></span>'}
function quantity(p,view='shop'){
 const n=state.cart[p.id]||0;
 const action=d=>"change('"+p.id+"',"+d+",'"+view+"')";
 if(!n)return '<button class="'+(view==='shop'?'add':'primary')+'" onclick="'+action(1)+'" aria-label="Add '+esc(p.name)+' to cart">'+(view==='shop'?'Add +':'Add to cart')+'</button>';
 return '<div class="step"><button onclick="'+action(-1)+'" aria-label="Decrease '+esc(p.name)+'">−</button>'+n+'<button onclick="'+action(1)+'" aria-label="Increase '+esc(p.name)+'" '+(n>=20?'disabled':'')+'>+</button></div>';
}
function change(id,d,view){
 const n=(state.cart[id]||0)+d;
 if(n>20)return;
 if(n<=0)delete state.cart[id];else state.cart[id]=n;
 save();
 if(view==='cart')cart();
 else if(view==='detail')detail(id);
 else if(n===1&&d>0)toast('Added to cart');
}
function render(){
 const q=input.value.trim().toLowerCase();
 $('counter').textContent=Object.values(state.cart).reduce((a,b)=>a+b,0);
 $('where').textContent=state.addresses[0]?.label||'Set address';
 $('hero').hidden=!!q||filter!=='All';
 $('heading').textContent=q?'Search results':filter==='All'?'Everyday essentials':filter;
 $('sorting').textContent=sorter.value?sorter.selectedOptions[0].text:'Sort by';
 const cats=['All','Fresh','Dairy','Pantry','Bakery','Snacks','Apparel'];
 $('filters').innerHTML=cats.map(c=>'<button aria-pressed="'+(c===filter)+'" onclick="category(\''+c+'\')">'+icon(c)+(c==='All'?'All items':c)+'</button>').join('');
 const results=items.filter(p=>(filter==='All'||filter===p.category)&&(p.name+' '+p.category+' '+p.unit).toLowerCase().includes(q));
 if(sorter.value)results.sort((a,b)=>sorter.value==='low'?a.price-b.price:sorter.value==='high'?b.price-a.price:a.price/a.mrp-b.price/b.mrp);
 $('products').innerHTML=results.map(p=>'<article class="card">'+image(p,'photo')+'<span class="tag">'+Math.floor(100*(p.mrp-p.price)/p.mrp)+'% OFF</span><button class="open" onclick="detail(\''+p.id+'\')">'+esc(p.name)+'</button><p class="muted unit">'+esc(p.unit)+'</p><div class="between">'+price(p)+quantity(p)+'</div></article>').join('')||'<div class="empty">'+icon('search')+'<h3>No matching products</h3><button class="secondary" onclick="home()">Show all items</button></div>';
}
input.oninput=()=>{render();window.scrollTo(0,0)};sorter.onchange=render;
function detail(id){
 const p=items.find(x=>x.id===id);
 modal('Product details',image(p,'photo')+'<div><h3>'+esc(p.name)+'</h3><p class="muted">'+esc(p.unit)+' · '+p.category+'</p></div><div class="between">'+price(p)+'<span class="green">Save ₹'+(p.mrp-p.price)+'</span></div><p>'+esc(p.description)+'</p><div class="between">'+quantity(p,'detail')+'<button class="secondary" onclick="cart()">View cart</button></div>');
}
function lines(){return items.filter(p=>state.cart[p.id]).map(p=>({...p,n:state.cart[p.id]}))}
function total(rows){return rows.reduce((n,p)=>n+p.n*p.price,0)}
function info(a){return '<div><h3>'+esc(a.label)+'</h3><p class="muted">'+esc(a.street)+', '+esc(a.city)+' '+esc(a.pin)+'</p></div>'}
function empty(label,ic){return '<div class="empty">'+icon(ic)+'<p>'+label+'</p><button class="primary" onclick="panel.close();home()">Browse groceries</button></div>'}
function cart(review=false){
 const rows=lines(), address=state.addresses[0];
 if(!rows.length)return modal('Your cart',empty('Your cart is empty. Add products to continue.','bag'));
 const savings=rows.reduce((n,p)=>n+(p.mrp-p.price)*p.n,0);
 const list=rows.map(p=>'<div class="row">'+image(p)+'<div><strong>'+esc(p.name)+'</strong><p class="muted">'+esc(p.unit)+' × '+p.n+'</p><b>₹'+(p.n*p.price)+'</b></div>'+(review?'':quantity(p,'cart'))+'</div>').join('');
 const bill='<div class="block"><div class="between">Items at MRP<span>₹'+(total(rows)+savings)+'</span></div><div class="green between">Savings<span>−₹'+savings+'</span></div><div class="between">Delivery<span class="green">Free</span></div><strong class="between sum">Total<span>₹'+total(rows)+'</span></strong></div>';
 const delivery='<div class="block">'+(address?info(address):'<b>Choose a delivery address</b>')+'<button class="secondary" onclick="addresses(true)">'+(address?'Change address':'Add address')+'</button></div>';
 modal(review?'Checkout':'Your cart',(review?delivery:'')+list+bill+(review?'<p><b>Cash on delivery</b><br>Demo only. No payment or delivery will take place.</p>'+(address?'<button class="primary" onclick="place()">Place demo order · ₹'+total(rows)+'</button>':'')+'<button class="link" onclick="cart()">Back to cart</button>':'<button class="primary" onclick="cart(true)">Checkout · ₹'+total(rows)+'</button>'));
}
function useAddress(i,review){state.addresses.unshift(state.addresses.splice(i,1)[0]);save();if(review)cart(true);else panel.close()}
function removeAddress(i,review){
 modal('Delete address?',info(state.addresses[i])+'<button class="danger" id="delete">Delete address</button><button class="secondary" onclick="addresses('+review+')">Cancel</button>');
 $('delete').onclick=()=>{state.addresses.splice(i,1);save();addresses(review)};
}
function addresses(review=false){
 const list=state.addresses.map((a,i)=>'<div class="block">'+info(a)+'<div class="between"><button class="link" onclick="useAddress('+i+','+review+')">'+(!i&&!review?'Selected':'Use address')+'</button><button onclick="edit('+i+','+review+')">Edit</button><button onclick="removeAddress('+i+','+review+')">Delete</button></div></div>').join('');
 modal('Delivery addresses','<p class="muted">Use fictional addresses. Demo data stays in this browser.</p>'+list+'<button class="primary" onclick="edit(-1,'+review+')">Add address</button>'+(!list?'<button class="secondary" onclick="sample('+review+')">Use sample address</button>':'')+(review?'<button class="link" onclick="cart(true)">Back to checkout</button>':''));
}
function sample(review){state.addresses.unshift({label:'Demo home',street:'12 Market Road',city:'Pune',pin:'411001'});save();if(review)cart(true);else panel.close()}
function edit(i,review){
 const a=state.addresses[i]||{label:'Home'};
 const fields=[['label','Label',24],['street','Flat, street and area',160],['city','City',60],['pin','PIN code',6]];
 modal(i<0?'Add address':'Edit address','<form class="content" autocomplete="off"><p class="muted">Use fictional details for this demo.</p>'+fields.map(([name,label,max])=>'<label>'+label+'<input required maxlength="'+max+'" name="'+name+'" value="'+esc(a[name]||'')+'" '+(name==='pin'?'inputmode="numeric" pattern="[1-9][0-9]{5}" title="Enter a six-digit PIN code"':'')+'></label>').join('')+'<button class="primary">Save address</button><button class="link" type="button" onclick="addresses('+review+')">Cancel</button></form>',true);
 panel.querySelector('form').onsubmit=e=>{
  e.preventDefault(); const data=Object.fromEntries(new FormData(e.target));
  for(const k in data){data[k]=data[k].trim();if(!data[k])return e.target.elements[k].focus()}
  if(i>=0)state.addresses.splice(i,1);state.addresses.unshift(data);save();
  if(review)cart(true);else addresses();
 };
}
function place(){
 const rows=lines();if(!rows.length||!state.addresses[0])return cart(true);
 state.orders.unshift({id:Date.now(),rows,address:state.addresses[0]});
 state.cart={};save();orders();
}
function orders(){
 if(!state.orders.length)return modal('My orders',empty('Your orders and product updates will appear here.','box'));
 const stages=['Confirmed','Packed','Out for delivery','Delivered'];
 const html=state.orders.map(o=>'<article class="block"><div class="between"><b>Order #'+String(o.id).slice(-6)+'</b><b>₹'+total(o.rows)+'</b></div><small>'+new Date(o.id).toLocaleString()+' · Cash on delivery</small>'+o.rows.map((p,i)=>'<div class="row">'+image(p)+'<div><b>'+esc(p.name)+' × '+p.n+'</b><p class="muted">'+esc(p.unit)+' · ₹'+p.price*p.n+'</p><div class="green" data-start="'+(o.id+Math.min(15000,i*5000))+'"></div><progress aria-label="Tracking progress" max="4"></progress></div></div>').join('')+info(o.address)+'</article>').join('');
 modal('My orders','<p class="muted">Demo tracking updates every 20 seconds.</p>'+html);
 function update(){panel.querySelectorAll('[data-start]').forEach(e=>{const stage=Math.max(0,Math.min(3,Math.floor((Date.now()-Number(e.dataset.start))/20000)));e.textContent=stages[stage];e.nextElementSibling.value=stage+1})}
 update();timer=setInterval(update,1000);
}
fetch('catalog.json').then(r=>r.json()).then(list=>{items=list;render()}).catch(()=>{$('products').innerHTML='<button class="secondary" onclick="location.reload()">Reload catalog</button>'});

const $=id=>document.getElementById(id);
const paths={
 grid:'<rect x="3" y="3" width="7" height="7" rx="2"/><rect x="14" y="3" width="7" height="7" rx="2"/><rect x="3" y="14" width="7" height="7" rx="2"/><rect x="14" y="14" width="7" height="7" rx="2"/>',
 flower:'<path d="M9 9C2 3 2 15 8 14c-6 6 5 10 5 3 3 7 10 0 4-4 8 1 6-10 0-7 1-8-10-6-8 3Z"/><circle cx="12" cy="12" r="2"/>',
 layers:'<path d="m12 3 10 5-10 5L2 8zM3 12l9 5 9-5M3 16l9 5 9-5"/>',
 gear:'<path d="m9 3 .6-1h4.8l.6 2 2 .9 2-.6 2 3.5-1.5 1.6v3.1l1.5 1.6-2 3.5-2-.6-2 .9-.6 2H9.6l-.6-2-2-.9-2 .6-2-3.5L4.5 13V9.9L3 8.3l2-3.5 2 .6 2-.9z" transform="translate(0 1)"/><circle cx="12" cy="12" r="3.1"/>',
 calendar:'<rect x="3.5" y="5" width="17" height="16" rx="3"/><path d="M7.5 3v4M16.5 3v4M4 10h16m-12 4h2m4 0h2"/>',
 clock:'<circle cx="12" cy="12" r="9"/><path d="M12 6v6l4 2"/>',
 pin:'<path d="M19 10c0 5-7 11-7 11S5 15 5 10a7 7 0 1 1 14 0Z"/><circle cx="12" cy="10" r="2.2"/>',
 down:'<path d="m6 9 6 6 6-6"/>',left:'<path d="m14 6-6 6 6 6"/>',right:'<path d="m9 6 6 6-6 6"/>',close:'<path d="m6 6 12 12M18 6 6 18"/>',
 expand:'<path d="M7 17 17 7M8 7h9v9"/>',
 spark:'<path d="M12 2c1 7 3 9 9 10-6 1-8 3-9 10-1-7-3-9-9-10 6-1 8-3 9-10Z"/>',
 leaf:'<path d="M4 16C1 7 11 5 20 3c1 10-2 18-10 17-2 0-4-2-4-3m-3 5L15 10"/>',
 heart:'<path d="M20.5 5.5c-2.5-2.7-6.4-2.1-8.5.8C9.9 3.4 6 2.8 3.5 5.5-.3 9.7 5 15.4 12 21c7-5.6 12.3-11.3 8.5-15.5Z"/>',
 drop:'<path d="M12 2C9.5 6.2 4.5 11.7 4.5 15.2A7.5 7.5 0 0 0 19.5 15C19.5 11.6 14.5 6 12 2Z"/><path d="M8 15c0 2 1 3 3 3"/>',
 thermo:'<path d="M9 14V5a3 3 0 0 1 6 0v9a5 5 0 1 1-6 0Z"/><path d="M12 8v9"/><circle cx="12" cy="17" r="1"/>',
 wind:'<path d="M3 8h10a3 3 0 1 0-3-3M2 12h16a3 3 0 1 0-3-3M4 16h8a3 3 0 1 1-3 3"/>',
 rain:'<path d="M5 15a4 4 0 0 1 0-8 6 6 0 0 1 11.5-1 4.5 4.5 0 0 1 1.5 8.6H6M8 18l-1 3m6-3-1 3m6-3-1 3"/>',
 globe:'<circle cx="12" cy="12" r="9"/><ellipse cx="12" cy="12" rx="4" ry="9"/><path d="M3 12h18"/>',
 mountain:'<path d="m2 20 8-15 5 9 3-5 5 11H2Zm5-9 3 2 2-3"/>',
 search:'<circle cx="10" cy="10" r="6.5"/><path d="m15 15 5 5"/>'
};
const icon=name=>'<svg class="ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">'+(paths[name]||'')+'</svg>';
document.querySelectorAll('[data-i]').forEach(el=>el.innerHTML=icon(el.dataset.i));
const cities={taipei:'台北市',newtaipei:'新北市',taoyuan:'桃園市',hsinchu:'新竹市',taichung:'台中市',tainan:'台南市',kaohsiung:'高雄市',yilan:'宜蘭市',hualien:'花蓮市',taitung:'台東市'};
const themes={spring:['春季','春櫻花園'],summer:['夏季','盛夏海岸'],autumn:['秋季','秋楓林間'],winter:['冬季','冬日草原']};
const providers={open:['Open-Meteo','開放氣象預報','globe','blue'],met:['MET Norway','挪威氣象局','mountain','green']};
function read(key,def){try{return JSON.parse(localStorage.getItem('mikan-'+key))??def}catch{return def}}
function save(key,value){try{localStorage.setItem('mikan-'+key,JSON.stringify(value))}catch{}}
let prefs={city:'taipei',unit:'C',season:'auto',festival:true,motion:true,source:'open',...read('prefs',{})};
if(!cities[prefs.city])prefs.city='taipei';
let data={sources:{}},offset=0,req=0,modal='',loading=true,catTimer,fetchController;
const tz='Asia/Taipei';
const taiwanDay=d=>new Intl.DateTimeFormat('sv-SE',{timeZone:tz}).format(d);
const nowHour=()=>Number(new Intl.DateTimeFormat('en-GB',{timeZone:tz,hour:'2-digit',hourCycle:'h23'}).format(new Date()));
function lunar(d=new Date()){
 const parts=new Intl.DateTimeFormat('zh-TW-u-ca-chinese',{timeZone:tz,day:'numeric',month:'long'}).formatToParts(d);
 const month=parts.find(x=>x.type==='month').value,day=Number(parts.find(x=>x.type==='day').value);
 const digits='〇一二三四五六七八九';
 const dayText=day<=10?'初'+(day===10?'十':digits[day]):day===20?'二十':day===30?'三十':(day<20?'十':'廿')+digits[day%10];
 return {month,day,text:'農曆'+month+dayText};
}
function festival(d=new Date()){
 const {month,day}=lunar(d),next=lunar(new Date(d.getTime()+86400000));
 if(next.month==='正月'&&next.day===1)return ['除夕','🏮'];
 if(month==='正月'&&day<=5)return ['春節','🏮'];
 return {'正月15':['元宵節','🏮'],'五月5':['端午節','🎋'],'八月15':['中秋節','🌕'],'七月7':['七夕','✨']}[month+day];
}
function season(){if(themes[prefs.season])return prefs.season;const m=Number(taiwanDay(new Date()).slice(5,7));return m>=3&&m<=5?'spring':m>=6&&m<=8?'summer':m>=9&&m<=11?'autumn':'winter'}
function sourceKey(){return data.sources[prefs.source]&&(!data.sources[prefs.source].cached||!Object.values(data.sources).some(x=>!x.cached))?prefs.source:Object.keys(data.sources).find(k=>!data.sources[k].cached)||Object.keys(data.sources)[0]}
function weather(){return data.sources[sourceKey()]}
const num=v=>v==null?'—':Math.round(v);
const temp=v=>v==null?'—':num(prefs.unit==='F'?v*9/5+32:v);
function kind(code){
 if(code==null)return ['cloud','資料不足'];
 if(code===0)return ['sun','晴天'];
 if(code<3)return ['partly',code===1?'晴時多雲':'多雲時晴'];
 if(code===3)return ['cloud','多雲'];
 if(code<50)return ['cloud','有霧'];
 if(code<60)return ['rain','毛毛雨'];
 if(code<70)return ['rain',code>=65?'大雨':'小雨'];
 if(code<80||code===85||code===86)return ['snow','降雪'];
 if(code<90)return ['rain','陣雨'];
 return ['storm','雷陣雨'];
}
function skyIcon(code,night=false){
 let [k,label]=kind(code);if(night&&k==='sun'){k='night';label='夜間晴朗'}
 return '<span class="weather-icon wx-'+k+'" role="img" aria-label="'+label+'">'+(['sun','partly','night'].includes(k)?'<i class="orb"></i>':'')+(['partly','cloud','rain','storm'].includes(k)?'<i class="puff"></i>':'')+(['rain','storm'].includes(k)?'<i class="drizzle"></i>':'')+(k==='snow'?'❄':'')+'</span>'
}
function dateParts(){const now=new Date();
 $('date').textContent=new Intl.DateTimeFormat('zh-TW',{timeZone:tz,month:'long',day:'numeric',weekday:'long'}).format(now);
 $('lunar').textContent=lunar(now).text;
}
function buttonTheme(key,gallery=false){
 const theme=themes[key];return '<button class="theme-btn '+(key===season()?'selected':'')+'" data-season="'+key+'" aria-pressed="'+(key===season())+'"><img alt="" src="/assets/'+key+'.webp"><b>'+theme[gallery?1:0]+'</b></button>';
}
function drawScene(){
 const w=weather(),s=season(),f=prefs.festival&&festival(),night=nowHour()<6||nowHour()>=18,[k,description]=kind(w?.code);
 let sky=night?'night':k==='cloud'?'overcast':({rain:'rain',storm:'rain',snow:'snow'})[k]||(s==='winter'?'meadow':s);
 const scene=$('scene');scene.className='scene '+k+(night?' at-night':'')+(f?' festival':'');scene.querySelector('.scenery').style.backgroundImage='url("/assets/'+sky+'.webp")';
 scene.querySelector('.scenery').style.filter='';
 if(night&&['rain','storm','cloud'].includes(k)){scene.querySelector('.scenery').style.backgroundImage='url(/assets/'+(k==='cloud'?'overcast':'rain')+'.webp)';scene.querySelector('.scenery').style.filter='brightness(.3) saturate(.6)'}
 $('scene-name').textContent=f?f[0]+'佈景':themes[s][1];
 const particle=['rain','storm'].includes(k)?'rain':k==='snow'?'snow':s==='spring'?'petal':s==='autumn'?'leaf':'';
 const count=particle==='rain'?39:particle?9:0;
 $('particles').innerHTML=Array.from({length:count},(_,i)=>'<i class="particle '+particle+'" style="left:'+(i*71%101)+'%;--delay:-'+(i*.627)+'s"></i>').join('')+(f?'<span class="festive-icon">'+f[1]+'</span>':'');
 document.body.classList.toggle('motion-off',!prefs.motion);
 $('theme-row').innerHTML=Object.keys(themes).map(s=>buttonTheme(s)).join('');
 $('festival').setAttribute('aria-checked',prefs.festival);
 $('current-icon').innerHTML=skyIcon(w?.code,night);$('condition').textContent=w?description:(loading?'更新中':'暫無資料');
}
function drawCurrent(){
 let w=weather();
 $('city').textContent=cities[prefs.city];$('temp').textContent=temp(w?.temp);$('unit').textContent='°'+prefs.unit;
 $('high').textContent=temp(w?.days?.[0]?.hi)+'°';$('low').textContent=temp(w?.days?.[0]?.lo)+'°';
 let resolved=Object.values(data.sources),live=resolved.filter(x=>!x.cached).length;
 $('net').innerHTML='<em style="background:'+(live?'#78a87a':'#c2a477')+'"></em>'+(live?'資料已連線':loading?'連線中':resolved.length?'快取資料':'離線');
 if(document.documentElement.classList.contains('widget-view')){
  const stamp=w?.time;
  const time=stamp?(stamp.slice(0,10)===taiwanDay(new Date())?stamp.slice(11,16):stamp.slice(5,16).replace('T',' ')):'';
  $('widget-stamp').textContent=w?[w.cached?'快取':providers[sourceKey()][0],time].filter(Boolean).join(' · '):(loading?'正在更新':'氣象資料離線');
 }
 $('net').title=resolved.length&&w?'預報時間 '+w.time.replace('T',' '):'氣象服務連線狀態';
 const metrics=[['thermo','體感溫度',temp(w?.feels),'°'+prefs.unit,'peach'],['rain','降雨機率',num(w?.rain),'%','blue'],['drop','相對濕度',num(w?.humidity),'%','aqua'],['wind','風速',num(w?.wind),'km/h','green']];
 $('metrics').innerHTML=metrics.map(([ic,n,v,u,c])=>'<div class="metric"><span class="metric-icon '+c+'">'+icon(ic)+'</span><div><small>'+n+'</small><strong>'+v+'<b>'+u+'</b></strong></div></div>').join('');
 drawScene();
}
const size=()=>matchMedia('(max-width:620px)').matches?4:6;
function drawHours(){
 const rows=weather()?.hours||[],n=size();
 offset=Math.max(0,Math.min(offset,rows.length-n));
 const nowKey=taiwanDay(new Date())+'T'+String(nowHour()).padStart(2,'0');
 $('hours').innerHTML=rows.slice(offset,offset+n).map(row=>{
 const current=row.time.slice(0,13)===nowKey,h=+row.time.slice(11,13);
 return '<div class="hour '+(current?'now':'')+'"><time datetime="'+row.time+'">'+(current?'現在':row.time.slice(11,16))+'</time>'+skyIcon(current?weather().code:row.code,h<6||h>=18)+'<strong>'+temp(current?weather().temp:row.temp)+'°</strong><span class="rainprob">'+icon('drop')+num(row.rain)+(row.rain!=null?'%':'')+'</span></div>';
 }).join('')||'<p class="empty">'+(loading?'讀取預報中…':'暫無逐時預報')+'</p>';
 $('prev').disabled=offset===0;$('next').disabled=offset+n>=rows.length;
}
function drawDays(){
 const rows=weather()?.days||[],allLo=Math.min(...rows.map(x=>x.lo)),allHi=Math.max(...rows.map(x=>x.hi)),span=Math.max(1,allHi-allLo);
 $('week-unit').textContent='°'+prefs.unit;
 $('days').innerHTML=rows.map(d=>{
 const date=new Date(d.date+'T12:00:00+08:00'),today=taiwanDay(new Date())===d.date;
 const day=today?'今天':new Intl.DateTimeFormat('zh-TW',{timeZone:tz,weekday:'short'}).format(date);
 return '<div class="day"><span>'+day+'<time>'+d.date.slice(5).replace('-','/')+'</time></span><span class="day-condition">'+skyIcon(d.code)+'<span>'+kind(d.code)[1]+'</span></span><span class="day-range"><b>'+temp(d.lo)+'°</b><span class="track"><i style="left:'+((d.lo-allLo)/span*100)+'%;width:'+((d.hi-d.lo)/span*100)+'%"></i></span><b>'+temp(d.hi)+'°</b></span></div>';
 }).join('')||'<p class="empty">'+(loading?'讀取預報中…':'暫無七日預報')+'</p>';
}
function sourceStatus(key){return data.sources[key]?(data.sources[key].cached?'快取':'已連線'):(loading?'讀取中':'暫無資料')}
function drawSources(){
 $('source-list').innerHTML=Object.entries(providers).map(([key,[name,sub,ic,c]])=>'<div class="source-line"><div class="source-name"><span class="provider '+c+'">'+icon(ic)+'</span><div><b>'+name+'</b><small>'+sub+'</small></div></div><span class="state"><em style="background:'+(sourceStatus(key)==='已連線'?'#75a47a':'#c2a477')+'"></em>'+sourceStatus(key)+'</span></div>').join('');
}
function render(){dateParts();drawCurrent();drawHours();drawDays();drawSources();if(modal&&modal!=='cities')drawModal()}
async function refresh(reset=true){
 const id=++req,city=prefs.city;fetchController?.abort();fetchController=new AbortController();
 const controller=fetchController;
 loading=true;if(reset){offset=0;data=read('cache-'+city,{sources:{}});for(const s of Object.values(data.sources))s.cached=true}
 render();
 if(reset&&city==='taipei'&&!weather()){fetch('/snapshot.json').then(r=>r.json()).then(x=>{if(id===req&&!weather()){data=x;render()}}).catch(()=>{})}
 const timer=setTimeout(()=>controller.abort(),14000);
 try{
  const r=await fetch('/api/weather?city='+encodeURIComponent(city),{signal:controller.signal,cache:'no-store'});
  if(!r.ok)throw Error();const incoming=await r.json();
  if(id!==req)return;
  for(const k of Object.keys(providers))if(!incoming.sources[k]&&data.sources[k])incoming.sources[k]={...data.sources[k],cached:true};
  data=incoming;if(Object.keys(data.sources).length)save('cache-'+city,data);
 }catch{if(id===req)for(const x of Object.values(data.sources))x.cached=true}
 finally{clearTimeout(timer);if(id===req){loading=false;render()}}
}
function setPref(k,v){prefs[k]=v;save('prefs',prefs);if(k==='city'){closeModal();refresh()}else{if(k==='source')offset=0;render()}}
function showModal(key){modal=key;drawModal();if(!$('dialog').open)$('dialog').showModal()}
function closeModal(){if($('dialog').open)$('dialog').close();modal=''}
function chooseCity(query=''){
 const term=query.trim().replaceAll('臺','台').toLowerCase();
 const entries=Object.entries(cities).filter(([key,n])=>n.includes(term)||key.includes(term));
 $('city-list').innerHTML=entries.map(([key,name])=>'<button class="choice" data-city="'+key+'" aria-pressed="'+(prefs.city===key)+'">'+name+'</button>').join('')||'<p class="empty">找不到相符的城市</p>';
}
function selectButton(k,v,label){return '<button data-pref="'+k+'" data-value="'+v+'" aria-pressed="'+(prefs[k]===v)+'">'+label+'</button>'}
function toggle(k,label){return '<button class="toggle" data-toggle="'+k+'" role="switch" aria-label="'+label+'" aria-checked="'+prefs[k]+'"></button>'}
function drawModal(){
 const el=$('modal-body');
 $('modal-title').textContent={cities:'選擇城市',themes:'主題圖鑑',sources:'氣象資料來源',settings:'顯示設定'}[modal];
 if(modal==='cities'){
  el.innerHTML='<label class="search">'+icon('search')+'<input type="search" id="search" placeholder="搜尋城市" aria-label="搜尋城市"></label><div class="citylist" id="city-list"></div>';chooseCity();$('search').oninput=e=>chooseCity(e.target.value);
 }else if(modal==='themes'){
  el.innerHTML='<div class="theme-gallery">'+Object.keys(themes).map(k=>buttonTheme(k,true)).join('')+'</div><div class="setting-row"><span>依月份自動換季</span><button class="toggle" role="switch" aria-label="依月份自動換季" aria-checked="'+(prefs.season==='auto')+'" data-auto></button></div><div class="setting-row"><span>農曆節慶佈景</span>'+toggle('festival','農曆節慶佈景')+'</div><p class="modal-note">春節、元宵、端午、七夕與中秋節期間，場景會出現對應的節慶裝飾。</p>';
 }else if(modal==='settings'){
  el.innerHTML='<div class="setting-row"><span>溫度單位</span><div class="setting-select">'+selectButton('unit','C','°C')+selectButton('unit','F','°F')+'</div></div><div class="setting-row"><span>橘貓與天氣動畫</span>'+toggle('motion','橘貓與天氣動畫')+'</div><div class="setting-row"><span>季節切換</span><div class="setting-select"><button data-open="themes">'+(prefs.season==='auto'?'自動':themes[season()][0])+' ›</button></div></div>';
 }else if(modal==='sources'){
  const rows=[['連線狀態',k=>sourceStatus(k)],['預報氣溫',k=>temp(data.sources[k]?.temp)+'°'+prefs.unit],['天氣',k=>data.sources[k]?kind(data.sources[k].code)[1]:'—'],['相對濕度',k=>num(data.sources[k]?.humidity)+'%'],['資料時間',k=>data.sources[k]?.time?.slice(5,16).replace('T',' ')||'—']];
  el.innerHTML='<table class="source-table"><thead><tr><th>來源</th><th>Open-Meteo</th><th>MET Norway</th></tr></thead><tbody>'+rows.map(([n,fn])=>'<tr><td>'+n+'</td><td>'+fn('open')+'</td><td>'+fn('met')+'</td></tr>').join('')+'</tbody></table><div class="setting-row"><span>優先來源</span><div class="setting-select">'+selectButton('source','open','Open-Meteo')+selectButton('source','met','MET Norway')+'</div></div><p class="modal-note">'+(sourceKey()?'總覽目前使用 '+providers[sourceKey()][0]+'。':'')+'時間以台灣時間顯示。若優先來源離線，將採用另一來源的預報。</p><div class="source-links"><a href="https://open-meteo.com/" target="_blank" rel="noopener">Open-Meteo ↗</a><a href="https://www.met.no/en" target="_blank" rel="noopener">MET Norway ↗</a></div>';
 }
}
document.addEventListener('click',e=>{
 const b=e.target.closest('button');if(!b)return;
 if(b.dataset.open)showModal(b.dataset.open);
 else if(b.dataset.city)setPref('city',b.dataset.city);
 else if(b.dataset.season)setPref('season',b.dataset.season);
 else if(b.dataset.toggle)setPref(b.dataset.toggle,!prefs[b.dataset.toggle]);
 else if(b.dataset.pref)setPref(b.dataset.pref,b.dataset.value);
 else if(b.hasAttribute('data-auto'))setPref('season',prefs.season==='auto'?season():'auto');
});
$('close').onclick=closeModal;$('dialog').onclose=()=>modal='';
$('dialog').onclick=e=>{if(e.target===$('dialog')){const r=$('dialog').getBoundingClientRect();if(e.clientX<r.left||e.clientX>r.right||e.clientY<r.top||e.clientY>r.bottom)closeModal()}};
$('festival').onclick=()=>setPref('festival',!prefs.festival);
$('next').onclick=()=>{offset+=size();drawHours()};$('prev').onclick=()=>{offset-=size();drawHours()};
$('cat').onclick=()=>{const c=$('cat');clearTimeout(catTimer);c.classList.remove('pet');void c.offsetWidth;c.classList.add('pet');c.querySelector('.bubble').innerHTML=icon('heart')+' 呼嚕～';catTimer=setTimeout(()=>{c.classList.remove('pet');c.querySelector('.bubble').innerHTML=icon('heart')+' 喵～'},1500)};
matchMedia('(max-width:620px)').addEventListener('change',drawHours);
refresh();setInterval(()=>refresh(false),600000);

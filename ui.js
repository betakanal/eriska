const {icons,imgs,mark,shapes}=assets,bridge=window.Android,names=['lafix','ratko','heroku'],el=id=>document.getElementById(id),main=document.querySelector('main'),pref=el('options')
let state={online:true,ready:[],status:'Устанавливаем зависимости',detail:'rust 1:1.85.1-1 скачивается…',percent:62,network:'Wi-Fi',minutes:134,history:'Макет рабочего экрана',log:'eriska 0.2.31-alpha · сборка 35\nЮзербот: lafix\nСтадия: Устанавливаем зависимости\nДетали: rust 1:1.85.1-1 скачивается…\n\n--- события ---\nЗапускаем Arch Linux\nНастраиваем ключи Arch Linux\nУстанавливаем Python и Git\n\n--- вывод процесса ---\n:: Synchronizing package databases...\ncore downloading...\nextra downloading...\n:: Starting full system upgrade...\nresolving dependencies...',palette:'#ccbaff,#ffb6c9,#8ee5c9'},scene=1,choice=0,last='',shownCrash='',timer,auto=true,motion=true,logOpen=false
const ic=k=>icons[k]||'',img=i=>'<img alt="" src="'+imgs[i]+'">',tag=(k,t)=>'<span class="tag">'+ic(k)+t+'</span>'
function theme(){
 let colors=auto&&state.palette?state.palette.split(','):['#ccbaff','#ffb6c9','#8ee5c9']
 let root=document.documentElement.style
 colors.forEach((c,i)=>root.setProperty('--'+'abc'[i],c))
 function mix(f,b){return 'rgb('+colors[0].slice(1).match(/../g).map(h=>Math.round(parseInt(h,16)*f+b)).join(',')+')'}
 root.setProperty('--surface',mix(.065,11));root.setProperty('--tint',mix(.235,1))
 const reduce=!motion||state.reduce||matchMedia('(prefers-reduced-motion: reduce)').matches
 document.body.classList.toggle('still',!!reduce)
 window.fluid(!reduce&&main.querySelector('.p0 path'),scene===1?'Clover4Leaf':'Cookie7Sided',scene===1?'Flower':'SoftBurst')
}
function settings(){
 pref.innerHTML='<div slot="headline">Оформление</div><div slot="content"><label class="option">Цвета телефона <md-switch id="auto"></md-switch></label><label class="option">Анимации <md-switch id="motion"></md-switch></label><p>Чёрный фон AMOLED сохраняется при любой теме.</p><p class="ver">eriska '+assets.ver+' · сборка '+assets.code+'</p></div><div slot="actions"><md-text-button onclick="pref.close()">Готово</md-text-button></div>'
 el('auto').selected=auto;el('motion').selected=motion
 pref.onchange=()=>{auto=el('auto').selected;motion=el('motion').selected;if(bridge)bridge.appearance(auto,motion);else state.palette='#a7e6ca,#fac583,#c2c4ff';theme()}
 pref.show()
}
function art(inner,kind='orb'){
 let pattern=scene===1?['Clover4Leaf','SoftBoom','Diamond']:scene===2?['Cookie7Sided','PuffyDiamond','Sunny']:scene===3?['Cookie7Sided','Flower','Heart']:['Cookie7Sided','Heart','Gem']
 return '<div class="'+kind+'">'+pattern.slice(0,scene===1?1:3).map((v,i)=>'<svg aria-hidden="true" class="piece p'+i+'" viewBox="0 0 1 1"><path d="'+shapes[v]+'"/></svg>').join('')+inner+'</div>'
}
function btn(t,k,a,soft=false){
 let type=soft?'md-filled-tonal-button':'md-filled-button'
 return '<'+type+' onclick="'+a+'">'+t+ic(k)+'</'+type+'>'
}
const launchText=()=> (state.ready[choice]?'Запустить ':'Установить ')+names[choice]
function select(i){
 if(i===choice)return
 choice=i
 main.querySelectorAll('.item').forEach((e,j)=>{e.classList.toggle('selected',i===j);e.querySelector('md-radio').checked=i===j;e.setAttribute('aria-pressed',i===j)})
 main.querySelector('.push > md-filled-button').innerHTML=launchText()+ic('arrow_forward')
}
function launch(){
 if(bridge)return bridge.launch(choice)
 state.percent=0;go(2);timer=setInterval(()=>{state.percent+=2;update();if(state.percent>=100)go(3)},95)
}
function permission(yes){if(bridge)bridge.permission(yes);else go(1)}
function stopHost(){if(bridge)bridge.end();else go(1)}
function loginField(){
 const q=(state.prompt||'').toLowerCase()
 if(/api[ _-]?hash/.test(q))return ['API Hash','32 символа из my.telegram.org','password',/^[a-f0-9]{32}$/i]
 if(/api[ _-]?id/.test(q))return ['API ID','Числовой идентификатор из my.telegram.org','text',/^[1-9][0-9]*$/,'numeric']
 if(/password|парол/.test(q))return ['Облачный пароль','Пароль двухэтапной аутентификации Telegram','password',/.+/]
 if(/code|код/.test(q))return ['Код из Telegram','Введи код подтверждения из сообщения Telegram','password',/^[0-9]+$/,'numeric']
 if(/phone|номер/.test(q))return ['Номер телефона','В международном формате, начиная с +','tel',/^\+[0-9]{6,15}$/,'tel']
 if(/bot username|username.*bot/.test(q))return ['Имя инлайн-бота',choice===2?'Можно оставить пустым для автоматического выбора':'Например, my_cool_bot','text',choice===2?/^(?:@?[a-z][a-z0-9_]{1,28}bot)?$/i:/^@?[a-z][a-z0-9_]{1,28}bot$/i]
 return ['Ответ',state.prompt,'password',/.*/]
}
function submitLine(){
 const field=el('value')
 if(!bridge||!field||field.disabled)return
 const [label,,type,rule]=loginField()
 let value=label==='Облачный пароль'?field.value:field.value.trim()
 if(type==='tel')value=value.replace(/[\s()-]/g,'')
 if(!rule.test(value)){field.error=true;field.errorText='Проверь поле «'+label+'»';return}
 field.disabled=true;field.value='';bridge.line(value)
}
function go(n){
 if(logOpen&&n!==scene)closeLog();scene=n;clearInterval(timer)
 const name=names[choice]
 let s='<header><div class="logo">eriska</div><div class="row">'+(n===3?'<span class="chip status"><i class="dot"></i>'+(state.online?'В сети':'Нет сети')+'</span>':'')+'<md-icon-button aria-label="Оформление" onclick="settings()">'+ic('palette')+'</md-icon-button></div></header><section class="enter">',bottom=''
 if(n===1){
  s+='<div class="hero"><div><h1>Выбери<br>юзербота</h1></div>'+art('<div class="core">'+ic('rocket_launch')+'</div>','art')+'</div><div class="pair section"><h2>Юзерботы</h2></div><div class="group">'
  names.forEach((v,i)=>s+='<button class="item pop '+(choice===i?'selected':'')+'" aria-pressed="'+(choice===i)+'" onclick="select('+i+')"><md-ripple></md-ripple>'+img(i)+'<b>'+v+'</b><md-radio tabindex="-1" '+(choice===i?'checked':'')+'></md-radio></button>')
  s+='</div>';bottom=btn(launchText(),'arrow_forward','launch()')+'<div class="foot">сделано @zewilar</div>'
 }else if(n===2){
  s+=art(img(choice))+'<div class="center"><h1>'+(state.ready[choice]?'Запускаем ':'Устанавливаем ')+name+'</h1><p>Можно свернуть приложение</p></div><div class="pair stage"><span id="stage"></span><b id="percent"></b></div><md-linear-progress aria-label="Ход установки"></md-linear-progress><div class="group">'+'<div class="step"></div>'.repeat(4)+'</div><button class="detail" id="detail" aria-label="Показать журнал" onclick="openLog()"></button>'
  bottom=btn('Отменить','close','stopHost()',true)
 }else if(n===3){
  s+='<div class="host center">'+art(img(choice))+'<h1>'+name+'</h1><p id="state"></p></div><div class="row metrics"><div class="metric">'+tag('schedule','Время работы')+'<b id="uptime"></b></div><div class="metric">'+tag('wifi','Соединение')+'<b id="network"></b></div></div><h2 class="section">Управление</h2><div class="group">'
  ;['Терминал','Журнал запуска'].forEach((v,i)=>s+='<button class="action" onclick="action('+i+')"><md-ripple></md-ripple>'+ic(['terminal','folder_open'][i])+v+ic('chevron_right')+'</button>')
  s+='</div><div id="log" hidden class="log"></div>'
  bottom=btn('Остановить '+name,'stop','stopHost()',true)
 }else if(n===4){
  const [label,,type,,mode]=loginField()
  s+='<div class="authPanel"><div class="authTitle">'+img(choice)+'<div><b>'+name+'</b><h2>Вход в Telegram</h2></div></div><p id="prompt"></p>'
  if(state.login)s+=btn('Открыть вход','arrow_forward','bridge.openLogin()')
  else s+='<md-outlined-text-field type="'+type+'" inputmode="'+(mode||'text')+'" id="value" autocomplete="off" label="'+label+'" onkeydown="if(event.key===&quot;Enter&quot;)submitLine()"></md-outlined-text-field>'+btn('Продолжить','arrow_forward','submitLine()')
  s+='</div>'
  bottom=btn('Остановить','stop','stopHost()',true)
 }else{
  s+='<div class="intro center">'+art('<div class="core">'+ic('folder_open')+'</div>')+'<h1>Доступ к файлам</h1><p>Для установки достаточно хранилища приложения. Доступ ко всем файлам можно разрешить отдельно.</p></div>'
  bottom=btn('Открыть настройки','arrow_forward','permission(true)')+'<md-text-button onclick="permission(false)">Продолжить без доступа</md-text-button>'
 }
 main.innerHTML=s+'</section><div class="push">'+bottom+'</div>'
 document.querySelector('nav').innerHTML=['Доступ','Выбор','Установка','Хостинг'].map((v,i)=>'<button class="'+(n===i?'on':'')+'" onclick="go('+i+')">'+v+'</button>').join('')
 update();theme()
}
function esc(t){return String(t).replace(/[&<>"]/g,c=>'&#'+c.charCodeAt(0)+';')}
function errorBox(){
 let push=main.querySelector('.push'),log=document.createElement('div')
 log.className='log alert';log.textContent=state.error
 let box=document.createElement('button');box.className='log crash'
 box.innerHTML='<b>Ошибка. Лог сохранён</b>'+esc(state.logfile||'файл во внутренней памяти приложения')+'<span>Нажми, чтобы открыть лог.</span>'
 if(state.failedBot>=0){
  box.innerHTML='<b>Сервер недоступен</b><span>Выбрать сервер и повторить загрузку</span>'
  box.onclick=mirrorPicker
 }else box.onclick=openCrash
 push.prepend(log);push.prepend(box);push.scrollTop=0
}
function mirrorPicker(){
 const sc=el('crash')
 const servers=['Автоматически','Германия · Aachen','Дания · dotsrc','Китай · USTC','Китай · Tsinghua','Резерв · SJTUG','Резерв · Aliyun']
 const bot=state.failedBot
 if(!(bot>=0&&bot<names.length))return
 closeLog()
 sc.innerHTML='<div class="sheet mirrorSheet" role="dialog" aria-modal="true" aria-label="Сервер загрузки"><div class="sheet-head"><h2>Сервер загрузки</h2><p class="muted">Не удалось скачать пакеты Arch Linux. Выбери сервер для '+names[bot]+'. Уже скачанные файлы сохранятся.</p></div><div class="mirrorList">'+servers.map((v,i)=>'<label><input type="radio" name="mirror" value="'+i+'" '+(i===state.failedMirror?'checked':'')+'>'+v+'</label>').join('')+'</div><md-filled-button id="retryMirror">Повторить загрузку</md-filled-button><div class="sheet-actions"><md-text-button onclick="openCrash()">Журнал</md-text-button><md-text-button onclick="closeCrash()">Закрыть</md-text-button></div></div>'
 sc.hidden=false
 sc.onclick=e=>{if(e.target===sc)closeCrash()}
 el('retryMirror').onclick=()=>{
  const selected=sc.querySelector('input:checked')
  if(!selected||!bridge)return
  choice=bot
  bridge.retryMirror(Number(selected.value))
  closeCrash()
 }
}
function openCrash(){
 let sc=el('crash');if(!sc)return
 closeLog()
 sc.innerHTML='<div class="sheet" role="dialog" aria-modal="true" aria-label="Ошибка"><div class="sheet-head"><h2>Что-то пошло не по плану</h2><p class="muted">eriska '+esc(assets.ver)+' · сборка '+esc(assets.code)+'</p></div><pre class="sheet-log" id="crashlog"></pre><div class="sheet-actions"><md-filled-tonal-button onclick="copyLog()">Скопировать лог</md-filled-tonal-button><md-text-button onclick="closeCrash()">Закрыть</md-text-button></div></div>'
 if(state.failedBot>=0){
  const pick=document.createElement('md-filled-button')
  pick.textContent='Выбрать сервер';pick.onclick=mirrorPicker
  sc.querySelector('.sheet-actions').before(pick)
 }
 sc.onclick=e=>{if(e.target===sc)closeCrash()}
 sc.hidden=false;el('crashlog').textContent=state.crash||state.error||'Журнал пуст'
}
function closeCrash(){let sc=el('crash');if(sc){sc.hidden=true;sc.innerHTML=''}}
function logText(){
 if(scene===3)return (bridge?bridge.botLog():state.history)||'Ожидаем вывод юзербота…'
 return state.log||(state.history?'--- события ---\n'+state.history:'')||'Журнал пока пуст'
}
function plural(n){const a=n%10,b=n%100;return (a===1&&b!==11)?'строка':(a>=2&&a<=4&&(b<12||b>14))?'строки':'строк'}
function fillLog(){
 const pre=el('logtext'),meta=el('logmeta');if(!pre)return
 const text=logText(),fresh=pre.original!==text
 if(fresh){
  pre.original=text
  const stick=pre.dataset.on?pre.scrollHeight-pre.scrollTop-pre.clientHeight<48:scene!==3
  if(scene===3){
   const chunks=text.split(/(^(?:[ \t]*[\u2500-\u259f][^\n]*\n?)+)/gm)
   pre.replaceChildren()
   for(let i=0;i<chunks.length;i++){
    if(i%2===0){pre.append(document.createTextNode(chunks[i]));continue}
    const art=document.createElement("span"),rows=chunks[i].trimEnd().split("\n")
    const indent=Math.min(...rows.map(r=>r.search(/\S/)))
    const lines=rows.map(r=>r.slice(indent))
    art.className="asciiArt";art.textContent=lines.join("\n")
    art.style.fontSize=Math.max(7,Math.min(14,(pre.clientWidth-32)/(.64*Math.max(...lines.map(r=>r.length)))))+"px"
    pre.append(art)
   }
  }else pre.textContent=text
  pre.dataset.on='1'
  const lines=text.split('\n').length
  meta.textContent='eriska '+assets.ver+' · '+names[choice]+' · '+lines+' '+plural(lines)
  if(stick)pre.scrollTop=pre.scrollHeight
 }
}
function openLog(){
 let sc=el('logs');if(!sc||logOpen)return
 logOpen=true;closeCrash();sc.classList.remove('closing')
 sc.innerHTML='<div class="sheet logsheet" role="dialog" aria-modal="true" aria-label="Журнал установки"><div class="grip"></div><div class="sheet-head"><h2>Журнал установки</h2><p class="muted" id="logmeta"></p></div><pre class="sheet-log" id="logtext"></pre><div class="sheet-actions"><md-filled-tonal-button onclick="copyLog()">Скопировать лог</md-filled-tonal-button><md-text-button onclick="closeLog()">Закрыть</md-text-button></div></div>'
 sc.onclick=e=>{if(e.target===sc)closeLog()}
 if(scene===3){
  sc.querySelector('h2').textContent='Журнал запуска'
  sc.querySelector('.sheet').setAttribute('aria-label','Журнал запуска')
 }
 sc.hidden=false;fillLog()
}
function closeLog(){
 let sc=el('logs');if(!sc||sc.hidden||sc.classList.contains('closing'))return
 logOpen=false;sc.classList.add('closing')
 setTimeout(()=>{if(!logOpen&&sc.classList.contains('closing')){sc.hidden=true;sc.innerHTML='';sc.classList.remove('closing')}},260)
}
function copyLog(){
 const text=logOpen?logText():(state.crash||state.error||'')
 if(bridge){bridge.copyLog(text);return}
 if(navigator.clipboard)navigator.clipboard.writeText(text||'Журнал пуст').catch(()=>{})
}
// Hardware/browser back: close an open journal first, otherwise let Android background the app.
window.androidBack=function(){
 if(logOpen){closeLog();return true}
 const c=el('crash');if(c&&!c.hidden){closeCrash();return true}
 return false
}
function action(i){
 if(i===1)return openLog()
 if(bridge)return bridge.terminal()
 el('log').hidden=false;el('log').textContent='Терминал доступен на устройстве с установленным Arch Linux.'
}
function update(){
 if(scene===2){
  const r=main.querySelector('md-linear-progress'),v=state.percent>=100?-1:state.percent,d=el('detail'),dt=state.detail||''
  el('stage').textContent=state.status
  if(d){if(d.textContent!==dt)d.textContent=dt;const on=!!dt;if(d.classList.contains('on')!==on)d.classList.toggle('on',on)}
  if(logOpen)fillLog()
  r.indeterminate=v<0;r.value=Math.max(0,v)/100;el('percent').textContent=v<0?'':v+'%'
  const j=/Запускаем юзербота/.test(state.status)?3:/Скачиваем юзербота/.test(state.status)?2:/Python|базы пакетов|зависимост/.test(state.status)?1:state.ready[choice]?3:0

  main.querySelectorAll('.step').forEach((e,i)=>{
   if(e.dataset.phase===String(j))return
   e.dataset.phase=j;e.className='step '+(i===j?'now':i<j?'done':'wait')
   e.innerHTML=ic(['memory','terminal','download','rocket_launch'][i])+['Arch Linux','Зависимости','Скачивание юзербота','Запуск'][i]+'<span class="end">'+(i<j?ic('check_circle'):i===j?'<i style="display:block" class="dot"></i>':'')+'</span>'
  })
 }else if(scene===3){
  el('state').textContent=state.status==='Юзербот запущен'?'Работает в фоне':state.status==='Процесс запущен'?'Процесс активен':state.status
  el('network').textContent=state.network
  el('uptime').textContent=Math.floor(state.minutes/60)+' ч '+state.minutes%60+' мин'
  if(logOpen)fillLog()
 }else if(scene===4)el('prompt').textContent=state.login?'Откроется локальная страница входа lafix.':loginField()[1]
}
function releaseCard(){
 const push=main.querySelector('.push')
 if(!push)return
 let card=el('release')
 if(!state.updateVersion||![1,3].includes(scene)){if(card)card.remove();return}
 if(!card){
  card=document.createElement('div');card.id='release'
  card.innerHTML='<div class="releaseInfo">'+ic('download')+'<div><b>Вышло обновление</b><small aria-live="polite"></small></div></div><md-filled-button>Обновиться</md-filled-button>'
  card.querySelector('md-filled-button').onclick=()=>bridge.updateApp()
  push.prepend(card)
 }
 card.querySelector('small').textContent=state.updateStatus||'eriska '+state.updateVersion
 card.querySelector('md-filled-button').disabled=!!state.updating
}
function refresh(){
 let prev=state;state=JSON.parse(bridge.state())
 auto=state.auto!==false;motion=state.motion!==false
 if(state.running)choice=state.which
 if(state.crash&&state.crash!==shownCrash&&!state.running){shownCrash=state.crash;state.failedBot>=0?mirrorPicker():openCrash()}
 if(!state.crash&&!state.error)shownCrash=''
 let n=state.running?(state.login||state.prompt?4:state.started?3:2):state.first?0:1
 let k=[n,state.login,state.prompt,state.online,state.error,state.ready].join('/')
 if(last!==k){last=k;go(n);if(state.error&&!state.running)errorBox()}
 else{update();if(prev.palette!==state.palette||prev.reduce!==state.reduce)theme()}
 releaseCard()
}
async function reveal(){
 if(document.body.classList.contains('still')||!main.animate)return
 document.body.classList.add('opening')
 let word
 try{
  await Promise.race([document.fonts.ready,new Promise(ok=>setTimeout(ok,350))])
  const header=main.querySelector('.logo'),box=main.getBoundingClientRect(),dest=header.getBoundingClientRect()
  word=header.cloneNode(true);word.classList.add('introWord');word.setAttribute('aria-hidden','true')
  word.style.left=(dest.left-box.left)+'px';word.style.top=(dest.top-box.top)+'px'
  word.innerHTML='<span class="typed">eriska</span>'+mark
  main.append(word)
  const logo=word.querySelector('svg'),r=logo.getBoundingClientRect(),width=dest.width
  const cx=box.width/2-(dest.left-box.left),cy=Math.min(box.height,innerHeight)*.46-(dest.top-box.top)
  const scale=Math.min(2.7,box.width*.63/width)
  const pos=(zoom,x,y)=>'translate3d('+(cx-x*zoom)+'px,'+(cy-y*zoom)+'px,0) scale('+zoom+')'
  const single=z=>pos(z,r.left-dest.left+r.width*.5,r.top-dest.top+r.height*.5)
  const full=pos(scale,width/2,dest.height/2)
  const ease='cubic-bezier(.22,.8,.18,1)'
  const anim=word.animate([
   {transform:single(3.1),opacity:0,offset:0,easing:ease},
   {transform:single(4.6),opacity:1,offset:.20,easing:ease},
   {transform:single(4.6),opacity:1,offset:.28,easing:'cubic-bezier(.65,0,.16,1)'},
   {transform:full,opacity:1,offset:.61},
   {transform:full,opacity:1,offset:.73,easing:'cubic-bezier(.64,0,.14,1)'},
   {transform:'translate3d(0,0,0) scale(1)',opacity:1}
  ],{duration:1850,fill:'both'})
  const path=logo.querySelector('path')
  const original=path.getAttribute('d')
  const upright='M 15,50 C 36,50 59,50 74,50 C 74,29 60,18 43,18 C 24,18 13,32 13,51 C 13,83 52,96 71,67'
  path.animate([{d:'path("'+original+'")'},{d:'path("'+upright+'")'}],
   {delay:455,duration:330,easing:'cubic-bezier(.4,0,.2,1)',fill:'both'})
  logo.animate([{transform:'rotate(-14deg)',opacity:1},{transform:'rotate(0deg)',opacity:1,offset:.79},{transform:'scale(.96)',opacity:0}],
   {duration:855,easing:'linear',fill:'both'})
  word.querySelector('.typed').animate([
   {opacity:0,clipPath:'inset(0 81% 0 0)'},
   {opacity:1,clipPath:'inset(0 81% 0 0)',offset:.3,easing:ease},
   {opacity:1,clipPath:'inset(0 -3% 0 0)'}
  ],{delay:675,duration:555,fill:'both'})
  await anim.finished
 }finally{
  if(word)word.remove()
  document.body.classList.remove('opening')
  const parts=main.querySelectorAll('header .row,.hero,.section,.item,.push,.intro,.host,.box,.orb,.stage,.step,md-linear-progress')
  parts.forEach((p,i)=>p.animate([{opacity:0,transform:'translateY(14px)'},{opacity:1,transform:'none'}],
   {delay:Math.min(230,i*40),duration:420,fill:'backwards',easing:'cubic-bezier(.18,.78,.22,1)'}))
 }
}
if(bridge){document.body.className='native';refresh()}else go(1)
reveal().finally(()=>{if(bridge)setInterval(refresh,500)})

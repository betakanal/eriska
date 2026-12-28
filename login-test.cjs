const fs=require("fs"),{chromium}=require('playwright-core')
;(async()=>{let b=await chromium.launch({channel:'chrome',args:['--disable-background-timer-throttling','--disable-renderer-backgrounding','--disable-backgrounding-occluded-windows']})
try{
for(let w of [320,390,440]){
let p=await b.newPage({viewport:{width:w,height:810}})
p.setDefaultTimeout(3000)
let errs=[];p.on("pageerror",e=>errs.push(e.message))
await p.evaluate(()=>{let a={ready:[false,false,false],first:true,running:false,online:true,status:"Устанавливаем зависимости",network:"Wi-Fi",minutes:1,detail:"",percent:-1};window.a=a;window.Android={line:v=>window.sent=v,state:()=>JSON.stringify(a),permission:()=>a.first=false,launch:i=>Object.assign(a,{which:i,running:true}),end:()=>a.running=false}})
await p.setContent(fs.readFileSync('app/assets/index.html','utf8'))
await p.getByText('Продолжить без доступа').click()
await p.locator('.item').nth(1).click()
await p.getByText('Установить ratko').click()
await p.locator('.step').first().waitFor()

for(const [q,label,v] of [['Enter API ID:','API ID','123456'],['Enter API hash:','API Hash','a'.repeat(32)],['Enter phone:','Номер телефона','+1234567890'],['Please enter the code you received:','Код из Telegram','12345'],['Please enter your password:','Облачный пароль','test'],['You must enter a custom inline bot username (e.g. my_cool_bot):','Имя инлайн-бота','test_bot']]){
 await p.evaluate(q=>{a.started=true;a.prompt=q;window.sent=null},q)
 await p.waitForFunction(l=>document.querySelector('#value')?.label===l,label)
 if(!await p.evaluate(v=>{document.querySelector('#value').value=v;submitLine();return window.sent===v&&!document.querySelector('#value').value},v))throw Error(label)
}
await p.evaluate(()=>{a.which=2;a.prompt='You can enter a custom bot username or leave it empty and Heroku will generate a random one: ';window.sent=null})
await p.waitForFunction(()=>document.querySelector('#prompt')?.textContent.includes('оставить пустым'))
if(!await p.evaluate(()=>{submitLine();return window.sent===''}))throw Error('optional')
await p.evaluate(()=>a.prompt="")
await p.locator('#network').waitFor()
console.log(w,errs,await p.evaluate(()=>[document.documentElement.scrollWidth,document.querySelector('h1').innerText]))
await p.close()
}
} finally {await b.close()}})()

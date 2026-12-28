const fs=require("fs"),{chromium}=require('playwright-core')
;(async()=>{let b=await chromium.launch({channel:'chrome',args:['--disable-background-timer-throttling','--disable-renderer-backgrounding','--disable-backgrounding-occluded-windows']})
try{
for(let w of [320,390,440]){
let p=await b.newPage({viewport:{width:w,height:810}})
p.setDefaultTimeout(3000)
let errs=[];p.on("pageerror",e=>errs.push(e.message))
await p.evaluate(()=>{let a={ready:[false,false,false],first:true,running:false,online:true,status:"Устанавливаем зависимости",network:"Wi-Fi",minutes:1,detail:"",percent:-1};window.a=a;window.Android={state:()=>JSON.stringify(a),permission:()=>a.first=false,launch:i=>Object.assign(a,{which:i,running:true}),end:()=>a.running=false}})
await p.setContent(fs.readFileSync('app/assets/index.html','utf8'))
await p.getByText('Продолжить без доступа').click()
await p.locator('.item').nth(1).click()
await p.getByText('Установить ratko').click()
await p.locator('.step').first().waitFor()

for(const n of [64,100,-1]){
 await p.evaluate(n=>{a.percent=n;a.status=n===64?"Скачиваем пакеты Python и Git":"Проверяем пакеты Python и Git"},n)
 await p.waitForFunction(n=>document.querySelector("#percent")?.textContent===(n===64?"64%":"")&&document.querySelector("md-linear-progress").indeterminate===(n!==64),n)
}
await p.evaluate(()=>{a.started=true;a.prompt="Enter API ID:"})
await p.locator('#value').waitFor()
await p.evaluate(()=>a.prompt="")
await p.locator('#network').waitFor()
console.log(w,errs,await p.evaluate(()=>[document.documentElement.scrollWidth,document.querySelector('h1').innerText]))
await p.close()
}
} finally {await b.close()}})()

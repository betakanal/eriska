import {Terminal} from '@xterm/xterm'
import {FitAddon} from '@xterm/addon-fit'
const el=id=>document.getElementById(id)
const term=new Terminal({fontFamily:'monospace',fontSize:13,scrollback:3000,cursorBlink:true,theme:{background:'#101014',foreground:'#eeeaf5',cursor:'#cebcff',selectionBackground:'#574575'}})
const fit=new FitAddon()
term.loadAddon(fit)
term.open(el('screen'))
function resize(){fit.fit();Shell.resize(term.cols,term.rows)}
new ResizeObserver(resize).observe(el('screen'))
term.onData(data=>Shell.input(data))
window.output=s=>term.write(Uint8Array.from(atob(s),c=>c.charCodeAt(0)))
window.done=()=>{el('state').textContent='Завершено';term.writeln('\r\n[Оболочка закрыта]')}
function key(label,fn,target='keys'){
 const b=document.createElement('button');b.textContent=label;b.onpointerdown=e=>e.preventDefault()
 b.onclick=()=>{el('tools').hidden=true;if(target==='keys')term.focus();fn()};el(target).append(b)
}
for(const [title,value] of Object.entries({'Esc':'\x1b','Tab':'\t','Ctrl C':'\x03','Ctrl D':'\x04','Ctrl L':'\x0c','↑':'\x1b[A','↓':'\x1b[B','←':'\x1b[D','→':'\x1b[C','Home':'\x1b[H','End':'\x1b[F'}))key(title,()=>Shell.input(value))
key('↵',()=>Shell.input('\r'))
el('more').onclick=()=>{el('tools').hidden=!el('tools').hidden}
key('Мельче −',()=>{term.options.fontSize=Math.max(9,term.options.fontSize-1);resize()},'tools')
key('Крупнее +',()=>{term.options.fontSize=Math.min(24,term.options.fontSize+1);resize()},'tools')
key('Очистить',()=>term.clear(),'tools')
key('Новая оболочка',()=>Shell.reset(),'tools')
el('exit').onclick=()=>Shell.close()
el('screen').addEventListener('click',()=>{el('tools').hidden=true;el('keys').hidden=false;term.focus();Shell.keyboard()})
window.hideKeys=()=>{el('keys').hidden=true}
el('state').textContent='Arch Linux · Bash'
document.documentElement.style.setProperty('--accent',Shell.color())
Shell.start()
resize()

if(Shell.motion() && !matchMedia('(prefers-reduced-motion: reduce)').matches){
 const enter=(node,from,duration,delay=0)=>node.animate(
  [{opacity:0,transform:from},{opacity:1,transform:'none'}],
  {duration,delay,easing:'cubic-bezier(.2,0,0,1)',fill:'backwards'}
 )
 enter(document.querySelector('header i'),'scale(.72) rotate(-12deg)',340)
 enter(document.querySelector('header div'),'translateX(-12px)',310,35)
 enter(el('more'),'translateY(-8px)',250,65)
 enter(el('exit'),'translateY(-8px)',250,90)
 enter(el('screen'),'translateY(22px)',380,55)
}

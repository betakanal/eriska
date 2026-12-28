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
function key(label,fn){
 const b=document.createElement('button');b.textContent=label;b.onpointerdown=e=>e.preventDefault()
 b.onclick=()=>{fn();term.focus()};el('keys').append(b)
}
for(const [title,value] of Object.entries({'Esc':'\x1b','Tab':'\t','Ctrl C':'\x03','Ctrl D':'\x04','Ctrl L':'\x0c','↑':'\x1b[A','↓':'\x1b[B','←':'\x1b[D','→':'\x1b[C','Home':'\x1b[H','End':'\x1b[F'}))key(title,()=>Shell.input(value))
key('−',()=>{term.options.fontSize=Math.max(9,term.options.fontSize-1);resize()})
key('+',()=>{term.options.fontSize=Math.min(24,term.options.fontSize+1);resize()})
key('Очистить',()=>term.clear())
key('Новая оболочка',()=>Shell.reset())
el('exit').onclick=()=>Shell.close()
el('screen').addEventListener('click',()=>{term.focus();Shell.keyboard()})
el('state').textContent=Shell.name()+' · Bash'
document.documentElement.style.setProperty('--accent',Shell.color())
Shell.start()
resize()

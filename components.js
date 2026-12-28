import '@material/web/button/filled-button.js';
import '@material/web/button/filled-tonal-button.js';
import '@material/web/button/text-button.js';
import '@material/web/progress/linear-progress.js';
import '@material/web/radio/radio.js';
import '@material/web/iconbutton/icon-button.js';
import '@material/web/switch/switch.js';
import '@material/web/ripple/ripple.js';
import '@material/web/dialog/dialog.js';
import '@material/web/textfield/outlined-text-field.js';
import {MaterialShapes as ms,Morph,morphToPath} from 'material-shapes-ts';
let raf,previous=0;
const cache=new Map()
window.fluid=(node,from,to)=>{
 cancelAnimationFrame(raf)
 if(!node)return
 const key=from+to
 if(!cache.has(key))cache.set(key,new Morph(ms[from],ms[to]))
 const m=cache.get(key)
 function tick(t){
  if(!node.isConnected)return
  if(t-previous>=46&&!document.hidden){
    const f=(1-Math.cos(t*Math.PI/2800))/2
    node.setAttribute('d',morphToPath(m,f).toSvgPathData());previous=t
  }
  raf=requestAnimationFrame(tick)
 }
 raf=requestAnimationFrame(tick)
}

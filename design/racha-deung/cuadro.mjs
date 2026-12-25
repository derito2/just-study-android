/* node cuadro.mjs <escena> <dias> <t en segundos> <claro|oscuro> > cuadro.svg
   escenas: marco tirolina pendulo come berrinche estornudo trompo.  t = 9: dibujo quieto */
import{cuadro,IDS}from'./racha.mjs';
const[e='pendulo',d='50',t='9',m='oscuro']=process.argv.slice(2);
if(!IDS.includes(e)){console.error('Escenas: '+IDS.join(' '));process.exit(1)}
process.stdout.write(cuadro(e,+d,+t,m!=='claro'));

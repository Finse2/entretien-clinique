const fs=require('fs'),vm=require('vm'),assert=require('assert');
const meta=JSON.parse(fs.readFileSync('ipad-dom.json','utf8'));
const source=fs.readFileSync('../iPad/EntretienClinique-iPad.html','utf8').match(/<script>([\s\S]*?)<\/script>/)[1];
class E {
 constructor(info={}){Object.assign(this,{value:'',checked:false,disabled:false,textContent:'',selectionStart:0,selectionEnd:0,events:{},visible:false},info);this.initialValue=this.value;this.classList={toggle:(name,val)=>{this.visible=val}};}
 addEventListener(name,fn){this.events[name]=fn;}
 focus(){this.focused=true;}
 select(){this.setSelectionRange(0,this.value.length)}
 setSelectionRange(a,b){this.selectionStart=a;this.selectionEnd=b}
 scrollIntoView(){}
}
const els=Object.fromEntries(meta.ids.map(id=>[id,new E({id})]));
const fields=meta.fields.map(f=>{let e=new E(f);if(f.id)els[f.id]=e;return e;});
const form=els.fiche;
form.elements=fields;
form.querySelectorAll=(query)=>fields.filter(e=>e.checked&&e.name===query.match(/name="([^"]+)"/)[1]);
form.reset=()=>fields.forEach(e=>{e.checked=false;e.value=e.initialValue});
let clipboard="",confirm=true;
const mock={document:{getElementById:id=>els[id],execCommand:()=>false},
 navigator:{clipboard:{writeText:s=>{clipboard=s;return Promise.resolve()}}},
 window:{confirm:()=>confirm},Array,Boolean};
vm.createContext(mock);vm.runInContext(source,mock);
const click=id=>els[id].events.click();
(async()=>{
 click('generer');assert.equal(els.resultat.value,'');assert(els.copier.disabled);
 Object.entries({nom:"Patient fictif",demande:"Motif de test",complement:"Précision.",remarque:"Remarque.",travail:"Commentaire.",transmission:"Transmission.",type:"HDJ M1",humeur:"Non (aucune symptomatologie dépressive observée)",anxiete:"Non",idees:"Non",tache:"Oui",rdv:"Non"}).forEach(([id,value])=>els[id].value=value);
 fields.filter(e=>e.name==='associations')[1].checked=true;
 fields.filter(e=>e.name==='axes')[0].checked=true;fields.filter(e=>e.name==='axes')[1].checked=true;
 click('generer');
 const expected="Nom / Prénom : Patient fictif. Type de suivi : HDJ M1. Demande exprimée : Motif de test. Humeur : Non (aucune symptomatologie dépressive observée). Anxiété : Non. Idées suicidaires : Non. Éléments associés : Des facteurs de protection. Précisions concernant les idées suicidaires : Précision. Remarque clinique complémentaire : Remarque. Axes ACT abordés : Le désespoir créatif ; Les valeurs. Travail thérapeutique : Commentaire. Tâche à domicile : Oui. Programmation d'un nouveau RDV : Non. Commentaire de fin / transmission : Transmission.";
 assert.equal(els.resultat.value,expected);
 click('selectionner');assert.equal(els.resultat.selectionEnd,expected.length);
 click('copier');await Promise.resolve();assert.equal(clipboard,expected);assert(els.statut.textContent.includes("copié"));
 mock.navigator.clipboard=null;click('copier');assert(els.statut.textContent.includes("indisponible"));assert.equal(els.resultat.selectionEnd,expected.length);
 els.projet.checked=true;els.sansprojet.checked=true;form.events.change();assert(els.copier.disabled);assert.equal(els.resultat.value,'');
 click('generer');assert(els.erreur.visible);assert.equal(els.resultat.value,'');
 confirm=false;click('reinitialiser');assert.equal(els.nom.value,"Patient fictif");
 confirm=true;click('reinitialiser');assert.equal(els.nom.value,"");assert(!fields.some(e=>e.checked));assert(!els.erreur.visible);
 els.rdv.value="Oui";click('generer');assert.equal(els.resultat.value,"Programmation d'un nouveau RDV : Oui.");
 console.log("HTML JS mock-DOM tests: exact paragraph, multi-choices, copy success/fallback, selection, stale input, contradiction, confirmed/cancelled reset passed.");
})().catch(err=>{console.error(err);process.exit(1)});

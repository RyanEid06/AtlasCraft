import assert from 'node:assert/strict'
import {readFileSync,writeFileSync,existsSync,mkdirSync} from 'node:fs'
import {spawnSync} from 'node:child_process'
import {fileURLToPath,pathToFileURL} from 'node:url'
import {join,resolve} from 'node:path'

const root=fileURLToPath(new URL('../../', import.meta.url))
const [mapPath=join(root,'native/app/src/main/assets/reference-map.json'),
  fixturePath=join(root,'native/app/src/androidTest/assets/reference-hit-fixtures.json')]=process.argv.slice(2)
const here=join(root,'native/build/reference-map-fixtures')
mkdirSync(here,{recursive:true})
const map=JSON.parse(readFileSync(mapPath,'utf8'))
function inspect(scenes,markerOverrides) {
  const all=[]
  const NS='http://www.w3.org/2000/svg'
  for(let s=0;s<scenes.length;s++){
    const svg=document.createElementNS(NS,'svg')
    svg.setAttribute('viewBox','-40 -10 1080 570')
    svg.setAttribute('width','1080')
    svg.setAttribute('height','570')
    document.body.append(svg)
    const rows=scenes[s].countries.map(([id,d,x,y,area])=>{
      const path=document.createElementNS(NS,'path')
      path.setAttribute('d',d)
      svg.append(path)
      return {id,path,d,x,y,area,box:path.getBBox()}
    })
    const marker=rows.filter(r=>(r.area<15 || markerOverrides[s ? 'Pacific' : 'World'].includes(r.id)))
    const contains=(box,x,y)=>x>=box.x&&x<=box.x+box.width&&y>=box.y&&y<=box.y+box.height
    const hit=(x,y)=>{
      const radius=.04
      const near=marker.map(r=>[r,Math.hypot(r.x-x,r.y-y)]).filter(([,d])=>d<=radius).sort((a,b)=>a[1]-b[1])[0]
      if(near)return near[0].id
      const p=new DOMPoint(x,y)
      return rows.findLast(r=>contains(r.box,x,y)&&r.path.isPointInFill(p))?.id
    }
    const result=[]
    for(let i=0;i<rows.length;i++){
      const r=rows[i]
      let sample=[r.x,r.y],basis='source anchor'
      if(hit(...sample)!==r.id && !(r.area<15 || markerOverrides[s ? 'Pacific' : 'World'].includes(r.id))){
        sample=null
        const parts=r.d.split('M').slice(1).map(part=>{
          const pairs=[...part.matchAll(/(-?[\d.]+),(-?[\d.]+)/g)].map(m=>[Number(m[1]),Number(m[2])])
          const xs=pairs.map(p=>p[0]), ys=pairs.map(p=>p[1])
          const x=Math.min(...xs),y=Math.min(...ys)
          return {x,y,width:Math.max(...xs)-x,height:Math.max(...ys)-y}
        }).sort((a,b)=>b.width*b.height-a.width*a.height)
        for(const b of parts) {
          for(let y=1;y<=18&&!sample;y++)for(let x=1;x<=18&&!sample;x++){
            const p=[b.x+b.width*x/19,b.y+b.height*y/19]
            if(hit(...p)===r.id)sample=p
          }
          if(sample)break
        }
        basis='independent browser SVG interior'
      }
      result.push({
        code:r.id,kind:(r.area<15 || markerOverrides[s ? 'Pacific' : 'World'].includes(r.id))?'marker':'shape',sample,basis,
        hit:sample?hit(...sample)??null:null,
        anchorInsideRoundedShape:r.path.isPointInFill(new DOMPoint(r.x,r.y))
      })
    }
    all.push(result)
  }
  return all
}

const html='<!doctype html><meta charset=utf-8><body><pre id="result"></pre><script>try{const s='+JSON.stringify(map.projections)+
  ';document.getElementById("result").textContent=JSON.stringify(('+inspect.toString()+')(s,'+JSON.stringify(map.markerOverrides)+'));'+
  '}catch(e){document.getElementById("result").textContent=JSON.stringify({error:String(e)});}</script>'
const file=join(here,'browser-fixture-runner.html')
writeFileSync(file,html)
const profile=join(here,'chrome-prototype-profile')
mkdirSync(profile,{recursive:true})
const chrome=process.env.CHROMIUM_EXECUTABLE || 'C:/Program Files/Google/Chrome/Application/chrome.exe'
assert(existsSync(chrome),'Set CHROMIUM_EXECUTABLE to existing Chrome installation')
const args=['--headless=new','--disable-extensions','--disable-background-networking','--disable-sync',
  '--no-first-run','--no-default-browser-check','--disable-component-update','--host-resolver-rules=MAP * ~NOTFOUND',
  '--disable-gpu','--no-proxy-server','--dump-dom',`--user-data-dir=${profile}`,pathToFileURL(file).href]
const run=spawnSync(chrome,args,{encoding:'utf8',timeout:60000,maxBuffer:32*1024*1024,windowsHide:true})
if(run.error)throw run.error
if(run.status!==0)throw new Error('Headless Chrome failed: '+run.stderr.slice(-2000))
const match=run.stdout.match(/<pre id="result">(.*?)<\/pre>/s)
assert(match,'No browser fixture result')
const evidence=JSON.parse(match[1].replaceAll('&amp;','&').replaceAll('&lt;','<').replaceAll('&gt;','>'))
assert(!evidence.error,evidence.error)
const failures=evidence.flat().filter(x=>x.hit!==x.code)
const missAnchors=evidence.flatMap((s,n)=>s.filter(x=>!x.anchorInsideRoundedShape).map(x=>({scene:n?'Pacific':'World',code:x.code})))
const report={
  verified:evidence.map(s=>s.filter(x=>x.hit===x.code).length),
  sampledByInterior:evidence.map(s=>s.filter(x=>x.basis==='independent browser SVG interior').length),
  failures, missAnchors,
  method:'Existing headless Chrome SVG isPointInFill. Uses marker anchor for dot questions, fallback independent browser scans per polygon for non-marker. Marker selection uses baseline fixture radius 0.04 map units, not device touch radius.',
}
writeFileSync(join(here,'browser-hit-report.json'),JSON.stringify(report,null,2)+'\n')
console.log(JSON.stringify(report,null,2))
assert.equal(failures.length,0)
assert.deepEqual(report.verified,[197,14])
assert.equal(missAnchors.length,0,'Projected marker anchors must remain in their rounded polygons')
writeFileSync(resolve(fixturePath),JSON.stringify(evidence.map(s=>s.map(r=>[r.code,...r.sample])))+'\n')

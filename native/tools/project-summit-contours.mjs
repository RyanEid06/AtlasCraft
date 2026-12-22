import assert from 'node:assert/strict'
import {readFileSync,writeFileSync} from 'node:fs'
import { atlasProjections, projectOpenLines } from './atlas-vector-projection.mjs'
const [input,out] = process.argv.slice(2)
const rows = JSON.parse(readFileSync(input,'utf8'))
assert(rows.length > 0)
assert.equal(new Set(rows.map(x=>x.id)).size,rows.length)
const result=rows.map(row=>{
 const [west,south,east,north]=row.bounds
 for (const b of row.bands) {
   assert.deepEqual(b.line[0],b.line.at(-1))
   assert(b.line.every(([x,y])=>x>=west && x<=east && y>=south && y<=north))
 }
 return {
    id:row.id,elevationsM:row.bands.map(b=>b.elevationM),
    ...(row.credit ? {credit:row.credit} : {}),
    maps:atlasProjections().map(projection=>{
        const { bounds, path } = projectOpenLines(row.bands.map(b=>b.line), projection)
        const [, , width, height] = bounds
        assert(width>0 && height>0 && width<.3 && height<.3)
        // Draw equal-elevation lines, not a filled footprint or administrative area.
        assert.equal(path.match(/M/g).length,row.bands.length)
        return { bounds, path, summit: projection(row.summit) }
    }),
 }
})
writeFileSync(out,JSON.stringify(result)+'\n')
console.log('Verified '+rows.length+' contour sets in both atlas projections.')

// Validate the public files before Render publishes web/. No runtime or secrets required.
import {readFileSync, statSync} from 'node:fs';
import {strict as assert} from 'node:assert';
import {createHash} from 'node:crypto';
const html = readFileSync('web/index.html','utf8');
const products = JSON.parse(readFileSync('web/catalog.json','utf8'));
assert.deepEqual(products, JSON.parse(readFileSync('app/src/main/assets/catalog.json','utf8')));
assert.equal(new Set(products.map(p=>p.id)).size, products.length);
const files = [...html.matchAll(/(?:src|href)="([^"]*)"/g)].map(match=>match[1])
    .filter(path=>!path.startsWith('https://'));
for (const product of products) files.push('assets/'+product.id+'.png');
for (const path of files) assert(statSync('web/'+path).isFile(), 'Missing '+path);
const apk = readFileSync('web/Zest-Demo-debug.apk');
assert.equal(createHash('sha256').update(apk).digest('hex'),
    '65dd27b3f37bd3f9d158b0d409868d16e465bb550b43028f4c0df6cdb5a341cd');
console.log('Verified '+products.length+' products, storefront files and Android demo download.');

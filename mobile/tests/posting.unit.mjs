import { mock, test } from 'node:test';
import assert from 'node:assert/strict';
// Model serializable commits, not the Firebase transport or its transaction conflict algorithm.
const rows = new Map(); let queue = Promise.resolve(); let reads = 0, writes = 0;
mock.module('firebase/firestore', { namedExports: {
  collection: () => {}, doc: (_db,...p) => p.join('/'), serverTimestamp: () => 123,
  runTransaction: (_db, fn) => {
    const run = queue.then(async () => { const staged = new Map(); await fn({
      get: async path => { reads++; return {data: () => rows.get(path)}; },
      set: (path, d) => staged.set(path,d), update: (path,d) => staged.set(path,{...rows.get(path),...d}),
    }); for (const [key,value] of staged) { writes++; rows.set(key,value); } });
    queue = run.catch(() => {}); return run;
  },
}});
const {postLedger, invoiceNumberForPosting} = await import('../src/data/posting.ts');
test('invoice display number is stable and at most 16 characters', () => {
  const id = 'AbCdEfGhIjKlMnOpQrSt';
  assert.equal(invoiceNumberForPosting(id), 'AbCdEfGhIjKlMnOp');
});

test('two distinct sales, one retry, rejected overdraw: no lost stock or double debit', async () => {
  const path = 'users/a/products/p'; rows.set(path,{stockQty:3});
  const post = (id, n=-1) => postLedger({},'a',id,{amountInr:3},[{productId:'p',delta:n}]);
  await Promise.all([post('x'),post('y')]); assert.equal(rows.get(path).stockQty,1);
  assert.deepEqual([reads,writes],[4,4]); await post('x'); assert.deepEqual([reads,writes],[5,4]);
  await assert.rejects(post('x',2),/different details/); await assert.rejects(post('z',-2),/stock/);
  assert.equal(rows.has('users/a/ledger/z'),false); assert.equal(writes,4);
});

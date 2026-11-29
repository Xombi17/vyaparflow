// Node 24+. Run only via firebase emulators:exec --config firebase.emulator.json --project demo-vyapar ...
import { test, after } from 'node:test';
import assert from 'node:assert/strict';
import { initializeApp, deleteApp } from 'firebase/app';
import { getFirestore, connectFirestoreEmulator, doc, collection, getDocsFromServer, getDocFromServer, getDocFromCache, setDoc, updateDoc, serverTimestamp, disableNetwork, enableNetwork, onSnapshot, terminate, setLogLevel } from 'firebase/firestore';
import { postLedger } from '../src/data/posting.ts';
assert.equal(process.env.FIRESTORE_EMULATOR_HOST, '127.0.0.1:8187');
assert.equal(process.env.GCLOUD_PROJECT, 'demo-vyapar');
setLogLevel('silent');
const apps = [];
function client(uid) {
  const app = initializeApp({ projectId: 'demo-vyapar', apiKey: 'fake-key', appId: 'fake-app' }, `test${apps.length}`);
  const db = getFirestore(app);
  connectFirestoreEmulator(db, '127.0.0.1', 8187, uid ? { mockUserToken: { sub: uid } } : undefined);
  apps.push([app, db]); return db;
}
after(async () => { for (const [app, db] of apps) { await terminate(db); await deleteApp(app); } });
const uid = 'alice', a = client(uid), second = client(uid), b = client('bob'), anon = client();
const ref = (db, kind, id) => doc(db, 'users', uid, kind, id);
const product = {userId:uid,skuCode:'example',nameEnglish:'Cotton',nameRegional:'Cotton',category:'Goods',priceInr:2.5,stockQty:5,unit:'piece',variants:[],hsnCode:'6205',gstRatePercent:5,seoDescriptionEn:'Cotton',seoDescriptionRegional:'Cotton',ondcPublished:false,whatsappPublished:false,createdAt:serverTimestamp(),updatedAt:serverTimestamp()};
const entry = {userId:uid,entryType:'SALE',partyName:'Fixture',description:'Cotton',amountInr:2.5,gstAmountInr:0.12,paymentMode:'CASH',settled:true};
const denied = p => assert.rejects(p, e => e.code === 'permission-denied');
test('legacy profile with null businessCategory can update onboarding', async () => {
  const profile = doc(a, 'users', uid);
  await setDoc(profile, {userId:uid,shopName:'Shop',ownerName:'Owner',city:'Pune',businessCategory:null,preferredDialect:'hi-IN',ondcSellerEnabled:false,whatsappCatalogEnabled:false,createdAt:serverTimestamp(),updatedAt:serverTimestamp()});
  await updateDoc(profile, {onboardingCompleted:true,updatedAt:serverTimestamp()});
  assert.equal((await getDocFromServer(profile)).data().onboardingCompleted, true);
});

test('direct SDK access: owner only, no undeclared collection, no invalid money, stock or oversized image', async () => {
  await setDoc(ref(a,'products','bounds'),product);
  for (const other of [b,anon]) for (const kind of ['products','orders','ledger']) {
    await denied(getDocFromServer(ref(other,kind,'bounds'))); await denied(getDocsFromServer(collection(other,'users',uid,kind))); await denied(setDoc(ref(other,kind,'bounds'),product));
  }
  await denied(setDoc(ref(a,'internal','x'),{})); await denied(updateDoc(ref(a,'products','bounds'),{stockQty:-1}));
  await denied(updateDoc(ref(a,'products','bounds'),{photoThumbnailBase64:'A'.repeat(120001)}));
  await denied(setDoc(ref(a,'ledger','bad'),{...entry,amountInr:-1,createdAt:serverTimestamp(),updatedAt:serverTimestamp()}));
});
test('independent devices, repeated confirmation and overdraw: ledger and stock change together exactly once per draft',async()=>{
  await setDoc(ref(a,'products','p'), product);
  const post = (db,id,delta) => postLedger(db,uid,id,entry,[{productId:'p',delta}]);
  await Promise.all([post(a,'first',-1),post(second,'second',-1)]);
  await post(second,'first',-1);
  assert.equal((await getDocFromServer(ref(a,'products','p'))).data().stockQty,3);
  await assert.rejects(post(a,'overdraw',-4), /Invalid resulting stock/); assert.equal((await getDocFromServer(ref(a,'ledger','overdraw'))).exists(),false);
  await assert.rejects(post(a,'first',-2), /different details/); assert.equal((await getDocFromServer(ref(a,'products','p'))).data().stockQty,3);
});
test('disconnected listener: reconciles server edit, does not write stale state back',async()=>{
  const item = ref(a,'products','offline'); await setDoc(item,product);
  await disableNetwork(a); let off;
  try {
    assert.equal((await getDocFromCache(item)).data().stockQty,5);
    await updateDoc(ref(second,'products','offline'),{stockQty:4});
    const fresh = new Promise((resolve,reject)=> { off = onSnapshot(item,{includeMetadataChanges:true},s=>{ if (!s.metadata.fromCache && s.data()?.stockQty === 4) resolve(); },reject); });
    await enableNetwork(a); let timer;
    try { await Promise.race([fresh,new Promise((_,reject)=>{ timer=setTimeout(()=>reject(Error('reconciliation timeout')),8000); })]); } finally { clearTimeout(timer); }
  } finally { off?.(); await enableNetwork(a); }
});

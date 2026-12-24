'use strict';
const {onSchedule} = require('firebase-functions/v2/scheduler');
const {initializeApp} = require('firebase-admin/app');
const {getFirestore} = require('firebase-admin/firestore');
const {getMessaging} = require('firebase-admin/messaging');
const {windowAt,compose} = require('./edition');
initializeApp();
const db=getFirestore();

// Bounded pilot. The admin provisions up to 50 synthetic subscriptions.
// A transaction claims each slot before push. An ambiguous send is never replayed.
async function deliver(doc,now) {
  const claim=await db.runTransaction(async tx=>{
    const user=(await tx.get(doc.ref)).data();
    if(!user?.enabled || !user.zone || !/^[a-z0-9-]{1,64}$/.test(user.city)) return;
    const {key,age}=windowAt(now,user.zone);
    if(age>=30) return;
    const ref=doc.ref.collection('editions').doc(key);
    if((await tx.get(ref)).exists) return;
    const pool=await tx.get(db.collection('pools').doc(user.city+'-'+key));
    const edition=compose(pool.data(),user,now.getTime());
    if(!edition) return;
    tx.create(ref,{...edition,createdAt:now,push:user.token?'claimed':'disabled'});
    return {ref,token:user.token,key};
  });
  if(!claim?.token) return;
  try {
    await getMessaging().send({
      token:claim.token, data:{edition:claim.key},
      notification:{title:'Your edition is ready',body:'Open Statify for a moment to pause.'},
      android:{ttl:3600000,collapseKey:'edition',notification:{tag:'edition'}}
    });
  } catch {
    await claim.ref.update({push:'unconfirmed'});
    throw new Error('Push unconfirmed');
  }
  await claim.ref.update({push:'accepted'});
}
exports.publishEditions=onSchedule({schedule:'every 15 minutes',maxInstances:1},async()=>{
  const now=new Date();
  const users=await db.collection('subscriptions').where('enabled','==',true).limit(51).get();
  if(users.size>50) throw new Error('Pilot capacity exceeded');
  const results=await Promise.allSettled(users.docs.map(d=>deliver(d,now)));
  if(results.some(r=>r.status==='rejected')) throw new Error('Edition processing incomplete');
});

'use strict';
const periods = ['midnight','morning','noon','evening'];
function windowAt(now, zone) {
  const format = new Intl.DateTimeFormat('en-CA', {
    timeZone: zone, year:'numeric', month:'2-digit', day:'2-digit', hour:'2-digit', hourCycle:'h23',minute:'2-digit'
  });
  const parts = Object.fromEntries(format.formatToParts(now).map(p=>[p.type,p.value]));
  const slot = Math.floor(Number(parts.hour)/6);
  return {
    key: [parts.year,parts.month,parts.day,periods[slot]].join('-'),
    age: (Number(parts.hour)%6)*60+Number(parts.minute)
  };
}

// Server-only, manually reviewed input until provider and rights checks are enabled.
function compose(pool, preferences, now) {
  if (!pool || !['ordinary','sensitive'].includes(pool.context)) return null;
  const eligible = pool.items.filter(item =>
    item.approved === true && /^https:\/\/[^/]+\//.test(item.url) &&
    item.publisher && item.headline && item.publishedMs <= now &&
    now-item.publishedMs < 86400000 && ['ordinary','sensitive'].includes(item.tone));
  const item = eligible.find(x=>x.topic===preferences.focus) || eligible[0];
  if (!item) return null;
  const gentle = pool.context==='sensitive' || item.tone==='sensitive';
  const thought = gentle ? 'Take the time you need. There is no right way to feel today.' : item.reviewedThought;
  if (!thought) return null;
  return {headline:item.headline, publisher:item.publisher, url:item.url, publishedMs:item.publishedMs,
    weather:pool.weather || null, thought, gentle};
}
module.exports={windowAt,compose};

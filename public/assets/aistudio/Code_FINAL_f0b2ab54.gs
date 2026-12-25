// ===== PREET NEWS PAPER: Google Sheet સર્વર (પાસવર્ડ અહીં સર્વર પર ચકાસાય છે) =====
// પાસવર્ડ બદલવા હોય તો અહીં જ બદલો, પછી Deploy > Manage deployments > New version.
const USERS = {
  STAFF01: { pw: '2741', role: 'owner', line: null },          // સંદીપ (માલિક)
  STAFF02: { pw: '786', role: 'worker', line: 'SILVER LINE' },   // પંકજ
  STAFF03: { pw: '7867', role: 'worker', line: 'SOCIETY LINE' }  // નકુલ
};
// ===== સૂચના (નવી એન્ટ્રી થાય ત્યારે ગ્રુપમાં મેસેજ) - જરૂર હોય તે ભરો, નહીં તો ખાલી રાખો =====
const TG_TOKEN = '';     // Telegram bot token (BotFather પાસેથી)
const TG_CHAT = '';      // Telegram ગ્રુપનો chat id
const NOTIFY_URL = '';   // બીજી WhatsApp સેવાની લિંક, જેમાં મેસેજની જગ્યાએ {TEXT} લખો
function notify_(text) {
  if (TG_TOKEN && TG_CHAT) UrlFetchApp.fetch('https://api.telegram.org/bot' + TG_TOKEN + '/sendMessage', { method: 'post', payload: { chat_id: TG_CHAT, text: text }, muteHttpExceptions: true });
  if (NOTIFY_URL) UrlFetchApp.fetch(NOTIFY_URL.replace('{TEXT}', encodeURIComponent(text)), { muteHttpExceptions: true });
}
function notifyNew_(oldD, newD) {
  if (!TG_TOKEN && !NOTIFY_URL) return;
  const had = {}; ((oldD && oldD.paperEntries) || []).forEach(e => { had[e.entryId] = 1; });
  const nw = (newD.paperEntries || []).filter(e => !had[e.entryId]).slice(0, 15); if (!nw.length) return;
  notify_('📰 નવી એન્ટ્રી\n' + nw.map(e => e.lineName + ' · ' + e.workerName + '\n' + e.buildingName + ' ' + e.houseNumber + ' · ' + ((e.status === 'બંધ' ? e.stopPapers : e.papersList) || []).join(', ') + ' ' + (e.status === 'બંધ' ? 'બંધ' : 'ચાલુ') + ' · ' + e.entryDate).join('\n\n'));
}
function authorizeOnce() { UrlFetchApp.fetch('https://www.google.com', { muteHttpExceptions: true }); }   // એક વાર Run કરી Allow આપો
function doGet() {
  return HtmlService.createHtmlOutputFromFile('App').setTitle('PREET NEWS PAPER')
    .addMetaTag('viewport', 'width=device-width, initial-scale=1')
    .setXFrameOptionsMode(HtmlService.XFrameOptionsMode.ALLOWALL);
}
function out_(o) { return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON); }
function sheet_() { const ss = SpreadsheetApp.getActive(); return ss.getSheetByName('DB') || ss.insertSheet('DB'); }
function read_() {
  const s = sheet_(), h = s.getRange('A1:A2').getValues(), n = Math.min(200, Math.max(1, Number(h[1][0]) || 200));
  const txt = s.getRange(1, 2, n, 1).getValues().map(r => r[0]).join('');
  return { v: Number(h[0][0]) || 0, data: txt ? JSON.parse(txt) : null };
}
function who_(u, pw) {
  const x = USERS[u], c = CacheService.getScriptCache(), key = 'fail_' + String(u).slice(0, 20), n = Number(c.get(key)) || 0;
  if (n >= 5) return { locked: true };
  if (!x || x.pw !== pw) { c.put(key, String(n + 1), 900); Utilities.sleep(1200); return null; }
  c.remove(key); return { id: u, role: x.role, line: x.line };
}
function totals_(d) {
  const today = Utilities.formatDate(new Date(), 'Asia/Kolkata', 'yyyy-MM-dd'), PP = ['GJ', 'DB', 'S', 'TIMES', 'ET', 'MITR'];
  const arr = (d.paperEntries || []).map((e, i) => [e, i]).filter(([e]) => e.entryDate && e.entryDate <= today).sort((a, b) => a[0].entryDate < b[0].entryDate ? -1 : a[0].entryDate > b[0].entryDate ? 1 : b[1] - a[1]), m = {};
  arr.forEach(([e]) => { const k = e.buildingId + '|' + e.houseNumber, h = m[k] = m[k] || { st: {} }; h.line = e.lineName;
    (e.status === 'બંધ' ? (e.stopPapers || []) : (e.papersList || PP.filter(p => Number(e[p]) > 0))).forEach(p => { h.st[p] = e.status !== 'બંધ'; }); });
  const out = { 'SOCIETY LINE': [0, 0, 0, 0, 0, 0], 'SILVER LINE': [0, 0, 0, 0, 0, 0], 'GOLDEN LINE': [0, 0, 0, 0, 0, 0] };
  Object.keys(m).forEach(k => { const h = m[k]; if (!out[h.line]) out[h.line] = [0, 0, 0, 0, 0, 0]; PP.forEach((p, i) => { if (h.st[p]) out[h.line][i]++; }); });
  return out;
}
function canPay_(me, d) { return me.role === 'owner' || (me.id === 'STAFF03' && !!d.nakulFullAccess); }
function ids_(d, L) { return new Set((d.buildings || []).filter(b => b.lineName === L).map(b => b.buildingId)); }
function view_(me, d) {
  if (me.role === 'owner') return Object.assign({}, d, { lineTotals: totals_(d) });
  const L = me.line, ids = ids_(d, L), a = k => d[k] || [];
  const out = {
    workers: a('workers').map(w => ({ staffId: w.staffId, workerName: w.workerName, role: w.role, lineName: w.lineName })),
    paperRates: a('paperRates'), nakulFullAccess: !!d.nakulFullAccess, lineTotals: totals_(d),
    reminders: a('reminders').filter(r => r.forStaff === me.id || r.forStaff === 'ALL'),
    buildings: a('buildings').filter(b => b.lineName === L), societies: a('societies').filter(s => s.lineName === L),
    paperEntries: a('paperEntries').filter(e => e.lineName === L), customers: a('customers').filter(c => ids.has(c.buildingId)),
    paperStatus: a('paperStatus').filter(x => ids.has(x.buildingId)),
    reminders: a('reminders').filter(r => r.forStaff === me.id || r.forStaff === 'ALL'),
    customerPayments: [], monthlyBills: [], paymentAllocations: [], personalAccounts: [], ownerNotes: ''
  };
  if (canPay_(me, d)) {
    out.customerPayments = a('customerPayments').filter(x => ids.has(x.buildingId));
    out.monthlyBills = a('monthlyBills').filter(x => ids.has(x.buildingId));
    const pids = new Set(out.customerPayments.map(x => x.paymentId));
    out.paymentAllocations = a('paymentAllocations').filter(x => pids.has(x.paymentId));
  }
  return out;
}
function merge_(me, old, inc) {
  if (me.role === 'owner') { const d = Object.assign({}, old, inc); delete d.activeStaffId; delete d.lineTotals; return d; }
  const L = me.line, d = JSON.parse(JSON.stringify(old));
  const rep = (k, pred, arr) => { d[k] = (d[k] || []).filter(x => !pred(x)).concat((arr || []).filter(pred)); };
  rep('buildings', b => b.lineName === L, inc.buildings);
  const ids = ids_(d, L);
  rep('societies', s => s.lineName === L, inc.societies);
  rep('paperEntries', e => e.lineName === L, inc.paperEntries);
  rep('customers', c => ids.has(c.buildingId), inc.customers);
  rep('paperStatus', x => ids.has(x.buildingId), inc.paperStatus);
  const mineR = inc.reminders || [];   // રિમાઇન્ડરમાં સ્ટાફ ફક્ત પોતાનું "થઈ ગયું / પછી" બદલી શકે
  d.reminders = (d.reminders || []).map(r => {
    if (r.forStaff === me.id || r.forStaff === 'ALL') { const x = mineR.find(y => y.id === r.id);
      if (x) { r.doneMap = r.doneMap || {}; r.snoozeMap = r.snoozeMap || {}; if (x.doneMap && x.doneMap[me.id]) r.doneMap[me.id] = true; if (x.snoozeMap && x.snoozeMap[me.id]) r.snoozeMap[me.id] = x.snoozeMap[me.id]; } }
    return r; });
  if (canPay_(me, old)) {
    rep('customerPayments', x => ids.has(x.buildingId), inc.customerPayments);
    rep('monthlyBills', x => ids.has(x.buildingId), inc.monthlyBills);
    const pids = new Set(d.customerPayments.filter(x => ids.has(x.buildingId)).map(x => x.paymentId));
    rep('paymentAllocations', x => pids.has(x.paymentId), inc.paymentAllocations);
    d.paperRates = inc.paperRates || d.paperRates;
  }
  (d.reminders || []).forEach(r => {   // સ્ટાફ ફક્ત પોતાના રિમાઇન્ડરમાં "થઈ ગયું / પછી" નોંધી શકે
    if (r.forStaff !== me.id && r.forStaff !== 'ALL') return;
    const x = (inc.reminders || []).find(y => y.id === r.id); if (!x) return;
    r.doneMap = r.doneMap || {}; r.snoozeMap = r.snoozeMap || {};
    if (x.doneMap && x.doneMap[me.id]) r.doneMap[me.id] = true;
    if (x.snoozeMap && x.snoozeMap[me.id]) r.snoozeMap[me.id] = x.snoozeMap[me.id];
  });
  delete d.activeStaffId;
  return d;
}
function write_(data, newV) {
  const txt = JSON.stringify(data), s = sheet_();
  if (txt.length > 190 * 45000) return false;
  const rows = []; for (let i = 0; i < txt.length; i += 45000) rows.push([txt.slice(i, i + 45000)]);
  s.getRange(1, 2, rows.length, 1).setValues(rows);
  if (rows.length < 200) s.getRange(rows.length + 1, 2, 200 - rows.length, 1).clearContent();
  s.getRange('A1:A2').setValues([[newV], [rows.length]]);   // વર્ઝન છેલ્લે લખાય છે
  return true;
}
function doPost(e) {
  const q = JSON.parse(e.postData.contents);
  if (q.action === 'ver') {   // હળવી તપાસ: ફક્ત વર્ઝન નંબર (દર 5 સેકન્ડે વપરાય છે)
    const w0 = who_(q.user, q.pw); if (!w0 || w0.locked) return out_({ error: w0 ? 'locked' : 'auth' });
    return out_({ v: Number(sheet_().getRange('A1').getValue()) || 0 });
  }
  if (q.action === 'pull') {   // વાંચવામાં તાળું નહીં (ઝડપી); ગડબડ થાય તો જ તાળા સાથે ફરી
    const me0 = who_(q.user, q.pw); if (!me0 || me0.locked) return out_({ error: me0 ? 'locked' : 'auth' });
    try { const c0 = read_(); return out_({ v: c0.v, data: c0.data ? view_(me0, c0.data) : null }); } catch (err) {}
  }
  const lock = LockService.getScriptLock(); lock.waitLock(20000);
  try {
    const b = JSON.parse(e.postData.contents), me = who_(b.user, b.pw);
    if (!me || me.locked) return out_({ error: me ? 'locked' : 'auth' });
    const cur = read_();
    if (b.action === 'pull') return out_({ v: cur.v, data: cur.data ? view_(me, cur.data) : null });
    if (b.action !== 'push') return out_({ error: 'action' });
    if (b.base !== cur.v) return out_({ conflict: true });
    if (!cur.data && me.role !== 'owner') return out_({ error: 'પહેલા સંદીપ લૉગિન કરે' });
    const merged = cur.data ? merge_(me, cur.data, b.data) : merge_(me, {}, b.data);
    if (!write_(merged, cur.v + 1)) return out_({ error: 'ડેટા બહુ મોટો' });
    try { mirror_(merged); } catch (err) {}
    try { notifyNew_(cur.data, merged); } catch (err) {}
    return out_({ ok: true, v: cur.v + 1 });
  } finally { lock.releaseLock(); }
}
// ---- વાંચી શકાય તેવી ટેબ (આપોઆપ બને, હાથથી ફેરફાર ન કરવો) ----
const PAP = ['GJ', 'DB', 'S', 'TIMES', 'ET', 'MITR'];
function put_(name, rows) {
  const ss = SpreadsheetApp.getActive(), sh = ss.getSheetByName(name) || ss.insertSheet(name);
  sh.clear(); if (!rows.length) return;
  const w = Math.max(...rows.map(r => r.length));
  sh.getRange(1, 1, rows.length, w).setValues(rows.map(r => r.concat(Array(w - r.length).fill(''))));
  sh.getRange(1, 1, 1, w).setFontWeight('bold').setBackground('#0F4C81').setFontColor('#ffffff'); sh.setFrozenRows(1);
}
function plain_(v) { return (v && typeof v == 'object') ? JSON.stringify(v) : (v === undefined ? '' : v); }
function table_(arr) {
  arr = arr || []; const keys = [];
  arr.forEach(o => Object.keys(o).forEach(k => { if (keys.indexOf(k) < 0) keys.push(k); }));
  return [keys].concat(arr.map(o => keys.map(k => plain_(o[k]))));
}
function mirror_(d) {
  const e = (d.paperEntries || []).slice().sort((a, b) => a.entryDate < b.entryDate ? 1 : -1);
  put_('પેપર એન્ટ્રી', [['તારીખ', 'વર્કર', 'લાઇન', 'બિલ્ડિંગ', 'મકાન નંબર', 'સ્થિતિ', 'ગ્રાહક', 'મોબાઇલ', 'પેપર', 'નોંધ', 'ID']]
    .concat(e.map(x => ["'" + x.entryDate, x.workerName, x.lineName, x.buildingName, x.houseNumber, x.status || 'ચાલુ', x.custName || '', x.custMobile || '',
      (x.status === 'બંધ' ? (x.stopPapers || []) : (x.papersList || PAP.filter(p => Number(x[p]) > 0))).join(', '), x.remark || '', x.entryId])));
  const t = {};
  e.forEach(x => { const k = x.entryDate + '|' + x.lineName; t[k] = t[k] || PAP.map(() => 0); PAP.forEach((p, i) => t[k][i] += Number(x[p]) || 0); });
  put_('લાઇન ટોટલ', [['તારીખ', 'લાઇન'].concat(PAP, ['કુલ'])]
    .concat(Object.keys(t).map(k => { const [dt, ln] = k.split('|'); return ["'" + dt, ln].concat(t[k], [t[k].reduce((a, b) => a + b, 0)]); })));
  put_('ગ્રાહકો', table_(d.customers)); put_('બિલ્ડિંગ', table_(d.buildings)); put_('સોસાયટી', table_(d.societies));
  put_('માસિક બિલ', table_(d.monthlyBills)); put_('પેમેન્ટ', table_(d.customerPayments));
}

// ધીમી શરૂઆત ઘટાડવા: Triggers (ઘડિયાળ) > Add Trigger > keepWarm > Time-driven > Minutes timer > Every 5 minutes
function keepWarm() { read_(); }

// ===== શીટમાં ફેરફાર કરો તો એપમાં પણ બદલાય (પેપર એન્ટ્રી અને ગ્રાહકો ટેબ) =====
function ymd_(v) {
  if (Object.prototype.toString.call(v) === '[object Date]') return Utilities.formatDate(v, 'Asia/Kolkata', 'yyyy-MM-dd');
  return String(v == null ? '' : v).replace(/^'/, '').trim();
}
function newId_() { return Utilities.getUuid().replace(/-/g, '').slice(0, 8); }
function applyEntries_(d, vals, today) {
  if (!vals || vals.length < 2) return false;
  const H = vals[0], ix = n => H.indexOf(n), c = { dt: ix('તારીખ'), w: ix('વર્કર'), ln: ix('લાઇન'), b: ix('બિલ્ડિંગ'), h: ix('મકાન નંબર'), st: ix('સ્થિતિ'), cn: ix('ગ્રાહક'), cm: ix('મોબાઇલ'), p: ix('પેપર'), r: ix('નોંધ'), id: ix('ID') };
  if (Object.keys(c).some(k => c[k] < 0)) return false;
  const byId = {}; (d.paperEntries || []).forEach(e => { byId[e.entryId] = e; });
  const out = [];
  for (let r = 1; r < vals.length; r++) {
    const row = vals[r]; if (row.every(x => x === '' || x == null)) continue;
    const id = String(row[c.id] || '').trim(); let e = id ? byId[id] : null;
    const bn = String(row[c.b] || '').trim(), ln = String(row[c.ln] || '').trim(), house = String(row[c.h] || '').toUpperCase().trim();
    if (!e) {
      const b = (d.buildings || []).find(x => x.buildingName === bn && (!ln || x.lineName === ln)); if (!b || !house) continue;
      const wk = (d.workers || []).find(x => String(x.workerName).toUpperCase() === String(row[c.w]).toUpperCase().trim()) || (d.workers || [])[0] || {};
      e = { entryId: newId_(), entryDate: today, createdAt: today, staffId: wk.staffId, workerName: wk.workerName, lineName: b.lineName, buildingId: b.buildingId, buildingName: b.buildingName, houseNumber: house, status: 'ચાલુ', papersList: [], stopPapers: [], remark: '' };
    } else if (bn && (bn !== e.buildingName || (ln && ln !== e.lineName))) {
      const b = (d.buildings || []).find(x => x.buildingName === bn && (!ln || x.lineName === ln));
      if (b) { e.buildingId = b.buildingId; e.buildingName = b.buildingName; e.lineName = b.lineName; }
    }
    const dt = ymd_(row[c.dt]); if (/^\d{4}-\d{2}-\d{2}$/.test(dt)) e.entryDate = dt;
    if (house) e.houseNumber = house;
    const wn = String(row[c.w] || '').trim(); if (wn && wn !== e.workerName) { const wk = (d.workers || []).find(x => String(x.workerName).toUpperCase() === wn.toUpperCase()); if (wk) { e.workerName = wk.workerName; e.staffId = wk.staffId; } }
    const st = String(row[c.st] || '').trim(); if (st === 'ચાલુ' || st === 'બંધ') e.status = st;
    e.custName = String(row[c.cn] || '').trim(); e.custMobile = String(row[c.cm] || '').trim(); e.remark = String(row[c.r] || '');
    const picked = String(row[c.p] || '').toUpperCase().split(/[,\s]+/).filter(p => PAP.indexOf(p) >= 0);
    if (picked.length) { e.papersList = picked; e.stopPapers = e.status === 'બંધ' ? picked : []; }
    const act = e.status === 'બંધ' ? [] : (e.papersList || []);
    PAP.forEach(p => { e[p] = act.indexOf(p) >= 0 ? 1 : 0; }); e.totalPapers = act.length;
    if (e.status !== 'બંધ') e.stopPapers = [];
    out.push(e);
  }
  if (!out.length) return false;
  d.paperEntries = out; return true;
}
function applyCustomers_(d, vals) {
  if (!vals || vals.length < 2) return false;
  const H = vals[0], iId = H.indexOf('customerId'); if (iId < 0) return false;
  const by = {}; (d.customers || []).forEach(x => { by[x.customerId] = x; }); const out = [];
  for (let r = 1; r < vals.length; r++) {
    const row = vals[r], x = by[String(row[iId] || '').trim()]; if (!x) continue;
    ['name', 'mobile', 'status', 'remark'].forEach(k => { const i = H.indexOf(k); if (i >= 0) x[k] = String(row[i] == null ? '' : row[i]); });
    out.push(x);
  }
  if (!out.length) return false; d.customers = out; return true;
}
function onEdit(e) {
  try {
    const sh = e.range.getSheet(), n = sh.getName();
    if (e.range.getRow() < 2 || (n !== 'પેપર એન્ટ્રી' && n !== 'ગ્રાહકો')) return;
    const lock = LockService.getScriptLock(); lock.waitLock(20000);
    try {
      const cur = read_(); if (!cur.data) return;
      const vals = sh.getDataRange().getValues(), today = Utilities.formatDate(new Date(), 'Asia/Kolkata', 'yyyy-MM-dd');
      const ok = n === 'પેપર એન્ટ્રી' ? applyEntries_(cur.data, vals, today) : applyCustomers_(cur.data, vals);
      if (ok) write_(cur.data, cur.v + 1);
    } finally { lock.releaseLock(); }
  } catch (err) {}
}

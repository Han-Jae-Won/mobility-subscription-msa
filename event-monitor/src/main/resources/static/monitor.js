// 차량 구독 이벤트 흐름 모니터 (빌드 도구 없이 쓰는 순수 JS)

const SERVICE_BY_TOPIC = {
  'subscription.events': { key: 'subscription', name: '구독 서비스' },
  'payment.events': { key: 'payment', name: '결제 서비스' },
  'vehicle.events': { key: 'vehicle', name: '차량 서비스' },
};
const LANES = ['subscription', 'payment', 'vehicle'];
const COMPENSATION = new Set(['PaymentFailed', 'PaymentRefunded', 'VehicleAssignmentFailed', 'SubscriptionCancelled']);
const STATUS_AFTER = {
  SubscriptionRequested: 'REQUESTED',
  SubscriptionPaymentConfirmed: 'PAID',
  SubscriptionActivated: 'ACTIVE',
  SubscriptionCancelled: 'CANCELLED',
  SubscriptionTerminated: 'TERMINATED',
};
// 이 이벤트를 누가 받아서 무엇을 하는지 (면접 설명용)
const EXPLAIN = {
  SubscriptionRequested: '결제 서비스가 받아 결제를 시도하고, 차량 서비스는 배정할 차종 등급을 기억합니다.',
  PaymentCompleted: '구독 서비스는 PAID로, 차량 서비스는 같은 등급의 가용 차량 배정을 시작합니다.',
  PaymentFailed: '보상: 구독 서비스가 구독을 CANCELLED로 바꿉니다.',
  SubscriptionPaymentConfirmed: '구독이 PAID가 되었습니다 (조회 모델 갱신용).',
  VehicleAssigned: '구독 서비스가 받아 ACTIVE로 바꾸고 이용 기간을 시작합니다.',
  VehicleAssignmentFailed: '보상: 구독 서비스는 취소, 결제 서비스는 환불합니다.',
  SubscriptionActivated: '이용 시작. 조회 모델에 차량과 기간이 기록됩니다.',
  SubscriptionCancelled: 'Saga 종료 (실패). 조회 모델에 취소 사유가 기록됩니다.',
  PaymentRefunded: '보상 완료: 결제가 환불되었습니다.',
  SubscriptionTerminated: '차량 서비스가 받아 차량을 반납 처리합니다.',
};

const state = {
  events: new Map(),        // eventId -> event
  flows: new Map(),         // subscriptionId -> { events: [], members, plan }
  members: new Map(),       // subscriptionId -> memberId (시뮬레이터로 신청한 것)
  selected: null,
  hidden: new Set(),        // 화면 비우기 이전 구독
  fresh: new Set(),
};

const $ = (sel) => document.querySelector(sel);
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const won = (n) => (n == null ? '' : Number(n).toLocaleString('ko-KR') + '원');
const shortId = (id) => (id ? id.slice(0, 8) : '-');
const pad = (n, w = 2) => String(n).padStart(w, '0');
const time = (iso) => {
  const d = new Date(iso);
  return `${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}.${pad(d.getMilliseconds(), 3)}`;
};
// 긴 이벤트 이름을 단어 경계(대문자)에서 줄바꿈할 수 있게 한다
const breakable = (type) => esc(type).replace(/([a-z])([A-Z])/g, '$1<wbr>$2');

function detailOf(e) {
  const p = e.payload || {};
  switch (e.type) {
    case 'SubscriptionRequested': return `${p.planName} ${p.months}개월 · ${won(p.totalAmount)}`;
    case 'PaymentCompleted': return `승인 ${won(p.amount)}`;
    case 'PaymentFailed':
    case 'VehicleAssignmentFailed':
    case 'SubscriptionCancelled': return p.reason;
    case 'VehicleAssigned': return `차량 ${p.vehicleId}`;
    case 'SubscriptionActivated': return `${p.vehicleId} · ${p.startDate} ~ ${p.endDate}`;
    case 'SubscriptionTerminated': return `차량 ${p.vehicleId} 반납 요청`;
    case 'PaymentRefunded': return `환불 ${shortId(p.paymentId)}`;
    case 'SubscriptionPaymentConfirmed': return `결제 ${shortId(p.paymentId)}`;
    default: return '';
  }
}

function addEvent(e) {
  if (!e.eventId || state.events.has(e.eventId)) return false;
  state.events.set(e.eventId, e);
  const sid = e.key || e.payload?.subscriptionId;
  if (!sid) return true;
  if (!state.flows.has(sid)) state.flows.set(sid, { id: sid, events: [] });
  const flow = state.flows.get(sid);
  flow.events.push(e);
  flow.events.sort((a, b) => new Date(a.occurredAt) - new Date(b.occurredAt));
  if (e.type === 'SubscriptionRequested') {
    flow.plan = e.payload.planName;
    flow.months = e.payload.months;
    flow.memberId = e.payload.memberId;
  }
  return true;
}

function statusOf(flow) {
  let status = 'REQUESTED';
  let reason = null;
  for (const e of flow.events) {
    if (STATUS_AFTER[e.type]) status = STATUS_AFTER[e.type];
    if (e.type === 'SubscriptionCancelled') reason = e.payload.reason;
  }
  const refunded = flow.events.some((e) => e.type === 'PaymentRefunded');
  return { status, reason, refunded };
}

// ---------- 렌더링 ----------
function renderFlows() {
  const box = $('#flows');
  const flows = [...state.flows.values()]
    .filter((f) => !state.hidden.has(f.id))
    .sort((a, b) => new Date(b.events[0].occurredAt) - new Date(a.events[0].occurredAt))
    .slice(0, 30);
  if (!flows.length) {
    box.innerHTML = '<div class="empty">왼쪽에서 시나리오를 실행하면 여기에 이벤트 흐름이 나타납니다.</div>';
    return;
  }
  box.innerHTML = flows.map(renderFlow).join('');
  box.querySelectorAll('.flow').forEach((el) => drawArrows(el));
  state.fresh.clear();
}

function renderFlow(flow) {
  const { status, reason, refunded } = statusOf(flow);
  const lanes = LANES.map((lane) => {
    const chips = flow.events.map((e, i) => {
      const svc = SERVICE_BY_TOPIC[e.topic];
      if (!svc || svc.key !== lane) return '';
      const cls = COMPENSATION.has(e.type) ? 'compensation' : `svc-${svc.key}`;
      return `<div class="ev ${cls}" style="grid-column:${i + 1}" data-step="${i}" data-event="${esc(e.eventId)}" title="${esc(EXPLAIN[e.type] || '')}">
        <span class="step">${i + 1}</span>
        <div class="type">${breakable(e.type)}</div>
        <div class="detail">${esc(detailOf(e))}</div>
        <div class="time">${time(e.occurredAt)}</div>
      </div>`;
    }).join('');
    const name = { subscription: '구독', payment: '결제', vehicle: '차량' }[lane];
    return `<div class="lane-label svc-${lane}">${name}</div><div class="lane">${chips}</div>`;
  }).join('');
  const last = flow.events[flow.events.length - 1];
  const member = state.members.get(flow.id) || flow.memberId;
  const canTerminate = status === 'ACTIVE' && member;
  return `<article class="flow ${state.selected === flow.id ? 'selected' : ''} ${state.fresh.has(flow.id) ? 'fresh' : ''}" data-id="${esc(flow.id)}">
    <div class="flow-head">
      <span class="id">${esc(shortId(flow.id))}</span>
      <span class="meta">${esc(flow.plan || '')} ${flow.months ? esc(flow.months) + '개월' : ''} · 회원 ${esc(member || '-')} · 이벤트 ${flow.events.length}건</span>
      <span class="spacer"></span>
      ${refunded ? '<span class="status CANCELLED">환불됨</span>' : ''}
      <span class="status ${status}">${status}</span>
      ${canTerminate ? `<button class="terminate" data-terminate="${esc(flow.id)}" data-member="${esc(member)}">해지</button>` : ''}
    </div>
    ${reason ? `<div class="reason">취소 사유: ${esc(reason)}</div>` : ''}
    <div class="lanes-scroll"><div class="lanes">${lanes}</div></div>
    <div class="ev-explain">마지막 이벤트 <b>${esc(last.type)}</b>: ${esc(EXPLAIN[last.type] || '')}</div>
  </article>`;
}

// 단계 순서대로 칩을 화살표로 잇는다 (레인을 넘나드는 흐름이 한눈에 보이도록)
function drawArrows(flowEl) {
  const lanes = flowEl.querySelector('.lanes');
  const chips = [...lanes.querySelectorAll('.ev')].sort((a, b) => a.dataset.step - b.dataset.step);
  if (chips.length < 2) return;
  const base = lanes.getBoundingClientRect();
  const ns = 'http://www.w3.org/2000/svg';
  const svg = document.createElementNS(ns, 'svg');
  svg.setAttribute('width', lanes.scrollWidth);
  svg.setAttribute('height', lanes.scrollHeight);
  svg.innerHTML = `<defs><marker id="arr-${flowEl.dataset.id}" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse"><path d="M0 0L10 5L0 10z" fill="#98a2b3"/></marker></defs>`;
  for (let i = 0; i < chips.length - 1; i++) {
    const a = chips[i].getBoundingClientRect();
    const b = chips[i + 1].getBoundingClientRect();
    const x1 = a.right - base.left, y1 = a.top + a.height / 2 - base.top;
    const x2 = b.left - base.left, y2 = b.top + b.height / 2 - base.top;
    const mx = (x1 + x2) / 2;
    const path = document.createElementNS(ns, 'path');
    path.setAttribute('d', `M${x1} ${y1} H${mx} V${y2} H${x2 - 2}`);
    path.setAttribute('fill', 'none');
    path.setAttribute('stroke', '#98a2b3');
    path.setAttribute('stroke-width', '1.5');
    path.setAttribute('marker-end', `url(#arr-${flowEl.dataset.id})`);
    svg.appendChild(path);
  }
  lanes.appendChild(svg);
}

function renderLog() {
  const rows = [...state.events.values()]
    .filter((e) => !state.selected || e.key === state.selected)
    .sort((a, b) => new Date(b.occurredAt) - new Date(a.occurredAt))
    .slice(0, 200);
  $('#log').innerHTML = rows.map((e) => {
    const svc = SERVICE_BY_TOPIC[e.topic];
    const cls = COMPENSATION.has(e.type) ? 'compensation' : `svc-${svc?.key}`;
    return `<tr data-event="${esc(e.eventId)}">
      <td class="mono">${time(e.occurredAt)}</td>
      <td><span class="chip-sample ${cls}">${esc(e.topic)}</span></td>
      <td class="mono">${e.partition} / ${e.offset}</td>
      <td><b>${esc(e.type)}</b></td>
      <td class="mono">${esc(e.key)}</td>
    </tr>`;
  }).join('');
  $('#log-filter').textContent = state.selected ? `구독 ${shortId(state.selected)} 만 보는 중 (누르면 전체 보기)` : '';
}

async function renderVehicles() {
  try {
    const list = await (await fetch('api/monitor/vehicles')).json();
    const free = list.filter((v) => v.status === 'AVAILABLE').length;
    $('#vehicle-summary').textContent = `가용 ${free} / 전체 ${list.length}`;
    $('#vehicles').innerHTML = list.map((v) => `<li>
      <span><b>${esc(v.plateNumber)}</b> ${esc(v.model)}<span class="grade">${esc(v.grade)}</span></span>
      <span class="pill ${esc(v.status)}" title="${esc(v.subscriptionId || '')}">${v.status === 'AVAILABLE' ? '가용' : '배정 ' + esc(shortId(v.subscriptionId))}</span>
    </li>`).join('');
  } catch {
    $('#vehicle-summary').textContent = '(게이트웨이 응답 없음)';
  }
}

let renderPending = false;
function scheduleRender(withVehicles) {
  if (withVehicles) scheduleRender.vehicles = true;
  if (renderPending) return;
  renderPending = true;
  requestAnimationFrame(() => {
    renderPending = false;
    renderFlows();
    renderLog();
    if (scheduleRender.vehicles) {
      scheduleRender.vehicles = false;
      renderVehicles();
    }
  });
}

// ---------- 서버 연결 ----------
async function loadHistory() {
  const list = await (await fetch('api/monitor/events')).json();
  list.forEach(addEvent);
  scheduleRender(true);
}

function connect() {
  const source = new EventSource('api/monitor/stream');
  source.onopen = () => { $('#conn').textContent = '실시간 연결됨'; $('#conn').className = 'conn on'; };
  source.onerror = () => { $('#conn').textContent = '재연결 중'; $('#conn').className = 'conn off'; };
  source.addEventListener('event', (msg) => {
    const e = JSON.parse(msg.data);
    if (addEvent(e)) {
      if (e.key) state.fresh.add(e.key);
      scheduleRender(e.topic === 'vehicle.events' || e.type === 'SubscriptionTerminated');
    }
  });
}

async function post(url, body) {
  const res = await fetch(url, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body || {}) });
  return res.json();
}

// ---------- 화면 동작 ----------
document.querySelectorAll('.scenario').forEach((btn) => btn.addEventListener('click', async () => {
  btn.classList.add('running');
  try {
    const r = await post(`api/monitor/scenarios/${btn.dataset.scenario}`);
    r.results.forEach((x) => x.ok && state.members.set(x.subscriptionId, x.memberId));
  } finally {
    btn.classList.remove('running');
  }
}));

$('#custom').addEventListener('submit', async (ev) => {
  ev.preventDefault();
  const f = new FormData(ev.target);
  const r = await post('api/monitor/subscriptions', { planId: f.get('planId'), months: Number(f.get('months')), memberId: f.get('memberId') });
  const out = $('#custom-result');
  if (r.ok) {
    state.members.set(r.subscriptionId, r.memberId);
    out.className = 'result';
    out.textContent = `신청됨: ${r.subscriptionId}`;
  } else {
    out.className = 'result err';
    let detail = r.error;
    try { detail = JSON.parse(r.error).detail || r.error; } catch { /* 그대로 */ }
    out.textContent = `거절됨 (${r.status}): ${detail}`;
  }
});

$('#flows').addEventListener('click', async (ev) => {
  const term = ev.target.closest('[data-terminate]');
  if (term) {
    ev.stopPropagation();
    term.disabled = true;
    const r = await post(`api/monitor/subscriptions/${term.dataset.terminate}/terminate`, { memberId: term.dataset.member });
    if (!r.ok) { term.disabled = false; term.textContent = '해지 실패'; }
    return;
  }
  const flow = ev.target.closest('.flow');
  if (!flow) return;
  state.selected = state.selected === flow.dataset.id ? null : flow.dataset.id;
  scheduleRender();
});

$('#log-filter').addEventListener('click', () => { state.selected = null; scheduleRender(); });

$('#log').addEventListener('click', (ev) => {
  const row = ev.target.closest('tr');
  if (!row) return;
  document.querySelectorAll('#log tr.picked').forEach((r) => r.classList.remove('picked'));
  row.classList.add('picked');
  const e = state.events.get(row.dataset.event);
  $('#payload').textContent = JSON.stringify(e, null, 2) + (EXPLAIN[e.type] ? `\n\n// ${EXPLAIN[e.type]}` : '');
});

$('#clear').addEventListener('click', () => {
  state.flows.forEach((_, id) => state.hidden.add(id));
  state.selected = null;
  scheduleRender();
});

window.addEventListener('resize', () => scheduleRender());

(async function init() {
  try {
    const plans = await (await fetch('api/monitor/plans')).json();
    $('#plan').innerHTML = plans.map((p) => `<option value="${esc(p.planId)}">${esc(p.name)} (${won(p.monthlyFee)}, 최소 ${p.minMonths}개월)</option>`).join('');
  } catch { /* 게이트웨이 준비 전 */ }
  await loadHistory();
  connect();
})();

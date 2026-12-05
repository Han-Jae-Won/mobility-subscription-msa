// 아키텍처 페이지: Saga 시퀀스 다이어그램을 데이터로 그리고 시나리오 탭을 바꾼다.
// 단계 데이터는 실제 리스너/서비스 코드와 맞춰 두었다 (각 단계의 근거 파일은 페이지 본문 링크 참고).
(() => {
  const PARTS = [
    { id: 'c', name: '클라이언트', sub: '게이트웨이 경유 REST', cls: 'infra' },
    { id: 's', name: '구독 서비스', sub: 'subscription-service', cls: 'sub' },
    { id: 'p', name: '결제 서비스', sub: 'payment-service', cls: 'pay' },
    { id: 'v', name: '차량 서비스', sub: 'vehicle-service', cls: 'veh' },
  ];
  const COLOR = { c: '', s: 'sub', p: 'pay', v: 'veh' };

  // m: 메시지(from → to 여러 개), n: 참여자 위의 메모, kind 'bad' 는 보상/실패
  const SCENARIOS = {
    happy: {
      desc: '전기차 3개월(237만 원). 결제 승인 → 차량 배정 → ACTIVE. 서비스 사이에는 REST 호출이 하나도 없습니다.',
      steps: [
        { m: ['c', ['s']], label: 'POST /api/subscriptions', sub: 'X-Member-Id 헤더' },
        { n: 's', text: 'REQUESTED 저장 + Outbox 기록 (한 트랜잭션)' },
        { m: ['s', ['c']], label: '202 Accepted + 구독 ID', sub: '결과는 조회 API로', dashed: true },
        { m: ['s', ['p', 'v']], label: 'SubscriptionRequested', sub: 'subscription.events' },
        { n: 'p', text: '가짜 PG 승인 (1,000만 원 이하)' },
        { n: 'v', text: '차종 등급 기억 (assignment_requests)' },
        { m: ['p', ['s', 'v']], label: 'PaymentCompleted', sub: 'payment.events' },
        { n: 's', text: 'REQUESTED → PAID' },
        { n: 'v', text: 'Redis 락 + @Version 으로 배정' },
        { m: ['v', ['s']], label: 'VehicleAssigned', sub: 'vehicle.events' },
        { n: 's', text: 'PAID → ACTIVE (이용 기간 시작)' },
      ],
    },
    payment: {
      desc: '중형 SUV 12개월(1,068만 원). 가짜 PG 한도 1,000만 원을 넘어 결제가 거절되고 구독이 취소됩니다. 아직 돈이 나가지 않았으므로 되돌릴 것이 없습니다.',
      steps: [
        { m: ['c', ['s']], label: 'POST /api/subscriptions', sub: 'PLAN-SUV, 12개월' },
        { n: 's', text: 'REQUESTED 저장 + Outbox 기록' },
        { m: ['s', ['p', 'v']], label: 'SubscriptionRequested', sub: 'subscription.events' },
        { n: 'p', text: '한도 초과 → 거절 기록 저장', kind: 'bad' },
        { n: 'v', text: '등급만 기억, 결제 완료가 안 오므로 배정 없음' },
        { m: ['p', ['s']], label: 'PaymentFailed', sub: 'payment.events', kind: 'bad' },
        { n: 's', text: 'REQUESTED → CANCELLED (보상)', kind: 'bad' },
      ],
    },
    vehicle: {
      desc: 'SUV 두 건을 동시에 신청. 결제는 둘 다 승인되지만 SUV가 1대뿐이라 한 건은 배정에 실패하고, 구독 취소와 결제 환불이 이어집니다.',
      steps: [
        { m: ['s', ['p', 'v']], label: 'SubscriptionRequested', sub: 'subscription.events' },
        { m: ['p', ['s', 'v']], label: 'PaymentCompleted', sub: 'payment.events' },
        { n: 's', text: 'REQUESTED → PAID' },
        { n: 'v', text: '같은 등급 가용 차량 없음', kind: 'bad' },
        { m: ['v', ['s', 'p']], label: 'VehicleAssignmentFailed', sub: 'vehicle.events', kind: 'bad' },
        { n: 's', text: 'PAID → CANCELLED (보상)', kind: 'bad' },
        { n: 'p', text: '결제 환불 (보상)', kind: 'bad' },
        { m: ['p', ['s']], label: 'PaymentRefunded', sub: 'payment.events → 조회 모델', kind: 'bad' },
        { n: 's', text: '조회 모델에 환불 표시' },
      ],
    },
    terminate: {
      desc: 'ACTIVE 구독을 본인이 해지합니다. 해지 이벤트를 받은 차량 서비스가 차량을 반납 처리합니다.',
      steps: [
        { m: ['c', ['s']], label: 'POST /api/subscriptions/{id}/terminate', sub: '본인 X-Member-Id만 허용' },
        { n: 's', text: 'ACTIVE → TERMINATED' },
        { m: ['s', ['v']], label: 'SubscriptionTerminated', sub: 'subscription.events' },
        { n: 'v', text: '차량 반납 → AVAILABLE' },
      ],
    },
  };

  const W = 1000, TOP = 74, STEP = 44, X = { c: 95, s: 365, p: 635, v: 905 };
  const esc = s => String(s).replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));

  function arrowHead(x, y, dir, cls) {
    const d = dir > 0 ? `M${x},${y} l-9,-5 v10 z` : `M${x},${y} l9,-5 v10 z`;
    return `<path class="head ${cls}" d="${d}"/>`;
  }

  function render(key) {
    const steps = SCENARIOS[key].steps;
    const H = TOP + steps.length * STEP + 24;
    let svg = `<svg viewBox="0 0 ${W} ${H}" role="img" aria-label="Saga 시퀀스">`;
    PARTS.forEach(p => {
      const x = X[p.id];
      svg += `<line class="ln dash" x1="${x}" y1="${TOP - 18}" x2="${x}" y2="${H - 8}"/>`;
      svg += `<rect class="box ${p.cls}" x="${x - 95}" y="6" width="190" height="44" rx="8"/>`;
      svg += `<text class="t-title" x="${x}" y="25" text-anchor="middle">${p.name}</text>`;
      svg += `<text class="t-small" x="${x}" y="41" text-anchor="middle">${p.sub}</text>`;
    });
    steps.forEach((st, i) => {
      const y = TOP + i * STEP + 26;
      if (st.n) {
        // 폭은 그린 뒤 글자 길이를 재서 맞춘다 (fitNotes)
        svg += `<g class="note" data-cx="${X[st.n]}">`;
        svg += `<rect class="box ${st.kind === 'bad' ? 'bad' : COLOR[st.n] || 'infra'}" y="${y - 15}" height="26" rx="13"/>`;
        svg += `<text class="t-body" y="${y + 3}" text-anchor="middle">${esc(st.text)}</text></g>`;
        return;
      }
      const [from, tos] = st.m;
      const cls = st.kind === 'bad' ? 'bad' : COLOR[from];
      const x1 = X[from];
      // 받는 쪽이 양옆에 있으면 화살표를 두 방향으로 그린다
      const left = tos.filter(t => X[t] < x1).map(t => X[t]);
      const right = tos.filter(t => X[t] > x1).map(t => X[t]);
      const ly = y + 6;
      if (left.length) {
        const far = Math.min(...left);
        svg += `<line class="ln thick ${cls}${st.dashed ? ' dash' : ''}" x1="${x1}" y1="${ly}" x2="${far + 2}" y2="${ly}"/>`;
        left.forEach(x => (svg += arrowHead(x + 1, ly, -1, cls)));
      }
      if (right.length) {
        const far = Math.max(...right);
        svg += `<line class="ln thick ${cls}${st.dashed ? ' dash' : ''}" x1="${x1}" y1="${ly}" x2="${far - 2}" y2="${ly}"/>`;
        right.forEach(x => (svg += arrowHead(x - 1, ly, 1, cls)));
      }
      svg += `<circle class="head ${cls}" cx="${x1}" cy="${ly}" r="3.5"/>`;
      const span = [x1, ...tos.map(t => X[t])];
      const mid = left.length && right.length ? x1 : (Math.min(...span) + Math.max(...span)) / 2;
      const label = `<tspan class="t-label">${esc(st.label)}</tspan><tspan class="t-small" dx="8">${esc(st.sub || '')}</tspan>`;
      svg += `<text x="${mid}" y="${ly - 7}" text-anchor="middle">${label}</text>`;
    });
    return svg + '</svg>';
  }

  const holder = document.getElementById('saga-diagram');
  const desc = document.getElementById('saga-desc');
  const buttons = [...document.querySelectorAll('#saga-tabs button')];
  // 메모 상자를 글자 길이에 맞추고, 그림 밖으로 나가지 않게 안쪽으로 민다
  function fitNotes() {
    holder.querySelectorAll('g.note').forEach(g => {
      const text = g.querySelector('text');
      const rect = g.querySelector('rect');
      const w = Math.max(120, text.getComputedTextLength() + 28);
      const cx = Math.min(Math.max(+g.dataset.cx, w / 2 + 4), W - w / 2 - 4);
      rect.setAttribute('x', cx - w / 2);
      rect.setAttribute('width', w);
      text.setAttribute('x', cx);
    });
  }

  function show(key) {
    holder.innerHTML = render(key);
    fitNotes();
    desc.textContent = SCENARIOS[key].desc;
    buttons.forEach(b => b.classList.toggle('on', b.dataset.scenario === key));
  }
  buttons.forEach(b => b.addEventListener('click', () => show(b.dataset.scenario)));
  show('happy');

  // 인쇄할 때는 결정 기록을 모두 펼친다
  window.addEventListener('beforeprint', () => document.querySelectorAll('details.adr').forEach(d => (d.open = true)));
})();

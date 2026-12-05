// 개발자 가이드(/guide)와 아키텍처(/architecture) 화면: 코드 블록 하이라이트, 복사, "실제 코드" 뷰어, 전체 소스 탐색
(() => {
  const SRC = '/guide-src/';

  // ---------- 간단한 구문 강조 (외부 라이브러리 없이) ----------
  const JAVA_KW = 'abstract|boolean|break|case|catch|class|default|do|double|else|enum|extends|final|finally|for|if|implements|import|instanceof|int|interface|long|new|null|package|permits|private|protected|public|record|return|sealed|static|super|switch|this|throw|throws|true|false|try|var|void|while|yield';
  const RULES = {
    java: new RegExp(`(\\/\\*[\\s\\S]*?\\*\\/|\\/\\/[^\\n]*)|("(?:\\\\.|[^"\\\\])*")|(@\\w+)|\\b(${JAVA_KW})\\b|\\b(\\d[\\d_]*L?)\\b|\\b([A-Z]\\w*)\\b`, 'g'),
    gradle: new RegExp(`(\\/\\*[\\s\\S]*?\\*\\/|\\/\\/[^\\n]*)|('[^'\\n]*'|"[^"\\n]*")|()\\b(apply|plugin|dependencies|implementation|testImplementation|testRuntimeOnly|include|configure|project|plugins|id|version|true|false)\\b`, 'g'),
    yaml: /(#[^\n]*)|("[^"\n]*"|'[^'\n]*'|\$\{[^}\n]*\})|()(^\s*-?\s*[\w.<>*-]+(?=:))/gm,
    bash: /(#[^\n]*)|("[^"\n]*"|'[^'\n]*')|()\b(curl|docker|compose|open|up|logs|\.\/gradlew)\b/g,
    docker: /(#[^\n]*)|("[^"\n]*")|()^(FROM|WORKDIR|COPY|RUN|ARG|ENTRYPOINT|AS)\b/gm,
  };
  const CLS = ['', 'c-com', 'c-str', 'c-ann', 'c-kw', 'c-num', 'c-type'];
  const esc = s => s.replace(/[&<>]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;' }[c]));

  function highlight(code, lang) {
    const re = RULES[lang];
    if (!re) return esc(code);
    re.lastIndex = 0;
    let out = '', last = 0, m;
    while ((m = re.exec(code)) !== null) {
      if (m[0] === '') { re.lastIndex++; continue; }
      const g = m.findIndex((v, i) => i > 0 && v);
      out += esc(code.slice(last, m.index));
      out += g > 0 ? `<span class="${CLS[g]}">${esc(m[0])}</span>` : esc(m[0]);
      last = m.index + m[0].length;
    }
    return out + esc(code.slice(last));
  }

  function langOf(path) {
    if (path.endsWith('.java')) return 'java';
    if (path.endsWith('.yml')) return 'yaml';
    if (path.endsWith('.gradle')) return 'gradle';
    if (path.endsWith('Dockerfile')) return 'docker';
    return 'text';
  }

  async function copy(text, button) {
    try {
      await navigator.clipboard.writeText(text);
      flash(button, '복사됨');
    } catch {
      flash(button, '복사 실패');
    }
  }
  function flash(button, label) {
    const before = button.textContent;
    button.textContent = label;
    setTimeout(() => (button.textContent = before), 1200);
  }

  function realLink(path) {
    const a = document.createElement('a');
    a.className = 'real';
    a.dataset.src = path;
    const parts = path.split('/');
    const name = parts.pop();
    // build.gradle, application.yml 처럼 이름이 겹치는 파일은 모듈 이름을 붙인다
    a.textContent = parts.length && !name.endsWith('.java') ? `${parts[0]}/${name}` : name;
    a.title = path;
    return a;
  }

  // ---------- 페이지 안의 코드 블록 ----------
  document.querySelectorAll('script[type="text/plain"]').forEach(script => {
    const code = script.textContent.replace(/^\n+|\s+$/g, '');
    const lang = script.dataset.lang || 'text';
    const kind = script.dataset.kind || (lang === 'text' ? '' : 'tpl');

    const figure = document.createElement('figure');
    figure.className = 'snippet ' + kind;
    const head = document.createElement('figcaption');
    if (kind) {
      const tag = document.createElement('span');
      tag.className = 'tag ' + kind;
      tag.textContent = kind === 'real' ? '실제 코드' : '템플릿';
      head.appendChild(tag);
    }
    const title = document.createElement('code');
    title.className = 'path';
    title.textContent = script.dataset.title || '';
    head.appendChild(title);

    const tools = document.createElement('span');
    tools.className = 'tools';
    if (script.dataset.real && kind !== 'real') {
      const label = document.createElement('span');
      label.className = 'quiet';
      label.textContent = '실제 코드:';
      tools.appendChild(label);
      script.dataset.real.split(',').forEach(p => tools.appendChild(realLink(p.trim())));
    }
    if (kind === 'real') {
      const open = realLink(script.dataset.real);
      open.textContent = '전체 보기';
      tools.appendChild(open);
    }
    const btn = document.createElement('button');
    btn.className = 'ghost';
    btn.textContent = '복사';
    btn.addEventListener('click', () => copy(code, btn));
    tools.appendChild(btn);
    head.appendChild(tools);

    const pre = document.createElement('pre');
    pre.className = 'code';
    pre.innerHTML = highlight(code, lang);

    figure.append(head, pre);
    script.replaceWith(figure);
  });

  // ---------- 실제 코드 뷰어 ----------
  const viewer = document.getElementById('viewer');
  const viewerPath = document.getElementById('viewer-path');
  const viewerBody = document.getElementById('viewer-body');
  const viewerCopy = document.getElementById('viewer-copy');
  let viewerText = '';

  async function openFile(path) {
    viewer.hidden = false;
    document.body.classList.add('with-viewer');
    viewerPath.textContent = path;
    viewerBody.textContent = '불러오는 중...';
    try {
      const res = await fetch(SRC + path);
      if (!res.ok) throw new Error(res.status);
      viewerText = await res.text();
      const html = highlight(viewerText.replace(/\s+$/, ''), langOf(path));
      viewerBody.innerHTML = html.split('\n').map(line => `<span class="ln">${line || ' '}</span>`).join('\n');
      viewerBody.scrollTop = 0;
    } catch (e) {
      viewerText = '';
      viewerBody.textContent = `파일을 열 수 없습니다 (${e.message}). 모니터를 다시 빌드했는지 확인하세요.`;
    }
  }

  document.addEventListener('click', e => {
    const a = e.target.closest('a.real');
    if (!a) return;
    e.preventDefault();
    openFile(a.dataset.src);
  });
  document.getElementById('viewer-close').addEventListener('click', () => {
    viewer.hidden = true;
    document.body.classList.remove('with-viewer');
  });
  document.addEventListener('keydown', e => {
    if (e.key === 'Escape' && !viewer.hidden) document.getElementById('viewer-close').click();
  });
  viewerCopy.addEventListener('click', () => copy(viewerText, viewerCopy));

  // ---------- 목차: 지금 보는 절 표시 ----------
  const tocLinks = [...document.querySelectorAll('#toc a')];
  const observer = new IntersectionObserver(entries => {
    entries.filter(en => en.isIntersecting).forEach(en => {
      tocLinks.forEach(a => a.classList.toggle('on', a.getAttribute('href') === '#' + en.target.id));
    });
  }, { rootMargin: '-20% 0px -70% 0px' });
  document.querySelectorAll('main section').forEach(s => observer.observe(s));

  // ---------- 전체 소스 탐색 ----------
  const tree = document.getElementById('file-tree');
  const filter = document.getElementById('file-filter');
  let files = [];

  function renderTree() {
    const q = filter.value.trim().toLowerCase();
    const groups = new Map();
    files.filter(f => !q || f.toLowerCase().includes(q)).forEach(f => {
      const i = f.indexOf('/');
      const group = i < 0 ? '(루트)' : f.slice(0, i);
      if (!groups.has(group)) groups.set(group, []);
      groups.get(group).push(f);
    });
    if (groups.size === 0) {
      tree.textContent = q ? '찾는 파일이 없습니다.' : '묶인 파일이 없습니다.';
      return;
    }
    tree.innerHTML = '';
    for (const [group, list] of groups) {
      const box = document.createElement('details');
      box.open = !!q || group === 'subscription-service';
      const sum = document.createElement('summary');
      sum.innerHTML = `<b>${esc(group)}</b> <span class="quiet">${list.length}개</span>`;
      box.appendChild(sum);
      const ul = document.createElement('ul');
      list.forEach(f => {
        const li = document.createElement('li');
        const a = realLink(f);
        const short = group === '(루트)' ? f : f.slice(group.length + 1)
          .replace(/^src\/main\/java\/com\/mobility\/\w+\//, 'main/')
          .replace(/^src\/test\/java\/com\/mobility\/\w+\//, 'test/')
          .replace(/^src\/main\/resources\//, 'resources/');
        a.textContent = short;
        li.appendChild(a);
        ul.appendChild(li);
      });
      box.appendChild(ul);
      tree.appendChild(box);
    }
  }

  // 아키텍처 페이지(/architecture)도 이 스크립트를 쓰며, 거기에는 소스 탐색이 없다.
  if (tree) {
    fetch('/api/guide/files')
      .then(r => r.json())
      .then(list => { files = list; renderTree(); })
      .catch(() => (tree.textContent = '파일 목록을 불러오지 못했습니다.'));
    filter.addEventListener('input', renderTree);
  }
})();

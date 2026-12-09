'use strict';

/* =====================================================================
   Subsidy & Grant Disbursement Tracking System - front end
   Single page. Role decides the menu. Every call uses the login token.
   ===================================================================== */

/* ---------- Reference data ---------- */

const DISTRICTS = { 1: 'Pune', 2: 'Mumbai', 3: 'Nagpur', 4: 'Nashik', 5: 'Solapur' };

const ROLE_LABEL = {
    ADMINISTRATOR: 'State Administrator',
    FIELD_OFFICER: 'Field Officer',
    DISTRICT_OFFICER: 'District Officer',
    FINANCE_APPROVER: 'Finance Approver',
    BENEFICIARY: 'Beneficiary',
};

const STATUS = {
    DRAFT: ['Draft', 'neutral'],
    SUBMITTED: ['Submitted', 'info'],
    ELIGIBILITY_SCORED: ['Scored', 'info'],
    FIELD_VERIFICATION: ['Field verification', 'info'],
    DISTRICT_REVIEW: ['District review', 'warn'],
    FINANCE_REVIEW: ['Finance review', 'warn'],
    APPROVED: ['Sanctioned', 'ok'],
    RETURNED_FOR_CORRECTION: ['Returned', 'warn'],
    ON_HOLD: ['On hold (budget)', 'bad'],
    REJECTED: ['Rejected', 'bad'],
    PLANNED: ['Planned', 'neutral'],
    READY: ['Ready for release', 'info'],
    PAID: ['Paid', 'ok'],
    SUSPENDED: ['Suspended', 'bad'],
    CANCELLED: ['Cancelled', 'bad'],
    VERIFIED: ['Verified', 'ok'],
};

const CONDITION = {
    ON_APPROVAL: 'On sanction',
    ON_PROOF_VERIFIED: 'After proof of work is verified',
    ON_UTILIZATION_CERT: 'After utilisation certificate is verified',
};

const ROUTING = {
    FAST_TRACK: 'Fast-track field visit',
    FULL_FIELD_VISIT: 'Full field visit',
    AUTO_REJECTED: 'Not eligible under scheme rules',
};

const NAV = {
    ADMINISTRATOR: [
        ['home', 'Home', 'home'],
        ['dashboard', 'Dashboard', 'chart'],
        ['rules', 'Scheme rules', 'sliders'],
        ['applications', 'Applications', 'file'],
        ['register', 'New registration', 'plus'],
    ],
    FINANCE_APPROVER: [
        ['home', 'Home', 'home'],
        ['finance', 'Pending sanction', 'inbox'],
        ['payments', 'Release payments', 'wallet'],
        ['applications', 'Applications', 'file'],
        ['dashboard', 'Dashboard', 'chart'],
    ],
    DISTRICT_OFFICER: [
        ['home', 'Home', 'home'],
        ['review', 'Work queue', 'inbox'],
        ['applications', 'Applications', 'file'],
        ['register', 'New registration', 'plus'],
        ['dashboard', 'Dashboard', 'chart'],
    ],
    FIELD_OFFICER: [
        ['home', 'Home', 'home'],
        ['visits', 'Field visits', 'pin'],
        ['applications', 'Applications', 'file'],
        ['register', 'New registration', 'plus'],
    ],
};
const ROLE_ORDER = ['ADMINISTRATOR', 'FINANCE_APPROVER', 'DISTRICT_OFFICER', 'FIELD_OFFICER'];
const PAGE_SIZE = 10;
const SESSION_KEY = 'sgdt.session';
const PREFS_KEY = 'sgdt.prefs';

const S = {
    token: null,
    user: null,
    view: null,
    params: {},
    beneficiaries: new Map(),
    schemes: [],
    apps: [],
    tasks: new Map(),
    dashScheme: null,
    tab: 'overview',
    file: null,
};

/* ---------- Icons (inline SVG, no external library) ---------- */

const ICONS = {
    home: '<path d="M3 11l9-8 9 8"/><path d="M5 10v10h14V10"/>',
    file: '<path d="M14 3H6a1 1 0 0 0-1 1v16a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V8z"/><path d="M14 3v5h5M8 13h8M8 17h5"/>',
    check: '<path d="M20 6L9 17l-5-5"/>',
    clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
    alert: '<path d="M12 3l10 18H2z"/><path d="M12 10v5M12 18h.01"/>',
    pin: '<path d="M12 21s-7-6.5-7-12a7 7 0 0 1 14 0c0 5.5-7 12-7 12z"/><circle cx="12" cy="9" r="2.5"/>',
    chart: '<path d="M4 20V10M10 20V4M16 20v-7M22 20H2"/>',
    refresh: '<path d="M20 11a8 8 0 1 0-2.3 5.7"/><path d="M20 4v7h-7"/>',
    download: '<path d="M12 4v11M7 10l5 5 5-5M4 20h16"/>',
    print: '<path d="M6 9V3h12v6"/><rect x="3" y="9" width="18" height="8" rx="1"/><path d="M6 14h12v7H6z"/>',
    info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5h.01"/>',
    shield: '<path d="M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z"/><path d="M9 12l2 2 4-4"/>',
    wallet: '<rect x="3" y="6" width="18" height="14" rx="2"/><path d="M3 10h18M16 15h2"/>',
    inbox: '<path d="M3 13l3-8h12l3 8v6H3z"/><path d="M3 13h5l1 3h6l1-3h5"/>',
    plus: '<path d="M12 5v14M5 12h14"/>',
    back: '<path d="M15 6l-6 6 6 6"/>',
    users: '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c.8-3.5 3.4-5.5 6.5-5.5s5.7 2 6.5 5.5"/><path d="M16 4.5a3.5 3.5 0 0 1 0 7M18 14.8c1.8.7 3 2.5 3.5 5.2"/>',
    pause: '<rect x="6" y="5" width="4" height="14"/><rect x="14" y="5" width="4" height="14"/>',
    x: '<path d="M6 6l12 12M18 6L6 18"/>',
    search: '<circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/>',
    bell: '<path d="M6 8a6 6 0 1 1 12 0c0 7 3 9 3 9H3s3-2 3-9"/><path d="M10.3 21a1.94 1.94 0 0 0 3.4 0"/>',
    megaphone: '<path d="M3 11v3a1 1 0 0 0 1 1h3l5 4V6L7 10H4a1 1 0 0 0-1 1z"/><path d="M16 9a4 4 0 0 1 0 6M19 6a8 8 0 0 1 0 12"/>',
    sliders: '<path d="M4 6h10M18 6h2M4 12h4M12 12h8M4 18h12M20 18h0"/><circle cx="16" cy="6" r="2"/><circle cx="10" cy="12" r="2"/><circle cx="18" cy="18" r="2"/>',
    trash: '<path d="M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"/>',
    sprout: '<path d="M12 21v-9"/><path d="M12 12C12 8 9 5 4 5c0 4 3 7 8 7z"/><path d="M12 10c0-3 2.5-6 8-6 0 4-3 6-8 6z"/>',
};
const icon = (name) => `<svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${ICONS[name] || ''}</svg>`;

/* ---------- Formatting helpers ---------- */

const $ = (sel, root = document) => root.querySelector(sel);
const esc = (v) => String(v ?? '').replace(/[&<>"']/g,
    (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const INR = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 });
const money = (v) => (v == null ? '—' : INR.format(Number(v)));
const lakh = (v) => {
    if (v == null) return '—';
    const n = Number(v);
    if (Math.abs(n) >= 1e7) return `₹${(n / 1e7).toFixed(2).replace(/\.?0+$/, '')} Cr`;
    if (Math.abs(n) >= 1e5) return `₹${(n / 1e5).toFixed(2).replace(/\.?0+$/, '')} Lakh`;
    return INR.format(n);
};
const date = (v) => (v ? new Date(v).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' }) : '—');
const dateTime = (v) => (v ? new Date(v).toLocaleString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' }) : '—');
const chip = (s) => { const [label, tone] = STATUS[s] || [s, 'neutral']; return `<span class="chip ${tone}">${esc(label)}</span>`; };
const districtName = (id) => (id == null ? 'All districts' : (DISTRICTS[id] || `District ${id}`));
const benName = (id) => S.beneficiaries.get(id)?.fullName || `Beneficiary #${id}`;
const has = (role) => !!S.user?.roles?.includes(role);
const acres = (v) => (v == null ? '—' : `${Number(v)} acres`);
const plural = (n, word, many) => `${n} ${n === 1 ? word : (many || `${word}s`)}`;
const schemeName = (id) => { const s = S.schemes.find((x) => x.id === id); return s ? (s.name || s.code) : `Scheme ${id}`; };
const scopeText = () => (S.user?.districtId ? `${districtName(S.user.districtId)} district` : 'all districts');
const nowStamp = () => new Date().toLocaleString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });

/* ---------- Layout pieces ---------- */

function pageTitle(title, sub, tools = '') {
    return `<div class="page-title">
    <div><h1>${esc(title)}</h1>${sub ? `<p class="sub">${sub}</p>` : ''}</div>
    <div class="tools">
      <span class="updated">Data as on ${nowStamp()}</span>
      ${tools}
      <button class="btn sm" type="button" data-action="reload">${icon('refresh')}Refresh</button>
    </div>
  </div>`;
}

function crumbs(items) {
    const all = [['home', 'Home'], ...items];
    return `<nav aria-label="Breadcrumb"><ol class="breadcrumb">${all.map(([view, label], i) => (i === all.length - 1
        ? `<li><span aria-current="page">${esc(label)}</span></li>`
        : `<li><button type="button" data-go="${view}">${esc(label)}</button></li>`)).join('')}</ol></nav>`;
}

function kpi({ ic = 'info', label, value, foot = '', tone = '' }) {
    const glyph = ic === 'rupee' ? '₹' : icon(ic);
    return `<div class="stat ${tone}"><span class="ic">${glyph}</span>
    <div><div class="value">${value}</div><div class="label">${esc(label)}</div>
    ${foot ? `<div class="foot">${foot}</div>` : ''}</div></div>`;
}

function card(title, body, { count = null, tools = '', ic = '' } = {}) {
    return `<section class="card">
    <div class="card-head"><div class="title"><h2>${ic ? icon(ic) : ''}${esc(title)}${count != null ? ` <span class="count">${count}</span>` : ''}</h2></div>${tools}</div>
    ${body}
  </section>`;
}

const emptyState = (title, text, ic = 'inbox') => `<div class="empty-state">${icon(ic)}<strong>${esc(title)}</strong><span>${esc(text)}</span></div>`;

function table(headers, rowsHtml, emptyText = 'No records found.') {
    const head = headers.map((h) => (typeof h === 'string'
        ? `<th scope="col">${esc(h)}</th>`
        : `<th scope="col" class="${h.cls || ''}">${esc(h.label)}</th>`)).join('');
    const body = rowsHtml || `<tr class="empty-row"><td colspan="${headers.length}">${esc(emptyText)}</td></tr>`;
    return `<div class="table-wrap"><table class="data"><thead><tr>${head}</tr></thead><tbody>${body}</tbody></table></div>`;
}

function alertBox(tone, text, ic) {
    const iconName = ic || { ok: 'check', warn: 'alert', bad: 'alert', info: 'info' }[tone];
    return `<div class="alert ${tone}">${icon(iconName)}<div>${text}</div></div>`;
}

/* ---------- Toasts and modal ---------- */

function toast(message, tone = 'ok') {
    const box = document.createElement('div');
    box.className = `alert ${tone} toast`;
    box.innerHTML = `${icon(tone === 'bad' ? 'alert' : tone === 'info' ? 'info' : 'check')}<div style="flex:1">${esc(message)}</div>
    <button class="btn link sm" type="button" aria-label="Dismiss">${icon('x')}</button>`;
    box.querySelector('button').addEventListener('click', () => box.remove());
    $('#toasts').appendChild(box);
    setTimeout(() => box.remove(), tone === 'bad' ? 8000 : 5000);
}

function confirmBox({ title, body, confirmText = 'Confirm', danger = false }) {
    return new Promise((resolve) => {
        const root = $('#modal-root');
        const previous = document.activeElement;
        root.innerHTML = `<div class="modal-backdrop">
      <div class="modal ${danger ? 'danger' : ''}" role="alertdialog" aria-modal="true" aria-labelledby="m-title" aria-describedby="m-body">
        <h2 id="m-title">${esc(title)}</h2>
        <div class="body" id="m-body">${body}</div>
        <div class="foot">
          <button class="btn" type="button" data-m="no">Cancel</button>
          <button class="btn ${danger ? 'danger-solid' : 'primary'}" type="button" data-m="yes">${esc(confirmText)}</button>
        </div>
      </div></div>`;
        const close = (val) => { root.innerHTML = ''; document.removeEventListener('keydown', onKey); previous?.focus?.(); resolve(val); };
        const onKey = (e) => { if (e.key === 'Escape') close(false); };
        document.addEventListener('keydown', onKey);
        root.querySelector('[data-m="yes"]').addEventListener('click', () => close(true));
        root.querySelector('[data-m="no"]').addEventListener('click', () => close(false));
        root.querySelector('[data-m="yes"]').focus();
    });
}

/* ---------- CSV export ---------- */

function downloadCsv(filename, headers, rows) {
    const cell = (v) => `"${String(v ?? '').replace(/"/g, '""')}"`;
    const csv = [headers.map(cell).join(','), ...rows.map((r) => r.map(cell).join(','))].join('\r\n');
    const url = URL.createObjectURL(new Blob(['\ufeff' + csv], { type: 'text/csv;charset=utf-8' }));
    const a = Object.assign(document.createElement('a'), { href: url, download: filename });
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
}

/* ---------- API ---------- */

async function api(path, { method = 'GET', body } = {}) {
    const headers = {};
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    if (S.token) headers.Authorization = `Bearer ${S.token}`;
    let res;
    try {
        res = await fetch(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
    } catch {
        throw new Error('Unable to reach the server. Check that the application is running.');
    }
    if (res.status === 401 && S.token) {
        signOut('Your session has expired. Please sign in again.');
        throw new Error('Session ended');
    }
    const text = await res.text();
    let data = null;
    if (text) { try { data = JSON.parse(text); } catch { data = text; } }
    if (!res.ok) {
        const msg = data && typeof data === 'object' ? (data.message || data.detail) : null;
        if (msg) throw new Error(msg);
        if (res.status === 403) throw new Error('Your role is not permitted to perform this action.');
        throw new Error(`Request failed with status ${res.status}.`);
    }
    return data;
}
const tryApi = (path) => api(path).catch(() => null);

/* ---------- Session ---------- */

function signOut(message) {
    S.token = null;
    S.user = null;
    sessionStorage.removeItem(SESSION_KEY);
    $('#user-card').hidden = true;
    $('#mainnav').hidden = true;
    toggleBell(false);
    S.notifs = [];
    renderLogin(message);
}

async function signIn(username, password) {
    const res = await api('/api/auth/login', { method: 'POST', body: { username, password } });
    S.token = res.token;
    S.user = {
        id: res.userId, username: res.username, fullName: res.fullName,
        districtId: res.districtId, roles: res.roles || [], expiresAt: res.expiresAt,
    };
    sessionStorage.setItem(SESSION_KEY, JSON.stringify({ token: S.token, user: S.user }));
}

function navItems() {
    const role = ROLE_ORDER.find((r) => has(r));
    return NAV[role] || [['applications', 'Applications', 'file']];
}

async function startApp() {
    const u = S.user;
    $('#user-card').hidden = false;
    $('#user-name').textContent = u.fullName;
    $('#user-initials').textContent = u.fullName.split(' ').map((p) => p[0]).slice(0, 2).join('').toUpperCase();
    $('#user-role').textContent = `${u.roles.map((r) => ROLE_LABEL[r] || r).join(', ')}, ${u.districtId ? districtName(u.districtId) : 'State level'}`;

    $('#nav-items').innerHTML = navItems()
        .map(([key, label, ic]) => `<button type="button" data-go="${key}">${icon(ic)}${esc(label)}</button>`).join('');
    $('#mainnav').hidden = false;

    await loadReference();
    renderTicker();
    refreshNotifications();
    go('home');
}

async function loadReference() {
    const [bens, schemes] = await Promise.all([tryApi('/api/beneficiaries'), tryApi('/api/schemes')]);
    S.beneficiaries = new Map((bens || []).map((b) => [b.id, b]));
    S.schemes = schemes || [];
}

async function go(view, params = {}) {
    S.view = view;
    S.params = params;
    const navKey = view === 'file' ? (params.from || 'applications') : view === 'report' ? 'visits' : view;
    document.querySelectorAll('#nav-items button').forEach((b) => {
        b.setAttribute('aria-current', b.dataset.go === navKey ? 'page' : 'false');
    });
    const el = $('#view');
    el.innerHTML = '<div class="loading"><div class="spinner"></div>Loading…</div>';
    try {
        await VIEWS[view](el, params);
    } catch (e) {
        if (e.message === 'Session ended') return;
        el.innerHTML = `${crumbs([[view, 'Error']])}${alertBox('bad', `<strong>This page could not be loaded.</strong> ${esc(e.message)}`)}
      <p style="margin-top:12px"><button class="btn" type="button" data-action="reload">${icon('refresh')}Try again</button></p>`;
    }
    window.scrollTo({ top: 0 });
}
const reload = () => go(S.view, S.params);

/* =====================================================================
   Login page
   ===================================================================== */

function renderLogin(message = '') {
    $('#ticker').hidden = true;
    $('#view').innerHTML = `
    <div class="login-grid">
      <section class="hero">
        <div>
          <p class="count-line">5 steps from application to the last instalment</p>
          <h1 style="margin-top:6px">Anudan<span class="s">Setu</span></h1>
          <p style="margin-top:8px">Every subsidy application is scored by the same rules, verified on the ground, approved at two levels and paid in stages against proof of use. Every rupee and every decision is traceable.</p>
        </div>
        <div class="hero-steps" aria-hidden="true"><span>1</span><i></i><span>2</span><i></i><span>3</span><i></i><span>4</span><i></i><span>5</span></div>
        <ol class="steps">
          <li><span class="n">1</span><div><b>Registration.</b> One person, one record. National ID is hashed, so duplicates are blocked.</div></li>
          <li><span class="n">2</span><div><b>Eligibility scoring.</b> Scheme rules applied identically to every application.</div></li>
          <li><span class="n">3</span><div><b>Field verification.</b> GPS-tagged site visit; mismatches are flagged automatically.</div></li>
          <li><span class="n">4</span><div><b>District approval and finance sanction.</b> Two different officers, budget held then committed.</div></li>
          <li><span class="n">5</span><div><b>Staged release.</b> Instalments paid only after proof is verified; missed deadlines are flagged.</div></li>
        </ol>
      </section>

      <section class="login-card">
        <div class="login-tabs" role="tablist" aria-label="Login options">
          <button type="button" role="tab" data-login-tab="officer" aria-selected="true">${icon('shield')}Officer login</button>
          <button type="button" role="tab" data-login-tab="citizen" aria-selected="false">${icon('search')}Track application</button>
        </div>

        <div id="lt-officer" class="login-panel" role="tabpanel">
          <h2 id="login-title">Officer login</h2>
          <form id="login-form" class="form" novalidate>
            <label><span class="req">Username</span><input name="username" autocomplete="username" required></label>
            <label><span class="req">Password</span>
              <span class="pw"><input name="password" type="password" autocomplete="current-password" required>
              <button class="btn link sm" type="button" data-action="toggle-pw">Show</button></span>
            </label>
            <p class="form-error" id="login-error" role="alert">${esc(message)}</p>
            <button class="btn primary block" type="submit">Sign in securely</button>
          </form>
          <div class="trust">${icon('shield')}<span>Officers see only their own district. The officer who approves a file cannot also sanction its funds. Every action is logged.</span></div>
          <p class="hint">Forgot your password or locked out? Contact your District Agriculture Office. Officer accounts are issued by the department and are never created online.</p>
          <details>
            <summary style="cursor:pointer;font-weight:600;color:var(--indigo-700)">Demo accounts for evaluation</summary>
            <p class="hint" style="margin-top:6px">All demo accounts use the password <code>Demo@1234</code>.</p>
            <ul class="demo-users">
              ${[['admin', 'State Administrator'], ['field1', 'Field Officer, Pune'], ['district1', 'District Officer, Pune'], ['finance1', 'Finance Approver, Pune'], ['district2', 'District Officer, Mumbai']]
        .map(([u, r]) => `<li><span><strong>${u}</strong> ${esc(r)}</span><button class="btn sm" type="button" data-demo="${u}">Use</button></li>`).join('')}
            </ul>
          </details>
        </div>

        <div id="lt-citizen" class="login-panel" role="tabpanel" hidden>
          <h2>Track your application</h2>
          <p class="hint">No login needed. Enter the application number from your acknowledgement slip and the mobile number you registered with.</p>
          <form id="track-form" class="form" novalidate>
            <label><span class="req">Application number</span><input name="applicationNumber" required maxlength="30" placeholder="APP-2026-XXXXXXXX" autocomplete="off" style="text-transform:uppercase"></label>
            <label><span class="req">Registered mobile number</span><input name="mobile" required inputmode="numeric" pattern="[0-9]{10}" maxlength="10" autocomplete="tel"></label>
            <p class="form-error" data-error role="alert"></p>
            <button class="btn primary block" type="submit">${icon('search')}Track status</button>
          </form>
          <div id="track-result"></div>
        </div>
      </section>
    </div>`;
    $('#login-form [name="username"]').focus();
}

function renderTrack(r) {
    const installments = Array.from({ length: r.installmentsTotal }, (_, i) => ({ status: i < r.installmentsPaid ? 'PAID' : 'PLANNED' }));
    const st = stageState({ status: r.status }, r.status === 'REJECTED' ? [{ toStatus: r.rejectedAfter || '' }] : [], installments);
    $('#track-result').innerHTML = `
    <div class="track-card">
      <div class="track-top">
        <div><p class="hint">Application No. <strong>${esc(r.applicationNumber)}</strong></p>
          <h3>${esc(r.applicantName)}</h3>
          <p class="hint">${esc(r.schemeName)}, ${esc(r.districtName)} district</p></div>
        ${chip(r.status)}
      </div>
      <ol class="progress compact" aria-label="Application progress">
        ${STAGES.map((x, i) => `<li class="${i <= st.done ? 'done' : i === st.current ? 'current' : i === st.stopped ? 'stopped' : ''}">${esc(x)}</li>`).join('')}
      </ol>
      <dl class="details">
        <div><dt>Submitted on</dt><dd>${date(r.submittedAt)}</dd></div>
        <div><dt>Last updated</dt><dd>${date(r.lastUpdatedAt)}</dd></div>
        <div><dt>Amount applied</dt><dd>${money(r.amountRequested)}</dd></div>
        <div><dt>Amount received</dt><dd>${money(r.amountDisbursed)}${r.installmentsTotal ? ` <span class="hint">(${r.installmentsPaid} of ${r.installmentsTotal} instalments)</span>` : ''}</dd></div>
      </dl>
      ${alertBox(r.status === 'REJECTED' || r.status === 'ON_HOLD' ? 'warn' : 'info', `<strong>What happens next:</strong> ${esc(r.nextStep)}`)}
    </div>`;
}

/* =====================================================================
   Views
   ===================================================================== */

/* ----- Home ----- */

const TILE_INFO = {
    visits: 'Site visits assigned to you',
    review: 'Score, decide and verify proofs',
    finance: 'Sanction district-approved files',
    payments: 'Release cleared instalments',
    applications: 'Search the full register',
    register: 'Register and apply',
    dashboard: 'Utilisation and compliance',
    rules: 'Eligibility and instalment rules',
};

function schemeWindow(s) {
    const parts = [];
    if (s.minGrantAmount != null && s.maxGrantAmount != null) parts.push(`Grant ${money(s.minGrantAmount)} to ${money(s.maxGrantAmount)}`);
    if (s.endDate) parts.push(`open till ${date(s.endDate)}`);
    return parts.join(', ');
}

const isNewScheme = (s) => {
    const t = s.createdAt || s.startDate;
    return t ? (Date.now() - new Date(t).getTime()) < 30 * 864e5 : false;
};

function schemeCards() {
    const open = S.schemes.filter((s) => !s.status || s.status === 'ACTIVE');
    if (!open.length) return emptyState('No open schemes', 'Schemes appear here once the administrator activates them.', 'sprout');
    const cta = has('FIELD_OFFICER') || has('DISTRICT_OFFICER') || has('ADMINISTRATOR')
        ? (id) => `<button class="btn sm" type="button" data-go="register">Register applicant</button>`
        : (id) => `<button class="btn sm" type="button" data-go="dashboard">View utilisation</button>`;
    return `<div class="schemes">${open.map((s) => `
    <article class="scheme-card">
      <span class="ribbon">${icon('sprout')}</span>
      <h3>${esc(s.name || s.code)}${isNewScheme(s) ? '<span class="new">NEW</span>' : ''}</h3>
      ${schemeWindow(s) ? `<p class="line">${esc(schemeWindow(s))}</p>` : ''}
      ${s.description ? `<p>${esc(s.description)}</p>` : ''}
      <div class="facts">
        ${s.code ? `<span>Code <b>${esc(s.code)}</b></span>` : ''}
        ${s.totalBudget != null ? `<span>Outlay <b>${lakh(s.totalBudget)}</b></span>` : ''}
        ${s.currentVersion != null ? `<span>Rules version <b>${esc(s.currentVersion)}</b></span>` : ''}
      </div>
      ${cta(s.id)}
    </article>`).join('')}</div>`;
}

async function viewHome(el) {
    const [apps, tasks] = await Promise.all([
        api('/api/applications'),
        has('FIELD_OFFICER') ? tryApi('/api/verification/tasks?status=PENDING') : Promise.resolve([]),
    ]);
    S.apps = apps;
    const budgets = await districtBudgets(apps);
    const sum = (k) => budgets.reduce((t, b) => t + Number(b[k]), 0);
    const c = (...st) => apps.filter((a) => st.includes(a.status)).length;
    const counts = {
        visits: (tasks || []).length,
        review: c('SUBMITTED', 'DISTRICT_REVIEW'),
        finance: c('FINANCE_REVIEW'),
        applications: 0, register: 0, dashboard: 0, payments: 0,
    };

    const hour = new Date().getHours();
    const greet = hour < 12 ? 'Good morning' : hour < 17 ? 'Good afternoon' : 'Good evening';
    const first = S.user.fullName.split(' ')[0];
    const todo = has('FIELD_OFFICER') ? `${plural(counts.visits, 'site visit')} waiting`
        : has('DISTRICT_OFFICER') ? `${plural(counts.review, 'file')} in your work queue`
            : has('FINANCE_APPROVER') ? `${plural(counts.finance, 'file')} awaiting sanction`
                : `${plural(apps.length, 'application')} across all districts`;

    const recent = [...apps].sort((a, b) => new Date(b.submittedAt) - new Date(a.submittedAt)).slice(0, 5);

    el.innerHTML = `
    <section class="hello">
      <h1>${greet}, ${esc(first)}</h1>
      <p>${esc(ROLE_LABEL[ROLE_ORDER.find((r) => has(r))] || '')}, ${esc(S.user.districtId ? districtName(S.user.districtId) + ' district' : 'State level')}. You have <strong>${esc(todo)}</strong>.</p>
      <p class="when">${new Date().toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })}</p>
    </section>

    <div class="kpis">
      ${kpi({ ic: 'file', label: 'Applications', value: apps.length.toLocaleString('en-IN'), foot: scopeText() })}
      ${kpi({ ic: 'check', label: 'Sanctioned', value: c('APPROVED'), tone: 'ok' })}
      ${kpi({ ic: 'wallet', label: 'Funds disbursed', value: lakh(sum('disbursed')), tone: 'ok' })}
      ${kpi({ ic: 'rupee', label: 'Budget available', value: lakh(sum('available')), tone: 'saffron', foot: `of ${lakh(sum('allocated'))} allocated` })}
    </div>

    <div class="section-title"><h2>Quick access</h2></div>
    <div class="tiles">
      ${navItems().filter(([k]) => k !== 'home').map(([k, label, ic]) => `
        <button class="tile" type="button" data-go="${k}">
          ${counts[k] ? `<span class="badge-n" aria-label="${counts[k]} pending">${counts[k]}</span>` : ''}
          <span class="big-ic">${icon(ic)}</span>
          <strong>${esc(label)}</strong>
          <small>${esc(TILE_INFO[k] || '')}</small>
        </button>`).join('')}
    </div>

    <div class="section-title"><h2>Open schemes</h2></div>
    <div style="margin-bottom:22px">${schemeCards()}</div>

    ${card('Recently submitted applications', table(
        [{ label: 'S.No.', cls: 'sno' }, 'Application No.', 'Applicant', { label: 'Amount (₹)', cls: 'num' }, 'Submitted on', 'Status', { label: 'Action', cls: 'actions-cell' }],
        recent.map((a, i) => `<tr>
        <td class="sno">${i + 1}</td><td class="strong nowrap">${esc(a.applicationNumber)}</td>
        <td>${esc(benName(a.beneficiaryId))}</td><td class="num">${money(a.amountRequested)}</td>
        <td class="nowrap">${date(a.submittedAt)}</td><td>${chip(a.status)}</td>
        <td class="actions-cell"><button class="btn sm" type="button" data-open="${a.id}" data-from="home">View file</button></td></tr>`).join(''),
        'No applications yet.'), { ic: 'clock', tools: '<button class="btn quiet sm" type="button" data-go="applications">View all</button>' })}`;
}

/* =====================================================================
   Notifications (bell + latest updates ticker)
   ===================================================================== */

const seenKey = () => `anudansetu.seen.${S.user?.username || ''}`;
const getSeen = () => { try { return new Set(JSON.parse(localStorage.getItem(seenKey()) || '[]')); } catch { return new Set(); } };
const setSeen = (set) => { try { localStorage.setItem(seenKey(), JSON.stringify([...set].slice(-200))); } catch { /* ignore */ } };
S.notifs = [];

async function buildNotifications() {
    const items = [];
    const open = S.schemes.filter((s) => !s.status || s.status === 'ACTIVE');
    open.forEach((s) => items.push({
        id: `scheme-${s.id}-v${s.currentVersion ?? ''}`, tone: 'saffron', ic: 'megaphone',
        title: isNewScheme(s) ? `New scheme launched: ${s.name || s.code}` : `Scheme open: ${s.name || s.code}`,
        text: schemeWindow(s) || 'Applications are being accepted.', when: s.createdAt || s.startDate, go: 'home',
    }));

    const apps = (await tryApi('/api/applications')) || [];
    const c = (st) => apps.filter((a) => a.status === st).length;

    if (has('FIELD_OFFICER')) {
        const tasks = (await tryApi('/api/verification/tasks?status=PENDING')) || [];
        const overdue = tasks.filter((t) => t.overdue).length;
        if (tasks.length) items.push({ id: `visits-${tasks.length}`, tone: 'warn', ic: 'pin', title: `${plural(tasks.length, 'site visit')} assigned`, text: 'Open Field visits to file your reports.', go: 'visits' });
        if (overdue) items.push({ id: `visits-overdue-${overdue}`, tone: 'bad', ic: 'alert', title: `${plural(overdue, 'visit')} overdue`, text: 'These are past their due date. Visit them first.', go: 'visits' });
    }
    if (has('DISTRICT_OFFICER')) {
        if (c('DISTRICT_REVIEW')) items.push({ id: `decide-${c('DISTRICT_REVIEW')}`, tone: 'warn', ic: 'inbox', title: `${plural(c('DISTRICT_REVIEW'), 'file')} awaiting your decision`, text: 'Field verification is complete.', go: 'review' });
        if (c('SUBMITTED')) items.push({ id: `score-${c('SUBMITTED')}`, tone: 'info', ic: 'plus', title: `${plural(c('SUBMITTED'), 'new application')} to score`, text: 'Run eligibility scoring to start verification.', go: 'review' });
    }
    if (has('FINANCE_APPROVER')) {
        if (c('FINANCE_REVIEW')) items.push({ id: `sanction-${c('FINANCE_REVIEW')}`, tone: 'warn', ic: 'inbox', title: `${plural(c('FINANCE_REVIEW'), 'file')} awaiting sanction`, text: 'Approved by the District Officer.', go: 'finance' });
    }
    if (c('ON_HOLD') && (has('ADMINISTRATOR') || has('FINANCE_APPROVER'))) {
        items.push({ id: `hold-${c('ON_HOLD')}`, tone: 'bad', ic: 'pause', title: `${plural(c('ON_HOLD'), 'application')} on hold`, text: 'District budget is insufficient. A budget decision is needed.', go: 'applications' });
    }
    if (has('ADMINISTRATOR') && open[0]) {
        const d = await tryApi(`/api/analytics/schemes/${open[0].id}`);
        (d?.alerts || []).forEach((a, i) => items.push({ id: `alert-${i}-${a}`, tone: 'bad', ic: 'alert', title: 'Compliance alert', text: a, go: 'dashboard' }));
    }
    return items;
}

function renderBell() {
    const seen = getSeen();
    const unread = S.notifs.filter((n) => !seen.has(n.id)).length;
    const badge = $('#bell-count');
    badge.hidden = unread === 0;
    badge.textContent = unread > 9 ? '9+' : String(unread);
    $('#bell').setAttribute('aria-label', unread ? `Notifications, ${unread} unread` : 'Notifications');

    $('#notif-panel').innerHTML = `
    <div class="notif-head"><h2>Notifications</h2>
      ${S.notifs.length ? '<button class="btn link sm" type="button" data-action="mark-read">Mark all as read</button>' : ''}</div>
    ${S.notifs.length ? `<ul class="notif-list">${S.notifs.map((n) => `
      <li><button class="notif-item ${seen.has(n.id) ? '' : 'unread'}" type="button" data-notif="${esc(n.id)}" data-go-to="${n.go}">
        <span class="ni ${n.tone}">${icon(n.ic)}</span>
        <span><span class="t">${esc(n.title)}</span><br><span class="d">${esc(n.text)}</span>${n.when ? `<div class="w">${date(n.when)}</div>` : ''}</span>
      </button></li>`).join('')}</ul>`
        : '<p class="notif-empty">You are all caught up. New schemes and pending work will appear here.</p>'}`;
}

function renderTicker() {
    const open = S.schemes.filter((s) => !s.status || s.status === 'ACTIVE');
    const items = [
        ...open.map((s) => `<span><b>${esc(isNewScheme(s) ? 'New scheme' : 'Open scheme')}:</b> ${esc(s.name || s.code)}${schemeWindow(s) ? `, ${esc(schemeWindow(s))}` : ''}</span>`),
        '<span><b>Staged release:</b> instalments are paid only after proof of use is verified by the District Officer</span>',
        '<span><b>Helpdesk:</b> contact your District Agriculture Office, Monday to Friday, 10:00 to 17:30</span>',
    ];
    $('#ticker-items').innerHTML = items.join('');
    $('#ticker').hidden = false;
}

async function refreshNotifications() {
    if (!S.user) return;
    try {
        S.notifs = await buildNotifications();
        renderBell();
    } catch { /* notifications are non-critical */ }
}

function toggleBell(force) {
    const panel = $('#notif-panel');
    const open = force ?? panel.hidden;
    panel.hidden = !open;
    $('#bell').setAttribute('aria-expanded', String(open));
}

/* ----- Applications register ----- */

async function viewApplications(el) {
    const apps = await api('/api/applications');
    S.apps = apps;
    const statuses = [...new Set(apps.map((a) => a.status))];
    let page = 1;

    el.innerHTML = `
    ${crumbs([['applications', 'Applications']])}
    ${pageTitle('Application register', `${plural(apps.length, 'application')} in ${scopeText()}`,
        `<button class="btn sm" type="button" id="export-apps">${icon('download')}Export CSV</button>`)}
    ${card('All applications', `
      <div class="toolbar">
        <label>Search<input id="f-q" type="search" placeholder="Applicant name or application number"></label>
        <label>Status<select id="f-status"><option value="">All statuses</option>
          ${statuses.map((s) => `<option value="${esc(s)}">${esc((STATUS[s] || [s])[0])}</option>`).join('')}</select></label>
      </div>
      <div id="apps-table"></div>
      <div class="pager" id="apps-pager"></div>`, { ic: 'file' })}`;

    const filtered = () => {
        const q = $('#f-q').value.trim().toLowerCase();
        const st = $('#f-status').value;
        return apps.filter((a) => (!st || a.status === st)
            && (!q || a.applicationNumber.toLowerCase().includes(q) || benName(a.beneficiaryId).toLowerCase().includes(q)))
            .sort((a, b) => b.id - a.id);
    };

    const draw = () => {
        const rows = filtered();
        const pages = Math.max(1, Math.ceil(rows.length / PAGE_SIZE));
        page = Math.min(page, pages);
        const slice = rows.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE);
        $('#apps-table').innerHTML = table(
            [{ label: 'S.No.', cls: 'sno' }, 'Application No.', 'Applicant', 'Scheme', 'District', { label: 'Amount (₹)', cls: 'num' }, 'Submitted on', 'Status', { label: 'Action', cls: 'actions-cell' }],
            slice.map((a, i) => `<tr>
        <td class="sno">${(page - 1) * PAGE_SIZE + i + 1}</td>
        <td class="strong nowrap">${esc(a.applicationNumber)}</td>
        <td>${esc(benName(a.beneficiaryId))}</td>
        <td>${esc(schemeName(a.schemeId))}</td>
        <td>${esc(districtName(a.districtId))}</td>
        <td class="num">${money(a.amountRequested)}</td>
        <td class="nowrap">${date(a.submittedAt)}</td>
        <td>${chip(a.status)}</td>
        <td class="actions-cell"><button class="btn sm" type="button" data-open="${a.id}" data-from="applications">View file</button></td>
      </tr>`).join(''),
            'No applications match the selected filters.',
        );
        $('#apps-pager').innerHTML = `<span>Showing ${rows.length ? (page - 1) * PAGE_SIZE + 1 : 0} to ${Math.min(page * PAGE_SIZE, rows.length)} of ${rows.length}</span>
      <span class="pages">
        <button class="btn sm" type="button" data-page="prev" ${page <= 1 ? 'disabled' : ''}>Previous</button>
        <button class="btn sm" type="button" data-page="next" ${page >= pages ? 'disabled' : ''}>Next</button>
      </span>`;
    };

    $('#f-q').addEventListener('input', () => { page = 1; draw(); });
    $('#f-status').addEventListener('change', () => { page = 1; draw(); });
    $('#apps-pager').addEventListener('click', (e) => {
        const b = e.target.closest('[data-page]');
        if (!b) return;
        page += b.dataset.page === 'next' ? 1 : -1;
        draw();
    });
    $('#export-apps').addEventListener('click', () => downloadCsv(`applications_${new Date().toISOString().slice(0, 10)}.csv`,
        ['Application No.', 'Applicant', 'Scheme', 'District', 'Amount', 'Land (acres)', 'Submitted on', 'Status'],
        filtered().map((a) => [a.applicationNumber, benName(a.beneficiaryId), schemeName(a.schemeId), districtName(a.districtId),
            a.amountRequested, a.landAreaAcres ?? '', date(a.submittedAt), (STATUS[a.status] || [a.status])[0]])));
    draw();
}

/* ----- Field officer: visits ----- */

async function viewVisits(el) {
    const [tasks, apps] = await Promise.all([api('/api/verification/tasks?status=PENDING'), api('/api/applications')]);
    S.apps = apps;
    S.tasks = new Map(tasks.map((t) => [t.id, t]));
    const byId = new Map(apps.map((a) => [a.id, a]));
    const overdue = tasks.filter((t) => t.overdue).length;
    const fast = tasks.filter((t) => t.priority === 'HIGH').length;

    const rows = tasks.map((t, i) => {
        const a = byId.get(t.applicationId);
        const b = a && S.beneficiaries.get(a.beneficiaryId);
        return `<tr>
      <td class="sno">${i + 1}</td>
      <td class="strong nowrap">${esc(a?.applicationNumber || `#${t.applicationId}`)}${t.priority === 'HIGH' ? '<span class="flag warn">Fast track</span>' : ''}</td>
      <td>${esc(b?.fullName || '—')}</td>
      <td>${esc(b?.addressLine || '—')}</td>
      <td class="num">${acres(a?.landAreaAcres)}</td>
      <td class="nowrap">${t.overdue ? `<span class="chip bad">Overdue: ${date(t.dueDate)}</span>` : date(t.dueDate)}</td>
      <td class="actions-cell"><button class="btn primary sm" type="button" data-go="report" data-task="${t.id}">${icon('pin')}File report</button></td>
    </tr>`;
    }).join('');

    el.innerHTML = `
    ${crumbs([['visits', 'Field visits']])}
    ${pageTitle('Field verification', `Site visits assigned to ${scopeText()}, earliest due first`)}
    <div class="kpis">
      ${kpi({ ic: 'pin', label: 'Visits pending', value: tasks.length })}
      ${kpi({ ic: 'alert', label: 'Overdue visits', value: overdue, tone: overdue ? 'bad' : 'ok', foot: overdue ? 'Visit these first' : 'All within time' })}
      ${kpi({ ic: 'clock', label: 'Fast-track visits', value: fast, tone: 'saffron', foot: 'High eligibility score' })}
    </div>
    ${card('Pending site visits', table(
        [{ label: 'S.No.', cls: 'sno' }, 'Application No.', 'Applicant', 'Address', { label: 'Land claimed', cls: 'num' }, 'Visit due by', { label: 'Action', cls: 'actions-cell' }],
        rows, 'No site visits are pending. New visits appear after the district scores an application.',
    ), { count: tasks.length, ic: 'pin' })}`;
}

async function viewReport(el, { task }) {
    if (!S.tasks.size) {
        const tasks = await api('/api/verification/tasks?status=PENDING');
        S.tasks = new Map(tasks.map((t) => [t.id, t]));
        S.apps = await api('/api/applications');
    }
    const t = S.tasks.get(Number(task));
    if (!t) { go('visits'); return; }
    const a = S.apps.find((x) => x.id === t.applicationId);
    const b = a && S.beneficiaries.get(a.beneficiaryId);

    el.innerHTML = `
    ${crumbs([['visits', 'Field visits'], ['report', 'Field verification report']])}
    ${pageTitle('Field verification report', `Application ${esc(a?.applicationNumber || '')}`)}
    <div class="two-col">
      ${card('Applicant details (as submitted)', `<div class="card-body">
        <dl class="details">
          <div><dt>Applicant</dt><dd>${esc(b?.fullName || '—')}</dd></div>
          <div><dt>Address</dt><dd>${esc(b?.addressLine || '—')}</dd></div>
          <div><dt>Land claimed</dt><dd>${acres(a?.landAreaAcres)}</dd></div>
          <div><dt>Amount requested</dt><dd>${money(a?.amountRequested)}</dd></div>
          <div><dt>Visit due by</dt><dd>${date(t.dueDate)}</dd></div>
          <div><dt>Priority</dt><dd>${t.priority === 'HIGH' ? 'Fast track' : 'Normal'}</dd></div>
        </dl></div>`, { ic: 'file' })}

      ${card('Record your findings', `<div class="card-body">
        <form id="report-form" class="form" data-task="${t.id}" novalidate>
          <div class="form-grid">
            <label><span class="req">Latitude</span><input name="gpsLatitude" type="number" step="0.000001" min="-90" max="90" required></label>
            <label><span class="req">Longitude</span><input name="gpsLongitude" type="number" step="0.000001" min="-180" max="180" required></label>
          </div>
          <div><button class="btn sm" type="button" data-action="locate">${icon('pin')}Capture current location</button></div>
          <label>Land measured on site (acres)<input name="verifiedLandAcres" type="number" step="0.01" min="0"></label>
          <label><span class="req">Observations</span><textarea name="findings" rows="5" maxlength="1000" required placeholder="Describe what you verified on site: land, documents, assets, neighbours’ statements."></textarea></label>
          <label class="check"><input type="checkbox" name="contradictsClaim">The site does not match what the applicant declared</label>
          ${alertBox('info', 'If the measured land differs from the claim, the application is flagged for the District Officer automatically. The District Officer takes the final decision.')}
          <p class="form-error" data-error></p>
          <div class="form-actions">
            <button class="btn primary" type="submit">${icon('check')}Submit report</button>
            <button class="btn" type="button" data-go="visits">Cancel</button>
          </div>
        </form></div>`, { ic: 'pin' })}
    </div>`;
}

/* ----- District officer: work queue ----- */

async function viewReview(el) {
    const apps = await api('/api/applications');
    S.apps = apps;
    const toScore = apps.filter((a) => a.status === 'SUBMITTED');
    const toDecide = apps.filter((a) => a.status === 'DISTRICT_REVIEW');
    const approved = apps.filter((a) => a.status === 'APPROVED');

    const reports = await Promise.all(toDecide.map((a) => tryApi(`/api/applications/${a.id}/verification-report`)));
    const flagged = new Set(toDecide.filter((a, i) => reports[i]?.contradictsClaim).map((a) => a.id));

    const extra = await Promise.all(approved.map(async (a) => ({
        app: a,
        subs: (await tryApi(`/api/applications/${a.id}/submissions`)) || [],
        inst: (await tryApi(`/api/applications/${a.id}/installments`)) || [],
    })));
    const proofs = extra.flatMap((x) => x.subs.filter((s) => s.status === 'SUBMITTED')
        .map((s) => ({ sub: s, app: x.app, inst: x.inst.find((i) => i.id === s.installmentId) })));
    const suspended = extra.flatMap((x) => x.inst.filter((i) => i.status === 'SUSPENDED').map((i) => ({ inst: i, app: x.app })));

    const decideRows = toDecide.map((a, i) => `<tr>
    <td class="sno">${i + 1}</td>
    <td class="strong nowrap">${esc(a.applicationNumber)}${flagged.has(a.id) ? '<span class="flag bad">Mismatch</span>' : ''}</td>
    <td>${esc(benName(a.beneficiaryId))}</td>
    <td class="num">${money(a.amountRequested)}</td>
    <td class="nowrap">${date(a.submittedAt)}</td>
    <td class="actions-cell"><button class="btn primary sm" type="button" data-open="${a.id}" data-from="review">Examine and decide</button></td>
  </tr>`).join('');

    const proofRows = proofs.map(({ sub, app, inst }, i) => `<tr>
    <td class="sno">${i + 1}</td>
    <td class="strong nowrap">${esc(app.applicationNumber)}</td>
    <td>${esc(benName(app.beneficiaryId))}</td>
    <td>${inst ? `Instalment ${inst.installmentNo} (${money(inst.amount)})` : '—'}</td>
    <td>${esc(sub.documentRef)}</td>
    <td class="nowrap">${dateTime(sub.submittedAt)}</td>
    <td class="actions-cell"><button class="btn primary sm" type="button" data-open="${app.id}" data-from="review" data-tab="payments">Verify proof</button></td>
  </tr>`).join('');

    const suspendedRows = suspended.map(({ inst, app }, i) => `<tr>
    <td class="sno">${i + 1}</td>
    <td class="strong nowrap">${esc(app.applicationNumber)}</td>
    <td>${esc(benName(app.beneficiaryId))}</td>
    <td>Instalment ${inst.installmentNo} (${money(inst.amount)})</td>
    <td class="nowrap"><span class="chip bad">${date(inst.dueDate)}</span></td>
    <td class="actions-cell"><button class="btn sm" type="button" data-open="${app.id}" data-from="review" data-tab="payments">View file</button></td>
  </tr>`).join('');

    const scoreRows = toScore.map((a, i) => `<tr>
    <td class="sno">${i + 1}</td>
    <td class="strong nowrap">${esc(a.applicationNumber)}</td>
    <td>${esc(benName(a.beneficiaryId))}</td>
    <td class="num">${money(a.amountRequested)}</td>
    <td class="nowrap">${date(a.submittedAt)}</td>
    <td class="actions-cell">
      <button class="btn sm" type="button" data-open="${a.id}" data-from="review">View</button>
      <button class="btn primary sm" type="button" data-action="score" data-app="${a.id}">Run scoring</button>
    </td>
  </tr>`).join('');

    el.innerHTML = `
    ${crumbs([['review', 'Work queue']])}
    ${pageTitle('District work queue', `Items waiting for your action in ${scopeText()}`)}
    <div class="kpis">
      ${kpi({ ic: 'inbox', label: 'Awaiting your decision', value: toDecide.length, tone: toDecide.length ? 'warn' : '' })}
      ${kpi({ ic: 'alert', label: 'Field mismatches', value: flagged.size, tone: flagged.size ? 'bad' : 'ok', foot: 'Field report differs from claim' })}
      ${kpi({ ic: 'file', label: 'Proofs to verify', value: proofs.length, tone: proofs.length ? 'warn' : '' })}
      ${kpi({ ic: 'pause', label: 'Suspended payments', value: suspended.length, tone: suspended.length ? 'bad' : 'ok', foot: 'Missed proof deadline' })}
      ${kpi({ ic: 'plus', label: 'New, not yet scored', value: toScore.length })}
    </div>
    <div class="stack">
      ${card('Decision pending after field verification', table(
        [{ label: 'S.No.', cls: 'sno' }, 'Application No.', 'Applicant', { label: 'Amount (₹)', cls: 'num' }, 'Submitted on', { label: 'Action', cls: 'actions-cell' }],
        decideRows, 'No applications are waiting for your decision.'), { count: toDecide.length, ic: 'inbox' })}
      ${card('Proof of utilisation to verify', table(
        [{ label: 'S.No.', cls: 'sno' }, 'Application No.', 'Applicant', 'For', 'Document', 'Received on', { label: 'Action', cls: 'actions-cell' }],
        proofRows, 'No proofs are waiting for verification.'), { count: proofs.length, ic: 'file' })}
      ${suspended.length ? card('Payments suspended for missed deadlines', `${table(
            [{ label: 'S.No.', cls: 'sno' }, 'Application No.', 'Applicant', 'Instalment', 'Deadline missed', { label: 'Action', cls: 'actions-cell' }],
            suspendedRows)}<div class="card-body">${alertBox('warn', 'The system only flags a missed deadline. Release resumes when you accept a proof, so a genuine delay (flood, illness) can still be accepted.')}</div>`,
        { count: suspended.length, ic: 'pause' }) : ''}
      ${card('New applications to score', table(
        [{ label: 'S.No.', cls: 'sno' }, 'Application No.', 'Applicant', { label: 'Amount (₹)', cls: 'num' }, 'Submitted on', { label: 'Action', cls: 'actions-cell' }],
        scoreRows, 'No new applications.'), { count: toScore.length, ic: 'plus' })}
    </div>`;
}

/* ----- Budget utilisation bar ----- */

function budgetBar(b) {
    const total = Number(b.allocated) || 0;
    const pct = (v) => (total > 0 ? (Number(v) / total) * 100 : 0);
    const used = pct(Number(b.disbursed) + Number(b.committed) + Number(b.reserved));
    return `<div class="budget">
    <div class="top"><strong>${esc(districtName(b.districtId))}</strong><span>Allocated ${money(b.allocated)}, ${used.toFixed(1)}% in use</span></div>
    <div class="ubar" role="img" aria-label="${esc(districtName(b.districtId))}: ${money(b.disbursed)} disbursed, ${money(b.committed)} sanctioned, ${money(b.reserved)} held, ${money(b.available)} available">
      <i class="paid" style="width:${pct(b.disbursed)}%"></i>
      <i class="committed" style="width:${pct(b.committed)}%"></i>
      <i class="held" style="width:${pct(b.reserved)}%"></i>
    </div>
    <div class="legend">
      <span><i style="background:var(--ok)"></i>Disbursed <b>${money(b.disbursed)}</b></span>
      <span><i style="background:var(--indigo-700)"></i>Sanctioned, not yet paid <b>${money(b.committed)}</b></span>
      <span><i style="background:repeating-linear-gradient(135deg,var(--saffron) 0 3px,#fbc08f 3px 6px)"></i>Held for finance review <b>${money(b.reserved)}</b></span>
      <span><i style="background:var(--muted-bg);border:1px solid var(--border)"></i>Available <b>${money(b.available)}</b></span>
    </div>
  </div>`;
}

async function districtBudgets(apps) {
    const ids = [...new Set([...apps.map((a) => a.schemeId), ...S.schemes.map((s) => s.id)])];
    const lists = await Promise.all(ids.map((id) => tryApi(`/api/schemes/${id}/budgets`)));
    return lists.flat().filter(Boolean).filter((b) => !S.user.districtId || b.districtId === S.user.districtId);
}

/* ----- Finance: pending sanction ----- */

async function viewFinance(el) {
    const apps = await api('/api/applications');
    S.apps = apps;
    const waiting = apps.filter((a) => a.status === 'FINANCE_REVIEW');
    const budgets = await districtBudgets(apps);
    const sum = (k) => budgets.reduce((s, b) => s + Number(b[k]), 0);
    const waitingAmt = waiting.reduce((s, a) => s + Number(a.amountRequested), 0);

    const rows = waiting.map((a, i) => `<tr>
    <td class="sno">${i + 1}</td>
    <td class="strong nowrap">${esc(a.applicationNumber)}</td>
    <td>${esc(benName(a.beneficiaryId))}</td>
    <td>${esc(districtName(a.districtId))}</td>
    <td class="num">${money(a.amountRequested)}</td>
    <td class="nowrap">${date(a.submittedAt)}</td>
    <td class="actions-cell"><button class="btn primary sm" type="button" data-open="${a.id}" data-from="finance">Examine and sanction</button></td>
  </tr>`).join('');

    el.innerHTML = `
    ${crumbs([['finance', 'Pending sanction']])}
    ${pageTitle('Pending financial sanction', `Applications approved by the District Officer in ${scopeText()}`)}
    <div class="kpis">
      ${kpi({ ic: 'inbox', label: 'Awaiting sanction', value: waiting.length, tone: waiting.length ? 'warn' : '', foot: `${money(waitingAmt)} requested` })}
      ${kpi({ ic: 'rupee', label: 'Available budget', value: lakh(sum('available')), tone: 'ok', foot: `of ${lakh(sum('allocated'))} allocated` })}
      ${kpi({ ic: 'clock', label: 'Sanctioned, not yet paid', value: money(sum('committed')) })}
      ${kpi({ ic: 'wallet', label: 'Disbursed to date', value: money(sum('disbursed')), tone: 'ok' })}
    </div>
    <div class="stack">
      ${card('Applications awaiting sanction', table(
        [{ label: 'S.No.', cls: 'sno' }, 'Application No.', 'Applicant', 'District', { label: 'Amount (₹)', cls: 'num' }, 'Submitted on', { label: 'Action', cls: 'actions-cell' }],
        rows, 'Nothing is awaiting sanction. Applications appear here after district approval.'), { count: waiting.length, ic: 'inbox' })}
      ${card('Budget position', `<div class="card-body">${budgets.length ? budgets.map(budgetBar).join('') : emptyState('No budget allocated', 'The administrator has not allocated a district budget yet.')}</div>`, { ic: 'chart' })}
    </div>`;
}

/* ----- Finance: release payments ----- */

async function viewPayments(el) {
    const apps = await api('/api/applications');
    S.apps = apps;
    const approved = apps.filter((a) => a.status === 'APPROVED');
    const lists = await Promise.all(approved.map((a) => tryApi(`/api/applications/${a.id}/installments`)));
    const all = approved.flatMap((a, i) => (lists[i] || []).map((x) => ({ app: a, inst: x })));
    const ready = all.filter((r) => r.inst.status === 'READY');
    const paid = all.filter((r) => r.inst.status === 'PAID').sort((x, y) => new Date(y.inst.paidAt) - new Date(x.inst.paidAt));
    const total = ready.reduce((s, r) => s + Number(r.inst.amount), 0);

    const readyRows = ready.map(({ app, inst }, i) => `<tr>
    <td class="sno">${i + 1}</td>
    <td class="strong nowrap">${esc(app.applicationNumber)}</td>
    <td>${esc(benName(app.beneficiaryId))}</td>
    <td>Instalment ${inst.installmentNo} of ${(lists[approved.indexOf(app)] || []).length} (${Number(inst.percentage)}%)</td>
    <td>${esc(CONDITION[inst.releaseCondition] || inst.releaseCondition)}</td>
    <td class="num">${money(inst.amount)}</td>
    <td class="actions-cell">
      <button class="btn sm" type="button" data-open="${app.id}" data-from="payments" data-tab="payments">View</button>
      <button class="btn success sm" type="button" data-action="pay" data-inst="${inst.id}" data-amount="${inst.amount}" data-name="${esc(benName(app.beneficiaryId))}">Release</button>
    </td>
  </tr>`).join('');

    const paidRows = paid.slice(0, 10).map(({ app, inst }, i) => `<tr>
    <td class="sno">${i + 1}</td>
    <td class="nowrap">${dateTime(inst.paidAt)}</td>
    <td class="strong nowrap">${esc(app.applicationNumber)}</td>
    <td>${esc(benName(app.beneficiaryId))}</td>
    <td>Instalment ${inst.installmentNo}${inst.isSimulated || inst.simulated ? ' <span class="chip warn sm" title="Simulated Treasury Payment">SIMULATED</span>' : ''}</td>
    <td class="nowrap">${esc(inst.paymentReference)}</td>
    <td class="num">${money(inst.amount)}</td>
  </tr>`).join('');

    el.innerHTML = `
    ${crumbs([['payments', 'Release payments']])}
    ${pageTitle('Release of instalments', `Instalments cleared for release in ${scopeText()}`)}
    <div class="kpis">
      ${kpi({ ic: 'wallet', label: 'Ready for release', value: ready.length, tone: ready.length ? 'warn' : '', foot: `${money(total)} in total` })}
      ${kpi({ ic: 'check', label: 'Instalments paid', value: paid.length, tone: 'ok', foot: money(paid.reduce((s, r) => s + Number(r.inst.amount), 0)) })}
    </div>
    <div class="stack">
      ${card('Ready for release', table(
        [{ label: 'S.No.', cls: 'sno' }, 'Application No.', 'Beneficiary', 'Instalment', 'Release condition', { label: 'Amount (₹)', cls: 'num' }, { label: 'Action', cls: 'actions-cell' }],
        readyRows, 'No instalment is ready. The first instalment is ready on sanction; later ones after the district verifies proof.'), { count: ready.length, ic: 'wallet' })}
      ${card('Recent payments (treasury)', table(
        [{ label: 'S.No.', cls: 'sno' }, 'Paid on', 'Application No.', 'Beneficiary', 'Instalment', 'Treasury reference', { label: 'Amount (₹)', cls: 'num' }],
        paidRows, 'No payments made yet.'), { ic: 'check' })}
    </div>`;
}

/* ----- Dashboard ----- */

async function viewDashboard(el) {
    if (!S.schemes.length) {
        el.innerHTML = `${crumbs([['dashboard', 'Dashboard']])}${pageTitle('Scheme dashboard', '')}${emptyState('No schemes', 'Create a scheme to see its dashboard.')}`;
        return;
    }
    const sid = S.dashScheme || S.schemes[0].id;
    const d = await api(`/api/analytics/schemes/${sid}`);

    const picker = S.schemes.length > 1
        ? `<label style="min-width:220px">Scheme<select id="scheme-pick">${S.schemes.map((s) => `<option value="${s.id}" ${s.id === sid ? 'selected' : ''}>${esc(s.name || s.code)}</option>`).join('')}</select></label>`
        : '';
    const tools = `${has('ADMINISTRATOR') ? `<button class="btn sm" type="button" data-action="overdue">${icon('clock')}Run deadline check</button>` : ''}
    <button class="btn sm" type="button" data-action="print">${icon('print')}Print</button>`;

    const totalApps = d.applicationsByStatus.reduce((s, r) => s + r.count, 0);
    const maxStatus = Math.max(1, ...d.applicationsByStatus.map((r) => r.count));
    const dist = d.applicationsByStatus.map((r) => `
    <div class="dist-row"><span>${esc((STATUS[r.key] || [r.key])[0])}</span>
      <span class="track"><i style="width:${(r.count / maxStatus) * 100}%"></i></span><span class="n">${r.count}</span></div>`).join('');

    el.innerHTML = `
    ${crumbs([['dashboard', 'Dashboard']])}
    ${pageTitle(schemeName(sid), `Fund utilisation and compliance for ${has('ADMINISTRATOR') ? 'all districts' : scopeText()}`, picker + tools)}
    <div class="kpis">
      ${kpi({ ic: 'rupee', label: 'Total allocated', value: lakh(d.totalAllocated), foot: `${plural(d.districts.length, 'district')}` })}
      ${kpi({ ic: 'wallet', label: 'Disbursed', value: lakh(d.totalDisbursed), tone: 'ok', foot: `${Number(d.utilizationPercent)}% utilisation` })}
      ${kpi({ ic: 'file', label: 'Applications', value: totalApps })}
      ${kpi({ ic: 'clock', label: 'Avg. time to sanction', value: d.avgApprovalDays == null ? '—' : `${Number(d.avgApprovalDays)} days`, foot: 'Submission to finance sanction' })}
      ${kpi({ ic: 'file', label: 'Proofs to verify', value: d.pendingProofReviews, tone: d.pendingProofReviews ? 'warn' : 'ok' })}
      ${kpi({ ic: 'pin', label: 'Overdue field visits', value: d.overdueFieldVisits, tone: d.overdueFieldVisits ? 'bad' : 'ok' })}
    </div>
    <div class="stack">
      ${card('Alerts requiring action', `<div class="card-body">${d.alerts.length
            ? `<div class="alert-list">${d.alerts.map((a) => alertBox('warn', esc(a))).join('')}</div>`
            : alertBox('ok', 'No alerts. There are no suspended payments, pending proofs, overdue visits or applications on hold.')}</div>`,
        { count: d.alerts.length, ic: 'alert' })}
      ${card('District-wise fund position', `<div class="card-body">${d.districts.length ? d.districts.map(budgetBar).join('') : emptyState('No budget allocated', 'Allocate a district budget to see utilisation.')}</div>`, { ic: 'chart' })}
      <div class="two-col">
        ${card('Applications by stage', `<div class="card-body">${d.applicationsByStatus.length ? `<div class="dist">${dist}</div>` : emptyState('No applications', 'Applications will appear here once submitted.')}</div>`, { ic: 'file' })}
        ${card('Applications by social category', table(
        ['Category', { label: 'Applications', cls: 'num' }, { label: 'Amount requested (₹)', cls: 'num' }],
        d.applicationsByCategory.map((r) => `<tr><td class="strong">${esc(r.key)}</td><td class="num">${r.count}</td><td class="num">${money(r.amount)}</td></tr>`).join(''),
        'No applications yet.'), { ic: 'users' })}
      </div>
      ${card('Instalment status', table(
        ['Status', { label: 'Instalments', cls: 'num' }, { label: 'Amount (₹)', cls: 'num' }],
        d.installmentsByStatus.map((r) => `<tr><td>${chip(r.key)}</td><td class="num">${r.count}</td><td class="num">${money(r.amount)}</td></tr>`).join(''),
        'No payment schedules yet.'), { ic: 'wallet' })}
    </div>`;

    const pick = $('#scheme-pick');
    if (pick) pick.addEventListener('change', () => { S.dashScheme = Number(pick.value); reload(); });
}

/* ----- New registration ----- */

async function viewRegister(el) {
    const locked = S.user.districtId;
    const districtOptions = Object.entries(DISTRICTS)
        .filter(([id]) => !locked || Number(id) === locked)
        .map(([id, name]) => `<option value="${id}">${esc(name)}</option>`).join('');
    const bens = [...S.beneficiaries.values()]
        .filter((b) => !locked || b.districtId === locked)
        .sort((a, b) => a.fullName.localeCompare(b.fullName));
    const preselect = S.params.ben;

    el.innerHTML = `
    ${crumbs([['register', 'New registration']])}
    ${pageTitle('New registration', 'Register a beneficiary once, then submit an application under a scheme')}
    <ol class="dots" aria-label="Registration steps">
      <li class="${preselect ? 'done' : 'on'}"><span>${preselect ? '✓' : '1'}</span>Beneficiary details</li>
      <li class="${preselect ? 'on' : ''}"><span>2</span>Scheme application</li>
      <li><span>3</span>Scoring and verification</li>
    </ol>
    <div class="two-col">
      ${card('Step 1: Beneficiary registration', `<div class="card-body">
        <form id="ben-form" class="form" novalidate>
          <label><span class="req">Full name (as in ID)</span><input name="fullName" required maxlength="150"></label>
          <div class="form-grid">
            <label><span class="req">Date of birth</span><input name="dateOfBirth" type="date" required></label>
            <label><span class="req">Gender</span><select name="gender"><option value="FEMALE">Female</option><option value="MALE">Male</option><option value="OTHER">Other</option></select></label>
          </div>
          <div class="form-grid">
            <label><span class="req">Mobile number</span><input name="phone" inputmode="numeric" pattern="[0-9]{10}" maxlength="10" required></label>
            <label>Email<input name="email" type="email" maxlength="150"></label>
          </div>
          <label><span class="req">National ID number</span><input name="nationalId" inputmode="numeric" pattern="[0-9]{12}" maxlength="12" required autocomplete="off">
            <span class="hint">12 digits. Stored only as a one-way hash; only the last 4 digits are shown afterwards.</span></label>
          <label><span class="req">Address</span><input name="addressLine" required maxlength="255"></label>
          <div class="form-grid">
            <label><span class="req">District</span><select name="districtId">${districtOptions}</select></label>
            <label><span class="req">Social category</span><select name="category"><option>GENERAL</option><option>OBC</option><option>SC</option><option>ST</option></select></label>
          </div>
          <label><span class="req">Annual family income (₹)</span><input name="annualIncome" type="number" min="0" step="1" required></label>
          <p class="form-error" data-error></p>
          <div class="form-actions"><button class="btn primary" type="submit">${icon('check')}Register beneficiary</button></div>
        </form></div>`, { ic: 'users' })}

      ${card('Step 2: Scheme application', `<div class="card-body">
        <form id="app-form" class="form" novalidate>
          <label><span class="req">Beneficiary</span><select name="beneficiaryId" required>
            ${bens.length ? '<option value="">Select beneficiary</option>' : ''}
            ${bens.map((b) => `<option value="${b.id}" ${preselect === b.id ? 'selected' : ''}>${esc(b.fullName)} (ID ${esc(b.maskedNationalId)})</option>`).join('') || '<option value="">Register a beneficiary first</option>'}
          </select></label>
          <label><span class="req">Scheme</span><select name="schemeId" required>${S.schemes.map((s) => `<option value="${s.id}">${esc(s.name || s.code)}</option>`).join('')}</select></label>
          <div class="form-grid">
            <label><span class="req">Amount requested (₹)</span><input name="amountRequested" type="number" min="1" step="1" required></label>
            <label>Land owned (acres)<input name="landAreaAcres" type="number" min="0" step="0.01"></label>
          </div>
          ${alertBox('info', 'A beneficiary can hold only one open application per scheme. A rejected application can be re-applied.')}
          <p class="form-error" data-error></p>
          <div class="form-actions"><button class="btn primary" type="submit">${icon('check')}Submit application</button></div>
        </form></div>`, { ic: 'file' })}
    </div>`;
}

/* =====================================================================
   Application file
   ===================================================================== */

const STAGES = ['Submitted', 'Eligibility scored', 'Field verified', 'District approved', 'Finance sanctioned', 'Fully disbursed'];

function stageState(app, history, installments) {
    const reached = new Set(history.map((h) => h.toStatus));
    const allPaid = installments.length > 0 && installments.every((i) => i.status === 'PAID');
    const doneUpTo = {
        SUBMITTED: 0, ELIGIBILITY_SCORED: 1, FIELD_VERIFICATION: 1, DISTRICT_REVIEW: 2,
        FINANCE_REVIEW: 3, APPROVED: allPaid ? 5 : 4, ON_HOLD: 3, RETURNED_FOR_CORRECTION: 2,
    }[app.status];
    if (app.status === 'REJECTED') {
        const stop = reached.has('FINANCE_REVIEW') ? 4 : reached.has('DISTRICT_REVIEW') ? 3 : 1;
        return { done: stop - 1, current: -1, stopped: stop };
    }
    if (app.status === 'ON_HOLD') return { done: 3, current: -1, stopped: 4 };
    if (app.status === 'RETURNED_FOR_CORRECTION') return { done: 2, current: -1, stopped: 3 };
    const done = doneUpTo ?? 0;
    return { done, current: done >= 5 ? -1 : done + 1, stopped: -1 };
}

async function viewFile(el, { id, from = 'applications', tab = 'overview' }) {
    const base = `/api/applications/${id}`;
    const [app, history, assessment, report, reviews, installments, submissions] = await Promise.all([
        api(base), tryApi(`${base}/history`), tryApi(`${base}/assessment`), tryApi(`${base}/verification-report`),
        tryApi(`${base}/reviews`), tryApi(`${base}/installments`), tryApi(`${base}/submissions`),
    ]);
    S.file = { app, history: history || [], assessment, report, reviews: reviews || [], installments: installments || [], submissions: submissions || [], from };
    S.tab = tab;

    const b = S.beneficiaries.get(app.beneficiaryId);
    const st = stageState(app, S.file.history, S.file.installments);
    const fromLabel = (navItems().find(([k]) => k === from) || ['applications', 'Applications'])[1];
    const paid = S.file.installments.filter((i) => i.status === 'PAID').reduce((s, i) => s + Number(i.amount), 0);

    el.innerHTML = `
    ${crumbs(from === 'home' ? [['file', app.applicationNumber]] : [[from, fromLabel], ['file', app.applicationNumber]])}
    <section class="file-hero">
      <span class="corner">${icon('file')}</span>
      <div class="file-head">
        <div>
          <p class="ref">Application No. <strong>${esc(app.applicationNumber)}</strong></p>
          <h1>${esc(b?.fullName || benName(app.beneficiaryId))}</h1>
          <div class="meta-line">${chip(app.status)}<span>${esc(schemeName(app.schemeId))}</span><span>${esc(districtName(app.districtId))}</span>
            ${report?.contradictsClaim ? '<span class="flag bad">Field mismatch</span>' : ''}</div>
        </div>
        <div class="tools">
          <button class="btn quiet sm" type="button" data-go="${from}">${icon('back')}Back</button>
          <button class="btn quiet sm" type="button" data-action="print">${icon('print')}Print file</button>
        </div>
      </div>
      <ol class="progress" aria-label="Application progress">
        ${STAGES.map((s, i) => `<li class="${i <= st.done ? 'done' : i === st.current ? 'current' : i === st.stopped ? 'stopped' : ''}">${esc(s)}</li>`).join('')}
      </ol>
    </section>

    <div class="kpis">
      ${kpi({ ic: 'rupee', label: 'Amount requested', value: money(app.amountRequested) })}
      ${kpi({ ic: 'wallet', label: 'Disbursed so far', value: money(paid), tone: paid ? 'ok' : '' })}
      ${kpi({ ic: 'chart', label: 'Eligibility score', value: assessment ? `${Number(assessment.totalScore)} / 100` : '—', foot: assessment ? esc(ROUTING[assessment.routing] || assessment.routing) : 'Not scored yet' })}
      ${kpi({ ic: 'clock', label: 'Submitted on', value: date(app.submittedAt) })}
    </div>

    ${actionPanel(app)}

    <div class="tab-wrap">
      <div class="tabs" role="tablist">
        ${[['overview', 'Applicant and application'], ['eligibility', 'Eligibility'], ['field', 'Field verification'], ['payments', 'Disbursement'], ['audit', 'Audit trail']]
        .map(([k, l]) => `<button type="button" role="tab" data-tab="${k}" aria-selected="${k === S.tab}">${esc(l)}</button>`).join('')}
      </div>
      <div class="tab-panel" id="tab-panel" role="tabpanel"></div>
    </div>`;

    drawTab();
}

function drawTab() {
    const f = S.file;
    const panel = $('#tab-panel');
    document.querySelectorAll('.tabs [data-tab]').forEach((b) => b.setAttribute('aria-selected', String(b.dataset.tab === S.tab)));
    panel.innerHTML = { overview: tabOverview, eligibility: tabEligibility, field: tabField, payments: tabPayments, audit: tabAudit }[S.tab](f);
}

function actionPanel(app) {
    const reason = (ph) => `<label><span class="req">Remarks (recorded in the audit trail)</span><textarea name="comment" rows="3" maxlength="400" required placeholder="${esc(ph)}"></textarea></label>`;
    const panel = (title, body) => `<section class="action-panel"><div class="card-head"><div class="title"><h2>${icon('alert')}${esc(title)}</h2></div></div><div class="card-body">${body}</div></section>`;

    if (has('DISTRICT_OFFICER') && app.status === 'SUBMITTED') {
        return panel('Action required: eligibility scoring', `<p style="margin-bottom:12px">Apply the scheme rules to this application. If it passes, a field verification task is created automatically.</p>
      <button class="btn primary" type="button" data-action="score" data-app="${app.id}">${icon('chart')}Run eligibility scoring</button>`);
    }
    if (has('DISTRICT_OFFICER') && app.status === 'DISTRICT_REVIEW') {
        return panel('Action required: district decision', `<form class="form" data-form="review" data-app="${app.id}" novalidate>
      <p>Check the <strong>Field verification</strong> tab before deciding. Approving holds ${money(app.amountRequested)} from the district budget and sends the file to Finance.</p>
      ${reason('Example: Field report confirms 3.2 acres, above the 2 acre minimum. Eligible.')}
      <p class="form-error" data-error></p>
      <div class="form-actions">
        <button class="btn primary" type="submit" value="APPROVE">${icon('check')}Approve and forward to Finance</button>
        <button class="btn" type="submit" value="RETURN">Return for correction</button>
        <button class="btn danger" type="submit" value="REJECT">Reject</button>
      </div></form>`);
    }
    if (has('FINANCE_APPROVER') && app.status === 'FINANCE_REVIEW') {
        return panel('Action required: financial sanction', `<form class="form" data-form="finance" data-app="${app.id}" novalidate>
      <p>Sanctioning commits ${money(app.amountRequested)} and creates the instalment schedule.</p>
      ${alertBox('info', 'Separation of duties: if you reviewed this file at district level, the system will not allow you to sanction it.', 'shield')}
      ${reason('Example: Budget verified. Documents in order. Sanctioned.')}
      <p class="form-error" data-error></p>
      <div class="form-actions">
        <button class="btn success" type="submit" value="APPROVE">${icon('check')}Sanction and commit funds</button>
        <button class="btn danger" type="submit" value="REJECT">Reject and release held budget</button>
      </div></form>`);
    }
    if (app.status === 'ON_HOLD') {
        return alertBox('bad', '<strong>On hold.</strong> The district officer approved this application, but the district budget did not have enough available funds. It needs a budget decision by the administrator.');
    }
    if (app.status === 'RETURNED_FOR_CORRECTION') {
        return alertBox('warn', '<strong>Returned for correction.</strong> See the remarks in the Audit trail tab.');
    }
    return '';
}

function tabOverview({ app }) {
    const b = S.beneficiaries.get(app.beneficiaryId) || {};
    return `<div class="stack">
    <div><h3 style="margin-bottom:10px">Applicant details</h3>
    <dl class="details">
      <div><dt>Full name</dt><dd>${esc(b.fullName || '—')}</dd></div>
      <div><dt>National ID</dt><dd>${esc(b.maskedNationalId || '—')}</dd></div>
      <div><dt>Gender</dt><dd>${esc(b.gender ? b.gender[0] + b.gender.slice(1).toLowerCase() : '—')}</dd></div>
      <div><dt>Date of birth</dt><dd>${date(b.dateOfBirth)}</dd></div>
      <div><dt>Mobile</dt><dd>${esc(b.phone || '—')}</dd></div>
      <div><dt>Social category</dt><dd>${esc(b.category || '—')}</dd></div>
      <div><dt>Annual family income</dt><dd>${money(b.annualIncome)}</dd></div>
      <div><dt>Address</dt><dd>${esc(b.addressLine || '—')}</dd></div>
    </dl></div>
    <div><h3 style="margin-bottom:10px">Application details</h3>
    <dl class="details">
      <div><dt>Application No.</dt><dd>${esc(app.applicationNumber)}</dd></div>
      <div><dt>Scheme</dt><dd>${esc(schemeName(app.schemeId))} (version ${app.schemeVersion})</dd></div>
      <div><dt>District</dt><dd>${esc(districtName(app.districtId))}</dd></div>
      <div><dt>Amount requested</dt><dd>${money(app.amountRequested)}</dd></div>
      <div><dt>Land declared</dt><dd>${acres(app.landAreaAcres)}</dd></div>
      <div><dt>Submitted on</dt><dd>${dateTime(app.submittedAt)}</dd></div>
    </dl></div>
  </div>`;
}

function tabEligibility({ assessment: a }) {
    if (!a) return emptyState('Not scored yet', 'The District Officer runs eligibility scoring after the application is submitted.', 'chart');
    const score = Number(a.totalScore);
    const rows = (a.criteria || []).map((c, i) => `<tr>
    <td class="sno">${i + 1}</td>
    <td class="strong">${esc(c.name)}</td>
    <td>${c.type === 'KNOCKOUT' ? 'Mandatory' : 'Weighted'}</td>
    <td>${c.type === 'KNOCKOUT' ? (c.passed ? '<span class="chip ok">Met</span>' : '<span class="chip bad">Not met</span>') : '—'}</td>
    <td class="num">${c.type === 'KNOCKOUT' ? '—' : `${Number(c.pointsEarned)} / ${c.maxPoints}`}</td>
  </tr>`).join('');
    return `<div class="score-box">
      <div class="score-ring" style="background:conic-gradient(var(--indigo-700) ${score * 3.6}deg, var(--muted-bg) 0)"><span>${score}</span></div>
      <div><p><strong>${esc(ROUTING[a.routing] || a.routing)}</strong></p>
        <p class="hint">Scored on ${dateTime(a.assessedAt)} using scheme rules version ${a.schemeVersion}. ${a.knockoutPassed ? 'All mandatory conditions met.' : 'A mandatory condition was not met.'}</p></div>
    </div>
    ${table([{ label: 'S.No.', cls: 'sno' }, 'Criterion', 'Type', 'Result', { label: 'Points', cls: 'num' }], rows)}`;
}

function tabField({ app, report: r }) {
    if (!r) return emptyState('No field report yet', 'The Field Officer files a report after visiting the site.', 'pin');
    const claimed = r.claimedLandAcres ?? app.landAreaAcres;
    const differs = r.verifiedLandAcres != null && claimed != null && Number(r.verifiedLandAcres) !== Number(claimed);
    return `<div class="stack">
    ${r.contradictsClaim
        ? alertBox('bad', '<strong>The field finding does not match the application.</strong> The District Officer has the final say and must record the reason for the decision.')
        : alertBox('ok', 'The field finding matches the application.')}
    <div class="compare">
      <div><h4>Declared by applicant</h4><span class="big">${acres(claimed)}</span></div>
      <div class="${differs ? 'differs-box' : ''}"><h4>Measured by Field Officer</h4><span class="big ${differs ? 'differs' : ''}">${acres(r.verifiedLandAcres)}</span></div>
    </div>
    <dl class="details">
      <div><dt>GPS location</dt><dd>${Number(r.gpsLatitude).toFixed(5)}, ${Number(r.gpsLongitude).toFixed(5)}
        <a href="https://www.google.com/maps?q=${Number(r.gpsLatitude)},${Number(r.gpsLongitude)}" target="_blank" rel="noopener" style="font-weight:500;margin-left:6px">Open map</a></dd></div>
      <div><dt>Visited on</dt><dd>${dateTime(r.submittedAt)}</dd></div>
    </dl>
    <div><h3 style="margin-bottom:6px">Observations</h3><p>${esc(r.findings)}</p></div>
  </div>`;
}

function tabPayments({ app, installments, submissions }) {
    if (!installments.length) return emptyState('No disbursement schedule yet', 'The instalment schedule is created when Finance sanctions the application.', 'wallet');
    const pendingFor = (id) => submissions.find((s) => s.installmentId === id && s.status === 'SUBMITTED');

    const cards = installments.map((inst, idx) => {
        const pending = pendingFor(inst.id);
        const earlierPaid = installments.slice(0, idx).every((x) => x.status === 'PAID');
        const needsProof = inst.releaseCondition !== 'ON_APPROVAL';
        let body = '';

        if (inst.status === 'PAID') {
            body = `<p class="small">Paid on ${dateTime(inst.paidAt)}. Treasury reference <strong>${esc(inst.paymentReference)}</strong></p>`;
        } else if (inst.status === 'READY' && has('FINANCE_APPROVER')) {
            body = `<div><button class="btn success sm" type="button" data-action="pay" data-inst="${inst.id}" data-amount="${inst.amount}" data-name="${esc(benName(app.beneficiaryId))}">${icon('wallet')}Release ${money(inst.amount)}</button></div>`;
        } else if (inst.status === 'READY') {
            body = '<p class="small">Cleared. Waiting for Finance to release.</p>';
        } else if (pending) {
            body = `<div class="alert info">${icon('file')}<div><strong>Proof received ${dateTime(pending.submittedAt)}:</strong> ${esc(pending.documentRef)}<br>${esc(pending.description)}</div></div>`;
            if (has('DISTRICT_OFFICER')) {
                body += `<form class="form" data-form="verify" data-sub="${pending.id}" data-app="${app.id}" novalidate>
          <label><span class="req">Verification remarks</span><textarea name="comment" rows="2" maxlength="400" required placeholder="Example: Site visit confirms the pump is installed and working."></textarea></label>
          <p class="form-error" data-error></p>
          <div class="form-actions">
            <button class="btn primary sm" type="submit" value="accept">${icon('check')}Accept proof</button>
            <button class="btn danger sm" type="submit" value="reject">Reject proof</button>
          </div></form>`;
            }
        } else if (needsProof && earlierPaid && ['PLANNED', 'SUSPENDED'].includes(inst.status) && (has('FIELD_OFFICER') || has('BENEFICIARY'))) {
            body = `<form class="form" data-form="proof" data-inst="${inst.id}" data-app="${app.id}" novalidate>
        <label><span class="req">Description of proof</span><textarea name="description" rows="2" maxlength="1000" required></textarea></label>
        <label><span class="req">Document reference</span><input name="documentRef" maxlength="255" required placeholder="e.g. UC_signed_GramPanchayat.pdf"></label>
        <p class="form-error" data-error></p>
        <div class="form-actions"><button class="btn primary sm" type="submit">Submit proof</button></div>
      </form>`;
        } else if (inst.status === 'PLANNED') {
            body = `<p class="small">${inst.dueDate ? `Proof due by <strong>${date(inst.dueDate)}</strong>.` : 'Becomes due after the previous instalment is paid.'}</p>`;
        }

        if (inst.status === 'SUSPENDED') {
            body = alertBox('bad', `Proof deadline <strong>${date(inst.dueDate)}</strong> was missed. Release is blocked until the District Officer accepts a proof.`) + body;
        }

        return `<div class="inst ${inst.status}">
      <div class="row1"><span class="amt">Instalment ${inst.installmentNo}: ${money(inst.amount)} <span class="small">(${Number(inst.percentage)}%)</span></span>${inst.isSimulated || inst.simulated ? ' <span class="chip warn sm" title="Simulated Treasury Payment">SIMULATED</span>' : ''}${chip(inst.status)}</div>
      <p class="small">Release condition: ${esc(CONDITION[inst.releaseCondition] || inst.releaseCondition)}</p>
      ${body}
    </div>`;
    }).join('');

    const subRows = submissions.map((s, i) => `<tr>
    <td class="sno">${i + 1}</td><td class="nowrap">${dateTime(s.submittedAt)}</td>
    <td>${esc(s.documentRef)}</td><td>${chip(s.status)}</td><td>${esc(s.reviewComment || '—')}</td></tr>`).join('');

    return `<div class="stack">
    <div class="inst-list">${cards}</div>
    ${submissions.length ? `<div><h3 style="margin-bottom:8px">Proof submissions</h3>${table([{ label: 'S.No.', cls: 'sno' }, 'Received on', 'Document', 'Status', 'Officer remarks'], subRows)}</div>` : ''}
  </div>`;
}

function tabAudit({ history, reviews }) {
    const who = (id) => (id == null ? '<span class="hint">System / before login was enabled</span>' : id === S.user.id ? '<strong>You</strong>' : `Officer ID ${id}`);
    const rows = history.map((h, i) => `<tr>
    <td class="sno">${i + 1}</td>
    <td class="nowrap">${dateTime(h.changedAt)}</td>
    <td>${h.fromStatus === h.toStatus ? '<span class="chip neutral">Update</span>' : chip(h.toStatus)}</td>
    <td>${esc(h.comment || '')}</td>
    <td class="nowrap">${who(h.changedBy)}</td>
  </tr>`).join('');
    const decisions = reviews.map((r, i) => `<tr>
    <td class="sno">${i + 1}</td><td class="nowrap">${dateTime(r.decidedAt)}</td>
    <td>${r.stage === 'FINANCE' ? 'Finance' : 'District'}</td>
    <td>${r.decision === 'APPROVE' ? '<span class="chip ok">Approved</span>' : r.decision === 'REJECT' ? '<span class="chip bad">Rejected</span>' : '<span class="chip warn">Returned</span>'}</td>
    <td>${esc(r.comment)}</td></tr>`).join('');
    return `<div class="stack">
    ${alertBox('info', 'The audit trail is append-only. Entries cannot be edited or deleted, even by an administrator.', 'shield')}
    ${table([{ label: 'S.No.', cls: 'sno' }, 'Date and time', 'Stage', 'Remarks', 'Action by'], rows, 'No history recorded.')}
    ${reviews.length ? `<div><h3 style="margin-bottom:8px">Approval decisions</h3>${table([{ label: 'S.No.', cls: 'sno' }, 'Date and time', 'Level', 'Decision', 'Remarks'], decisions)}</div>` : ''}
  </div>`;
}


/* =====================================================================
   Scheme rules (admin): versioned eligibility + instalment configuration
   ===================================================================== */

const RULE_FIELDS = {
    annualIncome: { label: 'Annual family income (₹)', kind: 'number' },
    landAreaAcres: { label: 'Land owned (acres)', kind: 'number' },
    amountRequested: { label: 'Amount requested (₹)', kind: 'number' },
    category: { label: 'Social category', kind: 'category' },
    firstTime: { label: 'First-time applicant', kind: 'flag' },
};
const KNOCKOUT_OPS = { LT: 'is less than', LTE: 'is at most', GT: 'is more than', GTE: 'is at least' };
const WEIGHTED_OPS = { LOWER_BETTER: 'lower is better (zero points at)', HIGHER_BETTER: 'higher is better (full points at)' };
const CATEGORY_LIST = ['GENERAL', 'OBC', 'SC', 'ST'];

const RULE_TEMPLATE = () => ({
    criteria: [
        { name: 'Annual income below 2.5 lakh', type: 'KNOCKOUT', field: 'annualIncome', operator: 'LT', value: 250000, categories: [], maxPoints: null },
        { name: 'Land ownership 2 acres or more', type: 'KNOCKOUT', field: 'landAreaAcres', operator: 'GTE', value: 2, categories: [], maxPoints: null },
        { name: 'Income level', type: 'WEIGHTED', field: 'annualIncome', operator: 'LOWER_BETTER', value: 250000, categories: [], maxPoints: 40 },
        { name: 'Land size', type: 'WEIGHTED', field: 'landAreaAcres', operator: 'HIGHER_BETTER', value: 5, categories: [], maxPoints: 30 },
        { name: 'Category SC/ST priority', type: 'WEIGHTED', field: 'category', operator: 'IN', value: null, categories: ['SC', 'ST'], maxPoints: 20 },
        { name: 'First-time applicant', type: 'WEIGHTED', field: 'firstTime', operator: 'IS_TRUE', value: null, categories: [], maxPoints: 10 },
    ],
    instalments: [
        { percentage: 40, releaseCondition: 'ON_APPROVAL' },
        { percentage: 30, releaseCondition: 'ON_PROOF_VERIFIED' },
        { percentage: 30, releaseCondition: 'ON_UTILIZATION_CERT' },
    ],
});

function defaultOp(field, type) {
    const kind = RULE_FIELDS[field].kind;
    if (kind === 'category') return 'IN';
    if (kind === 'flag') return 'IS_TRUE';
    return type === 'WEIGHTED' ? 'LOWER_BETTER' : 'LT';
}

async function viewRules(el, params) {
    if (!S.schemes.length) { el.innerHTML = `${crumbs([['rules', 'Scheme rules']])}${emptyState('No schemes', 'Create a scheme first.')}`; return; }
    const sid = params.scheme || S.rulesScheme || S.schemes[0].id;
    S.rulesScheme = sid;
    const q = params.version ? `?version=${params.version}` : '';
    const r = await api(`/api/schemes/${sid}/rules${q}`);
    const isCurrent = r.version === r.currentVersion;
    const weightedTotal = r.criteria.filter((c) => c.type === 'WEIGHTED').reduce((t, c) => t + (c.maxPoints || 0), 0);

    const schemePick = S.schemes.length > 1
        ? `<label style="min-width:200px">Scheme<select id="rules-scheme">${S.schemes.map((s) => `<option value="${s.id}" ${s.id === sid ? 'selected' : ''}>${esc(s.name || s.code)}</option>`).join('')}</select></label>` : '';
    const versionPick = `<label style="min-width:160px">Version<select id="rules-version">${r.versions.map((v) => `<option value="${v}" ${v === r.version ? 'selected' : ''}>Version ${v}${v === r.currentVersion ? ' (current)' : ''}</option>`).join('')}</select></label>`;

    const critRows = r.criteria.map((c, i) => `<tr>
    <td class="sno">${i + 1}</td>
    <td class="strong">${esc(c.name)}</td>
    <td>${c.type === 'KNOCKOUT' ? '<span class="chip bad">Mandatory</span>' : '<span class="chip info">Weighted</span>'}</td>
    <td>${esc(c.description || c.name)}</td>
    <td class="num">${c.type === 'WEIGHTED' ? c.maxPoints : '—'}</td>
  </tr>`).join('');

    el.innerHTML = `
    ${crumbs([['rules', 'Scheme rules']])}
    ${pageTitle('Scheme rules', `${esc(schemeName(sid))}: eligibility scoring and instalment plan`, schemePick + versionPick)}
    <div class="kpis">
      ${kpi({ ic: 'sliders', label: isCurrent ? 'Current version' : 'Viewing version', value: `v${r.version}`, tone: isCurrent ? 'ok' : 'warn', foot: isCurrent ? 'Used for new applications' : `Current is v${r.currentVersion}` })}
      ${kpi({ ic: 'file', label: 'Applications on this version', value: r.applicationsOnVersion, foot: 'Scored with these exact rules' })}
      ${kpi({ ic: 'alert', label: 'Mandatory rules', value: r.criteria.filter((c) => c.type === 'KNOCKOUT').length, foot: 'Failing any one rejects' })}
      ${kpi({ ic: 'chart', label: 'Weighted points', value: `${weightedTotal} / 100`, tone: weightedTotal === 100 ? 'ok' : 'bad' })}
    </div>
    ${alertBox('info', '<strong>Rules are versioned.</strong> Publishing changes creates a new version. Applications already submitted keep the version they were scored with, so every past decision can be explained. Fast-track threshold: 75 points.', 'shield')}
    <div class="stack" style="margin-top:20px">
      ${card(`Eligibility rules, version ${r.version}`, table(
            [{ label: 'S.No.', cls: 'sno' }, 'Rule', 'Type', 'Condition', { label: 'Max points', cls: 'num' }],
            critRows, 'No eligibility rules defined for this version.'),
        { ic: 'sliders', tools: isCurrent ? `<button class="btn primary sm" type="button" data-action="rules-edit">${icon('plus')}Create new version</button>` : '' })}
      ${card(`Instalment plan, version ${r.version}`, `<div class="card-body">${r.instalments.length ? instalmentBar(r.instalments) : emptyState('No instalment plan', 'Finance cannot sanction until a plan is defined.', 'wallet')}</div>`, { ic: 'wallet' })}
      <div id="rules-editor"></div>
    </div>`;

    $('#rules-version').addEventListener('change', (e) => go('rules', { scheme: sid, version: Number(e.target.value) }));
    const sp = $('#rules-scheme');
    if (sp) sp.addEventListener('change', (e) => go('rules', { scheme: Number(e.target.value) }));
}

function instalmentBar(list) {
    const colors = ['var(--indigo-700)', 'var(--saffron)', 'var(--ok)', 'var(--indigo-500)', '#b45309'];
    return `<div class="plan-bar">${list.map((x, i) => `<span style="width:${Number(x.percentage)}%;background:${colors[i % colors.length]}">${Number(x.percentage)}%</span>`).join('')}</div>
    <ol class="plan-list">${list.map((x, i) => `<li><i style="background:${colors[i % colors.length]}"></i><strong>Instalment ${x.installmentNo || i + 1}: ${Number(x.percentage)}%</strong> <span class="hint">${esc(CONDITION[x.releaseCondition] || x.releaseCondition)}</span></li>`).join('')}</ol>`;
}

function openRuleEditor() {
    S.ruleDraft = RULE_TEMPLATE();
    drawRuleEditor();
    $('#rules-editor').scrollIntoView({ behavior: 'smooth', block: 'start' });
}

function drawRuleEditor() {
    const d = S.ruleDraft;
    const wTotal = d.criteria.filter((c) => c.type === 'WEIGHTED').reduce((t, c) => t + (Number(c.maxPoints) || 0), 0);
    const iTotal = d.instalments.reduce((t, x) => t + (Number(x.percentage) || 0), 0);

    const critRows = d.criteria.map((c, i) => {
        const kind = RULE_FIELDS[c.field].kind;
        const ops = kind === 'number' ? (c.type === 'WEIGHTED' ? WEIGHTED_OPS : KNOCKOUT_OPS) : null;
        const valueCell = kind === 'number'
            ? `<input type="number" min="0" step="any" value="${c.value ?? ''}" data-r="${i}" data-k="value" aria-label="Value for ${esc(c.name)}">`
            : kind === 'category'
                ? `<div class="cat-checks">${CATEGORY_LIST.map((cat) => `<label class="check"><input type="checkbox" data-r="${i}" data-cat="${cat}" ${c.categories.includes(cat) ? 'checked' : ''}>${cat}</label>`).join('')}</div>`
                : '<span class="hint">Yes</span>';
        return `<tr>
      <td class="sno">${i + 1}</td>
      <td><input value="${esc(c.name)}" maxlength="100" data-r="${i}" data-k="name" aria-label="Rule name"></td>
      <td><select data-r="${i}" data-k="type"><option value="KNOCKOUT" ${c.type === 'KNOCKOUT' ? 'selected' : ''}>Mandatory</option><option value="WEIGHTED" ${c.type === 'WEIGHTED' ? 'selected' : ''}>Weighted</option></select></td>
      <td><select data-r="${i}" data-k="field">${Object.entries(RULE_FIELDS).map(([k, f]) => `<option value="${k}" ${c.field === k ? 'selected' : ''}>${esc(f.label)}</option>`).join('')}</select></td>
      <td>${ops ? `<select data-r="${i}" data-k="operator">${Object.entries(ops).map(([k, l]) => `<option value="${k}" ${c.operator === k ? 'selected' : ''}>${esc(l)}</option>`).join('')}</select>` : `<span class="hint">${kind === 'category' ? 'is one of' : 'is true'}</span>`}</td>
      <td>${valueCell}</td>
      <td class="num">${c.type === 'WEIGHTED' ? `<input type="number" min="1" max="100" step="1" value="${c.maxPoints ?? ''}" data-r="${i}" data-k="maxPoints" style="width:80px" aria-label="Points">` : '—'}</td>
      <td class="actions-cell"><button class="btn danger sm" type="button" data-action="rule-del" data-r="${i}" aria-label="Remove rule">${icon('trash')}</button></td>
    </tr>`;
    }).join('');

    const instRows = d.instalments.map((x, i) => `<tr>
    <td class="sno">${i + 1}</td>
    <td><input type="number" min="1" max="100" step="0.01" value="${x.percentage}" data-i="${i}" data-k="percentage" style="width:110px" aria-label="Percentage"></td>
    <td><select data-i="${i}" data-k="releaseCondition">${Object.entries(CONDITION).map(([k, l]) => `<option value="${k}" ${x.releaseCondition === k ? 'selected' : ''} ${k === 'ON_APPROVAL' && i > 0 ? 'disabled' : ''}>${esc(l)}</option>`).join('')}</select></td>
    <td class="actions-cell">${d.instalments.length > 1 ? `<button class="btn danger sm" type="button" data-action="inst-del" data-i="${i}" aria-label="Remove instalment">${icon('trash')}</button>` : ''}</td>
  </tr>`).join('');

    $('#rules-editor').innerHTML = card('Create a new rules version', `
    <div class="card-body stack">
      ${alertBox('warn', 'The form starts from the standard template. Change values, add or remove rules, then publish. Nothing changes until you publish.')}
      <div>
        <h3 style="margin-bottom:8px">Eligibility rules</h3>
        <div class="table-wrap"><table class="data rule-table">
          <thead><tr><th class="sno">S.No.</th><th>Rule name</th><th>Type</th><th>Field</th><th>Condition</th><th>Value</th><th class="num">Points</th><th></th></tr></thead>
          <tbody>${critRows}</tbody>
        </table></div>
        <div class="form-actions" style="justify-content:space-between;align-items:center;margin-top:10px">
          <button class="btn sm" type="button" data-action="rule-add">${icon('plus')}Add rule</button>
          <span class="total-pill ${wTotal === 100 ? 'ok' : 'bad'}">Weighted points: ${wTotal} / 100</span>
        </div>
      </div>
      <div>
        <h3 style="margin-bottom:8px">Instalment plan</h3>
        <div class="table-wrap"><table class="data">
          <thead><tr><th class="sno">No.</th><th>Share (%)</th><th>Released</th><th></th></tr></thead>
          <tbody>${instRows}</tbody>
        </table></div>
        <div class="form-actions" style="justify-content:space-between;align-items:center;margin-top:10px">
          ${d.instalments.length < 5 ? `<button class="btn sm" type="button" data-action="inst-add">${icon('plus')}Add instalment</button>` : '<span class="hint">Maximum 5 instalments.</span>'}
          <span class="total-pill ${Math.abs(iTotal - 100) < 0.001 ? 'ok' : 'bad'}">Total: ${Math.round(iTotal * 100) / 100}%</span>
        </div>
      </div>
      <p class="form-error" id="rules-error"></p>
      <div class="form-actions">
        <button class="btn primary" type="button" data-action="rules-publish">${icon('check')}Publish new version</button>
        <button class="btn quiet" type="button" data-action="rules-cancel">Cancel</button>
      </div>
    </div>`, { ic: 'plus' });
}

function onRuleInput(t) {
    const d = S.ruleDraft;
    if (!d) return;
    if (t.dataset.cat) {
        const c = d.criteria[Number(t.dataset.r)];
        c.categories = t.checked ? [...new Set([...c.categories, t.dataset.cat])] : c.categories.filter((x) => x !== t.dataset.cat);
        return;
    }
    if (t.dataset.r !== undefined) {
        const c = d.criteria[Number(t.dataset.r)];
        const k = t.dataset.k;
        c[k] = ['value', 'maxPoints'].includes(k) ? (t.value === '' ? null : Number(t.value)) : t.value;
        if (k === 'type' || k === 'field') {
            c.operator = defaultOp(c.field, c.type);
            if (c.type === 'WEIGHTED' && !c.maxPoints) c.maxPoints = 10;
            if (c.type === 'KNOCKOUT') c.maxPoints = null;
            drawRuleEditor();
        } else if (k === 'maxPoints') {
            drawRuleEditor();
            const again = document.querySelector(`[data-r="${t.dataset.r}"][data-k="maxPoints"]`);
            if (again) { again.focus(); again.setSelectionRange?.(again.value.length, again.value.length); }
        }
        return;
    }
    if (t.dataset.i !== undefined) {
        const x = d.instalments[Number(t.dataset.i)];
        x[t.dataset.k] = t.dataset.k === 'percentage' ? Number(t.value) : t.value;
        if (t.dataset.k === 'percentage') {
            drawRuleEditor();
            const again = document.querySelector(`[data-i="${t.dataset.i}"][data-k="percentage"]`);
            if (again) again.focus();
        }
    }
}

async function publishRules(btn) {
    const d = S.ruleDraft;
    const err = $('#rules-error');
    err.textContent = '';
    const ok = await confirmBox({
        title: 'Publish a new rules version?',
        body: 'New applications will be scored and paid using these rules. Applications already submitted keep their current version. This is recorded under your name.',
        confirmText: 'Publish',
    });
    if (!ok) return;
    try {
        const res = await busy(btn, () => api(`/api/schemes/${S.rulesScheme}/rules`, { method: 'POST', body: d }));
        S.ruleDraft = null;
        await loadReference();
        toast(`Version ${res.version} published. New applications will use it.`, 'ok');
        go('rules', { scheme: S.rulesScheme });
    } catch (e) {
        if (e.message !== 'Session ended') { err.textContent = e.message; err.scrollIntoView({ block: 'nearest' }); }
    }
}

const VIEWS = {
    home: viewHome,
    rules: viewRules,
    applications: viewApplications,
    visits: viewVisits,
    report: viewReport,
    review: viewReview,
    finance: viewFinance,
    payments: viewPayments,
    dashboard: viewDashboard,
    register: viewRegister,
    file: viewFile,
};

/* =====================================================================
   Actions and forms
   ===================================================================== */

async function busy(btn, fn) {
    if (btn) btn.disabled = true;
    try { return await fn(); } finally { if (btn) btn.disabled = false; }
}

async function refreshAfter(message) {
    toast(message, 'ok');
    await loadReference();
    refreshNotifications();
    if (S.view === 'file') go('file', { ...S.params, tab: S.tab });
    else reload();
}

const values = (form) => Object.fromEntries(new FormData(form).entries());

function formError(form, message) {
    const el = form.querySelector('[data-error]');
    if (el) { el.textContent = message; el.scrollIntoView({ block: 'nearest' }); } else toast(message, 'bad');
}

async function handleSubmit(form, submitter) {
    const err = form.querySelector('[data-error]');
    if (err) err.textContent = '';
    if (!form.checkValidity()) {
        formError(form, 'Please complete all required fields marked with *. Check the highlighted fields.');
        form.reportValidity();
        return;
    }
    const kind = form.dataset.form || form.id;
    const v = values(form);
    const appId = form.dataset.app ? Number(form.dataset.app) : null;
    const app = S.file?.app;

    try {
        if (kind === 'login-form') {
            const btn = form.querySelector('button[type="submit"]');
            await busy(btn, () => signIn(v.username.trim(), v.password));
            await startApp();
        } else if (kind === 'track-form') {
            const res = await busy(submitter, () => api('/api/public/track', { method: 'POST', body: { applicationNumber: v.applicationNumber.trim().toUpperCase(), mobile: v.mobile.trim() } }));
            renderTrack(res);
        } else if (kind === 'review') {
            const decision = submitter?.value || 'APPROVE';
            const label = { APPROVE: 'Approve and forward to Finance', RETURN: 'Return for correction', REJECT: 'Reject application' }[decision];
            const ok = await confirmBox({
                title: `${label}?`,
                body: decision === 'APPROVE'
                    ? `${money(app?.amountRequested)} will be held from the district budget. This decision is recorded under your name.`
                    : 'This decision is recorded under your name and cannot be undone.',
                confirmText: label, danger: decision === 'REJECT',
            });
            if (!ok) return;
            const res = await busy(submitter, () => api(`/api/applications/${appId}/review`, { method: 'POST', body: { decision, comment: v.comment.trim() } }));
            await refreshAfter(res.newStatus === 'ON_HOLD' ? 'Approved, but the district budget is insufficient. Application placed on hold.'
                : { APPROVE: 'Approved and forwarded to Finance.', RETURN: 'Returned for correction.', REJECT: 'Application rejected.' }[decision]);
        } else if (kind === 'finance') {
            const decision = submitter?.value || 'APPROVE';
            const ok = await confirmBox({
                title: decision === 'APPROVE' ? 'Sanction and commit funds?' : 'Reject and release budget?',
                body: decision === 'APPROVE'
                    ? `${money(app?.amountRequested)} will be committed and the instalment schedule created.`
                    : `The held amount of ${money(app?.amountRequested)} returns to the available district budget.`,
                confirmText: decision === 'APPROVE' ? 'Sanction' : 'Reject', danger: decision !== 'APPROVE',
            });
            if (!ok) return;
            const res = await busy(submitter, () => api(`/api/applications/${appId}/finance-decision`, { method: 'POST', body: { decision, comment: v.comment.trim() } }));
            S.tab = decision === 'APPROVE' ? 'payments' : 'audit';
            await refreshAfter(decision === 'APPROVE' ? `Sanctioned. ${plural(res.installments.length, 'instalment')} scheduled.` : 'Rejected. Held budget released.');
        } else if (kind === 'verify') {
            const accepted = submitter?.value === 'accept';
            if (!accepted && !(await confirmBox({ title: 'Reject this proof?', body: 'The beneficiary will need to submit a new proof.', confirmText: 'Reject proof', danger: true }))) return;
            await busy(submitter, () => api(`/api/compliance/submissions/${form.dataset.sub}/verify`, { method: 'POST', body: { accepted, comment: v.comment.trim() } }));
            await refreshAfter(accepted ? 'Proof accepted. The instalment is now ready for release.' : 'Proof rejected.');
        } else if (kind === 'proof') {
            await busy(submitter, () => api(`/api/installments/${form.dataset.inst}/proof`, { method: 'POST', body: { description: v.description.trim(), documentRef: v.documentRef.trim() } }));
            await refreshAfter('Proof submitted to the District Officer.');
        } else if (kind === 'report-form') {
            const body = {
                gpsLatitude: Number(v.gpsLatitude), gpsLongitude: Number(v.gpsLongitude),
                verifiedLandAcres: v.verifiedLandAcres === '' ? null : Number(v.verifiedLandAcres),
                findings: v.findings.trim(), contradictsClaim: form.elements.contradictsClaim.checked,
            };
            const res = await busy(submitter, () => api(`/api/verification/tasks/${form.dataset.task}/report`, { method: 'POST', body }));
            toast(res.contradictsClaim ? 'Report submitted. The mismatch has been flagged for the District Officer.' : 'Report submitted for district review.', res.contradictsClaim ? 'info' : 'ok');
            S.tasks = new Map();
            go('visits');
        } else if (kind === 'ben-form') {
            const body = { ...v, email: v.email ? v.email.trim() : null, districtId: Number(v.districtId), annualIncome: Number(v.annualIncome) };
            const res = await busy(submitter, () => api('/api/beneficiaries', { method: 'POST', body }));
            await loadReference();
            toast(`${res.fullName} registered. Now submit an application in Step 2.`, 'ok');
            go('register', { ben: res.id });
        } else if (kind === 'app-form') {
            const body = {
                beneficiaryId: Number(v.beneficiaryId), schemeId: Number(v.schemeId),
                amountRequested: Number(v.amountRequested), landAreaAcres: v.landAreaAcres === '' ? null : Number(v.landAreaAcres),
            };
            const res = await busy(submitter, () => api('/api/applications', { method: 'POST', body }));
            form.reset();
            toast(`Application ${res.applicationNumber} submitted successfully.`, 'ok');
        }
    } catch (e) {
        if (e.message === 'Session ended') return;
        if (kind === 'track-form') $('#track-result').innerHTML = '';
        if (kind === 'login-form') $('#login-error').textContent = e.message;
        else formError(form, e.message);
    }
}

async function handleAction(btn) {
    const action = btn.dataset.action;
    try {
        if (action === 'reload') {
            if (S.user) reload();
        } else if (action === 'rules-edit') {
            openRuleEditor();
        } else if (action === 'rules-cancel') {
            S.ruleDraft = null;
            $('#rules-editor').innerHTML = '';
        } else if (action === 'rules-publish') {
            await publishRules(btn);
        } else if (action === 'rule-add') {
            S.ruleDraft.criteria.push({ name: 'New rule', type: 'WEIGHTED', field: 'annualIncome', operator: 'LOWER_BETTER', value: 100000, categories: [], maxPoints: 10 });
            drawRuleEditor();
        } else if (action === 'rule-del') {
            S.ruleDraft.criteria.splice(Number(btn.dataset.r), 1);
            drawRuleEditor();
        } else if (action === 'inst-add') {
            S.ruleDraft.instalments.push({ percentage: 10, releaseCondition: 'ON_PROOF_VERIFIED' });
            drawRuleEditor();
        } else if (action === 'inst-del') {
            S.ruleDraft.instalments.splice(Number(btn.dataset.i), 1);
            drawRuleEditor();
        } else if (action === 'mark-read') {
            setSeen(new Set([...getSeen(), ...S.notifs.map((n) => n.id)]));
            renderBell();
        } else if (action === 'print') {
            window.print();
        } else if (action === 'toggle-pw') {
            const input = btn.parentElement.querySelector('input');
            const show = input.type === 'password';
            input.type = show ? 'text' : 'password';
            btn.textContent = show ? 'Hide' : 'Show';
        } else if (action === 'locate') {
            if (!navigator.geolocation) { toast('This browser cannot share location. Enter the coordinates manually.', 'bad'); return; }
            const label = btn.innerHTML;
            btn.disabled = true;
            btn.textContent = 'Getting location…';
            navigator.geolocation.getCurrentPosition((pos) => {
                const f = $('#report-form');
                f.elements.gpsLatitude.value = pos.coords.latitude.toFixed(6);
                f.elements.gpsLongitude.value = pos.coords.longitude.toFixed(6);
                btn.disabled = false; btn.innerHTML = label;
                toast(`Location captured (accuracy about ${Math.round(pos.coords.accuracy)} m).`, 'ok');
            }, () => {
                btn.disabled = false; btn.innerHTML = label;
                toast('Location permission was not given. Enter the coordinates manually.', 'bad');
            }, { enableHighAccuracy: true, timeout: 10000 });
        } else if (action === 'score') {
            const res = await busy(btn, () => api(`/api/applications/${btn.dataset.app}/score`, { method: 'POST' }));
            await refreshAfter(`Scored ${Number(res.totalScore)} / 100: ${ROUTING[res.routing] || res.routing}.`);
        } else if (action === 'pay') {
            const ok = await confirmBox({
                title: 'Release payment?',
                body: `<p><strong>${money(btn.dataset.amount)}</strong> will be released to <strong>${esc(btn.dataset.name)}</strong> through the treasury.</p><p class="hint" style="margin-top:6px">This cannot be reversed from this system.</p>`,
                confirmText: `Release ${money(btn.dataset.amount)}`,
            });
            if (!ok) return;
            const res = await busy(btn, () => api(`/api/installments/${btn.dataset.inst}/pay`, { method: 'POST' }));
            await refreshAfter(`${money(res.amount)} released. Treasury reference ${res.paymentReference}.`);
        } else if (action === 'overdue') {
            const res = await busy(btn, () => api('/api/compliance/check-overdue', { method: 'POST' }));
            toast(res.length ? `${plural(res.length, 'instalment')} suspended for missed proof deadlines.` : 'Deadline check complete. No missed deadlines.', res.length ? 'bad' : 'ok');
            reload();
        }
    } catch (e) {
        if (e.message !== 'Session ended') toast(e.message, 'bad');
    }
}

/* =====================================================================
   Accessibility preferences (GIGW)
   ===================================================================== */

function applyPrefs(p) {
    const root = document.documentElement;
    root.classList.remove('fs-sm', 'fs-lg');
    if (p.fs === 'sm') root.classList.add('fs-sm');
    if (p.fs === 'lg') root.classList.add('fs-lg');
    root.classList.toggle('hc', !!p.hc);
    document.querySelectorAll('[data-fs]').forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.fs === (p.fs || 'md'))));
    $('#contrast').setAttribute('aria-pressed', String(!!p.hc));
}
const prefs = () => { try { return JSON.parse(localStorage.getItem(PREFS_KEY) || '{}'); } catch { return {}; } };
const savePrefs = (p) => { try { localStorage.setItem(PREFS_KEY, JSON.stringify(p)); } catch { /* ignore */ } applyPrefs(p); };

/* =====================================================================
   Wiring
   ===================================================================== */

document.addEventListener('DOMContentLoaded', () => {
    applyPrefs(prefs());
    $('#footer-updated').textContent = `Page loaded ${nowStamp()}`;

    document.querySelectorAll('[data-fs]').forEach((b) => b.addEventListener('click', () => savePrefs({ ...prefs(), fs: b.dataset.fs })));
    $('#contrast').addEventListener('click', () => savePrefs({ ...prefs(), hc: !prefs().hc }));
    $('#sign-out').addEventListener('click', () => signOut('You have signed out.'));

    $('#bell').addEventListener('click', (ev) => { ev.stopPropagation(); toggleBell(); });
    document.addEventListener('keydown', (ev) => { if (ev.key === 'Escape') toggleBell(false); });

    document.addEventListener('click', (ev) => {
        const item = ev.target.closest('[data-notif]');
        if (item) {
            setSeen(new Set([...getSeen(), item.dataset.notif]));
            toggleBell(false);
            renderBell();
            go(item.dataset.goTo);
            return;
        }
        if (!ev.target.closest('#notif-panel') && !$('#notif-panel').hidden) toggleBell(false);

        const demo = ev.target.closest('[data-demo]');
        if (demo) {
            const f = $('#login-form');
            f.elements.username.value = demo.dataset.demo;
            f.elements.password.value = 'Demo@1234';
            f.querySelector('button[type="submit"]').focus();
            return;
        }
        const lt = ev.target.closest('[data-login-tab]');
        if (lt) {
            const which = lt.dataset.loginTab;
            document.querySelectorAll('[data-login-tab]').forEach((b) => b.setAttribute('aria-selected', String(b === lt)));
            $('#lt-officer').hidden = which !== 'officer';
            $('#lt-citizen').hidden = which !== 'citizen';
            $(which === 'officer' ? '#login-form [name="username"]' : '#track-form [name="applicationNumber"]').focus();
            return;
        }
        const tabBtn = ev.target.closest('.tabs [data-tab]');
        if (tabBtn) { S.tab = tabBtn.dataset.tab; drawTab(); return; }
        const act = ev.target.closest('[data-action]');
        if (act) { ev.preventDefault(); handleAction(act); return; }
        const opener = ev.target.closest('[data-open]');
        if (opener) { go('file', { id: Number(opener.dataset.open), from: opener.dataset.from || S.view, tab: opener.dataset.tab || 'overview' }); return; }
        const nav = ev.target.closest('[data-go]');
        if (nav) { go(nav.dataset.go, nav.dataset.task ? { task: Number(nav.dataset.task) } : {}); }
    });

    document.addEventListener('change', (ev) => {
        if (ev.target.closest('#rules-editor')) onRuleInput(ev.target);
    });

    document.addEventListener('submit', (ev) => {
        ev.preventDefault();
        handleSubmit(ev.target, ev.submitter);
    });

    try {
        const saved = JSON.parse(sessionStorage.getItem(SESSION_KEY) || 'null');
        if (saved?.user && new Date(saved.user.expiresAt) > new Date()) {
            S.token = saved.token;
            S.user = saved.user;
            startApp();
            return;
        }
    } catch { /* ignore a broken saved session */ }
    renderLogin();
});
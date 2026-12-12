'use strict';

/* =====================================================================
 * Настройки
 * ===================================================================== */
const DEFAULTS = { apiBase: 'http://localhost:8080', authPath: '/auth/login' };

const $ = (s, r = document) => r.querySelector(s);
const esc = (s) => String(s ?? '').replace(/[&<>"']/g,
  (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

const store = {
  get: (k) => { try { return localStorage.getItem(k); } catch { return null; } },
  set: (k, v) => { try { localStorage.setItem(k, v); } catch { /* ignore */ } },
  del: (k) => { try { localStorage.removeItem(k); } catch { /* ignore */ } },
};

const apiBase = () => (store.get('apiBase') || DEFAULTS.apiBase).replace(/\/+$/, '');
const authPath = () => store.get('authPath') || DEFAULTS.authPath;

let session = null; // { token, role, userId, login }
try { session = JSON.parse(store.get('session') || 'null'); } catch { session = null; }

/* =====================================================================
 * API-слой
 * ===================================================================== */
class ApiError extends Error {
  constructor(status, message) { super(message); this.status = status; }
}

/**
 * req = { method, path, data, multipart }
 * Браузер не позволяет отправлять тело в GET, поэтому для GET
 * поля из "Request Body" уходят в query-строку.
 */
async function api({ method = 'GET', path, data = {}, multipart = false }) {
  const headers = {};
  if (session?.token) headers.Authorization = 'Bearer ' + session.token;

  let url = apiBase() + path;
  const opts = { method, headers };

  if (method === 'GET' || method === 'DELETE') {
    const q = new URLSearchParams();
    for (const [k, v] of Object.entries(data)) if (v !== '' && v != null) q.append(k, v);
    if ([...q].length) url += '?' + q;
  } else if (multipart) {
    const fd = new FormData();
    for (const [k, v] of Object.entries(data)) if (v !== '' && v != null) fd.append(k, v);
    opts.body = fd; // Content-Type с boundary выставит браузер
  } else {
    headers['Content-Type'] = 'application/json';
    opts.body = JSON.stringify(data);
  }

  let res;
  try {
    res = await fetch(url, opts);
  } catch {
    throw new ApiError(0, 'Не удалось связаться с сервером. Проверьте адрес API и CORS.');
  }

  const ctype = res.headers.get('content-type') || '';
  let payload = null;
  if (res.status !== 204) {
    if (ctype.includes('application/json')) payload = await res.json().catch(() => null);
    else if (!res.ok) payload = { error: await res.text().catch(() => '') };
    else {
      const blob = await res.blob();
      const cd = res.headers.get('content-disposition') || '';
      const m = /filename\*?=(?:UTF-8'')?"?([^";]+)"?/i.exec(cd);
      payload = { __file: blob, filename: m ? decodeURIComponent(m[1]) : 'document' };
    }
  }

  if (res.status === 401) { logout(); throw new ApiError(401, 'Сессия истекла. Войдите снова.'); }
  if (res.status === 403) throw new ApiError(403, 'Доступ запрещён: недостаточно прав или вы не авторизованы.');
  if (res.status === 409) throw new ApiError(409, payload?.error || payload?.message || 'Конфликт: такая запись уже существует (например, логин занят).');
  if (!res.ok) throw new ApiError(res.status, payload?.error || payload?.message || `Ошибка сервера (${res.status})`);
  if (payload?.isError) throw new ApiError(res.status, payload.error || 'Сервер вернул ошибку.');
  return payload;
}

/* =====================================================================
 * Описание страниц по ролям
 * ===================================================================== */
const F = (name, label, type = 'text', extra = {}) => ({ name, label, type, ...extra });
const ID = (label = 'ID') => F('id', label, 'number', { required: true, idField: true });

const omit = (obj, ...keys) => Object.fromEntries(Object.entries(obj).filter(([k]) => !keys.includes(k)));

const personFields = [
  F('passportSeries', 'Серия паспорта', 'number', { required: true }),
  F('passportNumber', 'Номер паспорта', 'number', { required: true }),
  F('kemVidan', 'Кем выдан', 'text', { required: true }),
  F('dataVidachi', 'Дата выдачи', 'date', { required: true }),
  F('codePodrazdelenia', 'Код подразделения', 'text', { required: true }),
  F('name', 'Имя', 'text', { required: true }),
  F('surname', 'Фамилия', 'text', { required: true }),
  F('patronymic', 'Отчество'),
  F('Gender', 'Пол', 'select', { required: true, options: [['1', 'Мужской'], ['2', 'Женский']] }),
  F('placeOfBirth', 'Место рождения', 'text', { required: true }),
  F('snilsNumber', 'СНИЛС', 'text', { required: true }),
  F('attestatNumber', 'Номер аттестата'),
  F('pasportFile', 'Скан паспорта', 'file', { required: true }),
  F('snilsFile', 'Скан СНИЛС', 'file', { required: true }),
  F('attestatFile', 'Скан аттестата', 'file'),
];

const ROLE_OPTIONS = [['ADMISSIONS', 'Приёмная комиссия'], ['ACCOUNTANT', 'Бухгалтер'], ['ADMIN', 'Администратор']];
const PERM_OPTIONS = [['READ', 'Чтение'], ['READ_WRITE', 'Чтение и запись']];

const ROLES = {
  applicant: {
    title: 'Абитуриент',
    pages: [
      {
        id: 'rating', title: 'Общий рейтинг',
        desc: 'Имя, СНИЛС, приоритет и сумма баллов по выбранному направлению.',
        fields: [F('specialtyId', 'ID направления', 'number', { required: true })],
        build: (v) => ({ method: 'GET', path: '/applicants/rating', data: { specialtyId: v.specialtyId } }),
      },
      {
        id: 'profile', title: 'Мой профиль', auto: true,
        fields: [ID('ID абитуриента')],
        build: (v) => ({ method: 'GET', path: `/applicant/${v.id}/profile` }),
      },
    ],
  },

  student: {
    title: 'Студент',
    pages: [
      {
        id: 'info', title: 'Факультет и группа', auto: true,
        fields: [ID('ID студента'), F('studentNumber', 'Номер студенческого', 'number', { required: true })],
        build: (v) => ({ method: 'GET', path: `/student/info/${v.id}`, data: { studentNumber: v.studentNumber } }),
      },
      {
        id: 'pay', title: 'Отчёт по оплате',
        fields: [ID('ID студента'), F('studentNumber', 'Номер студенческого', 'number', { required: true })],
        build: (v) => ({ method: 'GET', path: `/student/${v.id}/documents/payment`, data: { studentNumber: v.studentNumber } }),
      },
      {
        id: 'cert', title: 'Справка об обучении',
        desc: 'Справка сформируется и скачается файлом.',
        submitLabel: 'Заказать справку',
        fields: [ID('ID студента')],
        // В ТЗ путь образовательной программы совпадает с отчётом об оплате — см. PROGRAM_PATH ниже.
        build: (v) => ({ method: 'GET', path: `/student/${v.id}/documents/certificate`, data: { studentId: v.id } }),
      },
      {
        id: 'program', title: 'Образовательная программа', auto: true,
        fields: [ID('ID студента')],
        build: (v) => ({ method: 'GET', path: `/student/${v.id}/documents/program` }),
      },
    ],
  },

  accountant: {
    title: 'Бухгалтер',
    pages: [
      {
        id: 'contract', title: 'Договор об оплате',
        fields: [ID('ID студента'), F('studentNumber', 'Номер студенческого', 'number', { required: true })],
        build: (v) => ({ method: 'GET', path: `/accountant/documents/payment/${v.id}`, data: { studentNumber: v.studentNumber } }),
      },
      {
        id: 'bySpec', title: 'Студенты по специальности',
        fields: [F('specialityCode', 'Код специальности (GUID)', 'text', { required: true })],
        build: (v) => ({ method: 'GET', path: '/booker/report/allStudentsBySpeciality', data: { specialityCode: v.specialityCode } }),
      },
      {
        id: 'debtors', title: 'Список должников',
        desc: 'Если код специальности не указан, берутся должники со всех специальностей.',
        fields: [F('specialityCode', 'Код специальности (GUID)')],
        build: (v) => ({ method: 'GET', path: '/accountant/report/debtStudents', data: { specialityCode: v.specialityCode } }),
      },
    ],
  },

  admissions: {
    title: 'Приёмная комиссия',
    pages: [
      {
        id: 'baseAdd', title: 'Основные документы', multipart: true,
        desc: 'Обязательные поля отмечены звёздочкой.',
        fields: [ID('ID абитуриента'), ...personFields],
        build: (v) => ({ method: 'POST', path: `/applicant/documents/baseAdd/${v.id}`, data: omit(v, 'id'), multipart: true }),
      },
      {
        id: 'add', title: 'Дополнительные документы',
        fields: [ID('ID абитуриента'), F('attestatNumber', 'Номер аттестата'), F('attestatFile', 'Скан аттестата', 'file')],
        build: (v) => ({ method: 'POST', path: `/applicant/documents/add/${v.id}`, data: omit(v, 'id'), multipart: true }),
      },
      {
        id: 'edit', title: 'Заменить документы',
        desc: 'PATCH — изменить только заполненные поля, PUT — заменить запись целиком.',
        fields: [
          ID('ID абитуриента'),
          F('mode', 'Способ', 'select', { required: true, options: [['PATCH', 'PATCH (частично)'], ['PUT', 'PUT (целиком)']], local: true }),
          ...personFields.map((f) => ({ ...f, required: false })),
        ],
        build: (v) => ({ method: v.mode || 'PATCH', path: `/applicant/documents/edit/${v.id}`, data: omit(v, 'id', 'mode'), multipart: true }),
      },
    ],
  },

  admin: {
    title: 'Администратор',
    pages: [
      {
        id: 'empAdd', title: 'Добавить сотрудника',
        fields: [
          F('login', 'Логин', 'text', { required: true }),
          F('password', 'Пароль', 'password', { required: true }),
          F('role', 'Роль', 'select', { required: true, options: ROLE_OPTIONS }),
          F('permission', 'Права', 'select', { options: PERM_OPTIONS, empty: 'По умолчанию' }),
        ],
        build: (v) => ({ method: 'POST', path: '/admin/employees', data: v }),
      },
      {
        id: 'empGet', title: 'Найти сотрудника',
        fields: [F('id', 'ID сотрудника (UUID)', 'text', { required: true, idField: false })],
        build: (v) => ({ method: 'GET', path: `/admin/employees/${encodeURIComponent(v.id)}` }),
      },
      {
        id: 'empEdit', title: 'Изменить роль или права',
        desc: 'Передаются только заполненные поля. Чтобы назначить роль после отзыва, укажите роль и права.',
        fields: [
          F('id', 'ID сотрудника (UUID)', 'text', { required: true }),
          F('role', 'Роль', 'select', { options: ROLE_OPTIONS, empty: 'Не менять' }),
          F('permission', 'Права', 'select', { options: PERM_OPTIONS, empty: 'Не менять' }),
        ],
        build: (v) => ({ method: 'PATCH', path: `/admin/employees/${encodeURIComponent(v.id)}`, data: omit(v, 'id') }),
      },
      {
        id: 'empDel', title: 'Отозвать роль и права',
        submitLabel: 'Отозвать', danger: true,
        confirm: 'Отозвать роль и права у сотрудника?',
        fields: [F('id', 'ID сотрудника (UUID)', 'text', { required: true })],
        build: (v) => ({ method: 'DELETE', path: `/admin/employees/${encodeURIComponent(v.id)}/role` }),
      },
    ],
  },
};

/* =====================================================================
 * Отображение результатов
 * ===================================================================== */
const LABELS = {
  studentName: 'Имя студента', studentSurname: 'Фамилия', studentPatronymic: 'Отчество',
  snils: 'СНИЛС', snilsNumber: 'СНИЛС', priority: 'Приоритет', totalScore: 'Сумма баллов',
  rating: 'Рейтинг', debt: 'Долг', durationOfStudyDays: 'Срок обучения, дней', totalCost: 'Стоимость',
  passportSeries: 'Серия паспорта', passportNumber: 'Номер паспорта', kemVidan: 'Кем выдан',
  dataVidachi: 'Дата выдачи', codePodrazdelenia: 'Код подразделения', name: 'Имя', surname: 'Фамилия',
  patronymic: 'Отчество', Gender: 'Пол', gender: 'Пол', placeOfBirth: 'Место рождения',
  attestatNumber: 'Номер аттестата', pasportFile: 'Скан паспорта', snilsFile: 'Скан СНИЛС',
  attestatFile: 'Скан аттестата', Faculty: 'Факультет', faculty: 'Факультет',
  Napravlenie: 'Направление', napravlenie: 'Направление', group: 'Группа',
  specialtyId: 'ID направления', programName: 'Программа', studyDuration: 'Срок обучения',
  studyForm: 'Форма обучения', responseCode: 'Код ответа', response: 'Ответ',
  employeeId: 'ID сотрудника', login: 'Логин', role: 'Роль', permission: 'Права', permissions: 'Права',
};
const label = (k) => LABELS[k] || k;

const ROLE_NAMES = Object.fromEntries(ROLE_OPTIONS);
const PERM_NAMES = Object.fromEntries(PERM_OPTIONS);

function fmt(key, v) {
  if (v === null || v === undefined || v === '') return '<span class="muted">—</span>';
  if (key === 'Gender' || key === 'gender') return v === 1 || v === '1' ? 'Мужской' : v === 2 || v === '2' ? 'Женский' : esc(v);
  if (key === 'role') return esc(ROLE_NAMES[v] || v);
  if (key === 'permission' || key === 'permissions') return esc(PERM_NAMES[v] || v);
  if (typeof v === 'boolean') return v ? 'Да' : 'Нет';
  if (/File$/.test(key) && typeof v === 'string') {
    const href = /^(https?:|data:)/.test(v) ? v : v.startsWith('/') ? apiBase() + v : 'data:application/octet-stream;base64,' + v;
    return `<a href="${esc(href)}" target="_blank" rel="noopener" download>Открыть файл</a>`;
  }
  if (typeof v === 'object') return `<code>${esc(JSON.stringify(v))}</code>`;
  return esc(v);
}

const HIDDEN_KEYS = new Set(['isError']);

function renderData(el, data) {
  if (data == null || data === '') {
    el.innerHTML = '<div class="card"><p class="msg ok">Выполнено успешно.</p></div>';
    return;
  }
  const rows = Array.isArray(data) ? data : Array.isArray(data.items) ? data.items : null;
  if (rows) {
    if (!rows.length) { el.innerHTML = '<div class="card"><p class="msg muted">Ничего не найдено.</p></div>'; return; }
    const cols = [...new Set(rows.flatMap((r) => Object.keys(r)))].filter((k) => !HIDDEN_KEYS.has(k) && k !== 'error');
    el.innerHTML = `<div class="card"><table>
      <thead><tr>${cols.map((c) => `<th>${esc(label(c))}</th>`).join('')}</tr></thead>
      <tbody>${rows.map((r) => `<tr>${cols.map((c) => `<td>${fmt(c, r[c])}</td>`).join('')}</tr>`).join('')}</tbody>
    </table></div>`;
    return;
  }
  const entries = Object.entries(data).filter(([k, v]) => !HIDDEN_KEYS.has(k) && !(k === 'error' && !v));
  el.innerHTML = `<div class="card"><dl class="kv">${entries.map(([k, v]) => `<dt>${esc(label(k))}</dt><dd>${fmt(k, v)}</dd>`).join('')}</dl></div>`;
}

function downloadBlob({ __file, filename }) {
  const url = URL.createObjectURL(__file);
  const a = Object.assign(document.createElement('a'), { href: url, download: filename });
  document.body.append(a); a.click(); a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 5000);
}

/* =====================================================================
 * Построение страницы и формы
 * ===================================================================== */
function fieldHtml(f, prefill) {
  const req = f.required ? ' required' : '';
  const cls = f.required ? ' class="req"' : '';
  const nm = `name="${esc(f.name)}"`;
  if (f.type === 'select') {
    const opts = (f.required && !f.empty ? '' : `<option value="">${esc(f.empty || '— не выбрано —')}</option>`) +
      f.options.map(([v, t]) => `<option value="${esc(v)}">${esc(t)}</option>`).join('');
    return `<label><span${cls}>${esc(f.label)}</span><select ${nm}${req}>${opts}</select></label>`;
  }
  if (f.type === 'file') {
    return `<label><span${cls}>${esc(f.label)}</span><input ${nm} type="file" accept=".pdf,.jpg,.jpeg,.png"${req}></label>`;
  }
  const extra = f.type === 'number' ? ' inputmode="numeric" step="any"' : '';
  const val = prefill != null ? ` value="${esc(prefill)}"` : '';
  return `<label><span${cls}>${esc(f.label)}</span><input ${nm} type="${f.type}"${extra}${val}${req}></label>`;
}

function collect(form, page) {
  const v = {};
  for (const f of page.fields) {
    const el = form.elements[f.name];
    if (!el) continue;
    if (f.type === 'file') { if (el.files[0]) v[f.name] = el.files[0]; }
    else if (el.value !== '') v[f.name] = f.type === 'number' ? Number(el.value) : el.value;
  }
  return v;
}

function openPage(page) {
  const selfId = ['applicant', 'student'].includes(session.role) ? session.userId : null;
  const main = $('#main');

  const hasIdField = page.fields.some((f) => f.name === 'id' && f.idField);
  const hideId = selfId != null && hasIdField;

  main.innerHTML = `
    <h2>${esc(page.title)}</h2>
    ${page.desc ? `<p class="muted">${esc(page.desc)}</p>` : ''}
    <form id="page-form" novalidate>
      <div class="form-grid">
        ${page.fields.map((f) => (f.name === 'id' && f.idField && hideId)
          ? `<input type="hidden" name="id" value="${esc(selfId)}">`
          : fieldHtml(f, f.name === 'id' && f.idField && session.userId != null ? session.userId : null)).join('')}
      </div>
      ${page.fields.length && !(page.fields.length === 1 && hideId)
        ? `<button type="submit" class="btn ${page.danger ? 'danger' : 'primary'}">${esc(page.submitLabel || 'Выполнить')}</button>` : ''}
    </form>
    <div id="result" class="result" aria-live="polite"></div>`;

  const form = $('#page-form');
  const out = $('#result');
  const btn = form.querySelector('button[type=submit]');

  async function run() {
    if (!form.checkValidity()) { form.reportValidity(); return; }
    if (page.confirm && !confirm(page.confirm)) return;
    const values = collect(form, page);
    const req = page.build(values);
    if (btn) btn.disabled = true;
    out.innerHTML = '<p class="muted">Загрузка…</p>';
    try {
      const data = await api(req);
      if (data?.__file) {
        downloadBlob(data);
        out.innerHTML = `<div class="card"><p class="msg ok">Файл «${esc(data.filename)}» скачан.</p></div>`;
      } else {
        renderData(out, data);
      }
    } catch (e) {
      out.innerHTML = `<div class="card"><p class="msg err">${esc(e.message)}</p></div>`;
    } finally {
      if (btn) btn.disabled = false;
    }
  }

  form.addEventListener('submit', (e) => { e.preventDefault(); run(); });

  // Страницы без ввода (или с известным ID) открываются сразу с данными
  if (page.auto && form.checkValidity()) run();
}

function buildNav() {
  const role = ROLES[session.role];
  const nav = $('#nav');
  nav.innerHTML = role.pages.map((p) => `<button data-id="${p.id}">${esc(p.title)}</button>`).join('');
  nav.onclick = (e) => {
    const b = e.target.closest('button');
    if (!b) return;
    nav.querySelectorAll('button').forEach((x) => x.classList.toggle('active', x === b));
    openPage(role.pages.find((p) => p.id === b.dataset.id));
  };
  nav.querySelector('button')?.click();
}

/* =====================================================================
 * Вход / выход
 * ===================================================================== */
function showApp() {
  $('#login-screen').hidden = true;
  $('#app').hidden = false;
  $('#who').textContent = `${ROLES[session.role].title}${session.login ? ' · ' + session.login : ''}`;
  buildNav();
}

function logout() {
  session = null;
  store.del('session');
  $('#app').hidden = true;
  $('#login-screen').hidden = false;
}

$('#logout').addEventListener('click', logout);

$('#api-base').value = store.get('apiBase') || '';
$('#auth-path').value = store.get('authPath') || '';
$('#api-base').placeholder = DEFAULTS.apiBase;
$('#auth-path').placeholder = DEFAULTS.authPath;

$('#login-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const form = e.currentTarget;
  const err = $('#login-error');
  err.hidden = true;

  const base = $('#api-base').value.trim();
  const ap = $('#auth-path').value.trim();
  base ? store.set('apiBase', base) : store.del('apiBase');
  ap ? store.set('authPath', ap) : store.del('authPath');

  const btn = form.querySelector('button[type=submit]');
  btn.disabled = true;
  try {
    const login = form.elements.login.value.trim();
    const res = await api({
      method: 'POST', path: authPath(),
      data: { login, password: form.elements.password.value },
    });
    // Роль берём из ответа сервера; если её нет — из выбора на форме.
    const serverRole = String(res?.role || '').toLowerCase();
    const role = ROLES[serverRole] ? serverRole : form.elements.role.value;
    session = {
      token: res?.token || res?.accessToken || null,
      role,
      userId: res?.userId ?? res?.id ?? res?.applicantId ?? res?.studentId ?? null,
      login,
    };
    store.set('session', JSON.stringify(session));
    form.elements.password.value = '';
    showApp();
  } catch (ex) {
    err.textContent = ex.message;
    err.hidden = false;
  } finally {
    btn.disabled = false;
  }
});

if (session && ROLES[session.role]) showApp();
'use strict';
/**
 * Заглушка бэкенда для проверки фронтенда.
 * Запуск:  node mock-server.js   (порт можно сменить: PORT=3000 node mock-server.js)
 * Затем откройте http://localhost:8080 — сервер сам отдаёт index.html, style.css, app.js.
 *
 * Тестовые пользователи (пароль у всех: 123):
 *   applicant  (userId 1)   student  (userId 1)
 *   accountant              admissions              admin
 */
const http = require('http');
const fs = require('fs');
const path = require('path');
const { randomUUID } = require('crypto');

const PORT = Number(process.env.PORT) || 8080;
const ROOT = __dirname;
const PASSWORD = '123';

const USERS = {
  applicant: { role: 'applicant', userId: 1 },
  student: { role: 'student', userId: 1 },
  accountant: { role: 'accountant', userId: null },
  admissions: { role: 'admissions', userId: null },
  admin: { role: 'admin', userId: null },
};

const STATIC = {
  '/': ['index.html', 'text/html; charset=utf-8'],
  '/index.html': ['index.html', 'text/html; charset=utf-8'],
  '/style.css': ['style.css', 'text/css; charset=utf-8'],
  '/app.js': ['app.js', 'text/javascript; charset=utf-8'],
};

const SPEC_A = '11111111-1111-1111-1111-111111111111';
const SPEC_B = '22222222-2222-2222-2222-222222222222';

const employees = new Map();
{
  const id = randomUUID();
  employees.set(id, { employeeId: id, login: 'admissions.user', role: 'ADMISSIONS', permission: 'READ' });
  console.log('Тестовый сотрудник для поиска/изменения, employeeId =', id);
}

/* ---------- утилиты ---------- */
const CORS = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'Authorization, Content-Type',
  'Access-Control-Allow-Methods': 'GET, POST, PUT, PATCH, DELETE, OPTIONS',
  'Access-Control-Expose-Headers': 'Content-Disposition',
};

function send(res, status, obj) {
  if (status === 204) { res.writeHead(204, CORS); return res.end(); }
  res.writeHead(status, { ...CORS, 'Content-Type': 'application/json; charset=utf-8' });
  res.end(JSON.stringify(obj));
}

function readBody(req) {
  return new Promise((resolve) => {
    const chunks = [];
    req.on('data', (c) => chunks.push(c));
    req.on('end', () => resolve(Buffer.concat(chunks)));
  });
}

/** Достаём поля тела: JSON или имена частей multipart (файлы — как true). */
function parseBody(buf, ctype) {
  if (!buf.length) return {};
  if ((ctype || '').includes('application/json')) {
    try { return JSON.parse(buf.toString('utf8')); } catch { return {}; }
  }
  if ((ctype || '').includes('multipart/form-data')) {
    const text = buf.toString('latin1');
    const out = {};
    const re = /Content-Disposition: form-data; name="([^"]+)"(; filename="[^"]*")?\r\n(?:Content-Type:[^\r\n]*\r\n)?\r\n([\s\S]*?)\r\n--/g;
    let m;
    while ((m = re.exec(text))) out[m[1]] = m[2] ? true : Buffer.from(m[3], 'latin1').toString('utf8');
    return out;
  }
  return {};
}

function allowed(role, p) {
  if (role === 'applicant') return p === '/applicants/rating' || /^\/applicant\/[^/]+\/profile$/.test(p);
  if (role === 'student') return p.startsWith('/student/');
  if (role === 'accountant') return p.startsWith('/accountant/') || p.startsWith('/booker/');
  if (role === 'admissions') return p.startsWith('/applicant/documents/') || /^\/applicant\/[^/]+\/profile$/.test(p);
  if (role === 'admin') return p.startsWith('/admin/');
  return false;
}

const log = (...a) => console.log(new Date().toLocaleTimeString('ru-RU'), ...a);

/* ---------- маршруты ---------- */
const debtors = [
  { studentName: 'Иван', studentSurname: 'Петров', studentPatronymic: 'Сергеевич', debt: 45000, spec: SPEC_A },
  { studentName: 'Мария', studentSurname: 'Кузнецова', studentPatronymic: 'Олеговна', debt: 12500.5, spec: SPEC_B },
  { studentName: 'Алексей', studentSurname: 'Смирнов', studentPatronymic: 'Игоревич', debt: 80000, spec: SPEC_A },
];

const BASE_REQUIRED = ['passportSeries', 'passportNumber', 'kemVidan', 'dataVidachi', 'codePodrazdelenia',
  'name', 'surname', 'Gender', 'placeOfBirth', 'snilsNumber', 'pasportFile', 'snilsFile'];

async function route(req, res, url) {
  const p = url.pathname;
  const q = url.searchParams;
  const m = req.method;
  const body = parseBody(await readBody(req), req.headers['content-type']);
  let mt;

  // --- вход ---
  if (m === 'POST' && p === '/auth/login') {
    const u = USERS[body.login];
    if (!u || body.password !== PASSWORD) return send(res, 401, { error: 'Неверный логин или пароль' });
    return send(res, 200, { token: 'mock-' + body.login, role: u.role, userId: u.userId });
  }

  // --- авторизация ---
  const token = (req.headers.authorization || '').replace(/^Bearer\s+/i, '');
  const user = USERS[token.replace(/^mock-/, '')];
  if (!token.startsWith('mock-') || !user) return send(res, 403, { error: 'Not authorized' });
  if (!allowed(user.role, p)) return send(res, 403, { error: 'Forbidden for role ' + user.role });

  // --- абитуриент ---
  if (m === 'GET' && p === '/applicants/rating') {
    if (!q.get('specialtyId')) return send(res, 200, { responseCode: 400, isError: true, error: 'Не указано направление' });
    return send(res, 200, [
      { responseCode: 200, studentName: 'Иван Петров', snils: '123-456-789 01', priority: 1, totalScore: 274.5, isError: false, error: '' },
      { responseCode: 200, studentName: 'Мария Кузнецова', snils: '987-654-321 02', priority: 2, totalScore: 268, isError: false, error: '' },
      { responseCode: 200, studentName: 'Алексей Смирнов', snils: '555-444-333 03', priority: 1, totalScore: 251.25, isError: false, error: '' },
    ]);
  }
  if (m === 'GET' && (mt = p.match(/^\/applicant\/([^/]+)\/profile$/))) {
    return send(res, 200, {
      passportSeries: 4510, passportNumber: 123456, kemVidan: 'ОУФМС России по г. Москве',
      dataVidachi: '2019-06-15', codePodrazdelenia: '770-001', name: 'Иван', surname: 'Петров',
      patronymic: 'Сергеевич', Gender: 1, placeOfBirth: 'г. Москва', snils: '123-456-789 01',
      attestatNumber: 'А-0012345', rating: 4.6,
      pasportFile: '/mock/file.txt', snilsFile: '/mock/file.txt', attestatFile: '/mock/file.txt',
    });
  }

  // --- студент ---
  if (m === 'GET' && (mt = p.match(/^\/student\/info\/([^/]+)$/))) {
    if (!q.get('studentNumber')) return send(res, 400, { error: 'Нужен номер студенческого' });
    return send(res, 200, { Faculty: 'Факультет информационных технологий', Napravlenie: '09.03.01 Информатика и ВТ', group: 'ИВТ-21' });
  }
  if (m === 'GET' && (mt = p.match(/^\/student\/([^/]+)\/documents\/(payment|certificate|program)$/))) {
    if (mt[2] === 'payment') {
      if (!q.get('studentNumber')) return send(res, 400, { error: 'Нужен номер студенческого' });
      return send(res, 200, { responseCode: 200, response: 'Оплачено 90 000 из 120 000 ₽. Долг: 30 000 ₽.' });
    }
    if (mt[2] === 'program') {
      return send(res, 200, { specialtyId: 7, programName: 'Информатика и вычислительная техника', studyDuration: 4, studyForm: 'Очная' });
    }
    const name = encodeURIComponent('Справка об обучении.txt');
    res.writeHead(200, { ...CORS, 'Content-Type': 'text/plain; charset=utf-8', 'Content-Disposition': `attachment; filename*=UTF-8''${name}` });
    return res.end('СПРАВКА\nДана студенту Петрову И. С. в том, что он обучается на 2 курсе (заглушка).\n');
  }

  // --- бухгалтер ---
  if (m === 'GET' && (mt = p.match(/^\/accountant\/documents\/payment\/([^/]+)$/))) {
    if (!q.get('studentNumber')) return send(res, 400, { error: 'Нужен номер студенческого' });
    return send(res, 200, { studentName: 'Иван', studentSurname: 'Петров', studentPatronymic: 'Сергеевич', durationOfStudyDays: 1460, totalCost: 480000 });
  }
  if (m === 'GET' && p === '/booker/report/allStudentsBySpeciality') {
    if (!q.get('specialityCode')) return send(res, 400, { error: 'Нужен код специальности' });
    return send(res, 200, [
      { studentName: 'Иван', studentSurname: 'Петров', studentPatronymic: 'Сергеевич', rating: 4.6 },
      { studentName: 'Мария', studentSurname: 'Кузнецова', studentPatronymic: 'Олеговна', rating: 4.9 },
    ]);
  }
  if (m === 'GET' && p === '/accountant/report/debtStudents') {
    const code = q.get('specialityCode');
    const list = debtors.filter((d) => !code || d.spec === code).map(({ spec, ...d }) => d);
    return send(res, 200, list);
  }

  // --- приёмная комиссия ---
  if (m === 'POST' && (mt = p.match(/^\/applicant\/documents\/baseAdd\/([^/]+)$/))) {
    const missing = BASE_REQUIRED.filter((k) => body[k] === undefined || body[k] === '');
    if (missing.length) return send(res, 400, { error: 'Не заполнены поля: ' + missing.join(', ') });
    return send(res, 200, { responseCode: 200, response: `Основные документы абитуриента ${mt[1]} добавлены` });
  }
  if (m === 'POST' && (mt = p.match(/^\/applicant\/documents\/add\/([^/]+)$/))) {
    return send(res, 200, { responseCode: 200, response: `Дополнительные документы абитуриента ${mt[1]} добавлены (поля: ${Object.keys(body).join(', ') || 'нет'})` });
  }
  if ((m === 'PUT' || m === 'PATCH') && (mt = p.match(/^\/applicant\/documents\/edit\/([^/]+)$/))) {
    return send(res, 200, { responseCode: 200, response: `${m}: документы абитуриента ${mt[1]} обновлены (поля: ${Object.keys(body).join(', ') || 'нет'})` });
  }

  // --- администратор ---
  if (m === 'POST' && p === '/admin/employees') {
    if (!body.login || !body.password || !body.role) return send(res, 400, { error: 'login, password и role обязательны' });
    if ([...employees.values()].some((e) => e.login === body.login)) return send(res, 409, { error: 'Логин уже занят' });
    const emp = { employeeId: randomUUID(), login: body.login, role: body.role, permission: body.permission || 'READ' };
    employees.set(emp.employeeId, emp);
    return send(res, 201, emp);
  }
  if ((mt = p.match(/^\/admin\/employees\/([^/]+)(\/role)?$/))) {
    const emp = employees.get(decodeURIComponent(mt[1]));
    if (!emp) return send(res, 404, { error: 'Сотрудник не найден' });
    if (m === 'GET' && !mt[2]) return send(res, 200, emp);
    if (m === 'PATCH' && !mt[2]) {
      if (body.role) emp.role = body.role;
      if (body.permission) emp.permission = body.permission;
      return send(res, 200, emp);
    }
    if (m === 'DELETE' && mt[2]) { emp.role = null; emp.permission = null; return send(res, 204); }
  }

  return send(res, 404, { error: `Нет такого маршрута: ${m} ${p}` });
}

/* ---------- сервер ---------- */
http.createServer(async (req, res) => {
  const url = new URL(req.url, 'http://localhost');
  if (req.method === 'OPTIONS') { res.writeHead(204, CORS); return res.end(); }

  if (req.method === 'GET' && STATIC[url.pathname]) {
    const [file, type] = STATIC[url.pathname];
    return fs.readFile(path.join(ROOT, file), (err, data) => {
      if (err) { res.writeHead(404); return res.end('Файл ' + file + ' не найден рядом с mock-server.js'); }
      res.writeHead(200, { 'Content-Type': type });
      res.end(data);
    });
  }
  if (req.method === 'GET' && url.pathname === '/mock/file.txt') {
    res.writeHead(200, { 'Content-Type': 'text/plain; charset=utf-8' });
    return res.end('Тестовый файл-заглушка\n');
  }

  try {
    await route(req, res, url);
    log(req.method, url.pathname + url.search, '→', res.statusCode);
  } catch (e) {
    console.error(e);
    send(res, 500, { error: 'Внутренняя ошибка заглушки' });
  }
}).listen(PORT, () => {
  console.log(`Заглушка запущена: http://localhost:${PORT}`);
  console.log('Логины: applicant, student, accountant, admissions, admin — пароль 123');
});
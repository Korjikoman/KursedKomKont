'use strict';

// Контракт Spring API. Файлы передаются в JSON как Base64.
const F = (name, label, type = 'text', extra = {}) => ({ name, label, type, ...extra });
const required = { required: true };
const ID = (label = 'ID абитуриента') => F('id', label, 'text', { required: true, placeholder: 'xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx', uuid: true });
const direction = F('professionCode', 'Код направления', 'text', { required: true, maxLength: 50, placeholder: '09.03.04' });
const studentId = () => F('id', 'UUID студента или номер студенческого билета', 'text', { required: true, maxLength: 50, placeholder: 'UUID или номер билета' });
const specialty = F('specialityCode', 'Код или UUID специальности', 'text', { maxLength: 50, placeholder: 'Все специальности' });
const omit = (v, ...keys) => Object.fromEntries(Object.entries(v).filter(([k]) => !keys.includes(k)));
const pathId = (v) => encodeURIComponent(v.id);
const ROLE_OPTIONS = [['ADMISSIONS', 'Приёмная комиссия'], ['ACCOUNTANT', 'Бухгалтер'], ['ADMIN', 'Администратор']];
const PERM_OPTIONS = [['READ', 'Только чтение'], ['READ_WRITE', 'Чтение и запись']];
const certificateNumber = F('attestatNumber', 'Номер аттестата', 'text', { maxLength: 100 });
const certificateDate = F('attestatUploadDate', 'Дата загрузки аттестата', 'date');
const certificateFile = F('attestatFile', 'Скан аттестата', 'file');
const personFields = [
  F('surname', 'Фамилия', 'text', { required: true, maxLength: 100 }),
  F('name', 'Имя', 'text', { required: true, maxLength: 100 }), F('patronymic', 'Отчество', 'text', { maxLength: 100 }),
  F('birthDate', 'Дата рождения', 'date'), F('Gender', 'Пол', 'select', { options: [['1', 'Мужской'], ['2', 'Женский']], numeric: true }),
  F('placeOfBirth', 'Место рождения', 'text', { maxLength: 255 }), F('address', 'Адрес регистрации', 'text', { maxLength: 500 }),
  F('passportSeries', 'Серия паспорта', 'text', { required: true, maxLength: 20, inputmode: 'numeric', placeholder: '0120' }),
  F('passportNumber', 'Номер паспорта', 'text', { required: true, maxLength: 20, inputmode: 'numeric', placeholder: '001234' }),
  F('kemVidan', 'Кем выдан паспорт', 'text', { required: true, maxLength: 255 }), F('dataVidachi', 'Дата выдачи', 'date', required),
  F('codePodrazdelenia', 'Код подразделения', 'text', { required: true, maxLength: 20, placeholder: '000-001' }),
  F('snilsNumber', 'СНИЛС', 'text', { required: true, maxLength: 20, inputmode: 'numeric', placeholder: '000-000-000 00' }),
  certificateNumber, certificateDate,
  F('pasportFile', 'Скан паспорта', 'file'), F('snilsFile', 'Скан СНИЛС', 'file'), certificateFile,
];
const loginPattern = '[A-Za-z0-9._\\-]{3,100}';
const credentials = [
  F('login', 'Логин', 'text', { required: true, maxLength: 100, pattern: loginPattern, hint: 'От 3 до 100 латинских букв, цифр или знаков ._-' }),
  F('password', 'Начальный пароль', 'password', { required: true, minLength: 8, maxLength: 72 }),
];
const descriptions = {
  applicant: 'Твой первый шаг к большим открытиям. Рейтинг и документы всегда под рукой.',
  student: 'Учёба идёт своим чередом. А с остальными вопросами поможем здесь.',
  accountant: 'Договоры, платежи и отчёты. Пусть все цифры сходятся.',
  admissions: 'Помогаем большим мечтам стать первыми студенческими билетами.',
  admin: 'Нужные люди, нужные роли. Управляй доступом к кампусу.',
};
const profilePage = {
  id: 'profile', title: 'Профиль абитуриента', icon: '☺', fields: [ID()],
  build: v => ({ path: `/applicant/${pathId(v)}/profile` }),
};
const addCertificatePage = {
  id: 'add', title: 'Добавить аттестат', icon: '✧', write: 'documents',
  fields: [ID(), { ...certificateNumber, required: true }, certificateDate, certificateFile],
  build: v => ({ method: 'POST', path: `/applicant/documents/add/${pathId(v)}`, data: omit(v, 'id') }),
};
const documentsPages = [
  { id: 'baseAdd', title: 'Основные документы', icon: '▤', write: 'documents', fields: [ID(), ...personFields], build: v => ({ method: 'POST', path: `/applicant/documents/baseAdd/${pathId(v)}`, data: omit(v, 'id') }) },
  addCertificatePage,
  { id: 'edit', title: 'Обновить документы', icon: '✎', write: 'documents', desc: 'Заполни только изменяемые поля или обнови основные данные целиком. Файлы меняются при загрузке.', fields: [ID(), F('mode', 'Как обновить', 'select', { required: true, options: [['PATCH', 'Только заполненные поля'], ['PUT', 'Основные данные целиком']] }), ...personFields.map(f => ({ ...f, required: false }))], build: v => ({ method: v.mode, path: `/applicant/documents/edit/${pathId(v)}`, data: omit(v, 'id', 'mode') }) },
];
const ROLES = {
  applicant: { title: 'Абитуриент', icon: '✦', pages: [
    { id: 'rating', title: 'Рейтинг абитуриентов', icon: '↗', desc: 'Посмотри конкурсный список по коду направления.', fields: [direction], build: v => ({ path: '/applicants/rating', data: v }) },
    { id: 'ratingOriginal', title: 'Рейтинг по специальности', icon: '☆', desc: 'Конкурсный список по идентификатору специальности.', fields: [F('specialtyId', 'ID специальности', 'text', { required: true, uuid: true })], build: v => ({ path: '/applicant/applicants/rating', data: v }) },
    { id: 'profile', title: 'Мой профиль', icon: '☺', ownPath: '/applicant/me/profile' },
    addCertificatePage,
  ] },
  student: { title: 'Студент', icon: '✎', pages: [
    { id: 'info', title: 'Моя учёба', icon: '▤', desc: 'Информация о факультете, направлении и группе.', ownPath: '/student/me/info' },
    { id: 'pay', title: 'Мои платежи', icon: '◉', desc: 'Сумма оплаты и задолженность.', ownPath: '/student/me/documents/payment' },
    { id: 'cert', title: 'Справка об обучении', icon: '▧', desc: 'Справку можно скачать после загрузки.', ownPath: '/student/me/documents/certificate' },
    { id: 'program', title: 'Моя программа', icon: '✳', desc: 'Образовательная программа, срок и форма обучения.', ownPath: '/student/me/program' },
  ] },
  accountant: { title: 'Бухгалтер', icon: '◉', pages: [
    { id: 'contract', title: 'Договор об оплате', icon: '▧', desc: 'Последний договор студента.', fields: [studentId()], build: v => ({ path: `/accountant/documents/payment/${pathId(v)}` }) },
    { id: 'bySpec', title: 'Студенты специальности', icon: '☺', desc: 'Оставь поле пустым, чтобы вывести всех студентов.', fields: [specialty], build: v => ({ path: '/booker/report/allStudentsBySpeciality', data: v }) },
    { id: 'debtors', title: 'Список должников', icon: '◷', desc: 'Оставь поле пустым, чтобы увидеть должников по всем специальностям.', fields: [specialty], build: v => ({ path: '/accountant/report/debtStudents', data: v }) },
  ] },
  admissions: { title: 'Приёмная комиссия', icon: '✉', pages: [
    { id: 'register', title: 'Новый абитуриент', icon: '+', write: 'documents', desc: 'Заполни анкету. Система создаст абитуриента и вернёт его ID.', submitLabel: 'Зарегистрировать', fields: personFields, build: v => ({ method: 'POST', path: '/applicant/documents/baseAdd', data: v }) },
    ...documentsPages, profilePage,
  ] },
  admin: { title: 'Администратор', icon: '✳', pages: [
    { id: 'empAdd', title: 'Новый сотрудник', icon: '+', write: 'admin', fields: credentials, multipleRoles: true, build: v => ({ method: 'POST', path: '/admin/employees', data: v }) },
    { id: 'empGet', title: 'Найти сотрудника', icon: '⌕', fields: [ID('ID сотрудника')], build: v => ({ path: `/admin/employees/${pathId(v)}` }) },
    { id: 'empEdit', title: 'Права сотрудника', icon: '⚙', write: 'admin', desc: 'Измени права сотрудника с одной ролью. Для нескольких ролей используй раздел «Несколько ролей».', fields: [ID('ID сотрудника'), F('permission', 'Права', 'select', { required: true, options: PERM_OPTIONS })], build: v => ({ method: 'PATCH', path: `/admin/employees/${pathId(v)}`, data: omit(v, 'id') }) },
    { id: 'roleGet', title: 'Назначенные роли', icon: '▤', fields: [ID('ID сотрудника')], build: v => ({ path: `/admin/employees/${pathId(v)}/role` }) },
    { id: 'roleEdit', title: 'Изменить роль', icon: '✎', write: 'admin', desc: 'Замени единственную роль сотрудника, сохранив её права.', fields: [ID('ID сотрудника'), F('role', 'Новая роль', 'select', { required: true, options: ROLE_OPTIONS })], build: v => ({ method: 'PATCH', path: `/admin/employees/${pathId(v)}/role`, data: omit(v, 'id') }) },
    { id: 'multiRoles', title: 'Несколько ролей', icon: '✦', write: 'admin', desc: 'Укажи полный набор ролей и права для каждой. Этот набор заменит прежние назначения.', fields: [ID('ID сотрудника')], multipleRoles: true, build: v => ({ method: 'PATCH', path: `/admin/employees/${pathId(v)}/role`, data: { roles: v.roles } }) },
    { id: 'portal', title: 'Учётная запись портала', icon: '☺', write: 'admin', desc: 'Создай доступ к личному кабинету абитуриента.', fields: [F('applicantId', 'ID абитуриента', 'text', { required: true, uuid: true }), ...credentials], build: v => ({ method: 'POST', path: '/admin/portal-accounts', data: { ...v, role: 'APPLICANT' } }) },
  ] },
};



const $ = (s, root = document) => root.querySelector(s);
const esc = v => String(v ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const storage = { get(k) { try { return localStorage.getItem(k); } catch { return null; } }, set(k,v) { try { localStorage.setItem(k,v); } catch {} } };
const MAX_FILE_BYTES = 5 * 1024 * 1024;
const DEMO_APPLICANT_ID = 'd90a72ce-bf2c-5e0d-9fb9-836159aacf31';
const DEMO_EMPLOYEE_ID = '11111111-1111-4111-8111-111111111111';
const DEMO_STUDENT_NUMBER = '48371625';
let apiBase = storage.get('campus.connection') || '/api';
let session = null;
let controller = null;
let loginController = null;
let toastTimer;
let lastApplicantId = '';
let lastEmployeeId = '';
let lastStudentId = '';
let demoState;
const uuidPattern = '[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}';
const roleNames = { ...Object.fromEntries(ROLE_OPTIONS), APPLICANT: 'Абитуриент', STUDENT: 'Студент' };
const labels = {
  studentFullName:'ФИО', fullName:'ФИО', studentName:'Имя студента', studentSurname:'Фамилия', studentPatronymic:'Отчество',
  snils:'СНИЛС', snilsNumber:'СНИЛС', priority:'Приоритет', totalScore:'Сумма баллов', rating:'Средний балл', debt:'Задолженность',
  durationOfStudyDays:'Срок обучения, дней', totalCost:'Стоимость обучения', passportSeries:'Серия паспорта', passportNumber:'Номер паспорта',
  kemVidan:'Кем выдан', dataVidachi:'Дата выдачи', codePodrazdelenia:'Код подразделения', name:'Имя', surname:'Фамилия', patronymic:'Отчество',
  Gender:'Пол', gender:'Пол', birthDate:'Дата рождения', placeOfBirth:'Место рождения', address:'Адрес', attestatNumber:'Номер аттестата',
  pasportFile:'Паспорт', passportFile:'Паспорт', snilsFile:'СНИЛС', attestatFile:'Аттестат', certificate:'Справка об обучении',
  Faculty:'Факультет', faculty:'Факультет', Napravlenie:'Направление', napravlenie:'Направление', directionName:'Направление', directionCode:'Код направления',
  group:'Группа', groupName:'Группа', specialtyId:'ID специальности', programName:'Образовательная программа', studyDuration:'Срок обучения',
  studyForm:'Форма обучения', response:'Сообщение', applicantId:'ID абитуриента', studentId:'ID студента', employeeId:'ID сотрудника', accountId:'ID учётной записи', id:'ID',
  login:'Логин', role:'Роль', roles:'Роли и права', permission:'Права', permissions:'Права', studentNumber:'Номер студенческого',
  paidAmount:'Оплачено', paidThisYear:'Оплачено за год', totalPaid:'Оплачено', paid:'Оплачено', remainingToPay:'Осталось оплатить', remainingAmount:'Осталось оплатить', remaining:'Осталось оплатить', debtAmount:'Просроченная задолженность', lastPaidMonth:'Последний оплаченный месяц',
  year:'Учебный год', currentYear:'Учебный год', studyYear:'Год обучения', durationOfStudy:'Срок обучения', totalPaidThisYear:'Оплачено за год',
};
const hiddenKeys = new Set(['isError', 'error', 'responseCode']);
function toast(message) { clearTimeout(toastTimer); $('#toast').textContent = message; $('#toast').hidden = false; toastTimer = setTimeout(() => $('#toast').hidden = true, 3500); }
function basicHeader(login, password) { const bytes = new TextEncoder().encode(`${login}:${password}`); return 'Basic ' + btoa(Array.from(bytes, b => String.fromCharCode(b)).join('')); }
async function requestApi({ method = 'GET', path, data = {} }, authorization, signal) {
  const url = new URL(apiBase + path, location.href);
  const options = { method, signal, cache: 'no-store', redirect: 'error', headers: { Accept: 'application/json', Authorization: authorization } };
  if (method === 'GET') {
    for (const [key, value] of Object.entries(data)) {
      if (value !== '' && value != null) url.searchParams.set(key, value);
    }
  } else if (method !== 'OPTIONS') {
    options.headers['Content-Type'] = 'application/json';
    options.body = JSON.stringify(data);
  }
  try {
    return await fetch(url, options);
  } catch (error) {
    if (error.name === 'AbortError') throw error;
    throw new Error('Не удалось связаться с API. Проверь, запущены ли фронтенд и Spring, и проверь адрес подключения.');
  }
}

const PROBE_ID = '00000000-0000-0000-0000-000000000000';
const OVERLONG_FILTER = '0'.repeat(51);
const READ_PROBES = {
  admin: ['/admin/employees/not-a-uuid', 400],
  student: ['/student/info/' + OVERLONG_FILTER, 400],
  accountant: ['/booker/report/allStudentsBySpeciality?specialityCode=' + OVERLONG_FILTER, 400],
  applicant: ['/applicants/rating', 400],
  admissions: ['/applicant/' + PROBE_ID + '/profile', 404],
};

async function hasReadAccess(role, authorization, signal) {
  // Эти параметры приводят к ошибке ввода или отсутствию записи только после проверки роли.
  const [path, expectedStatus] = READ_PROBES[role];
  const response = await requestApi({ path }, authorization, signal);
  if (response.status === 401 || response.status === 403) return false;
  const payload = await response.json().catch(() => null);
  if (response.status === expectedStatus && payload?.responseCode === expectedStatus && payload.isError === true) return true;
  if (role === 'admissions' && response.ok && payload && !payload.isError) return true;
  throw new Error(response.status >= 500 && payload?.error ? payload.error : 'Ответ API не совпадает с текущим контрактом. Проверь адрес сервера.');
}

async function hasWriteAccess(path, authorization, signal) {
  // OPTIONS пропускается тем же правилом доступа, что и изменение, и не вызывает обработчик записи.
  const response = await requestApi({ method: 'OPTIONS', path }, authorization, signal);
  if (response.ok) return true;
  if (response.status === 401 || response.status === 403) return false;
  const payload = await response.json().catch(() => null);
  if (response.status >= 500 && payload?.error) throw new Error(payload.error);
  throw new Error('Не удалось проверить права на изменение. Проверь подключение к API.');
}

async function discoverAccess(authorization, signal) {
  if (await hasReadAccess('admin', authorization, signal)) {
    const admin = await hasWriteAccess('/admin/employees/' + PROBE_ID, authorization, signal);
    return { roles: ['admin'], writes: { admin } };
  }
  const [student, accountant, applicantArea] = await Promise.all(
    ['student', 'accountant', 'applicant'].map(role => hasReadAccess(role, authorization, signal))
  );
  const roles = [];
  if (accountant) roles.push('accountant');
  if (student) roles.push('student');
  let documents = false;
  if (applicantArea) {
    const [admissions, canWriteDocuments] = await Promise.all([
      hasReadAccess('admissions', authorization, signal),
      hasWriteAccess('/applicant/documents/edit/' + PROBE_ID, authorization, signal),
    ]);
    roles.unshift(admissions ? 'admissions' : 'applicant');
    documents = canWriteDocuments;
  }
  if (!roles.length) throw new Error('Не удалось войти. Проверь логин и пароль.');
  return { roles, writes: { documents } };
}

async function api(request, signal) {
  if (session.demo) return demoRequest(request.method || 'GET', request.path, request.data || {});
  const res = await requestApi(request, session.authorization, signal);
  const payload = res.status === 204 ? null : await res.json().catch(() => null);
  const errorMessage = typeof payload?.error === 'string' ? payload.error : payload?.message;
  if (!res.ok) {
    const messages = {400:'Проверь заполненные поля.',401:'Не удалось подтвердить вход. Войди снова.',403:'У твоей учётной записи нет доступа к этой операции.',404:'Запись не найдена. Проверь указанный ID.',409:'Операция конфликтует с существующими данными.'};
    throw new Error(errorMessage || messages[res.status] || `Не удалось выполнить запрос (${res.status}). Попробуй позже.`);
  }
  if (res.status !== 204 && payload == null) throw new Error('Сервер вернул неожиданный формат ответа.');
  if (payload?.isError || Number(payload?.responseCode) >= 400) throw new Error(errorMessage || 'Сервер не смог выполнить запрос.');
  return payload;
}
function fileToJson(file, signal) { return new Promise((resolve,reject) => {
  if (signal.aborted) return reject(new DOMException('Aborted', 'AbortError'));
  if (!file.size || file.size > MAX_FILE_BYTES) return reject(new Error(`Файл «${file.name}» должен быть размером от 1 байта до 5 МБ.`));
  const reader = new FileReader();
  const abort = () => reader.abort();
  signal?.addEventListener('abort', abort, { once:true });
  const cleanup = () => signal?.removeEventListener('abort', abort);
  reader.onerror = () => { cleanup(); reject(new Error(`Не удалось прочитать «${file.name}».`)); };
  reader.onabort = () => { cleanup(); reject(new DOMException('Aborted','AbortError')); };
  reader.onload = () => { cleanup(); resolve({ filename:file.name, contentType:file.type || 'application/octet-stream', size:file.size, content:String(reader.result).split(',')[1] }); };
  reader.readAsDataURL(file);
}); }
function resetDemo() {
  const person = { name:'Алексей', surname:'Примеров', patronymic:'Иванович', gender:1, birthDate:'2007-03-12', address:'г. Примерск, ул. Учебная, д. 1', passportSeries:'0120', passportNumber:'001234', kemVidan:'Учебный отдел', dataVidachi:'2024-01-15', codePodrazdelenia:'000-001', placeOfBirth:'Примерск', snils:'000-000-000 00', attestatNumber:'ДЕМО-2026', rating:4.8 };
  const employee = { employeeId: DEMO_EMPLOYEE_ID, login:'demo.staff', roles:[{role:'ADMISSIONS',permission:'READ'}] };
  demoState = { profiles:new Map([[DEMO_APPLICANT_ID,person]]), employees:new Map([[DEMO_EMPLOYEE_ID,employee]]), accounts:new Map() };
}
function randomId() { if (globalThis.crypto?.randomUUID) return crypto.randomUUID(); return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, c => { const r = Math.random()*16|0; return (c==='x'?r:(r&3|8)).toString(16); }); }
function demoRequest(method,path,data) {
  if (path.endsWith('/rating')) return { applicantsData:[{studentFullName:'Примерова Мария Олеговна',snils:'000-000-000 01',priority:1,totalScore:289},{studentFullName:'Примеров Алексей Иванович',snils:'000-000-000 00',priority:1,totalScore:276},{studentFullName:'Образцов Никита Андреевич',snils:'000-000-000 02',priority:2,totalScore:264}],isError:false };
  if (path === '/applicant/me/profile') return structuredClone(demoState.profiles.get(DEMO_APPLICANT_ID));
  const profile = path.match(/^\/applicant\/([^/]+)\/profile$/);
  if (profile) { const p=demoState.profiles.get(profile[1]); if (!p) throw new Error('В демо нет абитуриента с таким ID. Сначала зарегистрируй его в кабинете комиссии.'); return structuredClone(p); }
  if (path.startsWith('/applicant/documents/')) {
    const existingId = path.split('/')[4];
    if (existingId && !demoState.profiles.has(existingId)) throw new Error('Абитуриент не найден. Сначала зарегистрируй его.');
    const id = existingId || randomId();
    const { Gender, snilsNumber, pasportFile, attestatUploadDate, ...fields } = data;
    if (Gender !== undefined) fields.gender = Gender;
    if (snilsNumber !== undefined) fields.snils = snilsNumber;
    if (pasportFile !== undefined) fields.passportFile = pasportFile;
    demoState.profiles.set(id, { ...demoState.profiles.get(id), ...fields });
    return { applicantId:id, response:method==='POST'?'Документы сохранены':'Профиль обновлён' };
  }
  if (path === '/student/me/info') return {Faculty:'Информационные технологии',Napravlenie:'09.03.04',group:'ПИ-26',rating:4.8};
  if (path.startsWith('/student/') && path.endsWith('/payment')) return {responseCode:200,response:'Есть задолженность по оплате.',fullName:'Примеров Алексей Иванович',paidAmount:90000,remainingToPay:90000,lastPaidMonth:'2026-09',debtAmount:30000};
  if (path.endsWith('/program')) return {specialtyId:'61db0f16-d1fd-510b-88ee-314796504527',programName:'Программная инженерия',studyDuration:4,studyForm:'Очная'};
  if (path.endsWith('/certificate')) { const bytes=new TextEncoder().encode('ДЕМОНСТРАЦИОННАЯ СПРАВКА\nПримеров Алексей Иванович\nФакультет информационных технологий\n2026 год'); return {certificate:{filename:'Демо-справка.txt',contentType:'text/plain',size:bytes.length,content:btoa(Array.from(bytes,b=>String.fromCharCode(b)).join(''))}}; }
  const student = { studentName:'Алексей', studentSurname:'Примеров', studentPatronymic:'Иванович', directionCode:'09.03.04', group:'ПИ-26' };
  if (path.startsWith('/accountant/documents/')) return { ...omit(student, 'group'), durationOfStudyDays:1460, totalCost:720000 };
  if (path.includes('allStudentsBySpeciality')) return [{ ...student, studentId:'19f03b95-4440-5ea0-a6b4-61c91888876e', rating:4.8, totalScore:276, paidThisYear:90000 }];
  if (path.includes('debtStudents')) return [{ ...student, debt:30000 }];
  if (path==='/admin/portal-accounts') { if(demoState.accounts.has(data.login)) throw new Error('Этот логин уже занят.'); if(!demoState.profiles.has(data.applicantId)) throw new Error('Абитуриент не найден.'); const account = { accountId:randomId(), ...omit(data, 'password') }; demoState.accounts.set(data.login,account); return account; }
  if (path==='/admin/employees' && method==='POST') { if([...demoState.employees.values()].some(e=>e.login===data.login)) throw new Error('Этот логин уже занят.'); const employee={employeeId:randomId(),login:data.login,roles:data.roles}; demoState.employees.set(employee.employeeId,employee); return structuredClone(employee); }
  const employeePath=path.match(/^\/admin\/employees\/([^/]+)(\/role)?$/);
  if (employeePath) {
    const employee = demoState.employees.get(employeePath[1]);
    if (!employee) throw new Error('Сотрудник не найден. Создай его в разделе «Новый сотрудник».');
    if (method === 'PATCH') {
      if (data.roles) employee.roles = data.roles;
      else if (employee.roles.length === 1) employee.roles = [{ ...employee.roles[0], ...data }];
      else throw new Error('Для нескольких ролей укажи полный набор ролей и прав.');
    }
    return structuredClone(employee);
  }
  throw new Error('Демонстрационные данные для этого раздела отсутствуют.');
}
function fileHtml(file) { return `<button type="button" class="file-download" data-file="${esc(JSON.stringify(file))}"><span class="file-icon">↧</span><span><strong>${esc(file.filename||'Документ')}</strong><small>${file.size ? (file.size/1024).toLocaleString('ru-RU',{maximumFractionDigits:1})+' КБ · ' : ''}Скачать файл</small></span><span>↗</span></button>`; }
function formatValue(key,value) {
  if (value==null || value==='') {
    const text = key === 'debtAmount' ? 'График платежей не определён' : 'Не указано';
    return `<span class="muted">${text}</span>`;
  }
  if (typeof value==='object' && 'content' in value && ('filename' in value || 'contentType' in value)) return fileHtml(value);
  if (key==='role') return `<span class="pill lavender">${esc(roleNames[value]||value)}</span>`;
  if (key==='permission') return esc(Object.fromEntries(PERM_OPTIONS)[value]||value);
  if (key==='Gender'||key==='gender') return esc({1:'Мужской',2:'Женский'}[value]||value);
  if (/^(debt|debtAmount|totalCost|paidAmount|paidThisYear|remainingToPay)$/.test(key) && Number.isFinite(Number(value))) {
    const overdue = (key === 'debt' || key === 'debtAmount') && Number(value) > 0;
    const amount = new Intl.NumberFormat('ru-RU', { style: 'currency', currency: 'RUB' }).format(Number(value));
    return `<strong${overdue ? ' class="debt-value"' : ''}>${amount}</strong>`;
  }
  if (Array.isArray(value)) return value.length?value.map(v=>typeof v==='object'?objectHtml(v):esc(v)).join(''):'<span class="muted">Нет назначений</span>';
  if (typeof value==='object') return objectHtml(value);
  if (typeof value==='boolean') return value?'Да':'Нет';
  if (key === 'lastPaidMonth' && /^\d{4}-\d{2}$/.test(value)) {
    return new Date(`${value}-01T12:00:00`).toLocaleDateString('ru-RU', { month: 'long', year: 'numeric' });
  }
  if (/^\d{4}-\d{2}-\d{2}$/.test(value)) return new Date(`${value}T12:00:00`).toLocaleDateString('ru-RU');
  if (/Id$/.test(key)||key==='id') return `<span class="id-value">${esc(value)}</span><button class="copy-btn" type="button" data-copy="${esc(value)}" aria-label="Скопировать ID">⧉</button>`;
  return esc(value);
}
function objectHtml(data) { return `<dl class="kv">${Object.entries(data).filter(([k,v])=>!hiddenKeys.has(k)&&k!=='password').map(([k,v])=>`<div><dt>${esc(labels[k]||k)}</dt><dd>${formatValue(k,v)}</dd></div>`).join('')}</dl>`; }
function emptyHtml(title,text) { return `<div class="empty-state"><span class="empty-icon" aria-hidden="true">✧</span><h3>${esc(title)}</h3><p>${esc(text)}</p></div>`; }
function renderData(out,data,page) {
  if (data==null) { out.innerHTML=emptyHtml('Пока нет данных','Сервер вернул пустой ответ.'); return; }
  let rows=Array.isArray(data)?data:['applicantsData','items','students','debtors'].map(k=>data[k]).find(Array.isArray);
  if (rows) { if(!rows.length) { out.innerHTML=emptyHtml('Здесь пока пусто','По выбранным параметрам ничего не найдено.'); return; } renderTable(out,rows,page); return; }
  out.innerHTML=`<div class="section-heading"><h3>${page.id==='profile'?'Личное дело':'Готово!'}</h3><span class="pill mint">✓ Данные получены</span></div><div class="card data-card">${typeof data==='object'?objectHtml(data):`<p>${esc(data)}</p>`}</div>`;
}
function renderTable(out,originalRows,page) {
  let query=''; let sortKey=''; let asc=true;
  const rows=originalRows.map(r=>typeof r==='object'&&r!==null?r:{response:r});
  const cols=[...new Set(rows.flatMap(r=>Object.keys(r)))].filter(k=>!hiddenKeys.has(k)&&k!=='password');
  out.innerHTML=`<div class="section-heading"><h3>${page.id.startsWith('rating')?'Конкурсный список':'Результаты'}</h3><span class="pill mint">${rows.length} записей</span></div><div class="table-toolbar"><label class="search-field"><span class="sr-only">Поиск по результатам</span><input type="search" placeholder="⌕ Поиск по списку" data-search></label><button class="btn small-btn" type="button" data-export>Скачать CSV ↧</button></div><div class="table-card"><table><caption class="sr-only">${esc(page.title)}</caption><thead><tr>${cols.map(k=>`<th scope="col" aria-sort="none"><button type="button" data-sort="${esc(k)}">${esc(labels[k]||k)} <span>↕</span></button></th>`).join('')}</tr></thead><tbody></tbody></table><div class="table-empty" hidden>Ничего не найдено. Попробуй другой запрос.</div></div><p class="small muted" data-count></p>`;
  let visible=[];
  function update() { visible=rows.filter(r=>Object.values(r).some(v=>String(v??'').toLocaleLowerCase('ru').includes(query))); if(sortKey) visible.sort((a,b)=>{const x=a[sortKey],y=b[sortKey];return (typeof x==='number'&&typeof y==='number'?x-y:String(x??'').localeCompare(String(y??''),'ru',{numeric:true}))*(asc?1:-1);}); $('tbody',out).innerHTML=visible.map(r=>`<tr>${cols.map(k=>`<td>${formatValue(k,r[k])}</td>`).join('')}</tr>`).join(''); $('.table-empty',out).hidden=visible.length>0; $('[data-count]',out).textContent=`Показано ${visible.length} из ${rows.length}`; }
  $('[data-search]',out).addEventListener('input',e=>{query=e.target.value.toLocaleLowerCase('ru').trim();update();});
  out.querySelectorAll('[data-sort]').forEach(button=>button.onclick=()=>{asc=sortKey===button.dataset.sort?!asc:true;sortKey=button.dataset.sort;out.querySelectorAll('th').forEach(th=>th.setAttribute('aria-sort','none'));button.closest('th').setAttribute('aria-sort',asc?'ascending':'descending');update();});
  $('[data-export]',out).onclick=()=>{const csvCell=v=>{let s=typeof v==='object'?JSON.stringify(v):String(v??'');if(/^[=+\-@\t\r]/.test(s))s="'"+s;return '"'+s.replace(/"/g,'""')+'"';};const csv='\ufeff'+[cols.map(k=>labels[k]||k),...visible.map(r=>cols.map(k=>r[k]))].map(r=>r.map(csvCell).join(';')).join('\r\n');download(new Blob([csv],{type:'text/csv;charset=utf-8'}),page.title+'.csv');};
  update();
}
function download(blob,name) { const url=URL.createObjectURL(blob);const a=Object.assign(document.createElement('a'),{href:url,download:name||'Документ'});document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),2000); }
document.addEventListener('click',async e=>{
  const fileButton=e.target.closest('[data-file]');
  if(fileButton) { try { const file=JSON.parse(fileButton.dataset.file); const bytes=typeof file.content==='string'?Uint8Array.from(atob(file.content),c=>c.charCodeAt(0)):new Uint8Array(file.content); download(new Blob([bytes],{type:file.contentType||'application/octet-stream'}),file.filename); }catch {toast('Не удалось скачать файл: некорректное содержимое.');} }
  const copy=e.target.closest('[data-copy]');if(copy){try{await navigator.clipboard.writeText(copy.dataset.copy);toast('ID скопирован');}catch{toast('Скопируй ID из строки вручную.');}}
  const settingsButton = e.target.closest('[data-settings]');
  if (settingsButton) {
    $('#settings-form').elements.apiBase.value = apiBase === '/api' ? '' : apiBase;
    $('#settings-error').hidden = true;
    $('#settings-dialog').showModal();
  }
});
function fieldHtml(f,value='') {
  const attrs = [
    `name="${esc(f.name)}"`, f.required && 'required',
    f.uuid && `pattern="${uuidPattern}" title="UUID в формате xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"`,
    f.pattern && `pattern="${esc(f.pattern)}"`, f.hint && `title="${esc(f.hint)}"`,
    f.minLength && `minlength="${f.minLength}"`, f.maxLength && `maxlength="${f.maxLength}"`,
    f.inputmode && `inputmode="${f.inputmode}"`,
  ].filter(Boolean).join(' ');
  const text = `<span>${esc(f.label)}<i class="required-mark"${f.required ? '' : ' hidden'}> *</i></span>`;
  if(f.type==='select')return `<label>${text}<select ${attrs}>${!f.required||f.name==='Gender'?'<option value="">Выбрать…</option>':''}${f.options.map(([v,t])=>`<option value="${esc(v)}"${String(v)===String(value)?' selected':''}>${esc(t)}</option>`).join('')}</select></label>`;
  if(f.type==='file')return `<label class="upload-field">${text}<span class="upload-box"><span class="upload-icon">↥</span><strong data-file-label>Выбрать файл</strong><small>До 5 МБ</small><input type="file" ${attrs}></span></label>`;
  return `<label>${text}<input ${attrs} type="${f.type}" value="${esc(value)}" placeholder="${esc(f.placeholder||'')}"${f.type==='password'?' autocomplete="new-password"':''}></label>`;
}
function prefill(f,page) {
  if (f.name === 'id') {
    if (session.role === 'admin') return lastEmployeeId;
    if (session.role === 'accountant') return lastStudentId;
    if (session.demo && session.role === 'applicant') return DEMO_APPLICANT_ID;
    return lastApplicantId;
  }
  if(f.name==='applicantId')return lastApplicantId;
  if(!session.demo)return '';
  if(f.name==='professionCode'||f.name==='directionCode')return '09.03.04';
  if(f.name==='specialtyId'||page.id==='bySpec'&&f.name==='specialityCode')return '61db0f16-d1fd-510b-88ee-314796504527';
  return '';
}
function rolePickerHtml(){return `<fieldset class="multi-roles"><legend>Роли и права</legend>${ROLE_OPTIONS.map(([role,title])=>`<div class="role-assignment"><label class="check"><input type="checkbox" name="assignedRole" value="${role}">${title}</label><label><span class="sr-only">Права: ${title}</span><select name="permission_${role}" disabled>${PERM_OPTIONS.map(([v,t])=>`<option value="${v}">${t}</option>`).join('')}</select></label></div>`).join('')}</fieldset>`;}
function formGroups(page){
  if(!page.fields.some(f=>f.name==='passportSeries'))return `<div class="form-grid">${page.fields.map(f=>fieldHtml(f,prefill(f,page))).join('')}</div>`;
  const groups = [
    ['Запись', 'id', 'mode'],
    ['Личные данные', 'surname', 'name', 'patronymic', 'birthDate', 'Gender', 'placeOfBirth', 'address'],
    ['Паспортные данные', 'passportSeries', 'passportNumber', 'kemVidan', 'dataVidachi', 'codePodrazdelenia'],
    ['СНИЛС и аттестат', 'snilsNumber', 'attestatNumber', 'attestatUploadDate'],
    ['Сканы документов', 'pasportFile', 'snilsFile', 'attestatFile'],
  ];
  return groups.map(([title, ...names]) => {
    const fields = page.fields.filter(f => names.includes(f.name));
    if (!fields.length) return '';
    return `<section class="form-section"><h3>${title}</h3><div class="form-grid">${fields.map(f => fieldHtml(f, prefill(f, page))).join('')}</div></section>`;
  }).join('');
}
function currentPages() {
  return ROLES[session.role].pages.filter(page => !page.write || session.writes[page.write]);
}
function renderHome(){
  const pages = currentPages();
  $('#main').innerHTML=`<div class="page-kicker">ТВОЙ КАМПУС, ТВОИ ВОЗМОЖНОСТИ</div><div class="page-title"><div><h1>${session.role==='applicant'?'Навстречу новому!':session.role==='student'?'Привет, большие планы!':'Хороший день для важных дел.'}<span class="title-star">✦</span></h1><p>${descriptions[session.role]}</p></div></div><section class="hero-card"><div><span class="pill">ВСЁ НАЧИНАЕТСЯ ЗДЕСЬ</span><h2>${session.role==='applicant'?'Твоё будущее —<br>уже на горизонте.':session.role==='student'?'Больше времени<br>на главное.':'Каждая деталь<br>на своём месте.'}</h2><p>Выбери задачу — и давай разберёмся вместе.</p><button class="btn dark" type="button" data-open="${pages[0].id}">${pages[0].title} ↗</button></div><div class="hero-art" aria-hidden="true"><span class="hero-spark">✦</span><div class="book book-one"><i></i><b>● ●<br>⌣</b></div><div class="book book-two"><b>● ●<br>⌣</b></div><span class="hero-label">у тебя получится!</span></div></section><div class="section-heading"><h2>Чем займёмся?</h2><span class="muted small">Всё нужное в пару кликов</span></div><div class="task-grid">${pages.map((p,i)=>`<button class="task-card tone-${i%4}" type="button" data-open="${p.id}"><span class="task-icon">${p.icon}</span><span class="task-arrow">↗</span><strong>${p.title}</strong><span>${esc(p.desc||({profile:'Личные данные и прикреплённые документы',contract:'Информация о стоимости и сроке обучения',baseAdd:'Паспорт, СНИЛС и другие документы',empAdd:'Создай доступ для нового сотрудника',empGet:'Роли и данные по ID сотрудника'}[p.id])||'Перейти к задаче')}</span></button>`).join('')}</div><div class="bottom-note"><span>✳</span><div><strong>Маленькие шаги. Большие возможности.</strong><p>Документы, информация и важные решения — здесь, когда понадобятся.</p></div></div>`;
  $('#main').querySelectorAll('[data-open]').forEach(b=>b.onclick=()=>navigate(b.dataset.open));
}
function openPersonalPage(page) {
  $('#main').innerHTML = `
    <button type="button" class="text-btn back-btn" id="back-home">← На главную</button>
    <div class="page-title">
      <div>
        <h1>${esc(page.title)} <span class="title-star" aria-hidden="true">${page.icon}</span></h1>
        ${page.desc ? `<p>${esc(page.desc)}</p>` : ''}
      </div>
    </div>
    <section id="result" class="result" aria-live="polite"></section>`;
  $('#back-home').onclick = () => navigate('home');
  const result = $('#result');

  async function load() {
    controller?.abort();
    controller = new AbortController();
    const { signal } = controller;
    result.setAttribute('aria-busy', 'true');
    result.innerHTML = '<div class="loading-state"><span class="spinner"></span><p>Загружаем данные…</p></div>';
    try {
      const data = await api({ path: page.ownPath }, signal);
      if (!signal.aborted) renderData(result, data, page);
    } catch (error) {
      if (signal.aborted) return;
      result.innerHTML = `<p class="notice error" role="alert">${esc(error.message)}</p>
        <div class="button-row"><button type="button" class="btn" id="reload-personal">Повторить</button></div>`;
      $('#reload-personal', result).onclick = load;
    } finally {
      result.setAttribute('aria-busy', 'false');
    }
  }
  load();
}
function openPage(page){
  const main=$('#main');
  main.innerHTML=`<button type="button" class="text-btn back-btn" id="back-home">← На главную</button><div class="page-kicker">${esc(ROLES[session.role].title.toUpperCase())}</div><div class="page-title"><div><h1>${esc(page.title)} <span class="title-star">${page.icon}</span></h1><p>${esc(page.desc||'Заполни данные ниже — остальное сделаем вместе.')}</p></div></div><div class="work-area"><div class="work-primary"><form id="page-form" class="card form-card">${formGroups(page)}${page.multipleRoles?rolePickerHtml():''}<p id="form-error" class="notice error" role="alert" hidden></p><div class="form-footer"><span class="small muted">* Обязательные поля</span><button type="submit" class="btn primary">${esc(page.submitLabel || (page.write ? 'Сохранить' : 'Показать данные'))} <span>↗</span></button></div></form><section id="result" class="result" aria-live="polite">${emptyHtml('Всё готово к началу','Заполни форму, и результат появится здесь.')}</section></div><aside class="help-card"><span class="help-star">✳</span><h3>Маленькая подсказка</h3><p>${page.fields.some(f=>f.type==='file')?'Прикрепляй чёткие сканы. Весь текст на документе должен читаться.':page.id.startsWith('rating')?'Приоритет показывает, каким по счёту абитуриент выбрал это направление. Сумма баллов приходит из конкурсного списка.':'Проверь данные перед отправкой. ID — это уникальный идентификатор записи в системе.'}</p><div class="help-divider"></div><small>${session.demo?'Сейчас ты в демо. Все данные вымышлены.':'Доступ к данным определяется твоей учётной записью.'}</small></aside></div>`;
  $('#back-home').onclick=()=>navigate('home');
  const form=$('#page-form'),out=$('#result'),error=$('#form-error');
  form.querySelectorAll('input[type=file]').forEach(input => {
    input.onchange = () => {
      const file = input.files[0];
      const invalid = file && (!file.size || file.size > MAX_FILE_BYTES);
      input.setCustomValidity(invalid ? 'Размер файла должен быть от 1 байта до 5 МБ.' : '');
      $('[data-file-label]', input.closest('label')).textContent = file ? file.name : 'Выбрать файл';
    };
  });
  form.querySelectorAll('[name=assignedRole]').forEach(input => {
    input.onchange = () => { form.elements['permission_' + input.value].disabled = !input.checked; };
  });
  if (page.id === 'edit') {
    form.elements.mode.onchange = () => {
      const full = form.elements.mode.value === 'PUT';
      for (const field of personFields) {
        const input = form.elements[field.name];
        input.required = full && !!field.required;
        $('.required-mark', input.closest('label')).hidden = !input.required;
      }
    };
  }
  form.onsubmit = async event => {
    event.preventDefault();
    error.hidden = true;
    if (!form.reportValidity()) return;

    controller?.abort();
    controller = new AbortController();
    const { signal } = controller;
    const button = $('button[type=submit]', form);
    const original = button.innerHTML;
    button.disabled = true;
    button.textContent = 'Одну минутку…';
    out.setAttribute('aria-busy', 'true');
    try {
      const values = {};
      for (const field of page.fields) {
        const input = form.elements[field.name];
        if (field.type === 'file') {
          if (input.files[0]) values[field.name] = await fileToJson(input.files[0], signal);
          continue;
        }
        const value = field.type === 'password' ? input.value : input.value.trim();
        if (!value) {
          if (input.required) throw new Error(`Заполни поле «${field.label}».`);
          continue;
        }
        values[field.name] = field.numeric ? Number(value) : value;
      }
      if (page.multipleRoles) {
        values.roles = [...form.querySelectorAll('[name=assignedRole]:checked')].map(input => ({
          role: input.value,
          permission: form.elements['permission_' + input.value].value,
        }));
        if (!values.roles.length) throw new Error('Выбери хотя бы одну роль.');
      }
      if (values.password && new TextEncoder().encode(values.password).length > 72) {
        throw new Error('Пароль должен занимать не больше 72 байт.');
      }
      if (values.attestatUploadDate && !values.attestatNumber) throw new Error('Для даты загрузки укажи номер аттестата.');
      const request = page.build(values);
      if (request.method === 'PATCH' && !Object.keys(request.data).length) {
        throw new Error('Заполни хотя бы одно поле для обновления.');
      }
      if (signal.aborted) return;
      out.innerHTML = '<div class="loading-state"><span class="spinner"></span><p>Загружаем данные…</p></div>';
      const data = await api(request, signal);
      if (signal.aborted) return;

      if (data?.applicantId) lastApplicantId = data.applicantId;
      if (page.id === 'profile') lastApplicantId = values.id;
      if (data?.employeeId) lastEmployeeId = data.employeeId;
      if (page.id === 'contract') lastStudentId = values.id;
      if (form.elements.password) form.elements.password.value = '';
      renderData(out, data, page);
      if (page.write) toast(session.demo ? 'Сохранено в деморежиме' : 'Изменения сохранены');
    } catch (failure) {
      if (signal.aborted) return;
      error.textContent = failure.message;
      error.hidden = false;
      out.innerHTML = emptyHtml('Не удалось выполнить запрос', 'Проверь сообщение выше и попробуй ещё раз.');
    } finally {
      button.disabled = false;
      button.innerHTML = original;
      out.setAttribute('aria-busy', 'false');
    }
  };
}
function navigate(id) {
  controller?.abort();
  const pages = currentPages();
  const page = pages.find(item => item.id === id);
  $('#current-section').textContent = page?.title || 'Обзор';
  const menu = [{ id: 'home', title: 'Главная', icon: '⌂' }, ...pages];
  $('#nav').innerHTML = menu.map(item => `
    <button type="button" data-page="${item.id}"${item.id === id ? ' aria-current="page"' : ''}>
      <span class="nav-icon">${item.icon}</span>${esc(item.title)}
      ${item.id === id ? '<span class="nav-dot">●</span>' : ''}
    </button>`).join('');
  $('#nav').querySelectorAll('button').forEach(button => {
    button.onclick = () => navigate(button.dataset.page);
  });
  if (page?.ownPath) openPersonalPage(page);
  else if (page) openPage(page);
  else renderHome();
  window.scrollTo(0, 0);
}

function showApp() {
  const role = ROLES[session.role];
  $('#login-screen').hidden = true;
  $('#app').hidden = false;
  $('#role-name').textContent = role.title;
  $('#role-icon').textContent = role.icon;
  $('#mode-badge').textContent = '✦ Демо';
  $('#mode-badge').hidden = !session.demo;
  $('#demo-banner').hidden = !session.demo;
  $('#role-switcher-wrap').hidden = session.roles.length < 2;
  $('#role-switcher').innerHTML = session.roles.map(key =>
    `<option value="${key}"${key === session.role ? ' selected' : ''}>${ROLES[key].title}</option>`
  ).join('');
  $('#who').textContent = session.login.slice(0, 1).toUpperCase();
  $('#who').title = session.login;
  navigate('home');
}

const loginForm = $('#login-form');
const loginError = $('#login-error');
const loginSubmit = $('#login-submit');
const demoButton = $('#demo-enter');
const passwordToggle = $('#password-toggle');

function hidePassword() {
  loginForm.elements.password.type = 'password';
  passwordToggle.setAttribute('aria-label', 'Показать пароль');
}

function logout() {
  controller?.abort();
  session = null;
  demoState = null;
  lastApplicantId = '';
  lastEmployeeId = '';
  lastStudentId = '';
  $('#main').replaceChildren();
  $('#app').hidden = true;
  $('#login-screen').hidden = false;
  loginForm.elements.password.value = '';
  loginError.hidden = true;
  $('#toast').hidden = true;
  hidePassword();
}

loginForm.onsubmit = async event => {
  event.preventDefault();
  if (loginController) return;
  loginError.hidden = true;
  const login = loginForm.elements.login.value.trim();
  if (!new RegExp(`^${loginPattern}$`).test(login)) {
    loginError.textContent = 'Введи логин из латинских букв, цифр или знаков ._-';
    loginError.hidden = false;
    return;
  }
  const authorization = basicHeader(login, loginForm.elements.password.value);
  loginController = new AbortController();
  const request = loginController;
  const timeout = setTimeout(() => request.abort('timeout'), 20000);
  const originalLabel = loginSubmit.innerHTML;
  demoButton.disabled = true;
  loginSubmit.disabled = true;
  loginSubmit.textContent = 'Проверяем доступ…';
  hidePassword();
  try {
    const access = await discoverAccess(authorization, request.signal);
    if (request.signal.aborted) return;
    session = { login, authorization, ...access, role: access.roles[0], demo: false };
    loginForm.elements.password.value = '';
    showApp();
  } catch (error) {
    if (request.signal.aborted && request.signal.reason !== 'timeout') return;
    loginError.textContent = request.signal.aborted ? 'API не ответил вовремя. Попробуй ещё раз.' : error.message;
    loginError.hidden = false;
  } finally {
    clearTimeout(timeout);
    request.abort();
    loginController = null;
    loginSubmit.innerHTML = originalLabel;
    loginSubmit.disabled = false;
    demoButton.disabled = false;
  }
};

demoButton.onclick = () => {
  resetDemo();
  loginForm.elements.password.value = '';
  lastApplicantId = DEMO_APPLICANT_ID;
  lastEmployeeId = DEMO_EMPLOYEE_ID;
  lastStudentId = DEMO_STUDENT_NUMBER;
  session = { role: 'applicant', roles: Object.keys(ROLES), writes: { admin: true, documents: true }, demo: true, login: 'Демо' };
  showApp();
};
$('#role-switcher').onchange = event => {
  if (!session.roles.includes(event.target.value)) return;
  session.role = event.target.value;
  showApp();
};
$('#logout').onclick = logout;
passwordToggle.onclick = () => {
  const field = loginForm.elements.password;
  if (field.type === 'text') hidePassword();
  else {
    field.type = 'text';
    passwordToggle.setAttribute('aria-label', 'Скрыть пароль');
  }
};
$('#close-settings').onclick = () => $('#settings-dialog').close();
$('#settings-form').onsubmit = event => {
  event.preventDefault();
  const address = event.currentTarget.elements.apiBase.value.trim();
  let next = '/api';
  if (address) {
    try {
      const url = new URL(address);
      if (!['http:', 'https:'].includes(url.protocol) || url.username || url.password || url.search || url.hash) throw new Error();
      next = url.href.replace(/\/+$/, '');
    } catch {
      $('#settings-error').textContent = 'Введи адрес HTTP или HTTPS без логина, пароля и параметров.';
      $('#settings-error').hidden = false;
      return;
    }
  }
  if (next !== apiBase) {
    loginController?.abort();
    if (session && !session.demo) logout();
    apiBase = next;
    storage.set('campus.connection', apiBase);
  }
  $('#settings-dialog').close();
  toast('Настройки подключения сохранены');
};
$('.sidebar .brand').onclick = event => { event.preventDefault(); navigate('home'); };

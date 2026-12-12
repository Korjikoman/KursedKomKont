'use strict';

const $ = (selector, root = document) => root.querySelector(selector);
const $all = (selector, root = document) => [...root.querySelectorAll(selector)];
const html = value => String(value ?? '').replace(/[&<>"']/g, char => ({
  '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
}[char]));
const field = (name, label, props = {}) => ({ name, label, type: 'text', ...props });
const required = { required: true };
const uuid = '[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}';
const loginPattern = '[A-Za-z0-9._\\-]{3,100}';
const fileLimit = 5 * 1024 * 1024;
const roles = {
  admissions: 'Приёмная комиссия',
  admin: 'Администратор',
  accountant: 'Бухгалтер',
  applicant: 'Абитуриент',
  student: 'Студент',
};
const roleLabels = Object.fromEntries(Object.entries(roles).map(([key, title]) => [key.toUpperCase(), title]));
const permissions = { READ: 'Только чтение', READ_WRITE: 'Чтение и запись' };
const employeeRoles = ['ADMISSIONS', 'ACCOUNTANT', 'ADMIN'];

const applicant = field('applicantId', 'UUID абитуриента', { ...required, pattern: uuid });
const student = field('studentId', 'UUID студента', { ...required, pattern: uuid });
const certificateNumber = field('attestatNumber', 'Номер аттестата', { maxlength: 100 });
const certificateFields = [
  certificateNumber,
  field('attestatUploadDate', 'Дата загрузки аттестата', { type: 'date' }),
];
const scanFields = [
  field('pasportFile', 'Скан паспорта', { type: 'file' }),
  field('snilsFile', 'Скан СНИЛС', { type: 'file' }),
  field('attestatFile', 'Скан аттестата', { type: 'file' }),
];
const personGroups = [
  ['Личные данные', [
    field('surname', 'Фамилия', { ...required, maxlength: 100 }),
    field('name', 'Имя', { ...required, maxlength: 100 }),
    field('patronymic', 'Отчество', { maxlength: 100 }),
    field('birthDate', 'Дата рождения', { type: 'date' }),
    field('Gender', 'Пол', { type: 'select', options: [['', 'Не указан'], ['1', 'Мужской'], ['2', 'Женский']], numeric: true }),
    field('placeOfBirth', 'Место рождения', { maxlength: 255 }),
    field('address', 'Адрес регистрации', { maxlength: 500 }),
  ]],
  ['Паспорт', [
    field('passportSeries', 'Серия паспорта', { ...required, maxlength: 20, inputmode: 'numeric' }),
    field('passportNumber', 'Номер паспорта', { ...required, maxlength: 20, inputmode: 'numeric' }),
    field('kemVidan', 'Кем выдан', { ...required, maxlength: 255 }),
    field('dataVidachi', 'Дата выдачи', { ...required, type: 'date' }),
    field('codePodrazdelenia', 'Код подразделения', { ...required, maxlength: 20, placeholder: '000-001' }),
  ]],
  ['СНИЛС и аттестат', [
    field('snilsNumber', 'СНИЛС', { ...required, maxlength: 20, placeholder: '000-000-000 00' }),
    ...certificateFields,
  ]],
  ['Сканы документов', scanFields],
];
const profileFields = personGroups.flatMap(([, fields]) => fields);
const credentials = [
  field('login', 'Логин', { ...required, maxlength: 100, pattern: loginPattern, placeholder: 'От 3 символов', autocomplete: 'off' }),
  field('password', 'Начальный пароль', { ...required, type: 'password', minlength: 8, maxlength: 72, autocomplete: 'new-password' }),
];
const employeeSelector = [
  field('userId', 'UUID сотрудника', { pattern: uuid }),
  field('login', 'Логин сотрудника', { maxlength: 100, pattern: loginPattern }),
];
const codeField = field('professionCode', 'Код или UUID направления', { ...required, maxlength: 50, placeholder: 'Например, 09.03.04' });
const specialty = field('specialityCode', 'Код или UUID специальности', { maxlength: 50, placeholder: 'Все специальности' });
const docs = '/applicant/documents/';
const post = (path, body) => ({ method: 'POST', path, body });
const lookup = body => post('/admin/employees/get', body);

const pages = {
  rating: { title: 'Рейтинг абитуриентов', icon: '≡', description: 'Конкурсный список по выбранному направлению.', type: 'filter', fields: [codeField], request: query => ({ path: '/applicant/applicants/rating', query }), array: 'applicantsData', columns: ['position', 'studentFullName', 'snils', 'totalScore', 'priority'], resultTitle: 'Конкурсный список' },
  applicants: { title: 'Абитуриенты', icon: '▤', write: 'admissions', type: 'register' },
  create: { title: 'Новый абитуриент', parent: 'applicants', write: 'admissions', groups: personGroups, request: body => post(docs + 'baseAdd', body), submit: 'Зарегистрировать' },
  edit: {
    title: 'Изменить анкету', parent: 'applicants', write: 'admissions',
    groups: [['Анкета', [applicant, field('mode', 'Режим сохранения', { type: 'select', options: [['PATCH', 'Сохранить изменения'], ['PUT', 'Передать основные данные целиком']] })]], ...personGroups],
    request: ({ applicantId, mode, ...body }) => ({ method: mode, path: docs + 'edit/' + applicantId, body }),
  },
  add: {
    title: 'Добавить аттестат', icon: '+', parent: 'applicants', write: 'certificate',
    fields: [applicant, { ...certificateNumber, ...required }, certificateFields[1], scanFields[2]],
    request: ({ applicantId, ...body }) => post(docs + 'add/' + applicantId, body),
  },
  enroll: { title: 'Зачислить', parent: 'applicants', write: 'admissions', fields: [applicant], request: body => post(docs + 'changeStatus', body), submit: 'Зачислить' },
  expel: {
    title: 'Отчислить студента', icon: '−', write: 'admissions', fields: [student], request: body => post(docs + 'expel', body), submit: 'Отчислить',
    confirm: 'У студента будет закрыт доступ к кабинету. Подтвердите отчисление.',
  },
  remove: {
    title: 'Удалить абитуриента', parent: 'applicants', write: 'admissions', fields: [applicant], submit: 'Удалить',
    request: ({ applicantId }) => ({ method: 'DELETE', path: docs + 'deleteApplicant/' + applicantId }),
    confirm: 'Анкета будет удалена. Подтвердите удаление.',
  },
  profile: { title: 'Мой профиль', icon: '○', path: '/applicant/profile' },
  study: { title: 'Сведения об учёбе', icon: '▤', path: '/student/info' },
  program: { title: 'Программа обучения', icon: '▥', path: '/student/program' },
  payment: { title: 'Оплата обучения', icon: '₽', path: '/student/documents/payment' },
  certificate: { title: 'Справка об обучении', icon: '↧', path: '/student/documents/certificate' },
  students: { title: 'Студенты', icon: '▤', description: 'Учебные сведения и оплата за текущий год.', type: 'filter', fields: [specialty], request: query => ({ path: '/accountant/report/allStudentsBySpeciality', query }), array: 'student', columns: ['studentSurname', 'studentName', 'studentPatronymic', 'directionCode', 'group', 'rating', 'totalScore', 'paidThisYear', 'studentId'], resultTitle: 'Список студентов', initial: true },
  debtors: { title: 'Должники', icon: '≡', description: 'Студенты с просроченной задолженностью.', type: 'filter', fields: [specialty], request: query => ({ path: '/accountant/report/debtStudents', query }), array: 'debtor', columns: ['studentSurname', 'studentName', 'studentPatronymic', 'directionCode', 'group', 'debt'], resultTitle: 'Список должников', initial: true },
  contract: {
    title: 'Составить договор об оплате', icon: '₽', description: 'Если код направления не указан, используются реквизиты последнего договора.',
    fields: [field('studentId', 'UUID или номер студенческого билета', { ...required, maxlength: 50 }), field('directionCode', 'Код направления', { maxlength: 50 })],
    request: ({ studentId, ...query }) => ({ path: '/accountant/documents/payment/' + encodeURIComponent(studentId), query }), submit: 'Составить договор',
  },
  employees: {
    title: 'Сотрудники', icon: '○', description: 'Найдите учётную запись по логину или UUID.',
    fields: employeeSelector, request: lookup, submit: 'Найти сотрудника', employeeSelector: true,
  },
  employeeCreate: { title: 'Новый сотрудник', icon: '+', parent: 'employees', write: 'admin', fields: credentials, rolePicker: true, submit: 'Создать сотрудника', request: body => post('/admin/create/employee', body) },
  employeeEdit: { title: 'Назначить роли', parent: 'employees', write: 'admin', description: 'Укажите полный набор ролей и прав сотрудника.', fields: employeeSelector, employeeSelector: true, rolePicker: true, permissionPicker: true, request: ({ roles, ...userData }) => ({ method: 'PATCH', path: '/admin/employees/change/', body: { userData, roles } }) },
  portal: {
    title: 'Создать аккаунт абитуриента', icon: '↗', write: 'admin', submit: 'Создать аккаунт',
    fields: [applicant, ...credentials], request: body => post('/admin/portalAccount/create', { ...body, role: 'APPLICANT' }),
  },
};

const navigation = {
  admissions: ['applicants', 'rating', 'expel'],
  admin: ['employees', 'employeeCreate', 'portal'],
  accountant: ['students', 'debtors', 'contract'],
  student: ['study', 'program', 'payment', 'certificate'],
  applicant: ['profile', 'rating', 'add'],
};
const labels = {
  position: 'Место', studentFullName: 'ФИО абитуриента', snils: 'СНИЛС', totalScore: 'Сумма баллов', priority: 'Приоритет',
  studentSurname: 'Фамилия', studentName: 'Имя', studentPatronymic: 'Отчество', directionCode: 'Код направления',
  group: 'Группа', rating: 'Средний балл', paidThisYear: 'Оплачено за год', studentId: 'UUID студента', debt: 'Просроченная задолженность',
  surname: 'Фамилия', name: 'Имя', patronymic: 'Отчество', gender: 'Пол', placeOfBirth: 'Место рождения', birthDate: 'Дата рождения',
  address: 'Адрес регистрации', passport: 'Паспорт', passportSeries: 'Серия паспорта', passportNumber: 'Номер паспорта',
  kemVidan: 'Кем выдан паспорт', dataVidachi: 'Дата выдачи', codePodrazdelenia: 'Код подразделения',
  attestatNumber: 'Номер аттестата', passportFile: 'Скан паспорта', snilsFile: 'Скан СНИЛС', attestatFile: 'Скан аттестата',
  applicantId: 'UUID абитуриента', employeeId: 'UUID сотрудника', accountId: 'UUID учётной записи', fullName: 'ФИО', status: 'Статус',
  login: 'Логин', password: 'Пароль', role: 'Роль', roles: 'Роли и права', permission: 'Права', response: 'Сообщение',
  Faculty: 'Факультет', Napravlenie: 'Код направления', specialtyId: 'UUID специальности', programName: 'Образовательная программа',
  studyDuration: 'Срок обучения, лет', studyForm: 'Форма обучения', certificate: 'Файл справки',
  paidAmount: 'Оплачено', remainingToPay: 'Осталось оплатить', debtAmount: 'Просроченная задолженность',
  lastPaidMonth: 'Последний оплаченный месяц', durationOfStudyDays: 'Срок обучения, дней', totalCost: 'Стоимость обучения',
};
const money = new Intl.NumberFormat('ru-RU', { style: 'currency', currency: 'RUB' });
const moneyKeys = new Set(['paidThisYear', 'paidAmount', 'remainingToPay', 'debtAmount', 'debt', 'totalCost']);
const metadata = new Set(['responseCode', 'isError', 'error', 'createRequest', 'password']);

let session;
let role;
let currentPage;
let toastTimer;

function canOpen(id) {
  const write = pages[id]?.write;
  if (write === 'certificate') return role === 'applicant' ? session.writes.applicant : session.writes.admissions;
  return !!pages[id] && (!write || !!session.writes[write]);
}

function toast(message) {
  clearTimeout(toastTimer);
  const target = $('#toast');
  target.textContent = message;
  target.hidden = false;
  toastTimer = setTimeout(() => { target.hidden = true; }, 3400);
}

function showError(element, error) {
  element.textContent = error.message;
  element.hidden = false;
}

function download(bytes, type, filename) {
  const url = URL.createObjectURL(new Blob([bytes], { type }));
  const link = Object.assign(document.createElement('a'), { href: url, download: filename });
  document.body.append(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 2000);
}

function readFile(file, signal) {
  if (!file.size || file.size > fileLimit) throw new Error('Размер файла должен быть от 1 байта до 5 МБ.');
  return new Promise((resolve, reject) => {
    signal.throwIfAborted();
    const reader = new FileReader();
    const abort = () => reader.abort();
    signal.addEventListener('abort', abort, { once: true });
    reader.onloadend = () => {
      signal.removeEventListener('abort', abort);
      if (signal.aborted) reject(signal.reason);
      else if (reader.error) reject(new Error('Не удалось прочитать файл «' + file.name + '».'));
      else resolve({
        filename: file.name,
        contentType: file.type || 'application/octet-stream',
        size: file.size,
        content: reader.result.split(',')[1],
      });
    };
    reader.readAsDataURL(file);
  });
}

function fieldHtml(item, value = '', filename) {
  const attr = [
    'name="' + html(item.name) + '"', item.required && 'required', item.readonly && 'readonly',
    ...['pattern', 'maxlength', 'minlength', 'placeholder', 'inputmode', 'autocomplete'].map(key =>
      item[key] && key + '="' + html(item[key]) + '"'),
  ].filter(Boolean).join(' ');
  let control = '<input ' + attr + ' type="' + item.type + '"' +
    (item.type === 'file' ? '' : ' value="' + html(value) + '"') + '>';
  if (item.type === 'select') control = '<select ' + attr + '>' + item.options.map(([key, title]) =>
    '<option value="' + html(key) + '"' + (String(value) === key ? ' selected' : '') + '>' + html(title) + '</option>'
  ).join('') + '</select>';
  const marker = item.required ? '' : ' hidden';
  const hint = item.type === 'file'
    ? '<small class="muted" data-file-hint>' + (filename ? 'Загружен файл «' + html(filename) + '» · ' : '') + 'До 5 МБ</small>' : '';
  return '<label class="field"><span>' + html(item.label) + '<i class="required"' + marker + '> *</i></span>' + control + hint + '</label>';
}

function resultEmpty(target, heading, detail = '') {
  target.innerHTML = '<div class="empty"><h2>' + html(heading) + '</h2>' + (detail ? '<p>' + html(detail) + '</p>' : '') + '</div>';
}

function valueHtml(key, value, files) {
  if (value == null || value === '') return '<span class="muted">—</span>';
  if (value && typeof value === 'object' && 'content' in value && 'filename' in value) {
    const index = files.push(value) - 1;
    return '<button type="button" class="button" data-download="' + index + '">Скачать ' + html(value.filename) + '</button>';
  }
  if (Array.isArray(value)) return value.length ? value.map(item =>
    item?.role ? html(roleLabels[item.role] ?? item.role) + ' · ' + html(permissions[item.permission] ?? item.permission) : html(item)
  ).join('<br>') : '<span class="muted">—</span>';
  if (typeof value === 'object') return detailsHtml(value, files);
  if (moneyKeys.has(key)) return '<strong>' + html(money.format(value)) + '</strong>';
  if (key === 'role') return html(roleLabels[value] ?? value);
  if (key === 'permission') return html(permissions[value] ?? value);
  if (key === 'gender') return html({ 1: 'Мужской', 2: 'Женский' }[value] ?? value);
  if (key.endsWith('Id') || key === 'password') {
    return '<span class="code">' + html(value) + '</span><button type="button" class="inline-action copy" data-copy="' +
      html(value) + '" aria-label="Скопировать ' + html(labels[key] ?? key) + '">⧉</button>';
  }
  if (/^\d{4}-\d{2}-\d{2}$/.test(value)) return html(value.split('-').reverse().join('.'));
  if (/^\d{4}-\d{2}$/.test(value)) return html(value.split('-').reverse().join('.'));
  return html(value);
}

function detailsHtml(data, files, showPassword = false) {
  return '<dl class="details">' + Object.entries(data).filter(([key]) =>
    !metadata.has(key) || (showPassword && key === 'password')
  ).map(([key, value]) => '<div><dt>' + html(labels[key] ?? key) + '</dt><dd>' +
    valueHtml(key, value, files) + '</dd></div>').join('') + '</dl>';
}

function renderDetails(target, data, heading = 'Результат') {
  if (!data) { resultEmpty(target, 'Нет данных'); return; }
  const files = [];
  const issued = data.createRequest;
  const issuedHtml = issued ? '<section class="credentials"><h3>Данные для первого входа</h3>' + detailsHtml(issued, files, true) + '</section>' : '';
  target.innerHTML = '<section class="result-card">' + (heading ? '<h2>' + html(heading) + '</h2>' : '') +
    detailsHtml(data, files) + issuedHtml + '</section>';
  $all('[data-download]', target).forEach(button => {
    button.onclick = () => {
      const file = files[Number(button.dataset.download)];
      try {
        const bytes = typeof file.content === 'string'
          ? Uint8Array.from(atob(file.content), character => character.charCodeAt(0))
          : new Uint8Array(file.content);
        download(bytes, file.contentType || 'application/octet-stream', file.filename);
      } catch {
        toast('Не удалось прочитать файл.');
      }
    };
  });
}

function renderTable(target, rows, columns, title, { action, exportable = true } = {}) {
  const priorSearch = $('input[type=search]', target)?.value ?? '';
  const count = '<span class="count" data-count></span>';
  const exportButton = exportable ? '<button type="button" class="button" data-export>Скачать CSV</button>' : '';
  target.innerHTML = '<section class="grid-box"><div class="grid-title"><h2>' + html(title) + count +
    '</h2><div class="grid-tools"><label><span class="sr-only">Поиск по таблице</span><input type="search" placeholder="Поиск по таблице"></label>' +
    exportButton + '</div></div><div class="grid-scroll"><table><caption class="sr-only">' + html(title) +
    '</caption><thead><tr>' + columns.map(key => '<th scope="col" aria-sort="none"><button type="button" data-sort="' +
      html(key) + '">' + html(labels[key] ?? key) + '<span aria-hidden="true">↕</span></button></th>').join('') +
    (action ? '<th scope="col">Действия</th>' : '') + '</tr></thead><tbody></tbody></table>' +
    '<p class="no-rows" hidden>Записи не найдены.</p></div></section>';

  const search = $('input[type=search]', target);
  search.value = priorSearch;
  let sortKey = '';
  let order = 1;
  let visible = [];
  const collator = new Intl.Collator('ru', { numeric: true, sensitivity: 'base' });
  function update() {
    const query = search.value.trim().toLocaleLowerCase('ru');
    visible = rows.filter(row => columns.some(key => String(row[key] ?? '').toLocaleLowerCase('ru').includes(query)));
    if (sortKey) visible.sort((a, b) => {
      const first = a[sortKey], second = b[sortKey];
      const cmp = typeof first === 'number' && typeof second === 'number'
        ? first - second : collator.compare(first ?? '', second ?? '');
      return cmp * order;
    });
    $('tbody', target).innerHTML = visible.map((row, index) => '<tr>' +
      columns.map(key => '<td' + (key === 'position' ? ' class="number-col"' : '') + '>' + valueHtml(key, row[key], []) + '</td>').join('') +
      (action ? '<td><button type="button" class="inline-action" data-row="' + index + '">' + html(action.label) + '</button></td>' : '') +
      '</tr>').join('');
    $('[data-count]', target).textContent = rows.length === visible.length
      ? '· ' + rows.length : '· ' + visible.length + ' из ' + rows.length;
    $('.no-rows', target).hidden = Boolean(visible.length);
    if (exportable) $('[data-export]', target).disabled = !visible.length;
    if (action) $all('[data-row]', target).forEach(button => {
      button.onclick = () => action.open(visible[Number(button.dataset.row)]);
    });
  }
  search.oninput = update;
  $all('[data-sort]', target).forEach(button => {
    button.onclick = () => {
      const key = button.dataset.sort;
      order = sortKey === key ? -order : 1;
      sortKey = key;
      $all('th[aria-sort]', target).forEach(th => th.setAttribute('aria-sort', 'none'));
      button.closest('th').setAttribute('aria-sort', order === 1 ? 'ascending' : 'descending');
      update();
    };
  });
  if (exportable) $('[data-export]', target).onclick = () => {
    function cell(value) {
      let text = String(value ?? '');
      if (/^[=+\-@\t\r]/.test(text)) text = "'" + text;
      return '"' + text.replaceAll('"', '""') + '"';
    }
    const header = columns.map(key => labels[key] ?? key);
    const contents = [header, ...visible.map(row => columns.map(key => row[key]))].map(row => row.map(cell).join(';')).join('\r\n');
    download('\ufeff' + contents, 'text/csv;charset=utf-8', title + '.csv');
  };
  update();
}

function api(options, signal) {
  return KomKontApi.request(session, options, signal);
}

function attachRequest(view, form, result, error, perform) {
  return async () => {
    if (view.pending || !form.reportValidity()) return false;
    const owner = session;
    const controller = new AbortController();
    view.pending = controller;
    const button = $('button[type=submit]', form);
    const label = button.textContent;
    button.disabled = true;
    button.textContent = 'Выполняется…';
    error.hidden = true;
    result.setAttribute('aria-busy', 'true');
    try {
      await perform(controller.signal);
      return !controller.signal.aborted;
    } catch (failure) {
      if (!controller.signal.aborted && session === owner) {
        if (failure.status === 401) {
          logout();
          showError($('#login-error'), new Error('Сессия истекла. Войдите снова.'));
        } else showError(error, failure);
      }
      return false;
    } finally {
      view.pending = null;
      result.removeAttribute('aria-busy');
      button.disabled = false;
      button.textContent = label;
    }
  };
}

function mountFilter(view, page, id) {
  const rating = id === 'rating';
  view.element.insertAdjacentHTML('beforeend', '<details class="filter-panel" open><summary>Фильтр</summary><form class="filter-form">' +
    '<div class="filter-fields">' + page.fields.map(item => fieldHtml(item)).join('') +
    '<button type="submit" class="button primary">Показать</button>' +
    '</div><p class="notice error" role="alert" hidden></p></form></details>' +
    '<div class="result" aria-live="polite"></div>');
  const form = $('form', view.element), result = $('.result', view.element), error = $('.notice', form);
  const run = attachRequest(view, form, result, error, async signal => {
    const query = Object.fromEntries(page.fields.map(item =>
      [item.name, form.elements[item.name].value.trim()]
    ));
    if (rating && !query.professionCode) throw new Error('Укажите код или UUID направления.');
    const data = await api(page.request(query), signal);
    signal.throwIfAborted();
    if (!Array.isArray(data?.[page.array])) throw new Error('API не вернул список записей.');
    const rows = rating ? data[page.array].map((row, index) => ({ ...row, position: index + 1 })) : data[page.array];
    const title = rating ? page.resultTitle + ' · ' + query.professionCode : page.resultTitle;
    renderTable(result, rows, page.columns, title);
  });
  form.onsubmit = event => {
    event.preventDefault();
    run();
  };
  if (page.initial) form.requestSubmit();
  else resultEmpty(result, 'Выберите направление', 'Введите код или UUID, чтобы открыть конкурсный список.');
}

function renderPayment(target, data) {
  const rubles = new Intl.NumberFormat('ru-RU', {
    style: 'currency', currency: 'RUB', trailingZeroDisplay: 'stripIfInteger',
  });
  const overdue = data.debtAmount != null && Number(data.debtAmount) > 0;
  const debtStatus = data.debtAmount == null ? 'График платежей недоступен' : overdue ? 'Есть просроченный платёж' : 'Платежи без просрочки';
  const lastPaid = /^\d{4}-\d{2}$/.test(data.lastPaidMonth)
    ? new Intl.DateTimeFormat('ru-RU', { month: 'long', year: 'numeric', timeZone: 'UTC' }).format(new Date(data.lastPaidMonth + '-01T00:00:00Z'))
    : data.lastPaidMonth;
  const cards = [
    ['Оплачено', data.paidAmount, 'paid'],
    ['Осталось оплатить', data.remainingToPay, ''],
    ['Просрочено', data.debtAmount, overdue ? 'overdue' : ''],
  ];
  target.innerHTML = '<dl class="payment-grid">' + cards.map(([label, amount, tone]) =>
    '<div class="payment-card ' + tone + '"><dt>' + label + '</dt><dd>' +
      (amount == null ? '—' : html(rubles.format(amount))) + '</dd></div>'
  ).join('') + '</dl><div class="payment-status' + (overdue ? ' overdue' : '') + '"><span aria-hidden="true"></span>' +
    html(debtStatus) + '</div><dl class="payment-info">' +
    (data.fullName ? '<div><dt>Студент</dt><dd>' + html(data.fullName) + '</dd></div>' : '') +
    '<div><dt>Последний оплаченный месяц</dt><dd>' + html(lastPaid || 'Нет данных') + '</dd></div></dl>';
}

async function mountPersonal(view, page, id) {
  view.element.insertAdjacentHTML('beforeend', '<p class="notice error" role="alert" hidden></p><div class="result" aria-live="polite"></div>');
  const result = $('.result', view.element), error = $('.notice', view.element);
  const cached = id === 'profile' ? 'profile' : id === 'study' ? 'study' : null;
  if (cached && session[cached]) {
    renderDetails(result, session[cached], '');
    delete session[cached];
    return;
  }
  const controller = new AbortController();
  view.pending = controller;
  result.setAttribute('aria-busy', 'true');
  result.innerHTML = '<p class="loading">Загрузка…</p>';
  try {
    const data = await api({ path: page.path }, controller.signal);
    controller.signal.throwIfAborted();
    if (id === 'payment' && data) renderPayment(result, data);
    else renderDetails(result, data, '');
  } catch (failure) {
    if (controller.signal.aborted) return;
    if (failure.status === 401) {
      logout();
      showError($('#login-error'), new Error('Сессия истекла. Войдите снова.'));
    } else {
      result.replaceChildren();
      showError(error, failure);
    }
  } finally {
    view.pending = null;
    result.removeAttribute('aria-busy');
  }
}

function mountApplicants(view) {
  $('.page-heading', view.element).insertAdjacentHTML('beforeend', '<button type="button" class="button primary" data-create>Зарегистрировать абитуриента</button>');
  view.element.insertAdjacentHTML('beforeend',
    '<section class="box applicant-work"><h2>Работа с анкетой</h2><form class="filter-fields">' +
    fieldHtml(applicant, session.lastApplicant) + '<button type="submit" class="button">Выбрать анкету</button></form>' +
    '<div class="applicant-selection" hidden></div></section><div class="result"></div>');

  const form = $('form', view.element);
  const selection = $('.applicant-selection', view.element);
  const result = $('.result', view.element);
  function choose(id) {
    session.lastApplicant = id;
    form.elements.applicantId.value = id;
    const record = session.applicants.get(id);
    const name = record && applicantName(record);
    const actions = [['edit', 'Изменить анкету', 'primary'], ['add', 'Добавить аттестат', '']];
    if (record?.studentId) {
      if (!record.expelled) actions.push(['expel', 'Отчислить', '']);
    } else {
      actions.push(['enroll', 'Зачислить', ''], ['remove', 'Удалить анкету', 'danger']);
    }
    selection.hidden = false;
    selection.innerHTML = '<div><h3>' + html(name || 'Выбранная анкета') + '</h3><div class="muted">' +
      valueHtml('applicantId', id, []) + '</div>' +
      (record?.studentId ? '<p class="muted">' + (record.expelled ? 'Отчислен' : 'Зачислен') + '</p>' : '') +
      '</div><div class="button-row">' + actions.filter(([id]) => canOpen(id)).map(([id, title, tone]) =>
        '<button type="button" class="button ' + tone + '" data-operation="' + id + '">' + title + '</button>'
      ).join('') + '</div>';
    $all('[data-operation]', selection).forEach(button => {
      button.onclick = () => openPage(button.dataset.operation, { applicantId: id, studentId: record?.studentId });
    });
  }
  form.onsubmit = event => {
    event.preventDefault();
    choose(form.elements.applicantId.value.trim().toLowerCase());
  };
  form.elements.applicantId.oninput = () => { selection.hidden = true; };
  $('[data-create]', view.element).onclick = () => openPage('create');
  if (session.lastApplicant) choose(session.lastApplicant);

  const rows = [...session.applicants.values()].reverse().map(record => ({
    ...record, studentFullName: applicantName(record) || '—',
    status: record.expelled ? 'Отчислен' : record.studentId ? 'Зачислен' : '—',
  }));
  if (rows.length) {
    renderTable(result, rows, ['studentFullName', 'applicantId', 'status'], 'Анкеты за сеанс', {
      exportable: false,
      action: { label: 'Выбрать', open: row => {
        choose(row.applicantId);
        $('[data-operation]', selection)?.focus();
      } },
    });
  }
}

function applicantName(record) {
  const { surname, name, patronymic } = record.fields;
  return [surname, name, patronymic].filter(Boolean).join(' ');
}

function formData(form, fields, signal) {
  return Promise.all(fields.map(async item => {
    const input = form.elements[item.name];
    if (item.type === 'file') return input.files[0] ? [item.name, await readFile(input.files[0], signal)] : null;
    const value = item.type === 'password' ? input.value : input.value.trim();
    if (!value) {
      if (input.required) throw new Error('Заполните поле «' + item.label + '».');
      return null;
    }
    return [item.name, item.numeric ? Number(value) : value];
  })).then(pairs => Object.fromEntries(pairs.filter(Boolean)));
}

function rolePicker(withPermissions) {
  const rows = employeeRoles.map(key => {
    const checkbox = '<label class="check"><input type="checkbox" name="role" value="' + key + '"> ' + html(roleLabels[key]) + '</label>';
    if (!withPermissions) return checkbox;
    return '<div class="role-assignment">' + checkbox + '<label><span class="sr-only">Права · ' + html(roleLabels[key]) + '</span>' +
      '<select name="permission_' + key + '" disabled>' +
      Object.entries(permissions).map(([id, title]) => '<option value="' + id + '">' + html(title) + '</option>').join('') +
      '</select></label></div>';
  });
  return '<fieldset class="role-assignments"><legend>' + (withPermissions ? 'Роли и права' : 'Роли') + '</legend>' + rows.join('') + '</fieldset>';
}

function confirmOperation(title, message) {
  const dialog = $('#confirm-dialog');
  $('#confirm-title').textContent = title;
  $('#confirm-text').textContent = message;
  dialog.returnValue = 'cancel';
  dialog.showModal();
  return new Promise(resolve => {
    dialog.addEventListener('close', () => resolve(dialog.returnValue === 'confirm'), { once: true });
  });
}

function rememberProfile(record, body) {
  const { fields, files } = record;
  if (body.attestatNumber && body.attestatNumber !== fields.attestatNumber) delete fields.attestatUploadDate;
  for (const { name, type } of profileFields) {
    if (body[name] === undefined) continue;
    if (type === 'file') files[name] = body[name].filename;
    else fields[name] = body[name];
  }
  if (body.passportSeries) fields.passportSeries = body.passportSeries.replace(/\s/g, '').padStart(4, '0');
  if (body.passportNumber) fields.passportNumber = body.passportNumber.replace(/\s/g, '').padStart(6, '0');
  if (body.snilsNumber) fields.snilsNumber = body.snilsNumber.replace(/[\s-]/g, '').replace(/^(...)(...)(...)(..)$/, '$1-$2-$3 $4');
}

function updateRecords(id, values, request, data) {
  if (role !== 'admissions') return;
  const applicantId = (data?.createRequest?.applicantId ?? values.applicantId)?.toLowerCase();
  if (id === 'remove') {
    session.applicants.delete(applicantId);
    if (session.lastApplicant === applicantId) session.lastApplicant = '';
    return;
  }
  if (id === 'expel') {
    const record = [...session.applicants.values()].find(record => record.studentId === values.studentId.toLowerCase());
    if (record) record.expelled = true;
    if (session.lastStudent === values.studentId.toLowerCase()) session.lastStudent = '';
    return;
  }
  if (!applicantId) return;
  const record = session.applicants.get(applicantId) ?? { applicantId, fields: {}, files: {} };
  if (id === 'enroll' && data?.studentId) {
    record.studentId = data.studentId.toLowerCase();
    session.lastStudent = record.studentId;
  } else if (['create', 'edit', 'add'].includes(id)) {
    rememberProfile(record, request.body);
  }
  session.lastApplicant = applicantId;
  session.applicants.set(applicantId, record);
}

function mountForm(view, page, id, initial) {
  const groups = page.groups ?? [['', page.fields]];
  const fields = groups.flatMap(([, items]) => items);
  const record = ['edit', 'add'].includes(id) ? session.applicants.get(initial.applicantId) : undefined;
  const preset = { ...record?.fields, ...initial };
  if (id === 'expel') preset.studentId ??= session.lastStudent;
  const sections = groups.map(([title, items]) => '<section class="form-section">' +
    (title ? '<h2>' + html(title) + '</h2>' : '') + '<div class="form-grid">' +
    items.map(item => fieldHtml({
      ...item,
      readonly: Boolean(initial[item.name]) && (
        (item.name === 'applicantId' && ['edit', 'add', 'enroll', 'remove'].includes(id)) ||
        (item.name === 'studentId' && id === 'expel')
      ),
      required: item.required && (id !== 'edit' || item.name === 'applicantId'),
    }, preset[item.name], record?.files[item.name])).join('') + '</div></section>').join('');
  const toolbar = id === 'employees' && canOpen('employeeCreate')
    ? '<div class="button-row"><button type="button" class="button primary" data-new-employee>Создать сотрудника</button></div>' : '';
  const hasSavedData = record && (Object.keys(record.fields).length || Object.keys(record.files).length);
  const editHint = id !== 'edit' ? '' : '<p class="notice">' + (hasSavedData
    ? 'Подставлены данные, сохранённые в этом сеансе.'
    : 'В этом сеансе данных анкеты нет. Укажите только значения, которые нужно изменить.') + '</p>';
  view.element.insertAdjacentHTML('beforeend', toolbar + '<form class="form-panel">' + editHint + sections +
    (page.rolePicker ? rolePicker(page.permissionPicker) : '') + '<p class="notice error" role="alert" hidden></p>' +
    '<div class="form-footer"><small class="muted">' + (fields.some(item => item.required) ? '* Обязательные поля' : '') + '</small>' +
    '<button type="submit" class="button ' + (id === 'remove' ? 'danger' : 'primary') + '">' +
    html(page.submit ?? 'Сохранить') + '</button></div></form><div class="result" aria-live="polite"></div>');
  const form = $('form', view.element), result = $('.result', view.element), error = $('.notice', form);
  const newEmployee = $('[data-new-employee]', view.element);
  if (newEmployee) newEmployee.onclick = () => openPage('employeeCreate');
  const roleBoxes = $all('input[name=role]', form);
  for (const box of roleBoxes) {
    const select = form.elements['permission_' + box.value];
    if (!select) continue;
    const assignment = initial.roles?.find(item => item.role === box.value);
    box.checked = Boolean(assignment);
    if (assignment) select.value = assignment.permission;
    select.disabled = !box.checked;
    box.onchange = () => { select.disabled = !box.checked; };
  }
  function changeMode() {
    if (id !== 'edit') return;
    const replace = form.elements.mode.value === 'PUT';
    for (const item of fields.filter(item => item.name !== 'applicantId' && item.required)) {
      const control = form.elements[item.name];
      control.required = replace;
      $('.required', control.closest('label')).hidden = !replace;
    }
  }
  if (id === 'edit') form.elements.mode.onchange = changeMode;
  const run = attachRequest(view, form, result, error, async signal => {
    const values = await formData(form, fields, signal);
    if (page.employeeSelector && Boolean(values.userId) === Boolean(values.login)) {
      throw new Error('Заполните одно поле для поиска сотрудника.');
    }
    if (page.rolePicker) {
      values.roles = roleBoxes.filter(box => box.checked).map(box => page.permissionPicker
        ? { role: box.value, permission: form.elements['permission_' + box.value].value }
        : { role: box.value });
      if (!values.roles.length) throw new Error('Выберите хотя бы одну роль.');
    }
    if (values.password && new TextEncoder().encode(values.password).length > 72) {
      throw new Error('Пароль должен занимать не больше 72 байт.');
    }
    if (values.attestatUploadDate && !values.attestatNumber) throw new Error('Для даты загрузки укажите номер аттестата.');
    const request = page.request(values);
    if (id === 'edit') {
      const previous = session.applicants.get(values.applicantId.toLowerCase())?.fields ?? {};
      const cleared = profileFields.find(item => previous[item.name] !== undefined && values[item.name] === undefined);
      if (cleared) throw new Error('В поле «' + cleared.label + '» укажите новое значение или восстановите прежнее.');
      if (request.method === 'PATCH') {
        request.body = Object.fromEntries(Object.entries(request.body).filter(([key, value]) => value !== previous[key]));
        if (request.body.attestatUploadDate) request.body.attestatNumber = values.attestatNumber;
        if (request.body.attestatNumber && values.attestatUploadDate) request.body.attestatUploadDate = values.attestatUploadDate;
        if (!Object.keys(request.body).length) throw new Error('Измените хотя бы одно поле или прикрепите файл.');
      }
    }
    if (page.confirm && !await confirmOperation(page.title, page.confirm)) return;
    const data = await api(request, signal);
    signal.throwIfAborted();
    if (form.elements.password) form.elements.password.value = '';
    updateRecords(id, values, request, data);
    if (id === 'remove') resultEmpty(result, 'Анкета удалена');
    else renderDetails(result, data, id === 'contract' ? 'Реквизиты договора' : page.write ? 'Операция выполнена' : 'Результат поиска');
    if (id === 'create' && data?.createRequest?.applicantId) {
      form.hidden = true;
      result.insertAdjacentHTML('beforeend', '<div><button type="button" class="button" data-open-profile>Открыть анкету</button></div>');
      $('[data-open-profile]', result).onclick = () => openPage('edit', { applicantId: session.lastApplicant });
    }
    if (id === 'edit') {
      const saved = session.applicants.get(values.applicantId.toLowerCase());
      $('.notice', form).textContent = 'Подставлены данные, сохранённые в этом сеансе.';
      for (const { name, type } of profileFields) {
        if (type === 'file') {
          form.elements[name].value = '';
          const filename = saved?.files[name];
          $('[data-file-hint]', form.elements[name].closest('label')).textContent = (filename ? 'Загружен файл «' + filename + '» · ' : '') + 'До 5 МБ';
        } else {
          form.elements[name].value = saved?.fields[name] ?? '';
        }
      }
    }
    if (['remove', 'enroll', 'expel'].includes(id)) form.hidden = true;
    if (id === 'employees' && data?.employeeId && canOpen('employeeEdit')) {
      result.insertAdjacentHTML('beforeend', '<div><button type="button" class="button" data-edit-employee>Назначить роли</button></div>');
      $('[data-edit-employee]', result).onclick = () => openPage('employeeEdit', {
        userId: data.employeeId, login: '', roles: data.roles ?? [],
      });
    }
  });
  form.onsubmit = event => {
    event.preventDefault();
    run();
  };
}

function renderNavigation() {
  const ids = navigation[role];
  const activeId = currentPage.id;
  const activeNav = ids.includes(activeId) ? activeId : pages[activeId].parent;
  $('#navigation').innerHTML = ids.filter(canOpen).map(id => {
    const page = pages[id];
    const current = id === activeNav ? ' aria-current="page"' : '';
    return '<button class="nav-item" type="button" data-nav="' + id + '"' + current + '><span class="icon" aria-hidden="true">' +
      html(page.icon ?? '·') + '</span>' + html(page.title) + '</button>';
  }).join('');
}

function menu(open) {
  $('#sidebar').classList.toggle('open', open);
  $('#menu-dismiss').hidden = !open;
  $('#menu-toggle').setAttribute('aria-expanded', String(open));
}

function openPage(id, initial = {}) {
  if (!canOpen(id)) return;
  if (currentPage?.id === id && !Object.keys(initial).length) {
    menu(false);
    return;
  }
  if (isSaving()) return;
  resetWorkspace();
  const page = pages[id];
  const element = document.createElement('section');
  element.className = 'panel';
  element.setAttribute('aria-labelledby', 'title-' + id);
  const parent = canOpen(page.parent) ? page.parent : null;
  element.innerHTML = (parent ? '<div><button type="button" class="inline-action" data-back>← ' + html(pages[parent].title) + '</button></div>' : '') +
    '<header class="page-heading"><div><h1 tabindex="-1" id="title-' + id + '">' + html(page.title) + '</h1>' +
    (page.description ? '<p>' + html(page.description) + '</p>' : '') + '</div></header>';
  currentPage = { id, element };
  $('#page').append(element);
  if (parent) $('[data-back]', element).onclick = () => openPage(parent);
  if (page.type === 'filter') mountFilter(currentPage, page, id);
  else if (page.type === 'register') mountApplicants(currentPage);
  else if (page.path) mountPersonal(currentPage, page, id);
  else mountForm(currentPage, page, id, initial);
  renderNavigation();
  window.scrollTo(0, 0);
  $('h1', element).focus({ preventScroll: true });
}

function resetWorkspace() {
  currentPage?.pending?.abort();
  currentPage = null;
  $('#page').replaceChildren();
  menu(false);
}

function isSaving() {
  if (!currentPage?.pending || !pages[currentPage.id].write) return false;
  toast('Дождитесь завершения операции');
  return true;
}

function showWorkspace(nextRole) {
  resetWorkspace();
  role = nextRole;
  $('#login-screen').hidden = true;
  $('#app').hidden = false;
  $('#account-login').textContent = session.login;
  $('#account-role').textContent = roles[role];
  $('#avatar').textContent = session.login.charAt(0).toUpperCase();
  $('#role-select-wrap').hidden = session.roles.length < 2;
  $('#role-select').innerHTML = session.roles.map(key =>
    '<option value="' + key + '"' + (key === role ? ' selected' : '') + '>' + html(roles[key]) + '</option>'
  ).join('');
  openPage(navigation[role].find(canOpen));
}

function logout() {
  resetWorkspace();
  session?.abort?.abort();
  session = null;
  $('#app').hidden = true;
  $('#login-screen').hidden = false;
  $('#login-error').hidden = true;
  $('#toast').hidden = true;
  const form = $('#login-form');
  form.elements.password.value = '';
  form.elements.password.type = 'password';
  $('#show-password').checked = false;
  form.elements.login.focus();
}

$('#menu-toggle').onclick = () => menu(!$('#sidebar').classList.contains('open'));
$('#menu-dismiss').onclick = () => menu(false);
document.addEventListener('keydown', event => {
  if (event.key === 'Escape' && $('#sidebar').classList.contains('open')) {
    menu(false);
    $('#menu-toggle').focus();
  }
});
$('#navigation').onclick = event => {
  const button = event.target.closest('[data-nav]');
  if (button) openPage(button.dataset.nav);
};
$('#role-select').onchange = event => {
  if (isSaving()) event.target.value = role;
  else if (session.roles.includes(event.target.value)) showWorkspace(event.target.value);
};
$('#logout').onclick = () => { if (!isSaving()) logout(); };
$('#show-password').onchange = event => {
  $('#login-form').elements.password.type = event.target.checked ? 'text' : 'password';
};
document.addEventListener('click', async event => {
  const button = event.target.closest('[data-copy]');
  if (!button) return;
  try {
    await navigator.clipboard.writeText(button.dataset.copy);
    toast('Скопировано');
  } catch {
    toast('Не удалось скопировать значение.');
  }
});

$('#login-form').onsubmit = async event => {
  event.preventDefault();
  const form = event.currentTarget;
  const button = $('#login-submit'), error = $('#login-error');
  if (button.disabled) return;
  error.hidden = true;
  const login = form.elements.login.value.trim();
  if (!new RegExp('^' + loginPattern + '$').test(login)) {
    showError(error, new Error('Логин должен содержать от 3 до 100 латинских букв, цифр или знаков ._-'));
    return;
  }
  const abort = new AbortController();
  const timeout = setTimeout(() => abort.abort(), 25000);
  button.disabled = true;
  button.textContent = 'Вход…';
  try {
    const authenticated = await KomKontApi.login({ login, password: form.elements.password.value }, abort);
    abort.signal.throwIfAborted();
    session = { ...authenticated, applicants: new Map() };
    form.elements.password.value = '';
    showWorkspace(session.roles[0]);
  } catch (failure) {
    const timedOut = abort.signal.aborted;
    abort.abort();
    showError(error, timedOut ? new Error('Сервер не ответил вовремя. Повторите вход.') : failure);
  } finally {
    clearTimeout(timeout);
    button.disabled = false;
    button.textContent = 'Войти';
  }
};

'use strict';
const main = document.querySelector('#workspace');
const path = location.pathname;

function button(text, className) {
    const el = document.createElement('button');
    el.type = 'button';
    el.className = className;
    el.textContent = text;
    return el;
}

const navigation = document.querySelector('.workspace-nav');
if (navigation) {
    const menu = document.querySelector('#menu-switch');
    navigation.classList.add('enhanced');
    menu.addEventListener('click', () => {
        const open = navigation.classList.toggle('is-open');
        menu.setAttribute('aria-expanded', String(open));
    });
    menu.hidden = false;
    menu.style.display = 'none';
    const related = {'/instructor/results':'/instructor/classes','/instructor/preview':'/instructor/generator',
        '/instructor/chapters':'/instructor/generator','/trainee-card':'/qualifications','/trainee-cards':'/qualifications',
        '/expiry-report':'/qualifications'};
    const section = related[path] || path;
    for (const a of document.querySelectorAll('#page-links a')) {
        if (section === a.pathname || section.startsWith(a.pathname + '/')) {
            a.setAttribute('aria-current', path === a.pathname ? 'page' : 'location');
        }
    }
}

const password = document.querySelector('.entry-form #password');
if (password) {
    const wrap = document.createElement('div');
    wrap.className = 'password-wrap';
    password.before(wrap);
    const toggle = button('Show','password-toggle');
    toggle.setAttribute('aria-label','Show password');
    toggle.setAttribute('aria-controls',password.id);
    toggle.addEventListener('click', () => {
        const reveal = password.type === 'password';
        password.type = reveal ? 'text' : 'password';
        toggle.textContent = reveal ? 'Hide' : 'Show';
        toggle.setAttribute('aria-label',toggle.textContent + ' password');
    });
    wrap.append(password,toggle);
}

// Keep wide tables scrollable without moving the surrounding page.
for (const table of main.querySelectorAll('table.table')) {
    if (!table.parentElement.classList.contains('table-responsive')) {
        const wrap = document.createElement('div');
        wrap.className = 'table-responsive';
        table.before(wrap);
        wrap.append(table);
    }
}

function filterRecords(records, anchor, label, textOf) {
    if (!records.length) return;
    const bar = document.createElement('div');
    bar.className = 'filterbar';
    const input = document.createElement('input');
    input.type = 'search';
    input.className = 'form-control';
    input.placeholder = label;
    input.setAttribute('aria-label', label);
    const result = document.createElement('output');
    result.setAttribute('aria-live','polite');
    const clear = button('Clear','btn btn-light');
    const normalized = records.map(row => textOf(row).toLocaleLowerCase());
    function update() {
        const q = input.value.trim().toLocaleLowerCase();
        let shown = 0;
        records.forEach((row,i) => {
            row.hidden = !normalized[i].includes(q);
            if (!row.hidden) shown++;
        });
        result.textContent = q ? shown + ' of ' + records.length + ' shown' : '';
        clear.hidden = !q;
    }
    clear.addEventListener('click', () => {input.value=''; update(); input.focus();});
    input.addEventListener('input',update);
    bar.append(input,clear,result);
    anchor.before(bar);
    update();
}

if (path === '/admin/classes/roster') {
    const forms = [...main.querySelectorAll("form[action='/admin/classes/result']")];
    filterRecords(forms,forms[0],'Find a trainee in this class',form => form.querySelector('h3').textContent);
    for (const form of forms) {
        const status = document.createElement('span');
        status.className = 'edit-status';
        status.setAttribute('role','status');
        form.querySelector('button[type=submit],button:not([type])').after(status);
        const snapshot = () => new URLSearchParams(new FormData(form)).toString();
        const original = snapshot();
        form.addEventListener('input', () => {status.textContent = snapshot() === original ? '' : 'Unsaved changes';});
    }
}
if (['/qualifications','/trainee-cards','/instructor/classes','/instructor/results'].includes(path)) {
    const table = main.querySelector('table');
    if (table) filterRecords([...table.querySelectorAll('tbody tr')],table.parentElement,
        path === '/instructor/classes' ? 'Find a class' : 'Filter these records',row => row.innerText);
}

const preview = main.querySelector("form[action='/instructor/preview']");
if (preview) {
    const rows = [...preview.querySelectorAll('tbody tr')];
    const history = [];
    const bar = document.createElement('div');
    bar.className = 'selection-summary';
    const count = document.createElement('output');
    count.setAttribute('aria-live','polite');
    const undo = button('Undo removal','btn btn-light');
    const save = preview.querySelector('button:not([type]),button[type=submit]');
    function refresh() {
        const selected = rows.filter(row => row.querySelector('[type=checkbox]').checked).length;
        count.textContent = selected + ' of ' + rows.length + ' selected';
        undo.hidden = !history.length;
        save.disabled = selected === 0;
    }
    for (const row of rows) {
        const check = row.querySelector('[type=checkbox]');
        check.addEventListener('change',refresh);
        const remove = row.querySelector('[data-remove]');
        remove.hidden = false;
        remove.addEventListener('click', () => {
            history.push({row,check,checked:check.checked,remove});
            check.checked = false;
            row.hidden = true;
            refresh();
            undo.focus();
        });
    }
    undo.addEventListener('click', () => {
        const last = history.pop();
        last.row.hidden = false;
        last.check.checked = last.checked;
        refresh();
        last.remove.focus();
    });
    bar.append(count,undo);
    preview.querySelector('.table-responsive').before(bar);
    refresh();
}

const generation = main.querySelector("form[action='/instructor/generator'][method='post']");
if (generation) {
    const submit = generation.querySelector('button:not([type]),button[type=submit]');
    const label = submit.textContent;
    generation.addEventListener('submit', () => {
        submit.disabled = true;
        submit.textContent = 'Generating preview…';
        generation.setAttribute('aria-busy','true');
    });
    window.addEventListener('pageshow', () => {
        submit.disabled=false; submit.textContent=label; generation.removeAttribute('aria-busy');
    });
}

/* Compact training tables */
;(() => {
 for(const c of document.querySelectorAll('.dashboard-section tbody td:last-child')){
  const [n,m]=c.textContent.split('/').map(Number)
  if(m>0 && n>=0){const p=document.createElement('progress'); p.max=m; p.value=n; p.setAttribute('aria-hidden','true'); c.append(p)}
 }
 const cmp=new Intl.Collator(undefined,{numeric:true,sensitivity:'base'})
 for(const t of document.querySelectorAll('table.table')){
  const body=t.tBodies[0], head=t.tHead
  if(head?.rows.length!==1 || !body || body.rows.length<2 || t.querySelector('input:not([type=hidden]),select,textarea,[colspan],[rowspan]')) continue
  const cols=[...head.rows[0].cells]
  cols.forEach((h,i)=>{
   if(!h.textContent.trim() || h.children.length || /action|edit|delete|manage/i.test(h.textContent)) return
   const b=document.createElement('button')
   b.type='button'; b.className='sort'; b.textContent=h.textContent; b.title='Sort this page by '+b.textContent; h.replaceChildren(b)
   b.onclick=()=>{
    const up=h.getAttribute('aria-sort')!=='ascending'
    cols.forEach(x=>x.removeAttribute('aria-sort')); h.setAttribute('aria-sort',up?'ascending':'descending')
    const key=r=>r.cells[i].textContent.trim()
    body.append(...[...body.rows].sort((a,b)=>(up?1:-1)*cmp.compare(key(a),key(b))))
   }
  })
 }
})();
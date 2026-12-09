// Minimal single-page client for the same REST API the server-rendered pages sit next to.
// No framework on purpose: it shows what a SPA has to do itself (fetch, render, show errors).

const rows = document.getElementById('rows');
const form = document.getElementById('employee-form');

function show(id, text) {
    const el = document.getElementById(id);
    el.textContent = text;
    el.classList.toggle('d-none', !text);
}

function clearFieldErrors() {
    document.querySelectorAll('[data-error-for]').forEach(el => (el.textContent = ''));
}

async function api(path, options = {}) {
    const response = await fetch('/api' + path, {
        headers: {'Content-Type': 'application/json', 'Accept': 'application/json'},
        ...options,
    });
    if (response.status === 204) return null;
    const body = await response.json();
    if (!response.ok) throw body; // RFC 9457 problem detail
    return body;
}

function cell(text) {
    const td = document.createElement('td');
    td.textContent = text;
    return td;
}

async function loadEmployees() {
    const page = await api('/employees?size=100&sort=fullName');
    rows.replaceChildren();
    page.content.forEach(e => {
        const tr = document.createElement('tr');
        tr.append(cell(e.fullName), cell(e.jobTitle), cell(e.departmentName ?? '—'), cell(e.baseSalary + ' PLN'));
        const actions = document.createElement('td');
        const del = document.createElement('button');
        del.className = 'btn btn-link text-danger p-0';
        del.textContent = 'Delete';
        del.onclick = () => deleteEmployee(e);
        actions.append(del);
        tr.append(actions);
        rows.append(tr);
    });
    document.getElementById('empty').classList.toggle('d-none', page.content.length > 0);
}

async function loadDepartments() {
    const select = document.getElementById('departmentId');
    (await api('/departments')).forEach(d => select.add(new Option(d.name, d.id)));
}

async function deleteEmployee(employee) {
    if (!confirm('Delete this employee?')) return;
    show('message', ''); show('error', '');
    try {
        await api('/employees/' + employee.id, {method: 'DELETE'});
        show('message', 'Employee deleted.');
        await loadEmployees();
    } catch (problem) {
        show('error', problem.detail ?? 'Delete failed');
    }
}

form.addEventListener('submit', async event => {
    event.preventDefault();
    clearFieldErrors(); show('message', ''); show('error', '');
    const data = Object.fromEntries(new FormData(form));
    data.departmentId = data.departmentId || null;
    data.baseSalary = data.baseSalary === '' ? null : Number(data.baseSalary);
    data.hireDate = data.hireDate || null;
    try {
        await api('/employees', {method: 'POST', body: JSON.stringify(data)});
        form.reset();
        show('message', 'Employee saved.');
        await loadEmployees();
    } catch (problem) {
        // Field errors come back from the server's Bean Validation, the same rules the HTML form uses
        (problem.errors ?? []).forEach(e => {
            const el = document.querySelector(`[data-error-for="${e.field}"]`);
            if (el) el.textContent = e.message;
        });
        show('error', problem.detail ?? 'Save failed');
    }
});

loadDepartments().then(loadEmployees).catch(() => show('error', 'Could not reach the API.'));

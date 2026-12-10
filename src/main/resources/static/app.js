"use strict";

const state = { q: "", page: 0, size: 10, sortBy: "id", direction: "asc", totalPages: 0 };
let credentials = null; // base64 "username:password", kept only for this browser tab
let me = null;
let editingId = null;

const $ = (id) => document.getElementById(id);
const isAdmin = () => !!me && me.roles.includes("ADMIN");

/* ---------- API helper ---------- */

async function api(path, options = {}) {
  const res = await fetch("/api" + path, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      Authorization: "Basic " + credentials,
      ...(options.headers || {}),
    },
  });

  if (res.status === 401) {
    throw new AuthError("Invalid username or password");
  }
  if (!res.ok) {
    let message = res.status === 403 ? "You do not have permission to do that" : res.statusText;
    try {
      const body = await res.json();
      if (body.message) message = body.message;
      if (body.fieldErrors) {
        message += ": " + Object.entries(body.fieldErrors).map(([k, v]) => `${k} ${v}`).join(", ");
      }
    } catch (_) { /* response had no JSON body */ }
    throw new Error(message);
  }
  return res.status === 204 ? null : res.json();
}

class AuthError extends Error {}

/* ---------- Login / logout ---------- */

function encodeCredentials(username, password) {
  const bytes = new TextEncoder().encode(`${username}:${password}`);
  let binary = "";
  bytes.forEach((b) => (binary += String.fromCharCode(b)));
  return btoa(binary);
}

async function login(username, password) {
  credentials = encodeCredentials(username, password);
  try {
    me = await api("/me");
  } catch (err) {
    credentials = null;
    me = null;
    throw err;
  }
  sessionStorage.setItem("ems-credentials", credentials);
  showApp();
}

function logout() {
  credentials = null;
  me = null;
  sessionStorage.removeItem("ems-credentials");
  $("app-view").hidden = true;
  $("login-view").hidden = false;
  $("login-form").reset();
}

function showApp() {
  $("login-view").hidden = true;
  $("app-view").hidden = false;
  $("who-label").textContent = `${me.username} (${me.roles.join(", ")})`;
  $("add-btn").hidden = !isAdmin();
  $("actions-head").hidden = !isAdmin();
  loadEmployees();
}

/* ---------- Employee list ---------- */

function showMessage(text) {
  const el = $("message");
  el.textContent = text || "";
  el.hidden = !text;
}

async function loadEmployees() {
  const params = new URLSearchParams({
    page: state.page,
    size: state.size,
    sortBy: state.sortBy,
    direction: state.direction,
  });
  if (state.q) params.set("q", state.q);

  try {
    const data = await api("/employees?" + params.toString());
    showMessage("");
    state.totalPages = data.totalPages;
    renderRows(data.content);
    $("page-info").textContent =
      data.totalElements === 0
        ? "No results"
        : `Page ${data.page + 1} of ${data.totalPages} (${data.totalElements} employees)`;
    $("prev-btn").disabled = data.page <= 0;
    $("next-btn").disabled = data.page + 1 >= data.totalPages;
  } catch (err) {
    if (err instanceof AuthError) return logout();
    showMessage(err.message);
  }
}

function cell(text, className) {
  const td = document.createElement("td");
  td.textContent = text;
  if (className) td.className = className;
  return td;
}

function renderRows(employees) {
  const tbody = $("rows");
  tbody.replaceChildren();

  if (employees.length === 0) {
    const tr = document.createElement("tr");
    const td = cell("No employees found");
    td.colSpan = 7;
    td.className = "empty";
    tr.appendChild(td);
    tbody.appendChild(tr);
    return;
  }

  const money = new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 0 });

  for (const e of employees) {
    const tr = document.createElement("tr");
    tr.append(
      cell(`${e.firstName} ${e.lastName}`),
      cell(e.email),
      cell(e.department),
      cell(e.designation),
      cell(money.format(e.salary), "num"),
      cell(e.joiningDate)
    );

    if (isAdmin()) {
      const td = document.createElement("td");
      td.className = "row-actions";

      const edit = document.createElement("button");
      edit.type = "button";
      edit.textContent = "Edit";
      edit.addEventListener("click", () => openDialog(e));

      const del = document.createElement("button");
      del.type = "button";
      del.textContent = "Delete";
      del.className = "danger";
      del.addEventListener("click", () => removeEmployee(e));

      td.append(edit, del);
      tr.appendChild(td);
    }
    tbody.appendChild(tr);
  }
}

async function removeEmployee(e) {
  if (!confirm(`Delete ${e.firstName} ${e.lastName}?`)) return;
  try {
    await api(`/employees/${e.id}`, { method: "DELETE" });
    // If that was the last row on this page, step back one page.
    const rowsLeft = $("rows").children.length - 1;
    if (rowsLeft <= 0 && state.page > 0) state.page -= 1;
    loadEmployees();
  } catch (err) {
    showMessage(err.message);
  }
}

/* ---------- Add / edit dialog ---------- */

function openDialog(employee) {
  editingId = employee ? employee.id : null;
  $("dialog-title").textContent = employee ? "Edit employee" : "Add employee";
  const form = $("emp-form");
  form.reset();
  $("form-error").hidden = true;
  if (employee) {
    for (const key of ["firstName", "lastName", "email", "department", "designation", "salary", "joiningDate"]) {
      form.elements[key].value = employee[key];
    }
  }
  $("emp-dialog").showModal();
}

async function saveEmployee(event) {
  event.preventDefault();
  const f = $("emp-form").elements;
  const payload = {
    firstName: f.firstName.value.trim(),
    lastName: f.lastName.value.trim(),
    email: f.email.value.trim(),
    department: f.department.value.trim(),
    designation: f.designation.value.trim(),
    salary: Number(f.salary.value),
    joiningDate: f.joiningDate.value,
  };

  try {
    if (editingId === null) {
      await api("/employees", { method: "POST", body: JSON.stringify(payload) });
    } else {
      await api(`/employees/${editingId}`, { method: "PUT", body: JSON.stringify(payload) });
    }
    $("emp-dialog").close();
    loadEmployees();
  } catch (err) {
    const el = $("form-error");
    el.textContent = err.message;
    el.hidden = false;
  }
}

/* ---------- Wiring ---------- */

function debounce(fn, ms) {
  let timer;
  return (...args) => {
    clearTimeout(timer);
    timer = setTimeout(() => fn(...args), ms);
  };
}

$("login-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const error = $("login-error");
  error.hidden = true;
  try {
    await login($("login-username").value.trim(), $("login-password").value);
  } catch (err) {
    error.textContent = err.message;
    error.hidden = false;
  }
});

$("logout-btn").addEventListener("click", logout);
$("add-btn").addEventListener("click", () => openDialog(null));
$("cancel-btn").addEventListener("click", () => $("emp-dialog").close());
$("emp-form").addEventListener("submit", saveEmployee);

$("search").addEventListener(
  "input",
  debounce((event) => {
    state.q = event.target.value.trim();
    state.page = 0;
    loadEmployees();
  }, 300)
);

$("prev-btn").addEventListener("click", () => {
  if (state.page > 0) {
    state.page -= 1;
    loadEmployees();
  }
});
$("next-btn").addEventListener("click", () => {
  if (state.page + 1 < state.totalPages) {
    state.page += 1;
    loadEmployees();
  }
});

document.querySelectorAll("th[data-sort]").forEach((th) => {
  th.addEventListener("click", () => {
    const field = th.dataset.sort;
    state.direction = state.sortBy === field && state.direction === "asc" ? "desc" : "asc";
    state.sortBy = field;
    state.page = 0;
    loadEmployees();
  });
});

// Restore the session if this tab was already logged in.
(async () => {
  const saved = sessionStorage.getItem("ems-credentials");
  if (!saved) return;
  credentials = saved;
  try {
    me = await api("/me");
    showApp();
  } catch (_) {
    logout();
  }
})();

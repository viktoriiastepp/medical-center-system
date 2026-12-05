(() => {
  const $ = (id) => document.getElementById(id);
  const auth = { username: "reception", password: "demo123" };
  let lastDentalCase = "DEN-001";

  const titles = {
    home: ["Home", "Overview of today’s clinic operations"],
    patient: ["Patients", "Register and look up people in the clinic"],
    appointment: ["Scheduling", "Book and protect diary slots"],
    lock: ["Record access", "Control who can edit a patient file"],
    dental: ["Dentistry", "Specialty chart for dental visits"],
    podiatry: ["Podiatry", "Specialty chart for foot care visits"],
    finance: ["Billing", "Budgets, payments and specialist pay"],
    access: ["Permissions", "Role boundaries for clinical data"],
    system: ["Infrastructure", "Where clinic data lives"],
  };

  function tomorrowAt(hour, minute = 0) {
    const d = new Date();
    d.setDate(d.getDate() + 1);
    d.setHours(hour, minute, 0, 0);
    const pad = (n) => String(n).padStart(2, "0");
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}:00`;
  }

  function todayIso() {
    return new Date().toISOString().slice(0, 10);
  }

  function showResult(ok, title, payload) {
    const status = $("result-status");
    status.textContent = title;
    status.className = "status " + (ok === true ? "ok" : ok === false ? "err" : "info");
    let message = "";
    if (payload && typeof payload === "object") {
      if (payload.message) message += payload.message;
      if (payload.fieldErrors) {
        const lines = Object.entries(payload.fieldErrors).map(([k, v]) => `• ${k}: ${v}`);
        message += (message ? "\n\n" : "") + "Please fix:\n" + lines.join("\n");
      }
      if (!message && payload.error) message = payload.error;
    }
    if (!message) message = ok ? "Saved successfully." : "Finished.";
    $("result-message").textContent = message;
    $("result-body").textContent = JSON.stringify(payload ?? {}, null, 2);
  }

  async function api(method, path, body) {
    const headers = {
      Authorization: "Basic " + btoa(`${auth.username}:${auth.password}`),
      Accept: "application/json",
    };
    if (body !== undefined) headers["Content-Type"] = "application/json";
    const res = await fetch(path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
    let data = null;
    const text = await res.text();
    try { data = text ? JSON.parse(text) : null; } catch { data = { raw: text }; }
    const ok = res.ok;
    const title = `${res.status} ${res.statusText || ""}`.trim();
    showResult(ok, title, data);
    if (!ok) {
      const err = new Error(data?.message || title);
      err.status = res.status;
      err.data = data;
      throw err;
    }
    return data;
  }

  function formToObject(form) {
    const fd = new FormData(form);
    const obj = {};
    for (const [k, v] of fd.entries()) obj[k] = v;
    return obj;
  }

  function enterApp(me) {
    $("login-screen").classList.add("hidden");
    $("app").classList.remove("hidden");
    $("whoami").innerHTML = `<strong>${me.fullName || me.username}</strong><br>${me.role}`;
  }

  document.querySelectorAll("#nav button").forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll("#nav button").forEach((b) => b.classList.remove("active"));
      btn.classList.add("active");
      document.querySelectorAll("main .panel").forEach((p) => p.classList.add("hidden"));
      $(`panel-${btn.dataset.panel}`).classList.remove("hidden");
      const t = titles[btn.dataset.panel] || ["MedCenter", ""];
      $("page-title").textContent = t[0];
      $("page-sub").textContent = t[1];
    });
  });

  $("btn-login").addEventListener("click", async () => {
    auth.username = $("username").value;
    auth.password = $("password").value;
    try {
      const me = await api("GET", "/api/me");
      enterApp(me);
      showResult(true, "Signed in", {
        message: `Welcome, ${me.fullName}. You are working as ${me.role}.`,
        ...me,
      });
    } catch {
      showResult(false, "Sign-in failed", {
        message: "That account could not be opened. Check the staff password and try again.",
      });
    }
  });

  $("btn-switch").addEventListener("click", () => {
    $("app").classList.add("hidden");
    $("login-screen").classList.remove("hidden");
  });

  $("btn-list-patients").addEventListener("click", () => api("GET", "/api/patients"));
  $("btn-list-specialists").addEventListener("click", () => api("GET", "/api/specialists"));

  document.querySelectorAll('input[name="visitDate"]').forEach((el) => { el.value = todayIso(); });
  const startInput = document.querySelector('#form-appointment [name="startTime"]');
  if (startInput) startInput.value = tomorrowAt(11);

  $("form-patient").addEventListener("submit", async (e) => {
    e.preventDefault();
    const o = formToObject(e.target);
    try {
      const created = await api("POST", "/api/patients", o);
      showResult(true, "Patient saved", {
        ...created,
        message: `${created.firstName} ${created.lastName} is registered as ${created.code}. Use this ID for booking and visits.`,
      });
      const appt = document.querySelector('#form-appointment [name="patientCode"]');
      if (appt) appt.value = created.code;
    } catch { /* shown */ }
  });

  $("form-appointment").addEventListener("submit", async (e) => {
    e.preventDefault();
    const o = formToObject(e.target);
    o.specialistId = Number(o.specialistId);
    o.durationMinutes = Number(o.durationMinutes);
    o.confirmed = o.confirmed === "true";
    try {
      const created = await api("POST", "/api/appointments", o);
      showResult(true, "Appointment booked", {
        ...created,
        message: `Appointment ${created.code} is in the diary.`,
      });
    } catch { /* shown */ }
  });

  $("btn-conflict").addEventListener("click", async () => {
    const form = $("form-appointment");
    const o = formToObject(form);
    try {
      await api("POST", "/api/appointments", {
        patientCode: o.patientCode || "PAT-0002",
        specialistId: 1,
        startTime: tomorrowAt(10),
        durationMinutes: 45,
        type: "Follow-up",
        confirmed: true,
      });
    } catch { /* busy slot */ }
  });

  function lockCode() {
    return document.querySelector('#form-lock [name="code"]').value.trim();
  }

  $("btn-lock").addEventListener("click", () => api("POST", `/api/patients/${lockCode()}/lock`));
  $("btn-lock-status").addEventListener("click", () => api("GET", `/api/patients/${lockCode()}/lock`));
  $("btn-lock-read").addEventListener("click", () => api("GET", `/api/patients/${lockCode()}`));
  $("btn-unlock").addEventListener("click", () => api("DELETE", `/api/patients/${lockCode()}/lock`));

  $("form-dental").addEventListener("submit", async (e) => {
    e.preventDefault();
    const o = formToObject(e.target);
    const body = {
      patientCode: o.patientCode,
      estimatedCost: Number(o.estimatedCost),
      record: {
        visitDate: o.visitDate,
        diagnosis: o.diagnosis,
        treatmentType: o.treatmentType,
        observations: o.observations,
        treatmentPlan: o.treatmentPlan,
        doctorNotes: "",
        affectedTeeth: o.affectedTeeth,
        xrayTaken: o.xrayTaken === "true",
      },
    };
    try {
      const created = await api("POST", "/api/cases/dental", body);
      lastDentalCase = created.code || lastDentalCase;
      document.querySelector('#form-access [name="caseCode"]').value = lastDentalCase;
      showResult(true, "Dental case saved", {
        ...created,
        message: `Dental case ${created.code} opened. Chart includes affected teeth ${o.affectedTeeth}.`,
      });
    } catch { /* shown */ }
  });

  $("btn-estimate-over").addEventListener("click", async () => {
    try {
      await api("PUT", `/api/cases/${lastDentalCase}/estimate`, { amount: 900 });
    } catch { /* budget */ }
  });

  $("form-podiatry").addEventListener("submit", async (e) => {
    e.preventDefault();
    const o = formToObject(e.target);
    const body = {
      patientCode: o.patientCode,
      estimatedCost: Number(o.estimatedCost),
      record: {
        visitDate: o.visitDate,
        diagnosis: o.diagnosis,
        treatmentType: o.treatmentType,
        observations: o.observations,
        treatmentPlan: o.treatmentPlan,
        doctorNotes: "",
        affectedArea: o.affectedArea,
        gaitAssessment: o.gaitAssessment,
        skinAndNailCondition: o.skinAndNailCondition,
      },
    };
    try {
      const created = await api("POST", "/api/cases/podiatry", body);
      showResult(true, "Podiatry case saved", {
        ...created,
        message: `Podiatry case ${created.code} opened for ${o.affectedArea}.`,
      });
    } catch { /* shown */ }
  });

  $("btn-summary").addEventListener("click", () => {
    const code = document.querySelector('#form-finance [name="code"]').value.trim();
    api("GET", `/api/finance/patients/${code}/summary`);
  });

  $("btn-bad-rule").addEventListener("click", async () => {
    try {
      await api("PUT", "/api/specialist-payments/rule", { type: "PERCENTAGE", value: 150 });
    } catch { /* invalid */ }
  });

  $("btn-payouts").addEventListener("click", () => api("POST", "/api/specialist-payments/calculate"));

  $("btn-pod-edit-dental").addEventListener("click", async () => {
    const code = document.querySelector('#form-access [name="caseCode"]').value.trim();
    try {
      await api("PUT", `/api/cases/${code}/dental-record`, {
        visitDate: todayIso(),
        diagnosis: "Chart update",
        treatmentType: "Review",
        observations: "",
        treatmentPlan: "",
        doctorNotes: "",
        affectedTeeth: "11",
        xrayTaken: false,
      });
    } catch { /* permission */ }
  });

  $("btn-get-case").addEventListener("click", () => {
    const code = document.querySelector('#form-access [name="caseCode"]').value.trim();
    api("GET", `/api/cases/${code}`);
  });
})();

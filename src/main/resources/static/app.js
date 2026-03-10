const state = {
  token: localStorage.getItem("ats_token") || null,
  user: null,
  jobsCache: [],
};

const $ = (id) => document.getElementById(id);

const authSection = $("authSection");
const appSection = $("appSection");
const userBar = $("userBar");
const alerts = $("alerts");
const loadingLayer = $("loadingLayer");
const loadingTitle = $("loadingTitle");

const candidatePanel = $("candidatePanel");
const recruiterPanel = $("recruiterPanel");
const jobsPanel = $("jobsPanel");

const candidateNavBtn = $("candidateNavBtn");
const recruiterNavBtn = $("recruiterNavBtn");
const navButtons = Array.from(document.querySelectorAll(".nav-btn"));

const loginForm = $("loginForm");
const registerForm = $("registerForm");
const showLoginBtn = $("showLoginBtn");
const showRegisterBtn = $("showRegisterBtn");

const jobsTableWrap = $("jobsTableWrap");
const jobSearchInput = $("jobSearchInput");

const candidateProfileForm = $("candidateProfileForm");
const resumeUploadForm = $("resumeUploadForm");
const resumeFileInput = $("resumeFileInput");
const resumeFileHint = $("resumeFileHint");
const latestResumeInfo = $("latestResumeInfo");
const recommendationsWrap = $("recommendationsWrap");
const aiSuggestionOutput = $("aiSuggestionOutput");
const applicationsWrap = $("applicationsWrap");

const createJobForm = $("createJobForm");
const recruiterJobsWrap = $("recruiterJobsWrap");
const matchesWrap = $("matchesWrap");

function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function showAlert(message, type = "ok") {
  const div = document.createElement("div");
  div.className = `alert ${type}`;
  div.textContent = message;
  alerts.prepend(div);
  setTimeout(() => div.remove(), 4500);
}

function showLoading(text = "Loading...") {
  loadingTitle.textContent = text;
  loadingLayer.classList.remove("hidden");
}

function hideLoading() {
  loadingLayer.classList.add("hidden");
}

async function withLoading(text, fn) {
  showLoading(text);
  try {
    return await fn();
  } finally {
    hideLoading();
  }
}

async function api(path, options = {}) {
  const headers = options.headers || {};
  if (state.token) {
    headers.Authorization = `Bearer ${state.token}`;
  }

  if (!(options.body instanceof FormData) && !headers["Content-Type"]) {
    headers["Content-Type"] = "application/json";
  }

  const response = await fetch(path, { ...options, headers });
  const text = await response.text();

  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = text;
  }

  if (!response.ok) {
    const msg = data?.message || data?.error || `Request failed (${response.status})`;
    throw new Error(msg);
  }

  return data;
}

function setAuth(token) {
  state.token = token;
  if (token) {
    localStorage.setItem("ats_token", token);
  } else {
    localStorage.removeItem("ats_token");
  }
}

function renderUserBar() {
  if (!state.user) {
    userBar.innerHTML = "";
    return;
  }

  userBar.innerHTML = `
    <span class="pill">${escapeHtml(state.user.email)} (${escapeHtml(state.user.role)})</span>
    <button id="logoutBtn" class="danger" type="button">Logout</button>
  `;

  $("logoutBtn").addEventListener("click", () => {
    state.user = null;
    setAuth(null);
    authSection.classList.remove("hidden");
    appSection.classList.add("hidden");
    alerts.innerHTML = "";
    jobsTableWrap.innerHTML = "";
    showPanel("jobsPanel");
    renderUserBar();
  });
}

function activateAuthTab(mode) {
  const isLogin = mode === "login";
  loginForm.classList.toggle("hidden", !isLogin);
  registerForm.classList.toggle("hidden", isLogin);
  showLoginBtn.classList.toggle("active", isLogin);
  showRegisterBtn.classList.toggle("active", !isLogin);
}

function setRoleVisibility() {
  const isCandidate = state.user?.role === "CANDIDATE";
  const isRecruiter = state.user?.role === "RECRUITER";

  candidateNavBtn.classList.toggle("hidden", !isCandidate);
  recruiterNavBtn.classList.toggle("hidden", !isRecruiter);

  candidatePanel.classList.toggle("hidden", !isCandidate);
  recruiterPanel.classList.toggle("hidden", !isRecruiter);
}

function showPanel(panelId) {
  [jobsPanel, candidatePanel, recruiterPanel].forEach((panel) => {
    if (!panel) return;
    panel.classList.toggle("hidden", panel.id !== panelId);
  });

  navButtons.forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.panel === panelId);
  });
}

function renderSkeleton(rows = 5, cols = 5) {
  let body = "";
  for (let i = 0; i < rows; i += 1) {
    let row = "<tr>";
    for (let j = 0; j < cols; j += 1) {
      row += '<td><span class="pill">Loading</span></td>';
    }
    row += "</tr>";
    body += row;
  }

  return `<table><tbody>${body}</tbody></table>`;
}

function tableFromRows(headers, rowsHtml) {
  return `
    <table>
      <thead><tr>${headers.map((h) => `<th>${escapeHtml(h)}</th>`).join("")}</tr></thead>
      <tbody>${rowsHtml || `<tr><td colspan="${headers.length}">No data available.</td></tr>`}</tbody>
    </table>
  `;
}

function renderJobsTable() {
  const q = jobSearchInput.value.trim().toLowerCase();

  const filtered = !q
    ? state.jobsCache
    : state.jobsCache.filter((job) => {
        const blob = `${job.title} ${job.companyName} ${job.requiredSkills} ${job.description}`.toLowerCase();
        return blob.includes(q);
      });

  const rows = filtered
    .map((job) => {
      const action = state.user?.role === "CANDIDATE"
        ? `<button data-apply-job="${job.id}" type="button">Apply</button>`
        : `<span class="pill">Recruiter View</span>`;

      return `
        <tr>
          <td>${job.id}</td>
          <td>
            <strong>${escapeHtml(job.title)}</strong>
            <div class="muted">${escapeHtml(job.description || "")}</div>
          </td>
          <td>${escapeHtml(job.companyName || "")}</td>
          <td>${escapeHtml(job.requiredSkills || "")}</td>
          <td>${action}</td>
        </tr>
      `;
    })
    .join("");

  jobsTableWrap.innerHTML = tableFromRows(["ID", "Job", "Company", "Required Skills", "Action"], rows);

  document.querySelectorAll("[data-apply-job]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const jobId = btn.getAttribute("data-apply-job");
      try {
        const result = await withLoading("Submitting your application...", () =>
          api(`/api/candidate/jobs/${jobId}/apply`, { method: "POST" })
        );
        showAlert(result.message || "Application submitted");
        await loadCandidateApplications();
      } catch (err) {
        showAlert(err.message, "err");
      }
    });
  });
}

async function loadJobs({ useLoading = false } = {}) {
  jobsTableWrap.innerHTML = renderSkeleton(4, 5);

  const loader = () => api("/api/jobs", { method: "GET" });
  const jobs = useLoading
    ? await withLoading("Loading jobs board...", loader)
    : await loader();

  state.jobsCache = Array.isArray(jobs) ? jobs : [];
  renderJobsTable();
}

async function loadCandidateProfile() {
  const profile = await api("/api/candidate/profile", { method: "GET" });
  candidateProfileForm.fullName.value = profile.fullName || "";
  candidateProfileForm.phone.value = profile.phone || "";
  candidateProfileForm.education.value = profile.education || "";
  candidateProfileForm.experienceSummary.value = profile.experienceSummary || "";
  candidateProfileForm.skillsText.value = profile.skillsText || "";
}

async function loadCandidateApplications() {
  applicationsWrap.innerHTML = renderSkeleton(3, 5);
  const apps = await api("/api/candidate/applications", { method: "GET" });
  const rows = (apps || [])
    .map((app) => `
      <tr>
        <td>${app.applicationId}</td>
        <td>${escapeHtml(app.jobTitle)}</td>
        <td>${escapeHtml(app.companyName)}</td>
        <td>${escapeHtml(app.status)}</td>
        <td>${escapeHtml(app.appliedAt || "")}</td>
      </tr>
    `)
    .join("");

  applicationsWrap.innerHTML = tableFromRows(["ID", "Job", "Company", "Status", "Applied At"], rows);
}

async function loadCandidateRecommendations() {
  recommendationsWrap.innerHTML = renderSkeleton(3, 5);
  const recs = await api("/api/candidate/recommendations", { method: "GET" });

  const rows = (recs || [])
    .map((rec) => `
      <tr>
        <td>${rec.job.id}</td>
        <td>${escapeHtml(rec.job.title)}</td>
        <td>${escapeHtml(rec.job.companyName)}</td>
        <td>${rec.score}</td>
        <td><button type="button" data-ai-job-id="${rec.job.id}">AI Advice</button></td>
      </tr>
    `)
    .join("");

  recommendationsWrap.innerHTML = tableFromRows(["Job ID", "Title", "Company", "Score", "AI"], rows);

  document.querySelectorAll("[data-ai-job-id]").forEach((button) => {
    button.addEventListener("click", () => loadAiSuggestion(button.getAttribute("data-ai-job-id")));
  });
}

async function loadLatestResume() {
  latestResumeInfo.innerHTML = '<span class="pill">Loading</span>';
  try {
    const resume = await api("/api/candidate/resumes/latest", { method: "GET" });
    latestResumeInfo.innerHTML = `
      <strong>${escapeHtml(resume.fileName || "Latest Resume")}</strong>
      <div>Name: ${escapeHtml(resume.name || "-")}</div>
      <div>Email: ${escapeHtml(resume.email || "-")}</div>
      <div>Phone: ${escapeHtml(resume.phone || "-")}</div>
      <div>Skills: ${escapeHtml((resume.skills || []).join(", "))}</div>
    `;
  } catch {
    latestResumeInfo.innerHTML = "No resume uploaded yet.";
  }
}

async function loadCandidateWorkspace({ useLoading = false } = {}) {
  const worker = async () => {
    await Promise.all([
      loadCandidateProfile(),
      loadCandidateApplications(),
      loadCandidateRecommendations(),
      loadLatestResume(),
    ]);
  };

  if (useLoading) {
    await withLoading("Loading candidate workspace...", worker);
  } else {
    await worker();
  }
}

async function loadAiSuggestion(jobId) {
  try {
    aiSuggestionOutput.innerHTML = '<span class="pill">Generating advice...</span>';
    const data = await withLoading("Generating AI resume advice...", () =>
      api(`/api/candidate/jobs/${jobId}/ai-suggestion`, { method: "GET" })
    );

    aiSuggestionOutput.innerHTML = `
      <strong>${escapeHtml(data.jobTitle || "AI Advice")}</strong>
      <div class="muted">Source: ${escapeHtml(data.source || "unknown")}</div>
      <div>${escapeHtml(data.suggestion || "No suggestion generated.")}</div>
    `;
  } catch (err) {
    aiSuggestionOutput.textContent = err.message;
    showAlert(err.message, "err");
  }
}

async function loadRecruiterJobs() {
  recruiterJobsWrap.innerHTML = renderSkeleton(3, 4);
  const jobs = await api("/api/recruiter/jobs", { method: "GET" });

  const rows = (jobs || [])
    .map((job) => `
      <tr>
        <td>${job.id}</td>
        <td>${escapeHtml(job.title)}</td>
        <td>${escapeHtml(job.companyName)}</td>
        <td><button data-view-matches="${job.id}" type="button">View Matches</button></td>
      </tr>
    `)
    .join("");

  recruiterJobsWrap.innerHTML = tableFromRows(["ID", "Title", "Company", "Action"], rows);

  document.querySelectorAll("[data-view-matches]").forEach((btn) => {
    btn.addEventListener("click", () => {
      loadMatches(btn.getAttribute("data-view-matches"));
    });
  });
}

async function loadMatches(jobId) {
  try {
    matchesWrap.innerHTML = renderSkeleton(4, 6);
    const result = await withLoading("Ranking candidates for selected job...", () =>
      api(`/api/recruiter/jobs/${jobId}/matches`, { method: "GET" })
    );

    const rows = (result.candidates || [])
      .map((candidate) => `
        <tr>
          <td>${escapeHtml(candidate.candidateName)}</td>
          <td>${escapeHtml(candidate.candidateEmail)}</td>
          <td>${candidate.score}</td>
          <td>${candidate.skillOverlap}</td>
          <td>${escapeHtml((candidate.matchedSkills || []).join(", "))}</td>
          <td>${escapeHtml((candidate.missingSkills || []).join(", "))}</td>
        </tr>
      `)
      .join("");

    matchesWrap.innerHTML = `
      <p class="muted">Showing matches for <strong>${escapeHtml(result.job.title)}</strong></p>
      ${tableFromRows(["Candidate", "Email", "Score", "Skill Overlap", "Matched Skills", "Missing Skills"], rows)}
    `;
  } catch (err) {
    matchesWrap.innerHTML = escapeHtml(err.message);
    showAlert(err.message, "err");
  }
}

async function loadRecruiterWorkspace({ useLoading = false } = {}) {
  const worker = async () => {
    await loadRecruiterJobs();
    matchesWrap.innerHTML = "Select a recruiter job to view ranked candidates.";
  };

  if (useLoading) {
    await withLoading("Loading recruiter workspace...", worker);
  } else {
    await worker();
  }
}

function registerBaseEvents() {
  showLoginBtn.addEventListener("click", () => activateAuthTab("login"));
  showRegisterBtn.addEventListener("click", () => activateAuthTab("register"));

  navButtons.forEach((btn) => {
    btn.addEventListener("click", () => {
      showPanel(btn.dataset.panel);
    });
  });

  jobSearchInput.addEventListener("input", () => renderJobsTable());

  resumeFileInput.addEventListener("change", () => {
    const file = resumeFileInput.files?.[0];
    resumeFileHint.textContent = file ? `Selected: ${file.name}` : "No file selected.";
  });
}

function registerForms() {
  loginForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const payload = {
        email: loginForm.email.value,
        password: loginForm.password.value,
      };

      const response = await withLoading("Authenticating and opening workspace...", () =>
        api("/api/auth/login", { method: "POST", body: JSON.stringify(payload) })
      );

      setAuth(response.accessToken);
      state.user = response.user;
      showAlert("Login successful");
      await onAuthenticated({ useLoading: true });
    } catch (err) {
      showAlert(err.message, "err");
    }
  });

  registerForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const payload = {
        fullName: registerForm.fullName.value,
        email: registerForm.email.value,
        password: registerForm.password.value,
        role: registerForm.role.value,
      };

      const response = await withLoading("Creating account and preparing workspace...", () =>
        api("/api/auth/register", { method: "POST", body: JSON.stringify(payload) })
      );

      setAuth(response.accessToken);
      state.user = response.user;
      showAlert("Registration successful");
      await onAuthenticated({ useLoading: true });
    } catch (err) {
      showAlert(err.message, "err");
    }
  });

  candidateProfileForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const payload = {
        fullName: candidateProfileForm.fullName.value,
        phone: candidateProfileForm.phone.value,
        education: candidateProfileForm.education.value,
        experienceSummary: candidateProfileForm.experienceSummary.value,
        skillsText: candidateProfileForm.skillsText.value,
      };

      await withLoading("Saving profile changes...", () =>
        api("/api/candidate/profile", { method: "PUT", body: JSON.stringify(payload) })
      );

      showAlert("Profile updated");
      await loadCandidateRecommendations();
      await loadJobs();
    } catch (err) {
      showAlert(err.message, "err");
    }
  });

  resumeUploadForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const formData = new FormData(resumeUploadForm);
      await withLoading("Uploading and parsing resume...", () =>
        api("/api/candidate/resumes/upload", {
          method: "POST",
          body: formData,
          headers: {},
        })
      );

      showAlert("Resume uploaded and parsed");
      await Promise.all([
        loadLatestResume(),
        loadCandidateRecommendations(),
      ]);
    } catch (err) {
      showAlert(err.message, "err");
    }
  });

  createJobForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      const companyIdRaw = createJobForm.companyId.value.trim();
      const payload = {
        title: createJobForm.title.value,
        description: createJobForm.description.value,
        requiredSkills: createJobForm.requiredSkills.value,
        companyId: companyIdRaw ? Number(companyIdRaw) : null,
        companyName: createJobForm.companyName.value || null,
      };

      await withLoading("Publishing new job...", () =>
        api("/api/recruiter/jobs", { method: "POST", body: JSON.stringify(payload) })
      );

      showAlert("Job created");
      createJobForm.reset();
      await Promise.all([
        loadRecruiterJobs(),
        loadJobs(),
      ]);
    } catch (err) {
      showAlert(err.message, "err");
    }
  });
}

async function bootstrapAuth() {
  if (!state.token) return;

  try {
    state.user = await withLoading("Restoring your session...", () =>
      api("/api/auth/me", { method: "GET" })
    );
    await onAuthenticated({ useLoading: false });
  } catch {
    setAuth(null);
  }
}

async function onAuthenticated({ useLoading = false } = {}) {
  authSection.classList.add("hidden");
  appSection.classList.remove("hidden");
  setRoleVisibility();
  renderUserBar();

  const tasks = [loadJobs({ useLoading })];

  if (state.user.role === "CANDIDATE") {
    showPanel("candidatePanel");
    tasks.push(loadCandidateWorkspace({ useLoading }));
  } else {
    showPanel("recruiterPanel");
    tasks.push(loadRecruiterWorkspace({ useLoading }));
  }

  await Promise.all(tasks);
}

registerBaseEvents();
registerForms();
activateAuthTab("login");
bootstrapAuth();

// StarFrame Web App — Shares the EXACT same live Django REST Framework backend as the Android app!
const API_BASE =
  window.location.protocol === "file:"
    ? "http://127.0.0.1:8000/api"
    : `${window.location.origin}/api`;

const STORAGE = {
  user: "sf_web_user",
  tokens: "sf_web_tokens",
  theme: "sf_web_theme",
  accounts: "sf_web_accounts",
  works: "sf_web_works",
  auditions: "sf_web_auditions",
  applications: "sf_web_applications",
  requests: "sf_web_follow_requests",
  followMap: "sf_web_follow_map",
  sessions: "sf_web_cineai_sessions",
};

const samplePros = [
  { name: "vijay", role: "Director", category: "Directors", verified: true, followers: 1850, likes: 4200 },
  { name: "ashwin", role: "Music Director", category: "All", verified: true, followers: 1420, likes: 3100 },
  { name: "meera", role: "DOP", category: "DOPs", verified: true, followers: 1290, likes: 2900 },
  { name: "karthik", role: "Actor", category: "Actors", verified: true, followers: 1180, likes: 2600 },
  { name: "sriram", role: "Music Composer", category: "All", verified: true, followers: 840, likes: 1750 },
  { name: "dhanush", role: "DOP", category: "DOPs", verified: false, followers: 620, likes: 1100 },
  { name: "narendran", role: "Editor", category: "All", verified: false, followers: 310, likes: 480 },
];

let currentProFilter = "All";
let currentTalentFilter = "ALL";
let activeSessionId = "";
let activeApplyProject = "";

const getJson = (k, fallback) => {
  try { return JSON.parse(localStorage.getItem(k)) ?? fallback; } catch { return fallback; }
};
const setJson = (k, v) => localStorage.setItem(k, JSON.stringify(v));
const fmt = (n) => (n >= 1000 ? (n / 1000).toFixed(1) + "K" : String(n));
const slugify = (s) => (s || "creator").toLowerCase().replace(/[^a-z0-9]+/g, "") || "creator";

function toast(msg) {
  const el = document.getElementById("toast");
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(window._t);
  window._t = setTimeout(() => el.classList.add("hidden"), 2800);
}

// Theme
function applyTheme(theme) {
  document.documentElement.setAttribute("data-theme", theme);
  localStorage.setItem(STORAGE.theme, theme);
  document.getElementById("btnThemeToggle").textContent = theme === "dark" ? "☀️" : "🌙";
}
applyTheme(localStorage.getItem(STORAGE.theme) || "light");
document.getElementById("btnThemeToggle").onclick = () => {
  applyTheme(document.documentElement.getAttribute("data-theme") === "dark" ? "light" : "dark");
};

// Seed defaults once
if (!localStorage.getItem(STORAGE.requests)) {
  setJson(STORAGE.requests, ["akash", "yaswanth", "santhosh"]);
}
if (!localStorage.getItem(STORAGE.followMap)) {
  setJson(STORAGE.followMap, { vijay: "following" });
}
if (!localStorage.getItem(STORAGE.auditions)) {
  setJson(STORAGE.auditions, [
    { project: "Midnight Express (Feature)", role: "Lead Actor & Support Cast", city: "Chennai", date: "Jan 22, 2027 · 10:00 AM", venue: "Vadapalani Studio Hall B" },
    { project: "Neon Rain (Indie Short)", role: "DOP & 1st Assistant Director", city: "Bengaluru", date: "Jan 28, 2027 · 09:30 AM", venue: "Indiranagar Stage 2" },
  ]);
}

// Auth tabs
document.querySelectorAll(".auth-tab").forEach((tab) => {
  tab.onclick = () => {
    document.querySelectorAll(".auth-tab").forEach((t) => t.classList.remove("active"));
    tab.classList.add("active");
    const mode = tab.dataset.auth;
    document.getElementById("formLogin").classList.toggle("hidden", mode !== "login");
    document.getElementById("formSignup").classList.toggle("hidden", mode !== "signup");
    document.getElementById("formOtp").classList.toggle("hidden", mode !== "otp");
  };
});

// Forgot Password link inside Login tab opens OTP reset form cleanly
const forgotBtn = document.getElementById("btnForgotPasswordLink");
if (forgotBtn) {
  forgotBtn.onclick = () => {
    const email = (document.getElementById("loginEmail")?.value || "").trim();
    if (email) document.getElementById("otpEmail").value = email;
    document.querySelectorAll(".auth-tab").forEach((t) => t.classList.remove("active"));
    document.getElementById("formLogin").classList.add("hidden");
    document.getElementById("formSignup").classList.add("hidden");
    document.getElementById("formOtp").classList.remove("hidden");
  };
}
const backToLoginBtn = document.getElementById("btnBackToLogin");
if (backToLoginBtn) {
  backToLoginBtn.onclick = () => {
    document.querySelector('.auth-tab[data-auth="login"]')?.click();
  };
}

async function hashPass(email, pass) {
  const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(`${email.toLowerCase()}:${pass}`));
  return Array.from(new Uint8Array(buf)).map((b) => b.toString(16).padStart(2, "0")).join("");
}

function enterApp(user) {
  setJson(STORAGE.user, user);
  document.getElementById("authScreen").classList.add("hidden");
  document.getElementById("appShell").classList.remove("hidden");
  const initials = (user.name || "SF").slice(0, 2).toUpperCase();
  document.getElementById("talentsAvatar").textContent = initials;
  const headerAv = document.getElementById("btnHeaderProfile");
  if (headerAv) headerAv.textContent = initials;
  document.getElementById("talentsName").textContent = user.name || "Creator";
  document.getElementById("profName").value = user.name || "";
  document.getElementById("profEmail").value = user.email || "";
  document.getElementById("profMobile").value = user.mobile || "";
  document.getElementById("profBio").value = user.bio || "";
  const privToggle = document.getElementById("profPrivateToggle");
  if (privToggle) privToggle.checked = !!user.isPrivate;
  syncAvatarAcrossWeb(user);
  renderRequests();
  startHeroSlider();
  renderTalents();
  renderPros();
  fetchServerPros("");
  renderAuditions();
  fetchServerAuditions();
  fetchServerFollowRequests();
  fetchServerNotifications();
  initCineAi();
}

function authHeaders() {
  const tokens = getJson(STORAGE.tokens, null);
  return tokens && tokens.access
    ? { "Content-Type": "application/json", Authorization: `Bearer ${tokens.access}` }
    : null;
}

async function fetchServerFollowRequests() {
  const headers = authHeaders();
  if (!headers) return;
  try {
    const res = await fetch(`${API_BASE}/follow/requests/`, { headers });
    if (!res.ok) return;
    const rows = await res.json();
    if (Array.isArray(rows) && rows.length) {
      setJson(STORAGE.requests, rows.map((r) => r.username));
      renderRequests();
    }
  } catch { /* keep offline cache */ }
}

async function fetchServerNotifications() {
  const headers = authHeaders();
  if (!headers) return;
  try {
    const res = await fetch(`${API_BASE}/notifications/`, { headers });
    if (!res.ok) return;
    const rows = await res.json();
    const list = document.getElementById("notificationsList");
    if (!list || !Array.isArray(rows) || !rows.length) return;
    list.innerHTML = rows.map((n) => `
      <div class="card" style="padding:14px;border-left:4px solid ${n.is_read ? "var(--line)" : "var(--blue)"};">
        <strong>${n.title}</strong>
        <p style="color:var(--muted);font-size:13px;margin-top:4px;">${n.body}</p>
      </div>`).join("");
  } catch { /* keep offline feed */ }
}

// Auto-sliding Home Hero Showcase with Real App Images
const HERO_SLIDES = [
  {
    badge: "CINEAI",
    title: "Smart Film Copilot",
    subtitle: "Generate scene shot-lists, ask anything about filmmaking, and get tailored crew recommendations.",
    img: "/img/onboard3.jpeg",
  },
  {
    badge: "CAST & CREW",
    title: "Connect With Verified Talent",
    subtitle: "Discover Directors, DOPs & Actors ranked by real followers, likes, and verified accounts.",
    img: "/img/onboard1.jpg",
  },
  {
    badge: "LIVE AUDITIONS",
    title: "Promote Casting Calls",
    subtitle: "Broadcast auditions to all StarFrame users across Web & Android instantly.",
    img: "/img/onboard2.png",
  },
  {
    badge: "TEACH & LEARN",
    title: "Grow Together",
    subtitle: "Master Direction, Cinematography, and Editing with live feedback.",
    img: "/img/onboard4.png",
  },
];
let heroIdx = 0;
function startHeroSlider() {
  const render = () => {
    const banner = document.getElementById("webHeroBanner");
    const s = HERO_SLIDES[heroIdx];
    if (!banner) return;
    banner.style.backgroundImage = `url('${s.img}')`;
    document.getElementById("heroBadge").textContent = s.badge;
    document.getElementById("heroTitle").textContent = s.title;
    document.getElementById("heroSubtitle").textContent = s.subtitle;
    document.getElementById("webHeroDots").innerHTML = HERO_SLIDES.map(
      (_, i) => `<span class="hero-dot ${i === heroIdx ? "active" : ""}"></span>`
    ).join("");
  };
  render();
  clearInterval(window._heroTimer);
  window._heroTimer = setInterval(() => {
    heroIdx = (heroIdx + 1) % HERO_SLIDES.length;
    render();
  }, 4200);

  // Auto-sliding Live Auditions & Alerts banner background images
  const AUDITION_IMAGES = ["/img/audt1.jpeg", "/img/audt3.jpeg", "/img/audt4.jpeg", "/img/onboard2.png"];
  let audIdx = 0;
  const renderAudBg = () => {
    const ab = document.getElementById("webAuditionBanner");
    if (ab) ab.style.backgroundImage = `url('${AUDITION_IMAGES[audIdx]}')`;
  };
  renderAudBg();
  clearInterval(window._audTimer);
  window._audTimer = setInterval(() => {
    audIdx = (audIdx + 1) % AUDITION_IMAGES.length;
    renderAudBg();
  }, 3200);

  // Auto-sliding My Talents profile cover banner images
  const COVER_IMAGES = ["/img/onboard3.jpeg", "/img/onboard1.jpg", "/img/onboard2.png", "/img/onboard4.png"];
  let covIdx = 0;
  const renderCovBg = () => {
    const cb = document.getElementById("talentsCoverBanner");
    if (cb) cb.style.backgroundImage = `url('${COVER_IMAGES[covIdx]}')`;
  };
  renderCovBg();
  clearInterval(window._covTimer);
  window._covTimer = setInterval(() => {
    covIdx = (covIdx + 1) % COVER_IMAGES.length;
    renderCovBg();
  }, 3500);
}

// Login
document.getElementById("formLogin").onsubmit = async (e) => {
  e.preventDefault();
  const email = document.getElementById("loginEmail").value.trim().toLowerCase();
  const pass = document.getElementById("loginPassword").value;
  const status = document.getElementById("loginStatus");
  const accounts = getJson(STORAGE.accounts, {});
  const h = await hashPass(email, pass);
  if (!accounts[email]) {
    status.textContent = "Account not found. Please Create Account or use Email OTP.";
    return;
  }
  if (accounts[email].hash !== h) {
    status.textContent = "Incorrect password.";
    return;
  }
  enterApp(accounts[email].user);
};

// Signup + Live Email OTP
document.getElementById("formSignup").onsubmit = async (e) => {
  e.preventDefault();
  const name = document.getElementById("signupName").value.trim();
  const email = document.getElementById("signupEmail").value.trim().toLowerCase();
  const pass = document.getElementById("signupPassword").value;
  const status = document.getElementById("signupStatus");
  const accounts = getJson(STORAGE.accounts, {});
  accounts[email] = { hash: await hashPass(email, pass), user: { name, email, mobile: "", bio: "" } };
  setJson(STORAGE.accounts, accounts);
  status.textContent = "Sending 6-digit OTP to your email...";
  try {
    const res = await fetch(`${API_BASE}/auth/send-otp/`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email }),
    });
    if (res.ok) {
      document.querySelectorAll(".auth-tab").forEach((t) => t.classList.remove("active"));
      document.getElementById("formLogin").classList.add("hidden");
      document.getElementById("formSignup").classList.add("hidden");
      document.getElementById("formOtp").classList.remove("hidden");
      document.getElementById("otpEmail").value = email;
      document.getElementById("otpVerifyBox").classList.remove("hidden");
      document.getElementById("otpStatus").textContent = "6-digit OTP sent! Check your Gmail inbox.";
    } else {
      status.textContent = "Account saved. Unable to send OTP right now.";
    }
  } catch {
    status.textContent = "Unable to connect right now. Check your connection.";
  }
};

// Send OTP
document.getElementById("btnSendOtp").onclick = async () => {
  const email = document.getElementById("otpEmail").value.trim().toLowerCase();
  const status = document.getElementById("otpStatus");
  if (!email) { status.textContent = "Enter your email address."; return; }
  status.textContent = "Sending 6-digit OTP...";
  try {
    const res = await fetch(`${API_BASE}/auth/send-otp/`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email }),
    });
    if (res.ok) {
      document.getElementById("otpVerifyBox").classList.remove("hidden");
      status.textContent = "6-digit OTP sent! Check your Gmail inbox.";
    } else {
      status.textContent = "Could not send OTP right now.";
    }
  } catch {
    status.textContent = "Unable to connect right now.";
  }
};

// Verify OTP & Login
document.getElementById("formOtp").onsubmit = async (e) => {
  e.preventDefault();
  const email = document.getElementById("otpEmail").value.trim().toLowerCase();
  const otp = document.getElementById("otpCode").value.trim();
  const new_password = document.getElementById("otpNewPassword").value;
  const status = document.getElementById("otpStatus");
  try {
    const res = await fetch(`${API_BASE}/auth/verify-otp/`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email, otp, new_password }),
    });
    const data = await res.json();
    if (!res.ok) { status.textContent = data.detail || "Invalid or expired OTP."; return; }
    setJson(STORAGE.tokens, { access: data.access, refresh: data.refresh });
    const accounts = getJson(STORAGE.accounts, {});
    const existing = accounts[email]?.user || { name: data.username || email.split("@")[0], email, mobile: "", bio: "" };
    if (new_password && new_password.length >= 6) {
      accounts[email] = { hash: await hashPass(email, new_password), user: existing };
      setJson(STORAGE.accounts, accounts);
    }
    toast("Verified & logged in!");
    enterApp(existing);
  } catch {
    status.textContent = "Connection error while verifying OTP.";
  }
};

// Navigation (Desktop top navbar + Mobile floating pill nav synced)
function goView(name) {
  document.querySelectorAll(".view").forEach((v) => v.classList.remove("active"));
  document.getElementById(`view-${name}`).classList.add("active");
  document.querySelectorAll(".dnav-btn, .bnav-btn").forEach((b) =>
    b.classList.toggle("active", b.dataset.view === name)
  );
  if (name === "subscription") renderSubscriptions();
  if (name === "privacy") {
    const u = getJson(STORAGE.user, {});
    const pt = document.getElementById("privacyPagePrivateToggle");
    if (pt) pt.checked = !!u.isPrivate;
  }
  window.scrollTo({ top: 0, behavior: "smooth" });
}
document.querySelectorAll(".dnav-btn, .bnav-btn").forEach((b) => (b.onclick = () => goView(b.dataset.view)));
document.querySelectorAll("[data-go]").forEach((b) => (b.onclick = () => goView(b.dataset.go)));
document.getElementById("fabCineAi").onclick = () => goView("cineai");
document.getElementById("btnTopBell").onclick = () => {
  renderNotifications();
  goView("notifications");
};
let currentNotifFilter = "ALL";
document.querySelectorAll("[data-notif-filter]").forEach((c) => {
  c.onclick = () => {
    document.querySelectorAll("[data-notif-filter]").forEach((x) => x.classList.remove("active"));
    c.classList.add("active");
    currentNotifFilter = c.dataset.notifFilter;
    renderNotifications();
  };
});
document.getElementById("btnMarkAllRead").onclick = () => {
  localStorage.setItem("sf_web_notif_read_all", "true");
  renderNotifications();
  toast("All notifications marked as read.");
};
function renderNotifications() {
  const readAll = localStorage.getItem("sf_web_notif_read_all") === "true";
  const reqs = getJson(STORAGE.requests, []);
  const auds = getJson(STORAGE.auditions, []);
  const apps = getJson(STORAGE.applications, []);

  const items = [];
  reqs.forEach((name) => items.push({
    type: "FOLLOW", icon: "👤", cls: "follow", unread: !readAll,
    title: `${name} sent you a follow request`,
    body: "Accept to let them view your videos and images on StarFrame.",
    time: "Just now",
    action: `<button class="btn-crimson" onclick="acceptReq('${name}');renderNotifications();">Accept</button>`,
  }));
  auds.slice(0, 4).forEach((a) => items.push({
    type: "AUDITION", icon: "📢", cls: "audition", unread: !readAll,
    title: `New Audition: ${a.project}`,
    body: `Looking for ${a.role} · ${a.city} (${a.date})`,
    time: "Today",
    action: `<button class="btn-primary" onclick="goView('auditions')">View</button>`,
  }));
  apps.slice().reverse().slice(0, 4).forEach((ap) => items.push({
    type: "APPLICATION", icon: "✔", cls: "app", unread: false,
    title: `Application ${ap.status || "Submitted"} · ${ap.project}`,
    body: `Submitted by ${ap.name}`,
    time: "Recent",
    action: `<button class="btn-outline" onclick="goView('auditions')">Open</button>`,
  }));

  const filtered = items.filter((i) => currentNotifFilter === "ALL" || i.type === currentNotifFilter);
  document.getElementById("notificationsList").innerHTML = filtered.length
    ? filtered.map((n) => `
      <div class="card notif-card ${n.unread ? "unread" : ""}">
        <div class="notif-icon ${n.cls}">${n.icon}</div>
        <div class="notif-body">
          <h4>${n.unread ? `<span class="notif-dot"></span>` : ""}${n.title}</h4>
          <p>${n.body}</p>
          <span class="notif-time">${n.time}</span>
        </div>
        ${n.action}
      </div>`).join("")
    : `<div class="talents-empty" style="min-height:240px;padding:40px;"><h3>All Caught Up!</h3><p>No notifications in this category yet.</p></div>`;
}
document.getElementById("btnOpenSettings").onclick = () => {
  const swDark = document.getElementById("webSwitchDark");
  if (swDark) swDark.checked = document.documentElement.getAttribute("data-theme") === "dark";
  const badge = document.getElementById("settingsActivePlanBadge");
  if (badge) {
    const plan = localStorage.getItem("sf_web_plan") || "Free Creator";
    const lim = Number(localStorage.getItem("sf_web_limit") || 50);
    badge.textContent = `${plan} · ${lim === -1 ? "Unlimited" : lim + " Uploads"}`;
  }
  goView("settings");
};
document.getElementById("webSwitchDark").onchange = (e) => {
  applyTheme(e.target.checked ? "dark" : "light");
};
document.getElementById("webSwitchNotif").onchange = (e) => {
  localStorage.setItem("sf_web_notif_enabled", e.target.checked ? "true" : "false");
  toast(e.target.checked ? "Notifications enabled" : "Notifications muted");
};
document.getElementById("toggleHelpCenter").onclick = () => {
  document.getElementById("helpCenterBody").classList.toggle("hidden");
};
document.getElementById("btnSettingsLogout").onclick = () => document.getElementById("btnLogout").click();

document.getElementById("privacyPagePrivateToggle").onchange = (e) => {
  const u = getJson(STORAGE.user, {});
  u.isPrivate = e.target.checked;
  setJson(STORAGE.user, u);
  const pt = document.getElementById("profPrivateToggle");
  if (pt) pt.checked = u.isPrivate;
  toast(u.isPrivate ? "Account set to Private." : "Account set to Public.");
};
document.getElementById("btnPrivacyResetPass").onclick = () => {
  const u = getJson(STORAGE.user, {});
  document.getElementById("btnLogout").click();
  document.querySelector('[data-auth="otp"]').click();
  document.getElementById("otpEmail").value = u.email || "";
};
document.getElementById("btnPrivacyExportData").onclick = () => {
  const payload = {
    user: getJson(STORAGE.user, {}),
    works: getJson(STORAGE.works, []),
    applications: getJson(STORAGE.applications, []),
  };
  const blob = new Blob([JSON.stringify(payload, null, 2)], { type: "application/json" });
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob);
  a.download = "starframe_my_data.json";
  a.click();
  toast("Data exported (starframe_my_data.json).");
};
document.getElementById("btnPrivacyDeleteAccount").onclick = () => {
  if (!confirm("Delete your StarFrame account data from this browser? This cannot be undone.")) return;
  localStorage.clear();
  location.reload();
};

// 5 Creator Subscription Plans (Direct UPI)
const SUB_PLANS = [
  { name: "Free Creator", price: 0, limit: 50, badge: "FREE", features: "Up to 50 uploads in My Talents" },
  { name: "Starter", price: 149, limit: 150, badge: "50+ UPLOADS", features: "Up to 150 videos & works" },
  { name: "Pro Filmmaker", price: 299, limit: 500, badge: "MOST POPULAR", features: "Up to 500 works + priority visibility" },
  { name: "Studio", price: 599, limit: 1500, badge: "TEAMS", features: "Up to 1,500 works + priority support" },
  { name: "Production House", price: 1299, limit: -1, badge: "UNLIMITED", features: "Unlimited videos & featured auditions" },
];
function renderSubscriptions() {
  const active = localStorage.getItem("sf_web_plan") || "Free Creator";
  const limit = Number(localStorage.getItem("sf_web_limit") || 50);
  const used = getJson(STORAGE.works, []).length;
  document.getElementById("subUsagePill").textContent = `${active} · ${used} / ${limit === -1 ? "Unlimited" : limit} uploads used`;
  document.getElementById("subPlansGrid").innerHTML = SUB_PLANS.map((p) => {
    const isCur = p.name === active;
    const upiUrl = `upi://pay?pa=asskrvsdhana1215@oksbi&pn=StarFrame&am=${p.price}.00&cu=INR&tn=StarFrame+${encodeURIComponent(p.name)}`;
    return `
      <div class="card plan-card-pro ${p.badge === "MOST POPULAR" ? "popular" : ""}">
        <span class="badge-crimson" style="width:max-content;${isCur ? "background:#16a34a;" : ""}">${isCur ? "ACTIVE" : p.badge}</span>
        <h3 style="margin-top:12px;font-size:18px;">${p.name}</h3>
        <p style="font-size:24px;font-weight:900;color:var(--blue);margin:8px 0;">₹${p.price}<span style="font-size:12px;color:var(--muted);font-weight:600;"> / month</span></p>
        <p style="color:var(--muted);font-size:13px;line-height:1.5;flex:1;margin-bottom:16px;">${p.features}</p>
        ${isCur
          ? `<button class="btn-outline full" disabled>Current Plan ✔</button>`
          : p.price === 0
            ? `<button class="btn-primary full" onclick="localStorage.setItem('sf_web_plan','${p.name}');localStorage.setItem('sf_web_limit','${p.limit}');renderSubscriptions();toast('Switched to ${p.name}!');">Select Free</button>`
            : `<a href="${upiUrl}" class="btn-crimson full" style="display:block;text-align:center;text-decoration:none;">Pay ₹${p.price} via UPI</a>`}
      </div>`;
  }).join("");
}

// Practice Assignment + Live CineAI Review + 7-Day History
let activePracticeTrack = "Direction";
window.openPractice = (track) => {
  activePracticeTrack = track;
  document.getElementById("practiceHeading").textContent = `${track} Assignment`;
  document.getElementById("practiceFeedbackBox").classList.add("hidden");
  renderPracticeHistory();
  goView("practice");
};
document.getElementById("btnSubmitPractice").onclick = async () => {
  const work = document.getElementById("practiceInput").value.trim();
  if (!work) { toast("Enter your shot-list or setup notes first."); return; }
  const box = document.getElementById("practiceFeedbackBox");
  box.textContent = "Analyzing your submission with CineAI...";
  box.classList.remove("hidden");
  let review = "Unable to connect right now. Please try again.";
  try {
    const res = await fetch(`${API_BASE}/cineai/`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        mode: "chat",
        prompt: `Review this ${activePracticeTrack} filmmaking submission specifically. Give a score out of 100 and actionable critique:\n${work}`,
      }),
    });
    const data = await res.json();
    if (res.ok && data.reply) review = data.reply;
  } catch {}
  box.textContent = review;
  const ONE_WEEK = 7 * 24 * 60 * 60 * 1000;
  const hist = getJson("sf_web_practice_history", []).filter((h) => Date.now() - h.ts <= ONE_WEEK);
  hist.unshift({ track: activePracticeTrack, work, review, ts: Date.now() });
  setJson("sf_web_practice_history", hist);
  renderPracticeHistory();
};
function renderPracticeHistory() {
  const ONE_WEEK = 7 * 24 * 60 * 60 * 1000;
  const hist = getJson("sf_web_practice_history", []).filter((h) => Date.now() - h.ts <= ONE_WEEK);
  document.getElementById("practiceHistoryList").innerHTML = hist.length
    ? hist.map((h) => `<div class="card"><strong>${h.track}</strong><p style="color:var(--muted);font-size:12.5px;margin:4px 0;">${h.work}</p><p style="font-size:12.5px;white-space:pre-wrap;">${h.review}</p></div>`).join("")
    : `<p style="color:var(--muted);font-size:13px;">No practice history yet. Entries auto-clear after 7 days.</p>`;
}

// Modals
const openModal = (id) => document.getElementById(id).classList.remove("hidden");
const closeModal = (id) => document.getElementById(id).classList.add("hidden");
document.querySelectorAll("[data-close]").forEach((b) => (b.onclick = () => closeModal(b.dataset.close)));

// Home Follow Requests
function renderRequests() {
  const row = document.getElementById("followRequestsRow");
  const reqs = getJson(STORAGE.requests, []);
  row.innerHTML = reqs.length
    ? reqs.map((name) => `
      <div class="req-card">
        <button class="req-dismiss" onclick="dismissReq('${name}')">×</button>
        <div class="req-avatar" onclick="openProModal('${name}')">${name.slice(0,2).toUpperCase()}</div>
        <div class="req-name">${name}</div>
        <button class="btn-crimson full" style="margin-top:0;padding:7px;" onclick="acceptReq('${name}')">Accept</button>
      </div>`).join("")
    : `<p style="color:var(--muted);font-size:13px;">No pending follow requests.</p>`;
}
window.acceptReq = (name) => {
  setJson(STORAGE.requests, getJson(STORAGE.requests, []).filter((x) => x !== name));
  const fm = getJson(STORAGE.followMap, {}); fm[name] = "following"; setJson(STORAGE.followMap, fm);
  toast(`Accepted ${name}! Notification sent.`);
  renderRequests(); renderPros();
};
window.dismissReq = (name) => {
  setJson(STORAGE.requests, getJson(STORAGE.requests, []).filter((x) => x !== name));
  renderRequests();
};

// My Talents
document.getElementById("btnAddWorkModal").onclick = () => openModal("modalUploadWork");
document.getElementById("btnCopyMyLink").onclick = () => {
  const user = getJson(STORAGE.user, { name: "creator" });
  const url = `https://starframe.app/u/${slugify(user.name)}`;
  navigator.clipboard?.writeText(url);
  toast(`Link copied: ${url}`);
};
document.getElementById("workCategory").onchange = (e) => {
  const fileInput = document.getElementById("workFile");
  fileInput.accept = e.target.value === "IMAGES" ? "image/*" : "video/*";
};
document.getElementById("formUploadWork").onsubmit = (e) => {
  e.preventDefault();
  const category = document.getElementById("workCategory").value;
  const title = document.getElementById("workTitle").value.trim();
  const desc = document.getElementById("workDesc").value.trim();
  const file = document.getElementById("workFile").files[0];

  const saveEntry = (mediaUrl, isTempBlob) => {
    const works = getJson(STORAGE.works, []);
    works.unshift({ category, title, desc, mediaUrl, isTempBlob: !!isTempBlob });
    setJson(STORAGE.works, works);
    if (isTempBlob) {
      window._tempBlobs = window._tempBlobs || {};
      window._tempBlobs[title] = mediaUrl;
    }
    e.target.reset();
    closeModal("modalUploadWork");
    toast("Work uploaded! Visible to your followers.");
    renderTalents();
  };

  if (file) {
    if (category === "IMAGES" && file.size < 2.5 * 1024 * 1024) {
      const reader = new FileReader();
      reader.onload = () => saveEntry(reader.result, false);
      reader.readAsDataURL(file);
    } else {
      saveEntry(URL.createObjectURL(file), true);
    }
  } else {
    saveEntry("", false);
  }
};
document.querySelectorAll("[data-talent-filter]").forEach((c) => {
  c.onclick = () => {
    document.querySelectorAll("[data-talent-filter]").forEach((x) => x.classList.remove("active"));
    c.classList.add("active");
    currentTalentFilter = c.dataset.talentFilter;
    renderTalents();
  };
});
function renderTalents() {
  const allWorks = getJson(STORAGE.works, []);
  const statEl = document.getElementById("talentsCountStat");
  if (statEl) statEl.textContent = String(allWorks.length);

  const works = allWorks.filter((w) => currentTalentFilter === "ALL" || w.category === currentTalentFilter);
  const grid = document.getElementById("talentsGrid");
  grid.innerHTML = works.length
    ? works.map((w) => {
        const src = (w.isTempBlob && window._tempBlobs?.[w.title]) || w.mediaUrl || "";
        const thumb = src
          ? (w.category === "VIDEO"
              ? `<video src="${src}" controls playsinline style="width:100%;height:100%;object-fit:cover;border-radius:14px;"></video>`
              : `<img src="${src}" alt="${w.title}" style="width:100%;height:100%;object-fit:cover;border-radius:14px;" />`)
          : (w.category === "VIDEO" ? "▶" : "🖼️");
        return `
          <div class="card work-card">
            <div class="work-thumb" style="padding:0;overflow:hidden;height:240px;"><span>${w.category}</span>${thumb}</div>
            <h4>${w.title}</h4>
            <p style="color:var(--muted);font-size:12.5px;margin-top:4px;">${w.desc || "Shared with followers"}</p>
          </div>`;
      }).join("")
    : `<div class="talents-empty">
        <div class="empty-icon">🎬</div>
        <h3>Build Your StarFrame Portfolio</h3>
        <p>Upload your original short films, reels, lighting tests, or behind-the-scenes photography to showcase your work to all your followers.</p>
        <button class="btn-crimson" onclick="openModal('modalUploadWork')">+ Upload Your First Work</button>
      </div>`;
}

// Find Professionals (live backend user search + curated fallback)
let serverPros = [];
let proSearchTimer = null;
async function fetchServerPros(q) {
  try {
    const headers = authHeaders() || {};
    const res = await fetch(`${API_BASE}/users/search/?q=${encodeURIComponent(q || "")}`, { headers });
    if (!res.ok) return;
    const rows = await res.json();
    if (!Array.isArray(rows)) return;
    serverPros = rows.map((u) => {
      const role = u.role || "Creator";
      const rl = role.toLowerCase();
      const category = rl.includes("director") ? "Directors" : rl.includes("actor") ? "Actors" : (rl.includes("dop") || rl.includes("cinema")) ? "DOPs" : "All";
      return {
        id: u.id,
        name: u.name || u.username,
        username: u.username,
        role,
        category,
        verified: !!u.is_email_verified,
        followers: u.followers_count || 0,
        likes: u.likes_count || 0,
        isServerUser: true,
      };
    });
    renderPros();
  } catch { /* keep offline list */ }
}
document.getElementById("searchPros").oninput = () => {
  renderPros();
  clearTimeout(proSearchTimer);
  const q = document.getElementById("searchPros").value.trim();
  proSearchTimer = setTimeout(() => fetchServerPros(q), 250);
};
document.querySelectorAll("[data-pro-filter]").forEach((c) => {
  c.onclick = () => {
    document.querySelectorAll("[data-pro-filter]").forEach((x) => x.classList.remove("active"));
    c.classList.add("active");
    currentProFilter = c.dataset.proFilter;
    renderPros();
  };
});
function renderPros() {
  const q = document.getElementById("searchPros").value.trim().toLowerCase();
  const fm = getJson(STORAGE.followMap, {});
  const seen = new Set();
  const combined = [...serverPros, ...samplePros].filter((p) => {
    const key = (p.username || p.name).toLowerCase();
    if (seen.has(key)) return false;
    seen.add(key);
    return true;
  });
  const sorted = combined.sort((a, b) => b.followers + b.likes - (a.followers + a.likes));
  const picks = sorted.filter((p) => p.verified && (currentProFilter === "All" || p.category === currentProFilter)).slice(0, 3);
  document.getElementById("prosPicks").innerHTML = picks.map((p) => `
    <div class="card pick-card-web" onclick="openProModal('${p.name}')">
      <span class="pick-sparkle">✦</span>
      <div class="pick-avatar-lg">${p.name.slice(0,2).toUpperCase()}</div>
      <h3 style="font-size:18px;">${p.name} ✔</h3>
      <span class="role-tag" style="margin:6px 0 8px;">${p.role}</span>
      <p style="color:var(--blue);font-size:12.5px;font-weight:700;margin-bottom:14px;">${fmt(p.followers)} followers · ${fmt(p.likes)} likes</p>
      <button class="${fm[p.name] === "following" ? "btn-outline" : "btn-crimson"} full" style="margin-top:0;" onclick="event.stopPropagation();toggleFollow('${p.name}')">
        ${fm[p.name] === "following" ? "Following ✔" : fm[p.name] === "requested" ? "Requested" : "Follow"}
      </button>
    </div>`).join("");

  const list = sorted.filter((p) => {
    const matchRole = currentProFilter === "All" || p.category === currentProFilter;
    const cleanQ = q.replace(/^@/, "");
    const matchQ = !cleanQ
      || p.name.toLowerCase().includes(cleanQ)
      || (p.username || "").toLowerCase().includes(cleanQ)
      || p.role.toLowerCase().includes(cleanQ)
      || (p.city || "").toLowerCase().includes(cleanQ);
    return matchRole && matchQ;
  });
  document.getElementById("prosList").innerHTML = list.map((p) => {
    const key = p.username || p.name;
    const safeKey = key.replace(/'/g, "\\'");
    const handle = p.username ? `@${p.username}` : `@${slugify(p.name)}`;
    const cityPart = p.city ? ` · ${p.city}` : "";
    return `
    <div class="card pro-row-web" onclick="openProModal('${safeKey}')">
      <div class="req-avatar" style="margin:0;width:54px;height:54px;font-size:17px;">${p.name.slice(0,2).toUpperCase()}</div>
      <div class="pro-info">
        <h4 style="font-size:16px;">${p.name}${p.verified ? " ✔" : ""}</h4>
        <p style="margin-top:2px;"><strong>${handle}</strong> · ${p.role}${cityPart} · ${fmt(p.followers)} followers</p>
      </div>
      <button class="${fm[key] === "following" ? "btn-outline" : "btn-primary"}" onclick="event.stopPropagation();toggleFollow('${safeKey}', ${p.id || 0})">
        ${fm[key] === "following" ? "Following" : fm[key] === "requested" ? "Requested" : "Follow"}
      </button>
    </div>`;
  }).join("");
}
window.toggleFollow = async (name, userId = 0) => {
  const fm = getJson(STORAGE.followMap, {});
  const cur = fm[name] || "none";
  const headers = authHeaders();
  if (userId > 0 && headers) {
    try {
      const res = await fetch(`${API_BASE}/users/${userId}/follow/`, { method: "POST", headers });
      if (res.ok) {
        const data = await res.json();
        fm[name] = data.status || (cur === "none" ? "requested" : "none");
        setJson(STORAGE.followMap, fm);
        toast(data.message || `Updated follow status for @${name}.`);
        renderPros(); renderRequests();
        return;
      }
    } catch { /* fallback to local below */ }
  }
  if (cur === "none") {
    fm[name] = "requested";
    const reqs = getJson(STORAGE.requests, []);
    if (!reqs.includes(name)) reqs.unshift(name);
    setJson(STORAGE.requests, reqs);
    toast(`Follow request sent to @${name}!`);
  } else if (cur === "requested") {
    fm[name] = "none";
    toast("Follow request cancelled.");
  } else {
    fm[name] = "none";
    toast(`Unfollowed @${name}.`);
  }
  setJson(STORAGE.followMap, fm);
  renderPros(); renderRequests();
};
window.openProModal = (name) => {
  const p = samplePros.find((x) => x.name === name) || { name, role: "StarFrame Creator", verified: false, followers: 120, likes: 240 };
  const status = (getJson(STORAGE.followMap, {})[name]) || "none";
  document.getElementById("upName").textContent = p.name + (p.verified ? " ✔" : "");
  document.getElementById("upAvatar").textContent = p.name.slice(0,2).toUpperCase();
  document.getElementById("upRole").textContent = p.role;
  document.getElementById("upFollowers").textContent = fmt(p.followers);
  document.getElementById("upFollowing").textContent = fmt(Math.max(12, Math.floor(p.followers / 5)));
  const btn = document.getElementById("upFollowBtn");
  btn.textContent = status === "following" ? "Following ✔" : status === "requested" ? "Requested" : "Follow";
  btn.onclick = () => { toggleFollow(name); openProModal(name); };
  const unlocked = status === "following";
  document.getElementById("upLockBox").classList.toggle("hidden", unlocked);
  document.getElementById("upWorksGrid").classList.toggle("hidden", !unlocked);
  if (unlocked) {
    document.getElementById("upWorksGrid").innerHTML = ["Showreel 2026", "Night Frame", "Teaser Cut", "On-Set Still"]
      .map((t, i) => `<div class="card work-card"><div class="work-thumb" style="height:90px;"><span>${i % 2 === 0 ? "VIDEO" : "IMAGE"}</span>${i % 2 === 0 ? "▶" : "🖼️"}</div><strong style="font-size:12px;">${t}</strong></div>`).join("");
  }
  openModal("modalUserProfile");
};

// Auditions
document.getElementById("btnHomePostAudition").onclick = () => openModal("modalPostAudition");
document.getElementById("btnAuditionsPost").onclick = () => openModal("modalPostAudition");
document.getElementById("formPostAudition").onsubmit = async (e) => {
  e.preventDefault();
  const item = {
    project: document.getElementById("audProject").value.trim(),
    role: document.getElementById("audRole").value.trim(),
    city: document.getElementById("audCity").value.trim() || "Chennai",
    date: document.getElementById("audDate").value.trim() || "Date TBA",
    venue: document.getElementById("audVenue").value.trim() || "StarFrame Online",
  };
  const arr = getJson(STORAGE.auditions, []);
  arr.unshift(item);
  setJson(STORAGE.auditions, arr);
  e.target.reset();
  closeModal("modalPostAudition");
  renderAuditions();
  toast("Audition broadcast!");
  fetch(`${API_BASE}/auditions/post/`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ project_title: item.project, role_needed: item.role, city: item.city, shoot_dates: item.date, venue: item.venue }),
  }).catch(() => {});
};
async function fetchServerAuditions() {
  try {
    const res = await fetch(`${API_BASE}/jobs/`);
    if (!res.ok) return;
    const remote = await res.json();
    const local = getJson(STORAGE.auditions, []);
    let changed = false;
    remote.forEach((r) => {
      if (r.project_title && !local.some((x) => x.project.toLowerCase() === r.project_title.toLowerCase())) {
        local.unshift({ project: r.project_title, role: r.role_needed, city: r.city, date: r.shoot_dates, venue: r.venue || "StarFrame Online" });
        changed = true;
      }
    });
    if (changed) { setJson(STORAGE.auditions, local); renderAuditions(); }
  } catch {}
}
function renderAuditions() {
  const arr = getJson(STORAGE.auditions, []);
  const apps = getJson(STORAGE.applications, []);
  const me = getJson(STORAGE.user, { name: "" }).name;
  document.getElementById("auditionsList").innerHTML = arr.map((a) => {
    const myApp = apps.find((x) => x.project === a.project && x.name === me);
    const count = apps.filter((x) => x.project === a.project).length;
    const safeProj = a.project.replace(/'/g, "\\'");
    const statusLabel = myApp
      ? (myApp.status === "Shortlisted" ? "Shortlisted ✔" : myApp.status === "Rejected" ? "Not Selected" : "Applied ✔")
      : "Apply Now";
    return `
      <div class="card">
        <span class="badge-crimson">${a.city.toUpperCase()}</span>
        <h3 style="margin-top:8px;">${a.project}</h3>
        <p style="color:var(--blue);font-weight:700;font-size:13.5px;margin-top:4px;">Looking for: ${a.role}</p>
        <p style="color:var(--muted);font-size:12.5px;margin:6px 0 12px;">${a.date} · ${a.venue}</p>
        <div class="btn-row" style="justify-content:flex-start;margin-top:0;">
          <button class="${myApp ? "btn-outline" : "btn-primary"}" ${myApp ? "disabled" : `onclick="openApply('${safeProj}')"`}>
            ${statusLabel}
          </button>
          <button class="btn-outline" onclick="openApplicants('${safeProj}')">View Applicants (${count})</button>
        </div>
      </div>`;
  }).join("");
}
window.openApplicants = (project) => {
  document.getElementById("applicantsModalTitle").textContent = `Applicants · ${project}`;
  const apps = getJson(STORAGE.applications, []);
  const matching = apps.map((a, idx) => ({ ...a, idx })).filter((x) => x.project === project);
  const body = document.getElementById("applicantsModalBody");
  body.innerHTML = matching.length
    ? matching.map((a) => {
      const digits = String(a.phone || "").replace(/\D/g, "");
      const waNum = digits.length === 10 ? `91${digits}` : digits;
      const waText = encodeURIComponent(`Hi ${a.name || "there"}, regarding your audition application for "${project}" on StarFrame.`);
      const telNum = digits.length === 10 ? `+91${digits}` : (digits ? `+${digits}` : "");
      const contactBtns = digits.length >= 7
        ? `<a class="btn-outline" style="text-decoration:none;border-color:#25D366;color:#15803d;" href="https://wa.me/${waNum}?text=${waText}" target="_blank" rel="noopener">WhatsApp</a>
           <a class="btn-outline" style="text-decoration:none;" href="tel:${telNum}">Call</a>`
        : "";
      return `
      <div class="card" style="padding:14px;">
        <strong>${a.name} · ${a.status || "Applied"}</strong>
        <p style="color:var(--muted);font-size:12.5px;margin:4px 0 10px;">
          Phone: ${a.phone || "N/A"}<br/>Portfolio: ${a.portfolio || "N/A"}<br/>Note: ${a.note || ""}
        </p>
        <div class="btn-row" style="justify-content:flex-start;margin-top:0;flex-wrap:wrap;">
          <button class="btn-primary" onclick="updateAppStatus(${a.idx},'Shortlisted','${project.replace(/'/g, "\\'")}')">Shortlist</button>
          <button class="btn-danger" onclick="updateAppStatus(${a.idx},'Rejected','${project.replace(/'/g, "\\'")}')">Reject</button>
          ${contactBtns}
        </div>
      </div>`;
    }).join("")
    : `<p style="color:var(--muted);text-align:center;">No applicants yet.</p>`;
  openModal("modalApplicants");
};
window.updateAppStatus = (idx, status, project) => {
  const apps = getJson(STORAGE.applications, []);
  if (apps[idx]) {
    apps[idx].status = status;
    setJson(STORAGE.applications, apps);
    toast(`Applicant marked as ${status}.`);
    openApplicants(project);
    renderAuditions();
  }
};
window.openApply = (project) => {
  activeApplyProject = project;
  const user = getJson(STORAGE.user, { name: "", mobile: "" });
  document.getElementById("applyModalTitle").textContent = `Apply · ${project}`;
  document.getElementById("applyName").value = user.name || "";
  document.getElementById("applyPhone").value = user.mobile || "";
  document.getElementById("applyPortfolio").value = `https://starframe.app/u/${slugify(user.name)}`;
  openModal("modalApply");
};
document.getElementById("formApply").onsubmit = (e) => {
  e.preventDefault();
  const apps = getJson(STORAGE.applications, []);
  apps.push({
    project: activeApplyProject,
    name: document.getElementById("applyName").value.trim(),
    phone: document.getElementById("applyPhone").value.trim(),
    portfolio: document.getElementById("applyPortfolio").value.trim(),
    note: document.getElementById("applyNote").value.trim(),
  });
  setJson(STORAGE.applications, apps);
  closeModal("modalApply");
  toast(`Application sent for ${activeApplyProject}!`);
  renderAuditions();
};

// CineAI Live (Shares exact same /api/cineai/ endpoint!)
function initCineAi() {
  const sessions = getJson(STORAGE.sessions, []);
  if (!sessions.length) {
    const id = "chat_" + Date.now();
    sessions.push({ id, title: "New Chat", messages: [{ role: "ai", text: "Ask me anything about filmmaking, scenes, framing, crew, or auditions." }] });
    setJson(STORAGE.sessions, sessions);
    activeSessionId = id;
  } else {
    activeSessionId = sessions[0].id;
  }
  renderCineAi();
}
document.getElementById("btnNewChat").onclick = () => {
  const sessions = getJson(STORAGE.sessions, []);
  const id = "chat_" + Date.now();
  sessions.unshift({ id, title: "New Chat", messages: [{ role: "ai", text: "Ask me anything about filmmaking, scenes, framing, crew, or auditions." }] });
  setJson(STORAGE.sessions, sessions);
  activeSessionId = id;
  renderCineAi();
};
window.selectChat = (id) => { activeSessionId = id; renderCineAi(); };
window.deleteChat = (id) => {
  let sessions = getJson(STORAGE.sessions, []).filter((s) => s.id !== id);
  setJson(STORAGE.sessions, sessions);
  if (id === activeSessionId) initCineAi();
  else renderCineAi();
};
function renderCineAi() {
  const sessions = getJson(STORAGE.sessions, []);
  const active = sessions.find((s) => s.id === activeSessionId) || sessions[0];
  document.getElementById("cineAiSessions").innerHTML = sessions.map((s) => `
    <div class="session-item ${s.id === active?.id ? "active" : ""}" onclick="selectChat('${s.id}')">
      <span style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${s.title}</span>
      <button class="session-del" onclick="event.stopPropagation();deleteChat('${s.id}')">×</button>
    </div>`).join("");
  const box = document.getElementById("cineAiMessages");
  box.innerHTML = (active?.messages || []).map((m) => `<div class="msg ${m.role}">${m.text}</div>`).join("");
  box.scrollTop = box.scrollHeight;
}
let pendingCineAiMedia = null;
document.getElementById("btnCineAiAttach").onclick = () => document.getElementById("cineAiFile").click();
document.getElementById("btnRemoveCineAiAttach").onclick = () => {
  pendingCineAiMedia = null;
  document.getElementById("cineAiFile").value = "";
  document.getElementById("cineAiAttachPreview").classList.add("hidden");
};
document.getElementById("cineAiFile").onchange = (e) => {
  const file = e.target.files[0];
  if (!file) return;
  if (file.size > 12 * 1024 * 1024) {
    toast("Please select an image/video smaller than 12 MB for instant analysis.");
    e.target.value = "";
    return;
  }
  const reader = new FileReader();
  reader.onload = () => {
    const dataUrl = String(reader.result || "");
    const commaIdx = dataUrl.indexOf(",");
    pendingCineAiMedia = {
      name: file.name,
      mime: file.type || "image/jpeg",
      base64: commaIdx >= 0 ? dataUrl.slice(commaIdx + 1) : "",
    };
    document.getElementById("cineAiAttachName").textContent = `📎 ${file.name} (${Math.round(file.size / 1024)} KB)`;
    document.getElementById("cineAiAttachPreview").classList.remove("hidden");
  };
  reader.readAsDataURL(file);
};

document.getElementById("cineAiForm").onsubmit = async (e) => {
  e.preventDefault();
  const input = document.getElementById("cineAiInput");
  const prompt = input.value.trim();
  const media = pendingCineAiMedia;
  if (!prompt && !media) return;
  input.value = "";
  pendingCineAiMedia = null;
  document.getElementById("cineAiFile").value = "";
  document.getElementById("cineAiAttachPreview").classList.add("hidden");

  const sessions = getJson(STORAGE.sessions, []);
  const active = sessions.find((s) => s.id === activeSessionId);
  const displayLabel = media
    ? (prompt ? `[${media.name}]\n${prompt}` : `[Attached: ${media.name}] Analyze this media.`)
    : prompt;
  if (active.title === "New Chat") active.title = (prompt || media.name).slice(0, 32);
  const priorHistory = active.messages
    .filter((m) => m.text && m.text !== "Thinking..." && m.text !== "Analyzing your image/video...")
    .slice(-10)
    .map((m) => ({ role: m.role === "user" ? "user" : "model", text: m.text }));

  active.messages.push({ role: "user", text: displayLabel });
  active.messages.push({ role: "ai", text: media ? "Analyzing your image/video..." : "Thinking..." });
  setJson(STORAGE.sessions, sessions);
  renderCineAi();

  try {
    const payload = { prompt, mode: "chat", history: priorHistory };
    if (media) {
      payload.media_data = media.base64;
      payload.media_mime = media.mime;
    }
    const res = await fetch(`${API_BASE}/cineai/`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    const data = await res.json();
    active.messages[active.messages.length - 1].text = res.ok && data.reply ? data.reply : "Unable to answer right now. Please try again.";
  } catch {
    active.messages[active.messages.length - 1].text = "Unable to connect right now. Please check your connection.";
  }
  setJson(STORAGE.sessions, sessions);
  renderCineAi();
};

function syncAvatarAcrossWeb(user) {
  const savedAvatar = localStorage.getItem("sf_web_avatar") || "";
  const initials = (user?.name || "SF").slice(0, 2).toUpperCase();
  const apply = (el) => {
    if (!el) return;
    if (savedAvatar) {
      el.innerHTML = `<img src="${savedAvatar}" alt="Avatar" style="width:100%;height:100%;object-fit:cover;border-radius:50%;display:block;" />`;
    } else {
      el.textContent = initials;
    }
  };
  apply(document.getElementById("btnHeaderProfile"));
  apply(document.getElementById("talentsAvatar"));
  apply(document.getElementById("profilePageAvatar"));
}
const avatarTrigger = document.getElementById("btnWebUploadAvatar");
if (avatarTrigger) avatarTrigger.onclick = () => document.getElementById("webAvatarInput").click();
const avatarInput = document.getElementById("webAvatarInput");
if (avatarInput) {
  avatarInput.onchange = (e) => {
    const file = e.target.files[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      localStorage.setItem("sf_web_avatar", reader.result);
      syncAvatarAcrossWeb(getJson(STORAGE.user, {}));
      toast("Profile photo updated across StarFrame!");
    };
    reader.readAsDataURL(file);
  };
}

// Profile Save & Logout
document.getElementById("formProfile").onsubmit = (e) => {
  e.preventDefault();
  const user = getJson(STORAGE.user, {});
  user.name = document.getElementById("profName").value.trim() || user.name;
  user.mobile = document.getElementById("profMobile").value.trim();
  user.bio = document.getElementById("profBio").value.trim();
  user.isPrivate = !!document.getElementById("profPrivateToggle")?.checked;
  setJson(STORAGE.user, user);
  const accounts = getJson(STORAGE.accounts, {});
  if (accounts[user.email]) { accounts[user.email].user = user; setJson(STORAGE.accounts, accounts); }
  enterApp(user);
  toast("Profile saved!");
};
document.getElementById("btnLogout").onclick = () => {
  localStorage.removeItem(STORAGE.user);
  localStorage.removeItem(STORAGE.tokens);
  document.getElementById("appShell").classList.add("hidden");
  document.getElementById("authScreen").classList.remove("hidden");
};

// Real Continue with Google (Google Identity Services + Django /api/auth/google/)
const GOOGLE_WEB_CLIENT_ID = "218942496385-k2q9u7l086v59ii61a1gp31flhrsutcl.apps.googleusercontent.com";

async function handleGoogleCredential(response) {
  const status = document.getElementById("googleStatus");
  if (!response || !response.credential) {
    if (status) status.textContent = "Google sign-in cancelled.";
    return;
  }
  if (status) status.textContent = "Verifying Google account...";
  try {
    const res = await fetch(`${API_BASE}/auth/google/`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ credential: response.credential }),
    });
    const data = await res.json();
    if (!res.ok) {
      if (status) status.textContent = data.detail || "Google verification failed.";
      return;
    }
    setJson(STORAGE.tokens, { access: data.access, refresh: data.refresh });
    const user = {
      id: data.id,
      username: data.username,
      name: data.name || data.username,
      email: data.email,
      mobile: "",
      bio: "",
    };
    if (status) status.textContent = "";
    toast(`Welcome, ${user.name}!`);
    enterApp(user);
  } catch {
    if (status) status.textContent = "Unable to connect right now. Check your connection.";
  }
}

function initGoogleSignIn(retries = 0) {
  const container = document.getElementById("googleSignInBtn");
  if (!container) return;
  if (window.google && window.google.accounts && window.google.accounts.id) {
    window.google.accounts.id.initialize({
      client_id: GOOGLE_WEB_CLIENT_ID,
      callback: handleGoogleCredential,
    });
    window.google.accounts.id.renderButton(container, {
      theme: "outline",
      size: "large",
      shape: "pill",
      text: "continue_with",
      width: 300,
    });
  } else if (retries < 15) {
    setTimeout(() => initGoogleSignIn(retries + 1), 300);
  }
}
initGoogleSignIn();

// Auto-restore logged-in session & support shareable profile deep links (?u=name)
const savedUser = getJson(STORAGE.user, null);
if (savedUser) {
  enterApp(savedUser);
  const sharedUser = new URLSearchParams(window.location.search).get("u");
  if (sharedUser) {
    goView("professionals");
    openProModal(sharedUser);
  }
}

"use strict";

/* ============================================================================
   AEROVANT AI Tools — Static Web Controller
   Safe DOM construction only (zero raw innerHTML of untrusted input).
   Zero hardcoded private credentials or owner emails.
   ============================================================================ */

const TOOLS_CATALOG = [
  // Productivity (15)
  { name: "AI Daily Planner", category: "productivity", cost: 2, desc: "Structure your daily tasks, priorities, and deep-work schedule." },
  { name: "Smart Email Writer", category: "productivity", cost: 2, desc: "Draft clear, polite, and concise professional emails in seconds." },
  { name: "Resume & CV Builder", category: "productivity", cost: 3, desc: "Craft ATS-ready resumes tailored to your target role." },
  { name: "Meeting Notes Summarizer", category: "productivity", cost: 2, desc: "Extract decisions, owners, and action items from raw notes." },
  { name: "Document Simplifier", category: "productivity", cost: 2, desc: "Turn dense documents into clean executive summaries." },
  { name: "Language Translator Pro", category: "productivity", cost: 2, desc: "Context-aware multilingual translation preserving tone." },
  { name: "Habit & Goal Coach", category: "productivity", cost: 2, desc: "Break long-term goals into measurable weekly milestones." },
  { name: "Prompt Refiner Studio", category: "productivity", cost: 2, desc: "Upgrade rough ideas into structured, high-precision prompts." },
  { name: "Personal Budget Helper", category: "productivity", cost: 2, desc: "Organize monthly income, expenses, and savings targets." },
  { name: "Interview Answer Coach", category: "productivity", cost: 3, desc: "Practice structured STAR responses for technical and HR rounds." },
  { name: "Research Verifier", category: "productivity", cost: 4, desc: "Organize citations, claims, and structured research outlines." },
  { name: "Presentation Builder", category: "productivity", cost: 4, desc: "Generate slide-by-slide decks with speaker notes and takeaways." },
  { name: "Document Workspace", category: "productivity", cost: 3, desc: "Draft, refine, and format structured reports and specs." },
  { name: "Code Debugger AI", category: "productivity", cost: 5, desc: "Diagnose bugs, explain stack traces, and suggest clean fixes." },
  { name: "Multi-Agent Orchestrator", category: "productivity", cost: 5, desc: "Plan multi-step research, writing, and execution checklists." },

  // Creator (40 — key flagship creator tools across YouTube & Social)
  { name: "YouTube Title Generator", category: "creator", cost: 2, desc: "High-CTR YouTube titles engineered for search and browse." },
  { name: "YouTube SEO Optimizer", category: "creator", cost: 3, desc: "Descriptions, keyword clusters, chapters, and tags." },
  { name: "YouTube Script Writer", category: "creator", cost: 4, desc: "Retention-focused long-form scripts with strong hooks." },
  { name: "Shorts & Reels Hook Lab", category: "creator", cost: 2, desc: "Scroll-stopping first-3-second hooks for vertical video." },
  { name: "Thumbnail Concept Studio", category: "creator", cost: 3, desc: "Visual layout, contrast, and text-overlay ideas for thumbnails." },
  { name: "Channel Growth Blueprint", category: "creator", cost: 4, desc: "30-day upload cadence, series ideas, and retention audit." },
  { name: "Instagram Caption Writer", category: "creator", cost: 2, desc: "Engaging captions with clean CTAs and formatting." },
  { name: "Hashtag Strategy Engine", category: "creator", cost: 2, desc: "Balanced niche, medium, and broad hashtag sets." },
  { name: "Carousel Post Architect", category: "creator", cost: 3, desc: "Slide-by-slide educational and storytelling carousels." },
  { name: "X / Thread Writer", category: "creator", cost: 2, desc: "Structured multi-post threads built for readability." },
  { name: "LinkedIn Thought Post", category: "creator", cost: 2, desc: "Professional storytelling posts for founders and creators." },
  { name: "Podcast Episode Outline", category: "creator", cost: 3, desc: "Segment timing, guest questions, and show notes." },
  { name: "Storytelling Script Lab", category: "creator", cost: 3, desc: "Narrative arcs for short films, vlogs, and documentaries." },
  { name: "Viral Idea Brainstormer", category: "creator", cost: 2, desc: "Fresh content angles customized to your audience niche." },
  { name: "Sponsor Pitch Drafter", category: "creator", cost: 3, desc: "Brand outreach emails and media kit positioning copy." },
  { name: "Community Poll Generator", category: "creator", cost: 1, desc: "Interactive audience polls to boost channel engagement." },
  { name: "Bio & Profile Optimizer", category: "creator", cost: 1, desc: "High-clarity bios for YouTube, Instagram, and X." },
  { name: "Content Calendar Planner", category: "creator", cost: 3, desc: "Weekly multi-platform publishing calendar." },
  { name: "Comment Reply Assistant", category: "creator", cost: 1, desc: "Warm, on-brand replies for community management." },
  { name: "Repurpose Long-to-Short", category: "creator", cost: 3, desc: "Convert long videos or blogs into 10 short-form scripts." },
  { name: "YouTube Chapter Generator", category: "creator", cost: 2, desc: "Clean timestamp outlines from video scripts." },
  { name: "Creator Media Kit Copy", category: "creator", cost: 3, desc: "Audience highlights and package descriptions for sponsors." },
  { name: "Live Stream Run-of-Show", category: "creator", cost: 2, desc: "Interactive segments, Q&A prompts, and stream CTAs." },
  { name: "Newsletter Issue Writer", category: "creator", cost: 3, desc: "Weekly creator newsletters with strong subject lines." },
  { name: "Meme & Humor Ideator", category: "creator", cost: 2, desc: "Relatable niche humor concepts for social feeds." },
  { name: "Voiceover Script Polisher", category: "creator", cost: 2, desc: "Natural pacing, breath marks, and clear narration." },
  { name: "Hook A/B Variation Pack", category: "creator", cost: 2, desc: "Compare curiosity, contrast, and direct hooks." },
  { name: "Series Naming Studio", category: "creator", cost: 2, desc: "Memorable playlist and recurring show names." },
  { name: "Pin & Description Writer", category: "creator", cost: 2, desc: "Search-ready descriptions for discovery feeds." },
  { name: "Audience Persona Builder", category: "creator", cost: 3, desc: "Understand viewer pain points, goals, and triggers." },
  { name: "Collab Proposal Writer", category: "creator", cost: 2, desc: "Pitch joint videos and cross-promotions clearly." },
  { name: "YouTube Intro Optimizer", category: "creator", cost: 2, desc: "Tighten your opening 20 seconds to cut drop-offs." },
  { name: "Outro & CTA Scripter", category: "creator", cost: 1, desc: "Natural transitions to your next bingeable video." },
  { name: "Trend Angle Adapter", category: "creator", cost: 2, desc: "Adapt timely topics to fit your core channel niche." },
  { name: "Tutorial Step Structurer", category: "creator", cost: 2, desc: "Clear beginner-to-pro walkthrough scripts." },
  { name: "Product Review Framework", category: "creator", cost: 3, desc: "Balanced pros, cons, benchmarks, and verdict scripts." },
  { name: "Documentary Beat Sheet", category: "creator", cost: 4, desc: "Act structure, B-roll cues, and narrative tension." },
  { name: "Shorts Series Generator", category: "creator", cost: 3, desc: "7-part connected short-form storytelling concepts." },
  { name: "Creator FAQ Builder", category: "creator", cost: 2, desc: "Answer recurring subscriber questions cleanly." },
  { name: "Channel Audit Checklist", category: "creator", cost: 3, desc: "Actionable review of packaging, titles, and retention." },

  // Business (16)
  { name: "Business Plan Architect", category: "business", cost: 5, desc: "Comprehensive startup plan with market, model, and milestones." },
  { name: "Pitch Deck Narrative", category: "business", cost: 4, desc: "Investor-ready problem, solution, traction, and ask slides." },
  { name: "Cold Outreach Sequencer", category: "business", cost: 3, desc: "Respectful B2B outreach and follow-up email sequences." },
  { name: "Landing Page Copywriter", category: "business", cost: 3, desc: "Value proposition, benefits, FAQs, and conversion copy." },
  { name: "SWOT & Market Analyzer", category: "business", cost: 3, desc: "Structured competitor positioning and differentiation matrix." },
  { name: "Product Pricing Strategist", category: "business", cost: 3, desc: "Tier structure, anchoring, and unit-economics checklist." },
  { name: "Sales Objection Handler", category: "business", cost: 2, desc: "Clear, consultative responses for common buyer concerns." },
  { name: "SOP & Process Writer", category: "business", cost: 3, desc: "Standard operating procedures for repeatable team execution." },
  { name: "Job Description Studio", category: "business", cost: 2, desc: "Role scope, skills, and interview scorecard templates." },
  { name: "Brand Positioning Brief", category: "business", cost: 3, desc: "Define voice, messaging pillars, and audience promise." },
  { name: "E-Commerce Optimizer", category: "business", cost: 3, desc: "High-converting product listings, bullets, and FAQs." },
  { name: "Customer Support KB", category: "business", cost: 3, desc: "Clear help-center articles and polite support macros." },
  { name: "Data Dashboard Planner", category: "business", cost: 4, desc: "KPI trees, funnel metrics, and executive reporting specs." },
  { name: "Tax & Compliance Planner", category: "business", cost: 4, desc: "Structured compliance preparation checklists for advisors." },
  { name: "Quant Strategy Outline", category: "business", cost: 5, desc: "Educational risk-management and backtest design templates." },
  { name: "Smart Contract Checklist", category: "business", cost: 5, desc: "Security review checklist for Web3 audit preparation." },

  // Studio (17)
  { name: "AI Video Prompt Studio", category: "studio", cost: 4, desc: "Cinematic camera movement, lighting, and scene direction prompts." },
  { name: "Storyboard Scene Builder", category: "studio", cost: 4, desc: "Frame-by-frame shot list with aspect ratios and transitions." },
  { name: "Image Prompt Architect", category: "studio", cost: 3, desc: "Detailed art-direction prompts for illustrations and concept art." },
  { name: "Photo Edit Direction", category: "studio", cost: 3, desc: "Color grading, retouching, and composition enhancement guides." },
  { name: "Logo & Emblem Brief", category: "studio", cost: 3, desc: "Original vector brand mark briefs and typography pairings." },
  { name: "UI/UX Wireframe Spec", category: "studio", cost: 4, desc: "Screen layouts, user flows, and responsive component hierarchy." },
  { name: "Music & Lyric Studio", category: "studio", cost: 3, desc: "Original verse, chorus, tempo, and mood direction." },
  { name: "Sound Design Cue Sheet", category: "studio", cost: 2, desc: "SFX, ambient layers, and audio transition timing notes." },
  { name: "Color Palette Generator", category: "studio", cost: 2, desc: "Accessible dark and light UI token pairings." },
  { name: "Ad Creative Script Lab", category: "studio", cost: 3, desc: "15s and 30s visual commercial scripts with scene beats." },
  { name: "Poster & Banner Copy", category: "studio", cost: 2, desc: "Bold visual hierarchy copy for event and launch graphics." },
  { name: "3D Scene Description", category: "studio", cost: 3, desc: "Material, shader, and studio lighting prompts for 3D artists." },
  { name: "Character Design Sheet", category: "studio", cost: 3, desc: "Consistent silhouette, wardrobe, and expression guidelines." },
  { name: "Game World Lore Builder", category: "studio", cost: 3, desc: "Factions, biomes, quests, and original worldbuilding." },
  { name: "Typography Pairing Guide", category: "studio", cost: 2, desc: "Display and body font combinations for apps and web." },
  { name: "App Icon Concept Lab", category: "studio", cost: 3, desc: "Adaptive launcher emblem concepts built for small sizes." },
  { name: "Brand Guidelines Kit", category: "studio", cost: 4, desc: "Complete visual identity documentation for teams." },
];

const PLANS = [
  {
    name: "Free",
    monthly: 0,
    yearly: 0,
    suffix: "/forever",
    credits: "50 Starter + Daily Missions",
    featured: false,
    perks: [
      "Access after administrator approval",
      "Midnight Pro theme included",
      "Earn credits via daily streaks & referrals",
      "Standard exports",
    ],
  },
  {
    name: "One-Day Pass",
    monthly: 9,
    yearly: 9,
    suffix: "/24 hours",
    credits: "150 Bonus AI Credits",
    featured: false,
    perks: [
      "Non-recurring 24-hour Pro access",
      "All 108 standard Pro theme collections",
      "Watermark-free exports",
      "Auto-expires after 24 hours",
    ],
  },
  {
    name: "Pro Lite",
    monthly: 99,
    yearly: 999,
    credits: "2,000 Monthly Credits",
    featured: false,
    perks: [
      "Ad-free & watermark-free exports",
      "All 108 standard Pro themes",
      "2x VIP Daily Mission boost",
      "Cloud workspace sync",
    ],
  },
  {
    name: "Pro",
    monthly: 199,
    yearly: 1999,
    credits: "5,000 Monthly Credits",
    featured: true,
    perks: [
      "Most popular for creators & students",
      "All 108 standard Pro themes",
      "Ad-free experience & priority queue",
      "2x VIP Daily Mission boost",
    ],
  },
  {
    name: "Pro Plus",
    monthly: 399,
    yearly: 3999,
    credits: "12,000 Monthly Credits",
    featured: false,
    perks: [
      "High-volume monthly AI allowance",
      "All 108 standard Pro themes",
      "Ad-free & watermark-free studio",
      "Priority support review",
    ],
  },
  {
    name: "Ultra",
    monthly: 699,
    yearly: 6999,
    credits: "25,000 Monthly Credits",
    featured: false,
    perks: [
      "Includes Ultra Custom Theme Studio",
      "Unlimited saved custom theme presets",
      "All 108 standard Pro themes",
      "Ad-free & watermark-free studio",
    ],
  },
  {
    name: "Advanced",
    monthly: 799,
    yearly: 7999,
    credits: "15,000 Monthly Credits",
    featured: false,
    perks: [
      "Advanced workflow & multi-agent priority",
      "All 108 standard Pro themes",
      "Ad-free & watermark-free studio",
      "Dedicated creator toolkit",
    ],
  },
  {
    name: "Ultra Pro",
    monthly: 1299,
    yearly: 12999,
    credits: "50,000 Monthly Credits",
    featured: false,
    perks: [
      "Maximum monthly credit capacity",
      "Ultra Custom Theme Studio unlocked",
      "All 108 standard Pro themes",
      "Top-priority execution & support",
    ],
  },
];

// ---------------------------------------------------------------------------
// 1. Mobile Nav & Dark/Light Mode + Theme Swatches
// ---------------------------------------------------------------------------
const rootEl = document.documentElement;
const modeToggleBtn = document.getElementById("modeToggleBtn");
const modeToggleIcon = document.getElementById("modeToggleIcon");
const menuToggleBtn = document.getElementById("menuToggleBtn");
const navLinks = document.getElementById("navLinks");

if (modeToggleBtn) {
  modeToggleBtn.addEventListener("click", () => {
    const nextMode = rootEl.getAttribute("data-mode") === "dark" ? "light" : "dark";
    rootEl.setAttribute("data-mode", nextMode);
    if (modeToggleIcon) modeToggleIcon.textContent = nextMode === "dark" ? "☀️" : "🌙";
  });
}

if (menuToggleBtn && navLinks) {
  menuToggleBtn.addEventListener("click", () => {
    const isOpen = navLinks.classList.toggle("open");
    menuToggleBtn.setAttribute("aria-expanded", String(isOpen));
  });
  navLinks.querySelectorAll("a").forEach((link) => {
    link.addEventListener("click", () => {
      navLinks.classList.remove("open");
      menuToggleBtn.setAttribute("aria-expanded", "false");
    });
  });
}

document.querySelectorAll("#themeSwatches .swatch-card").forEach((btn) => {
  btn.addEventListener("click", () => {
    const themeId = btn.getAttribute("data-theme-id") || "midnight_pro";
    rootEl.setAttribute("data-theme", themeId);
    document.querySelectorAll("#themeSwatches .swatch-card").forEach((c) => c.classList.remove("active"));
    btn.classList.add("active");
  });
});

// ---------------------------------------------------------------------------
// 2. Official Launch Countdown (2 December 2027) with Smooth Slide-Up Fade
// ---------------------------------------------------------------------------
const LAUNCH_TARGET_MS = Date.UTC(2027, 11, 2, 0, 0, 0);
const previousCountdownValues = {};

function renderAnimatedDigits(id, nextText) {
  const el = document.getElementById(id);
  if (!el) return;

  const prevText = previousCountdownValues[id];
  if (prevText === nextText) return;
  previousCountdownValues[id] = nextText;

  // First render: build static digit slots without an unnecessary entrance flash
  if (!prevText || prevText.length !== nextText.length) {
    el.textContent = "";
    for (const ch of nextText) {
      const slot = document.createElement("span");
      slot.className = "digit-slot";
      const cur = document.createElement("span");
      cur.className = "digit-current";
      cur.textContent = ch;
      slot.appendChild(cur);
      el.appendChild(slot);
    }
    return;
  }

  const slots = el.querySelectorAll(".digit-slot");
  for (let i = 0; i < nextText.length; i += 1) {
    const oldCh = prevText[i];
    const newCh = nextText[i];
    const slot = slots[i];
    if (!slot || oldCh === newCh) continue;

    slot.textContent = "";

    const outgoing = document.createElement("span");
    outgoing.className = "digit-outgoing";
    outgoing.setAttribute("aria-hidden", "true");
    outgoing.textContent = oldCh;

    const incoming = document.createElement("span");
    incoming.className = "digit-current is-entering";
    incoming.textContent = newCh;

    slot.appendChild(outgoing);
    slot.appendChild(incoming);

    outgoing.addEventListener("animationend", () => {
      outgoing.remove();
    }, { once: true });
    incoming.addEventListener("animationend", () => {
      incoming.classList.remove("is-entering");
    }, { once: true });
  }
}

function updateCountdown() {
  const diff = Math.max(0, LAUNCH_TARGET_MS - Date.now());
  const days = Math.floor(diff / (1000 * 60 * 60 * 24));
  const hours = Math.floor((diff / (1000 * 60 * 60)) % 24);
  const minutes = Math.floor((diff / (1000 * 60)) % 60);
  const seconds = Math.floor((diff / 1000) % 60);

  renderAnimatedDigits("cdDays", String(days));
  renderAnimatedDigits("cdHours", String(hours).padStart(2, "0"));
  renderAnimatedDigits("cdMinutes", String(minutes).padStart(2, "0"));
  renderAnimatedDigits("cdSeconds", String(seconds).padStart(2, "0"));
}

updateCountdown();
setInterval(updateCountdown, 1000);

// ---------------------------------------------------------------------------
// 3. Interactive 88 AI Tools Directory
// ---------------------------------------------------------------------------
const toolsGrid = document.getElementById("toolsGrid");
const toolSearchInput = document.getElementById("toolSearchInput");
const toolCountNum = document.getElementById("toolCountNum");
let activeCategory = "all";

function renderRollingDigits(el, text, directionClass, suffix = "") {
  el.classList.add("roll-number");
  const prevStr = el._rollingRendered || "";
  const fullStr = String(text);

  if (prevStr.length !== fullStr.length || !el.querySelector(".roll-slot")) {
    el.replaceChildren();
    for (const ch of fullStr) {
      const slot = document.createElement("span");
      slot.className = "roll-slot";
      const cur = document.createElement("span");
      cur.className = "roll-current";
      cur.textContent = ch;
      slot.appendChild(cur);
      el.appendChild(slot);
    }
    if (suffix) {
      const suf = document.createElement("span");
      suf.textContent = suffix;
      el.appendChild(suf);
    }
    el._rollingRendered = fullStr;
    return;
  }

  const slots = el.querySelectorAll(".roll-slot");
  for (let i = 0; i < fullStr.length; i += 1) {
    const oldCh = prevStr[i];
    const newCh = fullStr[i];
    const slot = slots[i];
    if (!slot || oldCh === newCh) continue;

    slot.replaceChildren();
    const outgoing = document.createElement("span");
    outgoing.className = `roll-outgoing ${directionClass}`;
    outgoing.setAttribute("aria-hidden", "true");
    outgoing.textContent = oldCh;

    const incoming = document.createElement("span");
    incoming.className = `roll-current ${directionClass}`;
    incoming.textContent = newCh;

    slot.append(outgoing, incoming);
    outgoing.addEventListener("animationend", () => outgoing.remove(), { once: true });
    incoming.addEventListener("animationend", () => {
      incoming.classList.remove("is-up", "is-down");
    }, { once: true });
  }
  el._rollingRendered = fullStr;
}

function animateRollingCounter(el, targetVal, { startFrom = null, suffix = "", durationMs = 520, maxSteps = 12 } = {}) {
  if (!el) return;
  const prefersReduced =
    typeof window.matchMedia === "function" &&
    window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  const target = Math.max(0, Math.round(Number(targetVal) || 0));
  if (el._rollTimer) {
    window.clearTimeout(el._rollTimer);
    el._rollTimer = null;
  }

  const current = startFrom !== null ? startFrom : (typeof el._rollingValue === "number" ? el._rollingValue : target);
  el._rollingValue = target;

  if (prefersReduced || current === target) {
    el.textContent = `${target}${suffix}`;
    el._rollingRendered = String(target);
    return;
  }

  const isUp = target >= current;
  const dirClass = isUp ? "is-up" : "is-down";
  const diff = Math.abs(target - current);
  const steps = Math.min(maxSteps, Math.max(2, diff));
  const baseStepMs = Math.max(24, Math.floor(durationMs / steps));
  let step = 0;

  if (startFrom !== null) {
    renderRollingDigits(el, String(current), dirClass, suffix);
  }

  const tick = () => {
    step += 1;
    const t = step / steps;
    const eased = 1 - Math.pow(1 - t, 3);
    const nextVal = step >= steps ? target : Math.round(current + (target - current) * eased);
    renderRollingDigits(el, String(nextVal), dirClass, suffix);
    if (step < steps) {
      const nextDelay = Math.round(baseStepMs * (0.65 + 0.7 * t));
      el._rollTimer = window.setTimeout(tick, nextDelay);
    } else {
      el._rollTimer = null;
    }
  };

  el._rollTimer = window.setTimeout(tick, 18);
}

function initScrollCountObservers() {
  const countEls = document.querySelectorAll("[data-count-target]");
  if (!countEls.length) return;

  const prefersReduced =
    typeof window.matchMedia === "function" &&
    window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  if (prefersReduced || typeof IntersectionObserver === "undefined") {
    countEls.forEach((el) => {
      const target = Number(el.getAttribute("data-count-target") || 0);
      const suffix = el.getAttribute("data-count-suffix") || "";
      el.textContent = `${target}${suffix}`;
      el._rollingValue = target;
    });
    return;
  }

  const observer = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (!entry.isIntersecting) return;
        const el = entry.target;
        const target = Number(el.getAttribute("data-count-target") || 0);
        const suffix = el.getAttribute("data-count-suffix") || "";
        animateRollingCounter(el, target, { startFrom: 0, suffix, durationMs: 580, maxSteps: 13 });
        observer.unobserve(el);
      });
    },
    { threshold: 0.2 }
  );

  countEls.forEach((el) => observer.observe(el));
}

function categoryLabel(cat) {
  switch (cat) {
    case "productivity": return "Productivity";
    case "creator": return "Creator";
    case "business": return "Business";
    case "studio": return "Studio";
    default: return "AI Tool";
  }
}

let toolCardObserver = null;

function attachToolCardTilt(card) {
  const maxTilt = 7.5;
  card.addEventListener("pointermove", (e) => {
    if (e.pointerType === "touch") return;
    const rect = card.getBoundingClientRect();
    if (!rect.width || !rect.height) return;
    const relX = (e.clientX - rect.left) / rect.width;
    const relY = (e.clientY - rect.top) / rect.height;
    const nx = Math.max(-1, Math.min(1, relX * 2 - 1));
    const ny = Math.max(-1, Math.min(1, relY * 2 - 1));
    card.style.setProperty("--tilt-x", `${(-ny * maxTilt).toFixed(2)}deg`);
    card.style.setProperty("--tilt-y", `${(nx * maxTilt).toFixed(2)}deg`);
    card.style.setProperty("--glow-x", `${(relX * 100).toFixed(1)}%`);
    card.style.setProperty("--glow-y", `${(relY * 100).toFixed(1)}%`);
    card.classList.add("is-tilting");
  });

  card.addEventListener("pointerleave", () => {
    card.classList.remove("is-tilting");
    card.style.setProperty("--tilt-x", "0deg");
    card.style.setProperty("--tilt-y", "0deg");
  });
}

function renderTools() {
  if (!toolsGrid) return;
  if (toolCardObserver) {
    toolCardObserver.disconnect();
    toolCardObserver = null;
  }

  const query = (toolSearchInput ? toolSearchInput.value : "").trim().toLowerCase();
  const filtered = TOOLS_CATALOG.filter((tool) => {
    const matchesCat = activeCategory === "all" || tool.category === activeCategory;
    const matchesQuery =
      !query ||
      tool.name.toLowerCase().includes(query) ||
      tool.desc.toLowerCase().includes(query) ||
      tool.category.includes(query);
    return matchesCat && matchesQuery;
  });

  toolsGrid.replaceChildren();

  if (toolCountNum) {
    animateRollingCounter(toolCountNum, filtered.length, { durationMs: 420, maxSteps: 10 });
  } else if (toolCountPill) {
    toolCountPill.textContent = `Showing ${filtered.length} of ${TOOLS_CATALOG.length} tools`;
  }

  if (filtered.length === 0) {
    const empty = document.createElement("p");
    empty.className = "muted";
    empty.textContent = "No matching AI tools found. Try a different keyword or category.";
    toolsGrid.appendChild(empty);
    return;
  }

  const prefersReduced =
    typeof window.matchMedia === "function" &&
    window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  if (!prefersReduced && typeof IntersectionObserver !== "undefined") {
    toolCardObserver = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add("is-visible");
            toolCardObserver.unobserve(entry.target);
          }
        });
      },
      { rootMargin: "0px 0px -24px 0px", threshold: 0.05 }
    );
  }

  const frag = document.createDocumentFragment();
  filtered.forEach((tool, idx) => {
    const card = document.createElement("article");
    card.className = "tool-card";
    const staggerMs = (idx % 8) * 35;
    card.style.setProperty("--enter-delay", `${staggerMs}ms`);

    const meta = document.createElement("div");
    meta.className = "tool-meta";

    const catBadge = document.createElement("span");
    catBadge.className = "cat-badge";
    catBadge.textContent = categoryLabel(tool.category);

    const costBadge = document.createElement("span");
    costBadge.className = "cost-badge";
    costBadge.textContent = `${tool.cost} Cr`;

    meta.append(catBadge, costBadge);

    const title = document.createElement("h3");
    title.textContent = tool.name;

    const desc = document.createElement("p");
    desc.textContent = tool.desc;

    card.append(meta, title, desc);
    if (!prefersReduced) {
      attachToolCardTilt(card);
    }
    if (toolCardObserver) {
      toolCardObserver.observe(card);
    } else {
      card.classList.add("is-visible");
    }
    frag.appendChild(card);
  });

  toolsGrid.appendChild(frag);
}

document.querySelectorAll("#categoryFilters .chip").forEach((chip) => {
  chip.addEventListener("click", () => {
    activeCategory = chip.getAttribute("data-category") || "all";
    document.querySelectorAll("#categoryFilters .chip").forEach((c) => c.classList.remove("active"));
    chip.classList.add("active");
    renderTools();
  });
});

if (toolSearchInput) {
  toolSearchInput.addEventListener("input", renderTools);
}
initScrollCountObservers();
renderTools();

// ---------------------------------------------------------------------------
// 4. Interactive Plans Renderer (Monthly / Yearly)
// ---------------------------------------------------------------------------
const plansGrid = document.getElementById("plansGrid");
const billingMonthlyBtn = document.getElementById("billingMonthlyBtn");
const billingYearlyBtn = document.getElementById("billingYearlyBtn");
let billingCycle = "monthly";

function renderPlans() {
  if (!plansGrid) return;
  plansGrid.replaceChildren();
  const frag = document.createDocumentFragment();

  PLANS.forEach((plan) => {
    const card = document.createElement("article");
    card.className = `plan-card${plan.featured ? " featured" : ""}`;

    const title = document.createElement("h3");
    title.style.margin = "0";
    title.textContent = plan.name;

    const price = document.createElement("div");
    price.className = "plan-price";
    const amount = billingCycle === "yearly" ? plan.yearly : plan.monthly;
    const suffix = plan.suffix || (billingCycle === "yearly" ? "/year" : "/month");
    price.textContent = `₹${amount.toLocaleString("en-IN")} `;
    const suffixEl = document.createElement("small");
    suffixEl.textContent = suffix;
    price.appendChild(suffixEl);

    const credits = document.createElement("strong");
    credits.style.fontSize = "0.86rem";
    credits.textContent = plan.credits;

    const list = document.createElement("ul");
    list.className = "plan-list";
    plan.perks.forEach((perk) => {
      const li = document.createElement("li");
      li.textContent = `• ${perk}`;
      list.appendChild(li);
    });

    card.append(title, price, credits, list);
    frag.appendChild(card);
  });

  plansGrid.appendChild(frag);
}

if (billingMonthlyBtn && billingYearlyBtn) {
  billingMonthlyBtn.addEventListener("click", () => {
    billingCycle = "monthly";
    billingMonthlyBtn.classList.add("active");
    billingYearlyBtn.classList.remove("active");
    renderPlans();
  });
  billingYearlyBtn.addEventListener("click", () => {
    billingCycle = "yearly";
    billingYearlyBtn.classList.add("active");
    billingMonthlyBtn.classList.remove("active");
    renderPlans();
  });
}
renderPlans();

// ---------------------------------------------------------------------------
// 5. Interactive Student Zone Pomodoro Timer
// ---------------------------------------------------------------------------
const timerDisplay = document.getElementById("timerDisplay");
const timerStatus = document.getElementById("timerStatus");
const timerStartBtn = document.getElementById("timerStartBtn");
const timerResetBtn = document.getElementById("timerResetBtn");

let presetMinutes = 25;
let remainingSeconds = presetMinutes * 60;
let timerInterval = null;

function renderTimer() {
  if (!timerDisplay) return;
  const mins = Math.floor(remainingSeconds / 60);
  const secs = remainingSeconds % 60;
  timerDisplay.textContent = `${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
}

function stopTimer() {
  if (timerInterval !== null) {
    clearInterval(timerInterval);
    timerInterval = null;
  }
  if (timerStartBtn) timerStartBtn.textContent = "Start Focus";
}

document.querySelectorAll(".preset-row .chip").forEach((btn) => {
  btn.addEventListener("click", () => {
    stopTimer();
    presetMinutes = Number(btn.getAttribute("data-minutes") || "25");
    remainingSeconds = presetMinutes * 60;
    document.querySelectorAll(".preset-row .chip").forEach((c) => c.classList.remove("active"));
    btn.classList.add("active");
    renderTimer();
    if (timerStatus) timerStatus.textContent = `Preset set to ${presetMinutes} minutes.`;
  });
});

if (timerStartBtn) {
  timerStartBtn.addEventListener("click", () => {
    if (timerInterval !== null) {
      stopTimer();
      if (timerStatus) timerStatus.textContent = "Timer paused.";
      return;
    }
    timerStartBtn.textContent = "Pause";
    if (timerStatus) timerStatus.textContent = "Focus session in progress...";
    timerInterval = setInterval(() => {
      if (remainingSeconds > 0) {
        remainingSeconds -= 1;
        renderTimer();
      } else {
        stopTimer();
        if (timerStatus) timerStatus.textContent = "Session complete! Take a short break.";
      }
    }, 1000);
  });
}

if (timerResetBtn) {
  timerResetBtn.addEventListener("click", () => {
    stopTimer();
    remainingSeconds = presetMinutes * 60;
    renderTimer();
    if (timerStatus) timerStatus.textContent = "Timer reset and ready.";
  });
}

// ---------------------------------------------------------------------------
// 6. Privacy & Terms / Account Deletion Modal
// ---------------------------------------------------------------------------
const policyModal = document.getElementById("policyModal");
const policyModalTitle = document.getElementById("policyModalTitle");
const policyModalBody = document.getElementById("policyModalBody");

function openPolicyModal(title, paragraphs) {
  if (!policyModal || !policyModalTitle || !policyModalBody) return;
  policyModalTitle.textContent = title;
  policyModalBody.replaceChildren();
  paragraphs.forEach((text) => {
    const p = document.createElement("p");
    p.style.margin = "0";
    p.textContent = text;
    policyModalBody.appendChild(p);
  });
  policyModal.hidden = false;
}

function closePolicyModal() {
  if (policyModal) policyModal.hidden = true;
}

const openPrivacyBtn = document.getElementById("openPrivacyBtn");
const openTermsBtn = document.getElementById("openTermsBtn");
const closeModalBtn = document.getElementById("closeModalBtn");
const modalDoneBtn = document.getElementById("modalDoneBtn");

if (openPrivacyBtn) {
  openPrivacyBtn.addEventListener("click", () => {
    openPolicyModal("AEROVANT AI Tools — Privacy & Data Policy", [
      "AEROVANT AI Tools (by AAHAD 07) collects only the account information required for Firebase Authentication (Google Sign-In or Email Sign-In), registration approval status, credits ledger, and user-created workspace history.",
      "Every new registration starts in PENDING APPROVAL status until verified by an authorized administrator. Unapproved users cannot access AI execution endpoints, credits, or subscriptions.",
      "Media selection on Android uses the zero-permission Android Photo Picker. Sensitive API keys are never embedded in public client code.",
    ]);
  });
}

if (openTermsBtn) {
  openTermsBtn.addEventListener("click", () => {
    openPolicyModal("Terms of Use & Account Deletion", [
      "Paid plans, themes, and app icons activate strictly after backend payment verification. The ₹9 One-Day Pass is non-recurring and expires automatically 24 hours after activation.",
      "You can request permanent account deletion directly inside the AEROVANT Android app from Profile → Account Management or directly from the Account Under Review screen while pending approval.",
      "Personal profile records and saved creations are deleted upon request, while statutory payment/invoice records are retained anonymized only where required by applicable law.",
    ]);
  });
}

if (closeModalBtn) closeModalBtn.addEventListener("click", closePolicyModal);
if (modalDoneBtn) modalDoneBtn.addEventListener("click", closePolicyModal);
if (policyModal) {
  policyModal.addEventListener("click", (event) => {
    if (event.target === policyModal) closePolicyModal();
  });
}

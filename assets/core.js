/* =========================================================
   Ritual — shared store, dates, stats, chrome, settings
   Classic script: exposes window.Ritual
   ========================================================= */

(() => {
  'use strict';

  const STORE = 'ritual.v2';
  const LEGACY = 'ritual.v1';

  const DAY_NAME = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
  const DAY_SHORT = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
  const DAY_LETTER = ['S', 'M', 'T', 'W', 'T', 'F', 'S'];
  const MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];
  const MONTH_SHORT = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
  const DOW_ORDER = [1, 2, 3, 4, 5, 6, 0];

  const SECTIONS = [
    { id: 'morning', label: 'Morning' },
    { id: 'afternoon', label: 'Afternoon' },
    { id: 'evening', label: 'Evening' },
    { id: 'anytime', label: 'Anytime' }
  ];

  const MOODS = [
    { id: 'clear', label: 'Clear' },
    { id: 'steady', label: 'Steady' },
    { id: 'scattered', label: 'Scattered' },
    { id: 'tired', label: 'Tired' }
  ];

  const DEMO_META = {
    'Morning pages': { description: 'Three pages before the noise.', section: 'morning' },
    'Twenty minutes of movement': { description: 'Walk, stretch, lift. Just move.', section: 'morning' },
    'Read ten pages': { description: 'Paper, not pixels.', section: 'afternoon' },
    'No screens before nine': { description: 'The phone sleeps before I do.', section: 'evening' },
    'An evening walk': { description: 'One loop around the block.', section: 'evening' }
  };

  const DEMO_NOTES = {
    'Morning pages': [-1, 'Filled three pages without stopping.'],
    'An evening walk': [-2, 'Cold air. A clear head.'],
    'Read ten pages': [-4, 'A chapter at the kitchen table.']
  };

  /* ---------------- Dates ---------------- */

  const pad = n => String(n).padStart(2, '0');

  function isoOf(date) {
    return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate());
  }

  function todayISO() {
    return isoOf(new Date());
  }

  function dateFromIso(iso) {
    if (typeof iso !== 'string') return null;
    const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(iso);
    if (!m) return null;
    const d = new Date(Number(m[1]), Number(m[2]) - 1, Number(m[3]));
    if (isNaN(d.getTime()) || isoOf(d) !== iso) return null;
    return d;
  }

  function isValidIso(value) {
    return !!dateFromIso(value);
  }

  function addDays(date, amount) {
    return new Date(date.getFullYear(), date.getMonth(), date.getDate() + amount);
  }

  function startOfWeek(date) {
    const d = new Date(date.getFullYear(), date.getMonth(), date.getDate());
    const diff = (d.getDay() + 6) % 7;
    return addDays(d, -diff);
  }

  function dayOfYear(date) {
    const start = new Date(date.getFullYear(), 0, 1);
    return Math.floor((date - start) / 86400000) + 1;
  }

  function fmtLong(iso) {
    const d = dateFromIso(iso);
    if (!d) return '—';
    return DAY_NAME[d.getDay()] + ', ' + d.getDate() + ' ' + MONTHS[d.getMonth()] + ' ' + d.getFullYear();
  }

  function fmtShort(iso) {
    const d = dateFromIso(iso);
    if (!d) return '—';
    return DAY_SHORT[d.getDay()] + ' ' + d.getDate() + ' ' + MONTH_SHORT[d.getMonth()];
  }

  function fmtMonthDay(iso) {
    const d = dateFromIso(iso);
    if (!d) return '—';
    return d.getDate() + ' ' + MONTH_SHORT[d.getMonth()];
  }

  function formatClock() {
    const d = new Date();
    return DAY_SHORT[d.getDay()].toUpperCase() + ' ' + d.getDate() + ' ' +
      MONTH_SHORT[d.getMonth()].toUpperCase() + ' · ' + pad(d.getHours()) + ':' + pad(d.getMinutes());
  }

  function heatLevel(pct) {
    if (pct == null) return 0;
    if (pct >= 100) return 4;
    if (pct >= 70) return 3;
    if (pct >= 40) return 2;
    if (pct > 0) return 1;
    return 0;
  }

  /* ---------------- Store ---------------- */

  function uid() {
    if (window.crypto && typeof crypto.randomUUID === 'function') return crypto.randomUUID();
    return 'h-' + Date.now().toString(36) + Math.random().toString(36).slice(2, 8);
  }

  function mulberry32(seed) {
    let a = seed;
    return function () {
      a |= 0;
      a = (a + 0x6D2B79F5) | 0;
      let t = Math.imul(a ^ (a >>> 15), 1 | a);
      t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
  }

  function demoNotesFor(name, todayText) {
    const spec = DEMO_NOTES[name];
    if (!spec) return {};
    const d = addDays(dateFromIso(todayText), spec[0]);
    const out = {};
    out[isoOf(d)] = spec[1];
    return out;
  }

  function seedJournal(todayText) {
    const base = dateFromIso(todayText);
    const journal = {};
    journal[isoOf(addDays(base, -1))] = { note: 'Slow start. The walk at dusk fixed the rest.', mood: 'steady' };
    journal[isoOf(addDays(base, -3))] = { note: 'A clean desk, a longer read, an early night.', mood: 'clear' };
    return journal;
  }

  function seedReviews(todayText) {
    const base = dateFromIso(todayText || todayISO());
    const lastWeek = isoOf(startOfWeek(addDays(base, -7)));
    const weekBefore = isoOf(startOfWeek(addDays(base, -14)));
    const reviews = {};
    reviews[lastWeek] = {
      rating: 3,
      wins: 'Mornings were calm, and the walks happened almost without deciding.',
      obstacle: 'Evenings slid late. The phone crept back after nine.',
      change: 'Leave the phone in the hallway at half past eight.'
    };
    reviews[weekBefore] = {
      rating: 2,
      wins: 'Three long walks and a finished chapter.',
      obstacle: 'Late nights made the next mornings foggy.',
      change: 'Lights out by eleven, even on Friday.'
    };
    return reviews;
  }

  function seedState() {
    const now = new Date();
    const today = isoOf(now);
    const made = isoOf(addDays(now, -21));
    const specs = [
      { name: 'Morning pages', description: 'Three pages before the noise.', section: 'morning', rate: 0.9 },
      { name: 'Twenty minutes of movement', description: 'Walk, stretch, lift. Just move.', section: 'morning', rate: 0.8 },
      { name: 'Read ten pages', description: 'Paper, not pixels.', section: 'afternoon', rate: 0.62 },
      { name: 'No screens before nine', description: 'The phone sleeps before I do.', section: 'evening', rate: 0.52 },
      { name: 'An evening walk', description: 'One loop around the block.', section: 'evening', rate: 0.82 }
    ];

    const habits = specs.map((spec, index) => {
      const rng = mulberry32(1337 + index * 97);
      const log = {};
      for (let offset = -21; offset <= 0; offset++) {
        const key = isoOf(addDays(now, offset));
        let done = rng() < spec.rate;
        if (offset === 0 && index < 2) done = true;
        if (offset === 0 && index >= 2) done = false;
        if (done) log[key] = true;
      }
      return {
        id: uid(),
        name: spec.name,
        description: spec.description,
        section: spec.section,
        days: [0, 1, 2, 3, 4, 5, 6],
        createdAt: made,
        archived: false,
        archivedAt: null,
        log,
        notes: demoNotesFor(spec.name, today)
      };
    });

    return {
      version: 2,
      habits,
      journal: seedJournal(today),
      reviews: seedReviews(today),
      intention: 'Move slowly. Finish one thing.',
      savedAt: Date.now()
    };
  }

  function normalizeLog(raw) {
    const out = {};
    if (!raw || typeof raw !== 'object') return out;
    Object.keys(raw).forEach(key => {
      if (raw[key] && isValidIso(key)) out[key] = true;
    });
    return out;
  }

  function normalizeNotes(raw) {
    const out = {};
    if (!raw || typeof raw !== 'object') return out;
    Object.keys(raw).forEach(key => {
      if (isValidIso(key) && typeof raw[key] === 'string' && raw[key].trim()) {
        out[key] = raw[key].trim().slice(0, 800);
      }
    });
    return out;
  }

  function normalizeDays(raw) {
    if (!Array.isArray(raw)) return [0, 1, 2, 3, 4, 5, 6];
    const days = [];
    raw.forEach(value => {
      const n = Number(value);
      if (Number.isInteger(n) && n >= 0 && n <= 6 && days.indexOf(n) === -1) days.push(n);
    });
    if (!days.length) return [0, 1, 2, 3, 4, 5, 6];
    return DOW_ORDER.filter(day => days.indexOf(day) !== -1);
  }

  function normalizeHabit(raw, index, fromLegacy) {
    const h = raw && typeof raw === 'object' ? raw : {};
    const name = typeof h.name === 'string' && h.name.trim() ? h.name.trim().slice(0, 80) : 'Untitled ritual';
    const meta = fromLegacy ? DEMO_META[name] : null;
    const section = SECTIONS.some(s => s.id === h.section) ? h.section : (meta ? meta.section : 'anytime');
    const description = typeof h.description === 'string'
      ? h.description.trim().slice(0, 160)
      : (meta ? meta.description : '');
    const createdAt = isValidIso(h.createdAt) ? h.createdAt : todayISO();
    const archived = !!h.archived;
    const archivedAt = isValidIso(h.archivedAt) ? h.archivedAt : (archived ? todayISO() : null);
    return {
      id: typeof h.id === 'string' && h.id ? h.id : uid(),
      name,
      description,
      section,
      days: normalizeDays(h.days),
      createdAt,
      archived,
      archivedAt,
      log: normalizeLog(h.log),
      notes: normalizeNotes(h.notes)
    };
  }

  function normalizeJournal(raw) {
    const out = {};
    if (!raw || typeof raw !== 'object') return out;
    Object.keys(raw).forEach(key => {
      if (!isValidIso(key)) return;
      const entry = raw[key];
      let note = '';
      let mood = '';
      if (typeof entry === 'string') {
        note = entry.trim();
      } else if (entry && typeof entry === 'object') {
        note = typeof entry.note === 'string' ? entry.note.trim() : '';
        mood = typeof entry.mood === 'string' ? entry.mood : '';
      }
      if (!MOODS.some(m => m.id === mood)) mood = '';
      note = note.slice(0, 4000);
      if (note || mood) out[key] = { note, mood };
    });
    return out;
  }

  function normalizeReviews(raw) {
    const out = {};
    if (!raw || typeof raw !== 'object') return out;
    Object.keys(raw).forEach(key => {
      const date = dateFromIso(key);
      const entry = raw[key];
      if (!date || !entry || typeof entry !== 'object') return;
      const week = isoOf(startOfWeek(date));
      const rating = Math.round(Number(entry.rating));
      const wins = typeof entry.wins === 'string' ? entry.wins.trim().slice(0, 1200) : '';
      const obstacle = typeof entry.obstacle === 'string' ? entry.obstacle.trim().slice(0, 1200) : '';
      const change = typeof entry.change === 'string' ? entry.change.trim().slice(0, 240) : '';
      if (!rating && !wins && !obstacle && !change) return;
      out[week] = {
        rating: rating >= 1 && rating <= 5 ? rating : 0,
        wins,
        obstacle,
        change
      };
    });
    return out;
  }

  function normalizeState(raw, fromLegacy) {
    const base = raw && typeof raw === 'object' ? raw : {};
    const habits = Array.isArray(base.habits)
      ? base.habits.map((h, i) => normalizeHabit(h, i, fromLegacy))
      : [];
    let journal = normalizeJournal(base.journal);
    let reviews = normalizeReviews(base.reviews);
    const today = todayISO();
    const likelyDemo = fromLegacy && habits.filter(h => DEMO_META[h.name]).length >= 3;

    if (likelyDemo) {
      habits.forEach(h => {
        if (DEMO_META[h.name] && Object.keys(h.notes).length === 0) {
          h.notes = demoNotesFor(h.name, today);
        }
      });
      if (Object.keys(journal).length === 0) journal = seedJournal(today);
      if (Object.keys(reviews).length === 0) reviews = seedReviews(today);
    }

    return {
      version: 2,
      habits,
      journal,
      reviews,
      intention: typeof base.intention === 'string' ? base.intention.slice(0, 160) : '',
      savedAt: typeof base.savedAt === 'number' ? base.savedAt : Date.now()
    };
  }

  function loadState() {
    let saved = null;
    let legacy = false;
    try {
      saved = localStorage.getItem(STORE);
      if (!saved) {
        saved = localStorage.getItem(LEGACY);
        legacy = !!saved;
      }
    } catch (err) {
      saved = null;
    }
    if (!saved) return seedState();
    try {
      const parsed = JSON.parse(saved);
      const next = normalizeState(parsed, legacy);
      if (legacy) {
        try { localStorage.setItem(STORE, JSON.stringify(next)); } catch (err) { /* ignore */ }
      }
      return next;
    } catch (err) {
      return seedState();
    }
  }

  const state = loadState();

  function save() {
    state.savedAt = Date.now();
    try {
      localStorage.setItem(STORE, JSON.stringify(state));
    } catch (err) {
      /* Private mode or a full quota — the session still works. */
    }
  }

  function writeStore(next) {
    try {
      localStorage.setItem(STORE, JSON.stringify(next));
      return true;
    } catch (err) {
      return false;
    }
  }

  /* ---------------- Habits & stats ---------------- */

  const activeHabits = () => state.habits.filter(h => !h.archived);

  function habitById(id) {
    return state.habits.find(h => h.id === id) || null;
  }

  function scheduledOn(habit, date) {
    return habit.days.indexOf(date.getDay()) !== -1;
  }

  function isDone(habit, iso) {
    return !!habit.log[iso];
  }

  function wasScheduled(habit, date) {
    const key = isoOf(date);
    if (key < habit.createdAt) return false;
    if (habit.archivedAt && key > habit.archivedAt) return false;
    return scheduledOn(habit, date);
  }

  function effectiveEnd(habit) {
    const today = todayISO();
    return habit.archivedAt && habit.archivedAt < today ? habit.archivedAt : today;
  }

  function currentStreak(habit) {
    let d = dateFromIso(effectiveEnd(habit));
    if (!d) return 0;
    if (wasScheduled(habit, d) && !isDone(habit, isoOf(d))) d = addDays(d, -1);
    let streak = 0;
    let guard = 0;
    while (guard++ < 4000) {
      const key = isoOf(d);
      if (key < habit.createdAt) break;
      if (wasScheduled(habit, d)) {
        if (isDone(habit, key)) streak++;
        else break;
      }
      d = addDays(d, -1);
    }
    return streak;
  }

  function bestStreak(habit) {
    const start = dateFromIso(habit.createdAt);
    const end = dateFromIso(effectiveEnd(habit));
    if (!start || !end) return 0;
    let d = start;
    let run = 0;
    let best = 0;
    let guard = 0;
    while (d <= end && guard++ < 8000) {
      if (wasScheduled(habit, d)) {
        if (isDone(habit, isoOf(d))) {
          run++;
          if (run > best) best = run;
        } else {
          run = 0;
        }
      }
      d = addDays(d, 1);
    }
    return best;
  }

  function rateFor(habit, days, endIso) {
    const end = dateFromIso(endIso || effectiveEnd(habit));
    if (!end) return { done: 0, possible: 0, pct: null };
    let start = addDays(end, -(Math.max(1, days) - 1));
    const created = dateFromIso(habit.createdAt);
    if (created && start < created) start = created;
    let d = start;
    let possible = 0;
    let done = 0;
    let guard = 0;
    while (d <= end && guard++ < 8000) {
      if (wasScheduled(habit, d)) {
        possible++;
        if (isDone(habit, isoOf(d))) done++;
      }
      d = addDays(d, 1);
    }
    return {
      done,
      possible,
      pct: possible ? Math.round(done / possible * 100) : null
    };
  }

  function overallForDate(dateOrIso) {
    const date = typeof dateOrIso === 'string' ? dateFromIso(dateOrIso) : dateOrIso;
    if (!date) return { done: 0, possible: 0, pct: null };
    const key = isoOf(date);
    if (key > todayISO()) return { done: 0, possible: 0, pct: null };
    let possible = 0;
    let done = 0;
    activeHabits().forEach(h => {
      if (wasScheduled(h, date)) {
        possible++;
        if (isDone(h, key)) done++;
      }
    });
    return {
      done,
      possible,
      pct: possible ? Math.round(done / possible * 100) : null
    };
  }

  function overallRateForDays(days) {
    let possible = 0;
    let done = 0;
    activeHabits().forEach(h => {
      const r = rateFor(h, days);
      possible += r.possible;
      done += r.done;
    });
    return {
      done,
      possible,
      pct: possible ? Math.round(done / possible * 100) : null
    };
  }

  function totalCheckIns(habits) {
    const list = habits || state.habits;
    let total = 0;
    list.forEach(h => {
      Object.keys(h.log).forEach(key => { if (h.log[key]) total++; });
    });
    return total;
  }

  function currentBest() {
    let best = 0;
    activeHabits().forEach(h => {
      const streak = currentStreak(h);
      if (streak > best) best = streak;
    });
    return best;
  }

  function perfectDays(days) {
    const end = dateFromIso(todayISO());
    let count = 0;
    for (let i = 0; i < days; i++) {
      const date = addDays(end, -i);
      const o = overallForDate(date);
      if (o.possible && o.done === o.possible) count++;
    }
    return count;
  }

  function weekdayPattern(habit, weeks) {
    const span = (weeks || 12) * 7;
    const end = dateFromIso(effectiveEnd(habit));
    if (!end) return DOW_ORDER.map(day => ({ day, done: 0, possible: 0, pct: null }));
    let start = addDays(end, -(span - 1));
    const created = dateFromIso(habit.createdAt);
    if (created && start < created) start = created;
    const buckets = {};
    DOW_ORDER.forEach(day => { buckets[day] = { done: 0, possible: 0 }; });
    let d = start;
    let guard = 0;
    while (d <= end && guard++ < 8000) {
      if (wasScheduled(habit, d)) {
        const bucket = buckets[d.getDay()];
        bucket.possible++;
        if (isDone(habit, isoOf(d))) bucket.done++;
      }
      d = addDays(d, 1);
    }
    return DOW_ORDER.map(day => ({
      day,
      done: buckets[day].done,
      possible: buckets[day].possible,
      pct: buckets[day].possible ? Math.round(buckets[day].done / buckets[day].possible * 100) : null
    }));
  }

  function buildOverallHeatmap(weeks) {
    const spanWeeks = weeks || 12;
    const today = todayISO();
    const endDate = dateFromIso(today);
    const monday = startOfWeek(endDate);
    const start = addDays(monday, -(spanWeeks - 1) * 7);
    const cells = [];
    for (let i = 0; i < spanWeeks * 7; i++) {
      const date = addDays(start, i);
      const key = isoOf(date);
      const future = key > today;
      const cell = { iso: key, future, isToday: key === today, state: 'off', level: 0 };
      if (future) {
        cell.state = 'future';
      } else {
        const o = overallForDate(key);
        cell.done = o.done;
        cell.possible = o.possible;
        cell.pct = o.pct;
        if (!o.possible) cell.state = 'off';
        else {
          cell.state = 'level';
          cell.level = heatLevel(o.pct);
        }
      }
      cells.push(cell);
    }
    return { cells, start: isoOf(start), end: today };
  }

  function buildHabitHeatmap(habit, weeks) {
    const spanWeeks = weeks || 12;
    const today = todayISO();
    const endDate = dateFromIso(today);
    const monday = startOfWeek(endDate);
    const start = addDays(monday, -(spanWeeks - 1) * 7);
    const cells = [];
    for (let i = 0; i < spanWeeks * 7; i++) {
      const date = addDays(start, i);
      const key = isoOf(date);
      const future = key > today;
      const cell = { iso: key, future, isToday: key === today, state: 'off' };
      if (future) {
        cell.state = 'future';
      } else if (!wasScheduled(habit, date)) {
        cell.state = 'off';
      } else if (isDone(habit, key)) {
        cell.state = 'done';
      } else {
        cell.state = 'missed';
      }
      cells.push(cell);
    }
    return { cells, start: isoOf(start), end: today };
  }

  function weekChart() {
    const today = todayISO();
    const start = startOfWeek(dateFromIso(today));
    return DOW_ORDER.map((day, index) => {
      const date = addDays(start, index);
      const key = isoOf(date);
      const future = key > today;
      const o = future ? { done: 0, possible: 0, pct: null } : overallForDate(key);
      return {
        iso: key,
        day,
        letter: DAY_LETTER[day],
        future,
        isToday: key === today,
        done: o.done,
        possible: o.possible,
        pct: o.pct
      };
    });
  }

  function weekStrip(habit, endIso) {
    const end = dateFromIso(endIso || todayISO());
    const out = [];
    for (let i = 6; i >= 0; i--) {
      const date = addDays(end, -i);
      const key = isoOf(date);
      out.push({
        iso: key,
        date,
        scheduled: wasScheduled(habit, date),
        done: isDone(habit, key),
        isToday: key === todayISO()
      });
    }
    return out;
  }

  function daysLabel(habit) {
    const set = habit.days.slice().sort((a, b) => DOW_ORDER.indexOf(a) - DOW_ORDER.indexOf(b));
    if (set.length === 7) return 'Every day';
    if (set.length === 5 && set.every(d => d >= 1 && d <= 5)) return 'Weekdays';
    if (set.length === 2 && set.indexOf(0) !== -1 && set.indexOf(6) !== -1) return 'Weekends';
    return set.map(d => DAY_SHORT[d]).join(' · ');
  }

  function daysAria(habit) {
    if (habit.days.length === 7) return 'Every day';
    return habit.days
      .slice()
      .sort((a, b) => DOW_ORDER.indexOf(a) - DOW_ORDER.indexOf(b))
      .map(d => DAY_NAME[d])
      .join(', ');
  }

  function moodLabel(id) {
    const mood = MOODS.find(m => m.id === id);
    return mood ? mood.label : '';
  }

  function getJournal(iso) {
    const entry = state.journal[iso];
    return entry && typeof entry === 'object'
      ? { note: entry.note || '', mood: entry.mood || '' }
      : { note: '', mood: '' };
  }

  function habitNote(habit, iso) {
    return habit.notes[iso] || '';
  }

  /* ---------------- DOM helpers ---------------- */

  function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text != null) node.textContent = text;
    return node;
  }

  function clear(node) {
    while (node.firstChild) node.removeChild(node.firstChild);
  }

  /* ---------------- Toast & live region ---------------- */

  let toastEl = null;
  let toastMsg = null;
  let toastAction = null;
  let toastTimer = 0;
  let liveEl = null;

  function ensureToast() {
    if (toastEl) return;
    toastEl = el('div', 'toast');
    toastEl.setAttribute('role', 'status');
    toastEl.setAttribute('aria-live', 'polite');
    toastMsg = el('span', 'toast__msg');
    toastAction = el('button', 'toast__action');
    toastAction.type = 'button';
    toastAction.hidden = true;
    toastEl.append(toastMsg, toastAction);
    document.body.appendChild(toastEl);
  }

  function hideToast() {
    if (!toastEl) return;
    toastEl.classList.remove('is-visible');
    window.clearTimeout(toastTimer);
  }

  function toast(message, actionLabel, onAction) {
    ensureToast();
    toastMsg.textContent = message;
    toastAction.hidden = !actionLabel;
    toastAction.onclick = null;
    if (actionLabel) {
      toastAction.textContent = actionLabel;
      toastAction.onclick = () => {
        hideToast();
        if (typeof onAction === 'function') onAction();
      };
    }
    toastEl.classList.add('is-visible');
    window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(hideToast, 5500);
  }

  function announce(message) {
    if (!liveEl) {
      liveEl = el('p', 'sr-only');
      liveEl.setAttribute('aria-live', 'polite');
      document.body.appendChild(liveEl);
    }
    liveEl.textContent = '';
    window.setTimeout(() => { liveEl.textContent = message; }, 40);
  }

  /* ---------------- Dialogs ---------------- */

  let confirmEl = null;
  let confirmTitle = null;
  let confirmIntro = null;
  let confirmOk = null;
  let confirmCancel = null;
  let confirmResolve = null;
  let confirmSettled = false;

  function ensureConfirm() {
    if (confirmEl) return;
    confirmEl = el('dialog', 'dialog dialog--confirm');
    confirmEl.id = 'confirmDialog';
    const inner = el('div', 'dialog__inner');
    const head = el('div', 'dialog__head');
    head.appendChild(el('p', 'label', 'Please confirm'));
    const close = el('button', 'dialog__close', '×');
    close.type = 'button';
    close.setAttribute('aria-label', 'Close confirmation');
    close.addEventListener('click', () => settleConfirm(false));
    head.appendChild(close);
    confirmTitle = el('h2', 'dialog__title');
    confirmTitle.id = 'confirmTitle';
    confirmIntro = el('p', 'dialog__intro');
    confirmIntro.id = 'confirmIntro';
    confirmEl.setAttribute('aria-labelledby', 'confirmTitle');
    confirmEl.setAttribute('aria-describedby', 'confirmIntro');
    const foot = el('div', 'dialog__foot');
    confirmCancel = el('button', 'btn btn--ghost', 'Cancel');
    confirmCancel.type = 'button';
    confirmCancel.addEventListener('click', () => settleConfirm(false));
    confirmOk = el('button', 'btn btn--danger', 'Confirm');
    confirmOk.type = 'button';
    confirmOk.addEventListener('click', () => settleConfirm(true));
    foot.append(confirmCancel, confirmOk);
    inner.append(head, confirmTitle, confirmIntro, foot);
    confirmEl.appendChild(inner);
    document.body.appendChild(confirmEl);
    confirmEl.addEventListener('close', () => settleConfirm(false));
    confirmEl.addEventListener('click', event => {
      if (event.target === confirmEl) settleConfirm(false);
    });
  }

  function settleConfirm(value) {
    if (confirmSettled) return;
    confirmSettled = true;
    const resolve = confirmResolve;
    confirmResolve = null;
    if (confirmEl && confirmEl.open) confirmEl.close();
    if (resolve) resolve(value);
  }

  function confirmDialog(options) {
    ensureConfirm();
    const opts = options || {};
    return new Promise(resolve => {
      confirmResolve = resolve;
      confirmSettled = false;
      confirmTitle.textContent = opts.title || 'Are you sure?';
      confirmIntro.textContent = opts.message || '';
      confirmOk.textContent = opts.confirmLabel || 'Confirm';
      confirmOk.className = 'btn ' + (opts.danger === false ? 'btn--ink' : 'btn--danger');
      if (confirmEl.open) confirmEl.close();
      confirmEl.showModal();
      window.setTimeout(() => confirmCancel.focus(), 30);
    });
  }

  /* ---------------- Settings ---------------- */

  let settingsEl = null;
  let settingsMeta = null;
  let settingsError = null;
  let importFile = null;

  function savedLabel() {
    if (!state.savedAt) return 'not saved yet';
    const d = new Date(state.savedAt);
    return 'saved ' + pad(d.getHours()) + ':' + pad(d.getMinutes());
  }

  function ensureSettings() {
    if (settingsEl) return;
    settingsEl = el('dialog', 'dialog');
    settingsEl.id = 'settingsDialog';
    settingsEl.innerHTML =
      '<div class="dialog__inner">' +
        '<div class="dialog__head">' +
          '<p class="label">Ritual · settings</p>' +
          '<button class="dialog__close" type="button" data-close-settings aria-label="Close settings">×</button>' +
        '</div>' +
        '<h2 class="dialog__title" id="settingsTitle">Your data, quietly kept.</h2>' +
        '<p class="dialog__intro">Everything lives locally in this browser. No account, no cloud, no audience.</p>' +
        '<p class="settings-meta" id="settingsMeta">—</p>' +
        '<div class="settings-list">' +
          '<div class="data-action">' +
            '<div class="data-action__copy"><strong>Export a backup</strong><p>Download every ritual, check-in, journal entry, and weekly review as JSON.</p></div>' +
            '<div class="data-action__btns"><button class="btn btn--sm" type="button" id="exportData">Export JSON</button></div>' +
          '</div>' +
          '<div class="data-action">' +
            '<div class="data-action__copy"><strong>Import a backup</strong><p>Replace what is here with a previously exported file.</p></div>' +
            '<div class="data-action__btns"><button class="btn btn--sm" type="button" id="importData">Choose file</button><input type="file" id="importFile" accept="application/json,.json" hidden></div>' +
          '</div>' +
          '<div class="data-action">' +
            '<div class="data-action__copy"><strong>Restore the demo</strong><p>Return to the five sample rituals, their history, and two sample weekly reviews.</p></div>' +
            '<div class="data-action__btns"><button class="btn btn--sm" type="button" id="restoreDemo">Restore demo</button></div>' +
          '</div>' +
          '<div class="data-action">' +
            '<div class="data-action__copy"><strong>Erase everything</strong><p>Clear all rituals, check-ins, notes, reviews, and intentions from this browser.</p></div>' +
            '<div class="data-action__btns"><button class="btn btn--sm btn--danger" type="button" id="eraseData">Erase all</button></div>' +
          '</div>' +
        '</div>' +
        '<p class="settings-error" id="settingsError" role="alert" hidden></p>' +
        '<p class="settings-note">Stored under ritual.v2 in localStorage. Clearing browser data will remove it.</p>' +
        '<div class="dialog__foot"><button class="btn btn--ghost" type="button" data-close-settings>Close</button></div>' +
      '</div>';
    document.body.appendChild(settingsEl);
    settingsEl.setAttribute('aria-labelledby', 'settingsTitle');
    settingsMeta = settingsEl.querySelector('#settingsMeta');
    settingsError = settingsEl.querySelector('#settingsError');
    importFile = settingsEl.querySelector('#importFile');

    settingsEl.querySelectorAll('[data-close-settings]').forEach(btn => {
      btn.addEventListener('click', () => settingsEl.close());
    });
    settingsEl.addEventListener('click', event => {
      if (event.target === settingsEl) settingsEl.close();
    });

    settingsEl.querySelector('#exportData').addEventListener('click', exportData);
    settingsEl.querySelector('#importData').addEventListener('click', () => importFile.click());
    importFile.addEventListener('change', importData);
    settingsEl.querySelector('#restoreDemo').addEventListener('click', async () => {
      const ok = await confirmDialog({
        title: 'Return to the demo?',
        message: 'Your current rituals, history, and notes will be replaced by the sample set. Export a backup first if you want to keep them.',
        confirmLabel: 'Restore demo',
        danger: true
      });
      if (!ok) return;
      const demo = seedState();
      writeStore(demo);
      location.reload();
    });
    settingsEl.querySelector('#eraseData').addEventListener('click', async () => {
      const ok = await confirmDialog({
        title: 'Erase everything?',
        message: 'This removes all rituals, check-ins, journal notes, weekly reviews, and the intention from this browser. It cannot be undone without a backup.',
        confirmLabel: 'Erase all',
        danger: true
      });
      if (!ok) return;
      const empty = { version: 2, habits: [], journal: {}, reviews: {}, intention: '', savedAt: Date.now() };
      writeStore(empty);
      try { localStorage.removeItem(LEGACY); } catch (err) { /* ignore */ }
      location.reload();
    });
  }

  function openSettings() {
    ensureSettings();
    const journalCount = Object.keys(state.journal).length;
    const reviewCount = Object.keys(state.reviews || {}).length;
    settingsMeta.textContent =
      activeHabits().length + ' active · ' +
      totalCheckIns() + ' check-ins · ' +
      journalCount + ' journal ' + (journalCount === 1 ? 'entry' : 'entries') + ' · ' +
      (reviewCount ? reviewCount + ' ' + (reviewCount === 1 ? 'review' : 'reviews') + ' · ' : '') +
      savedLabel();
    settingsError.hidden = true;
    settingsError.textContent = '';
    if (!settingsEl.open) settingsEl.showModal();
  }

  function exportData() {
    const payload = JSON.stringify(state, null, 2);
    const blob = new Blob([payload], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'ritual-backup-' + todayISO() + '.json';
    document.body.appendChild(a);
    a.click();
    a.remove();
    window.setTimeout(() => URL.revokeObjectURL(url), 2000);
  }

  function importData() {
    const file = importFile.files && importFile.files[0];
    if (!file) return;
    if (file.size > 5000000) {
      settingsError.hidden = false;
      settingsError.textContent = 'That file is larger than 5 MB. Choose a Ritual export instead.';
      importFile.value = '';
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const parsed = JSON.parse(String(reader.result || ''));
        if (!parsed || typeof parsed !== 'object' || !Array.isArray(parsed.habits)) {
          throw new Error('Not a Ritual backup');
        }
        const next = normalizeState(parsed, !parsed.version);
        if (!writeStore(next)) throw new Error('Could not write to this browser');
        location.reload();
      } catch (err) {
        settingsError.hidden = false;
        settingsError.textContent = 'That file could not be read as a Ritual backup. Nothing was changed.';
        importFile.value = '';
      }
    };
    reader.onerror = () => {
      settingsError.hidden = false;
      settingsError.textContent = 'The file could not be opened. Nothing was changed.';
      importFile.value = '';
    };
    reader.readAsText(file);
  }

  /* ---------------- Chrome ---------------- */

  function updateClock() {
    const clock = document.getElementById('clock');
    if (clock) clock.textContent = formatClock();
  }

  function initChrome() {
    updateClock();
    document.documentElement.classList.add('is-booting');
    window.setTimeout(() => document.documentElement.classList.remove('is-booting'), 1800);

    document.addEventListener('click', event => {
      const opener = event.target.closest ? event.target.closest('[data-open-settings]') : null;
      if (!opener) return;
      event.preventDefault();
      openSettings();
    });

    let currentDay = todayISO();
    window.setInterval(() => {
      updateClock();
      const nextDay = todayISO();
      if (nextDay !== currentDay) {
        currentDay = nextDay;
        document.dispatchEvent(new CustomEvent('ritual:daychange', { detail: { today: nextDay } }));
      }
    }, 15000);
  }

  initChrome();

  /* ---------------- Public API ---------------- */

  window.Ritual = {
    STORE,
    state,
    save,
    uid,
    todayISO,
    isoOf,
    dateFromIso,
    addDays,
    startOfWeek,
    isValidIso,
    dayOfYear,
    fmtLong,
    fmtShort,
    fmtMonthDay,
    formatClock,
    SECTIONS,
    MOODS,
    DOW_ORDER,
    DAY_NAME,
    DAY_SHORT,
    DAY_LETTER,
    MONTHS,
    MONTH_SHORT,
    DEMO_META,
    activeHabits,
    habitById,
    scheduledOn,
    wasScheduled,
    effectiveEnd,
    isDone,
    currentStreak,
    bestStreak,
    rateFor,
    overallForDate,
    overallRateForDays,
    totalCheckIns,
    currentBest,
    perfectDays,
    weekdayPattern,
    buildOverallHeatmap,
    buildHabitHeatmap,
    weekChart,
    weekStrip,
    daysLabel,
    daysAria,
    moodLabel,
    getJournal,
    habitNote,
    el,
    clear,
    toast,
    announce,
    confirm: confirmDialog,
    openSettings
  };
})();

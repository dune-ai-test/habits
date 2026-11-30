/* =========================================================
   Ritual — weekly review
   ========================================================= */
(() => {
  'use strict';

  const R = window.Ritual;
  if (!R) return;

  const $ = id => document.getElementById(id);
  const weekNumLabel = $('reviewWeekNum');
  const weekRangeLabel = $('reviewWeekRange');
  const weekKind = $('reviewWeekKind');
  const prevWeek = $('prevWeek');
  const nextWeek = $('nextWeek');
  const currentWeekBtn = $('currentWeek');
  const summary = $('reviewSummary');
  const daysWrap = $('reviewDays');
  const rateLabel = $('reviewRate');
  const keptValue = $('reviewKept');
  const perfectValue = $('reviewPerfect');
  const checkinsValue = $('reviewCheckins');
  const deltaValue = $('reviewDelta');
  const ritualsWrap = $('reviewRituals');
  const historyWrap = $('reviewHistory');
  const historyCount = $('reviewCount');
  const ratingSet = $('ratingSet');
  const ratingNote = $('ratingNote');
  const winsInput = $('reviewWins');
  const obstacleInput = $('reviewObstacle');
  const changeInput = $('reviewChange');
  const savedNote = $('reviewSaved');
  const main = document.getElementById('main');

  const RATING_WORDS = ['Rough', 'Uneven', 'Steady', 'Good', 'Lit'];
  const RATING_NOTES = [
    'Rough. Be gentle with the next one.',
    'Uneven, but not empty.',
    'Steady. The middle is its own achievement.',
    'Good. Something was working.',
    'A week that hummed. Take note of why.'
  ];
  const EARLIEST = '1970-01-05';
  const reducedMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  let selectedWeek = resolveWeek();
  let saveTimer = 0;
  let savedTimer = 0;

  function thisWeek() {
    return R.isoOf(R.startOfWeek(R.dateFromIso(R.todayISO())));
  }

  function resolveWeek() {
    let value = '';
    try {
      value = new URLSearchParams(window.location.search).get('week') || '';
    } catch (err) {
      value = '';
    }
    const date = R.dateFromIso(value);
    if (date) {
      const monday = R.isoOf(R.startOfWeek(date));
      if (monday >= EARLIEST && monday <= thisWeek()) return monday;
    }
    return thisWeek();
  }

  /* ---------------- Week data ---------------- */

  function weekDates(startIso) {
    const start = R.dateFromIso(startIso);
    const out = [];
    for (let i = 0; i < 7; i++) {
      const date = R.addDays(start, i);
      out.push({ iso: R.isoOf(date), date });
    }
    return out;
  }

  function dayData(iso) {
    const date = R.dateFromIso(iso);
    const today = R.todayISO();
    const future = iso > today;
    let possible = 0;
    let done = 0;

    if (!future) {
      R.state.habits.forEach(habit => {
        if (!R.wasScheduled(habit, date)) return;
        possible++;
        if (habit.log && habit.log[iso]) done++;
      });
    }

    return {
      iso,
      date,
      future,
      isToday: iso === today,
      done,
      possible,
      pct: possible ? Math.round(done / possible * 100) : null
    };
  }

  function checkInsOn(iso) {
    let total = 0;
    R.state.habits.forEach(habit => {
      if (habit.log && habit.log[iso]) total++;
    });
    return total;
  }

  function totalsFor(days) {
    const totals = { done: 0, possible: 0, perfect: 0, checkins: 0, pct: null };
    days.forEach(day => {
      if (day.future) return;
      totals.done += day.done;
      totals.possible += day.possible;
      if (day.possible && day.done === day.possible) totals.perfect++;
      totals.checkins += checkInsOn(day.iso);
    });
    totals.pct = totals.possible ? Math.round(totals.done / totals.possible * 100) : null;
    return totals;
  }

  /* ---------------- Labels ---------------- */

  function rangeLabel(startIso) {
    const start = R.dateFromIso(startIso);
    const end = R.addDays(start, 6);
    if (start.getFullYear() !== end.getFullYear()) {
      return start.getDate() + ' ' + R.MONTH_SHORT[start.getMonth()] + ' ' + start.getFullYear() +
        ' – ' + end.getDate() + ' ' + R.MONTH_SHORT[end.getMonth()] + ' ' + end.getFullYear();
    }
    if (start.getMonth() !== end.getMonth()) {
      return start.getDate() + ' ' + R.MONTH_SHORT[start.getMonth()] +
        ' – ' + end.getDate() + ' ' + R.MONTH_SHORT[end.getMonth()] + ' ' + end.getFullYear();
    }
    return start.getDate() + ' – ' + end.getDate() + ' ' + R.MONTHS[end.getMonth()] + ' ' + end.getFullYear();
  }

  function shortRange(startIso) {
    const start = R.dateFromIso(startIso);
    const end = R.addDays(start, 6);
    if (start.getMonth() === end.getMonth()) {
      return start.getDate() + '–' + end.getDate() + ' ' + R.MONTH_SHORT[end.getMonth()];
    }
    return start.getDate() + ' ' + R.MONTH_SHORT[start.getMonth()] +
      '–' + end.getDate() + ' ' + R.MONTH_SHORT[end.getMonth()];
  }

  function isoWeekNumber(date) {
    const d = new Date(Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()));
    const day = d.getUTCDay() || 7;
    d.setUTCDate(d.getUTCDate() + 4 - day);
    const yearStart = new Date(Date.UTC(d.getUTCFullYear(), 0, 1));
    return Math.ceil((((d - yearStart) / 86400000) + 1) / 7);
  }

  function weekKindLabel() {
    const current = thisWeek();
    if (selectedWeek === current) return 'This week';
    if (selectedWeek === R.isoOf(R.addDays(R.dateFromIso(current), -7))) return 'Last week';
    return 'Week in review';
  }

  /* ---------------- Week strip ---------------- */

  function renderChrome() {
    const current = thisWeek();
    weekNumLabel.textContent = 'Week ' + isoWeekNumber(R.dateFromIso(selectedWeek));
    weekRangeLabel.textContent = rangeLabel(selectedWeek);
    weekKind.textContent = weekKindLabel();
    weekRangeLabel.title = R.fmtLong(selectedWeek) + ' – ' + R.fmtLong(R.isoOf(R.addDays(R.dateFromIso(selectedWeek), 6)));
    prevWeek.disabled = selectedWeek <= EARLIEST;
    nextWeek.disabled = selectedWeek >= current;
    currentWeekBtn.hidden = selectedWeek === current;
  }

  function renderDays(days, totals) {
    R.clear(daysWrap);
    const current = thisWeek();

    days.forEach(day => {
      const node = document.createElement(day.future ? 'span' : 'a');
      node.className = 'review-day';
      if (!day.future) {
        node.href = 'journal.html?date=' + encodeURIComponent(day.iso);
      }
      if (day.future) node.classList.add('is-future');
      if (day.isToday) {
        node.classList.add('is-today');
        node.setAttribute('aria-current', 'date');
      }
      if (!day.future && !day.possible) node.classList.add('is-off');

      const status = day.future
        ? 'upcoming'
        : day.possible
          ? day.done + ' of ' + day.possible + ' kept, ' + day.pct + ' percent'
          : 'nothing scheduled';
      node.setAttribute('aria-label', R.fmtLong(day.iso) + ', ' + status);
      node.title = R.fmtLong(day.iso) + ' · ' + status;

      const head = R.el('span', 'review-day__head');
      head.append(
        R.el('span', 'review-day__name', R.DAY_SHORT[day.date.getDay()]),
        R.el('span', 'review-day__date', String(day.date.getDate()))
      );

      const track = R.el('span', 'review-day__track');
      const fill = document.createElement('i');
      fill.style.width = (!day.future && day.pct != null ? day.pct : 0) + '%';
      track.appendChild(fill);
      track.setAttribute('aria-hidden', 'true');

      const meta = R.el('span', 'review-day__meta');
      const value = day.future ? '—' : day.pct != null ? day.pct + '%' : '—';
      const detail = day.future ? 'future' : day.possible ? day.done + '/' + day.possible : 'off';
      meta.append(R.el('b', null, value), R.el('span', null, detail));

      node.append(head, track, meta);
      daysWrap.appendChild(node);
    });

    const soFar = selectedWeek === current && totals.possible ? ' so far' : '';
    summary.textContent = totals.possible
      ? totals.done + ' / ' + totals.possible + ' kept' + soFar
      : 'No scheduled days';
  }

  /* ---------------- Numbers ---------------- */

  function renderNumbers(totals, previous) {
    rateLabel.textContent = totals.pct == null ? 'No data yet' : totals.pct + '% kept';
    keptValue.textContent = totals.possible ? totals.done + ' / ' + totals.possible : '—';
    perfectValue.textContent = totals.possible ? String(totals.perfect) : '—';
    checkinsValue.textContent = String(totals.checkins);

    if (totals.pct == null || previous.pct == null) {
      deltaValue.textContent = '—';
      deltaValue.title = 'There is no earlier week with scheduled days to compare.';
      return;
    }

    const delta = totals.pct - previous.pct;
    if (delta === 0) deltaValue.textContent = 'Flat';
    else deltaValue.textContent = (delta > 0 ? '+' : '−') + Math.abs(delta) + ' pts';
    deltaValue.title = 'Previous week: ' + previous.pct + '% kept';
  }

  /* ---------------- By ritual ---------------- */

  function renderRituals(days) {
    R.clear(ritualsWrap);

    const habits = R.state.habits.filter(habit =>
      days.some(day => R.wasScheduled(habit, day.date) || (habit.log && habit.log[day.iso]))
    );

    if (!habits.length) {
      ritualsWrap.appendChild(R.el('p', 'review-empty', 'No rituals were scheduled this week.'));
      return;
    }

    habits.forEach(habit => {
      let possible = 0;
      let done = 0;
      let extra = 0;
      const statusParts = [];

      const row = R.el('div', 'review-ritual');
      const top = R.el('div', 'review-ritual__top');
      const name = R.el('a', 'review-ritual__name', habit.name);
      name.href = 'habit.html?id=' + encodeURIComponent(habit.id);

      const mini = R.el('div', 'review-mini');

      days.forEach(day => {
        let cellClass = 'review-mini__cell';
        let status = 'not scheduled';

        if (day.future) {
          cellClass += ' is-future';
          status = 'upcoming';
        } else if (R.wasScheduled(habit, day.date)) {
          possible++;
          if (habit.log && habit.log[day.iso]) {
            done++;
            cellClass += ' is-done';
            status = 'kept';
          } else {
            cellClass += ' is-missed';
            status = 'missed';
          }
        } else if (habit.log && habit.log[day.iso]) {
          extra++;
          cellClass += ' is-done';
          status = 'kept outside the schedule';
        } else {
          cellClass += ' is-off';
        }

        statusParts.push(R.DAY_NAME[day.date.getDay()] + ' ' + status);
        const cell = R.el('span', cellClass);
        cell.title = R.fmtLong(day.iso) + ' · ' + status;
        cell.setAttribute('aria-hidden', 'true');
        mini.appendChild(cell);
      });

      let countText;
      if (possible) countText = done + ' / ' + possible;
      else if (extra) countText = extra + ' extra';
      else countText = '—';

      mini.setAttribute('role', 'img');
      mini.setAttribute('aria-label', habit.name + ': ' + statusParts.join(', ') +
        (possible ? '. ' + done + ' of ' + possible + ' scheduled days kept.' : '.'));

      top.append(name, R.el('span', 'review-ritual__count', countText));
      row.append(top, mini);
      ritualsWrap.appendChild(row);
    });
  }

  /* ---------------- Previous reviews ---------------- */

  function updateHistoryCount() {
    const written = Object.keys(R.state.reviews || {}).filter(iso => R.isValidIso(iso)).length;
    historyCount.textContent = written ? written + ' written' : 'None yet';
  }

  function renderHistory() {
    R.clear(historyWrap);
    const reviews = R.state.reviews || {};
    const keys = Object.keys(reviews).filter(iso => R.isValidIso(iso)).sort().reverse();
    updateHistoryCount();

    const entries = keys.filter(iso => iso !== selectedWeek).slice(0, 8);
    if (!entries.length) {
      historyWrap.appendChild(R.el('p', 'review-empty', 'Past weeks will collect here once you write them.'));
      return;
    }

    entries.forEach(iso => {
      const entry = reviews[iso];
      const btn = R.el('button', 'review-history__entry');
      btn.type = 'button';
      btn.setAttribute('aria-label', 'Open review for the week of ' + rangeLabel(iso));

      const top = R.el('span', 'review-history__top');
      top.append(
        R.el('span', null, shortRange(iso)),
        R.el('span', 'review-history__rating', entry.rating ? RATING_WORDS[entry.rating - 1] : 'No word')
      );

      let excerpt = entry.change || entry.wins || entry.obstacle;
      if (!excerpt) {
        excerpt = entry.rating
          ? 'A ' + RATING_WORDS[entry.rating - 1].toLowerCase() + ' week, written down.'
          : 'A few lines, kept.';
      }
      if (excerpt.length > 120) excerpt = excerpt.slice(0, 119).replace(/\s+\S*$/, '') + '…';

      btn.append(top, R.el('p', 'review-history__text', excerpt));
      btn.addEventListener('click', () => openWeek(iso, true));
      historyWrap.appendChild(btn);
    });
  }

  /* ---------------- Reflection ---------------- */

  function reviewFor(iso) {
    const entry = R.state.reviews && R.state.reviews[iso];
    return entry && typeof entry === 'object'
      ? { rating: entry.rating || 0, wins: entry.wins || '', obstacle: entry.obstacle || '', change: entry.change || '' }
      : { rating: 0, wins: '', obstacle: '', change: '' };
  }

  function renderRatings() {
    if (!ratingSet.childElementCount) {
      RATING_WORDS.forEach((word, index) => {
        const btn = R.el('button', 'rating-btn', word);
        btn.type = 'button';
        btn.dataset.rating = String(index + 1);
        btn.setAttribute('aria-pressed', 'false');
        btn.setAttribute('aria-label', word + ', ' + (index + 1) + ' of 5');
        btn.addEventListener('click', () => chooseRating(index + 1));
        ratingSet.appendChild(btn);
      });
    }

    const review = reviewFor(selectedWeek);
    Array.from(ratingSet.querySelectorAll('.rating-btn')).forEach(btn => {
      const active = Number(btn.dataset.rating) === review.rating;
      btn.setAttribute('aria-pressed', String(active));
    });
    ratingNote.textContent = review.rating ? RATING_NOTES[review.rating - 1] : 'No word chosen yet.';
  }

  function persistReview(rating, showSaved) {
    const wins = winsInput.value.trim().slice(0, 1200);
    const obstacle = obstacleInput.value.trim().slice(0, 1200);
    const change = changeInput.value.trim().slice(0, 240);
    const current = R.state.reviews ? R.state.reviews[selectedWeek] : null;
    const before = current ? JSON.stringify(current) : '';

    if (!rating && !wins && !obstacle && !change) {
      if (R.state.reviews) delete R.state.reviews[selectedWeek];
    } else {
      if (!R.state.reviews) R.state.reviews = {};
      R.state.reviews[selectedWeek] = { rating, wins, obstacle, change };
    }

    const after = R.state.reviews && R.state.reviews[selectedWeek]
      ? JSON.stringify(R.state.reviews[selectedWeek])
      : '';
    if (before === after) return false;

    R.save();
    updateHistoryCount();
    if (showSaved) {
      savedNote.textContent = after ? 'Saved' : 'Cleared';
      window.clearTimeout(savedTimer);
      savedTimer = window.setTimeout(() => { savedNote.textContent = ''; }, 1800);
    }
    return true;
  }

  function saveReview(showSaved) {
    const review = reviewFor(selectedWeek);
    persistReview(review.rating, showSaved);
  }

  function chooseRating(value) {
    window.clearTimeout(saveTimer);
    saveTimer = 0;
    const current = reviewFor(selectedWeek).rating;
    const next = current === value ? 0 : value;
    persistReview(next, true);
    renderRatings();
  }

  function loadForm() {
    window.clearTimeout(saveTimer);
    saveTimer = 0;
    window.clearTimeout(savedTimer);
    savedNote.textContent = '';

    const review = reviewFor(selectedWeek);
    winsInput.value = review.wins;
    obstacleInput.value = review.obstacle;
    changeInput.value = review.change;
    renderRatings();
  }

  [winsInput, obstacleInput, changeInput].forEach(input => {
    input.addEventListener('input', () => {
      window.clearTimeout(saveTimer);
      saveTimer = window.setTimeout(() => saveReview(true), 520);
    });
    input.addEventListener('blur', () => {
      window.clearTimeout(saveTimer);
      saveTimer = 0;
      saveReview(true);
    });
  });

  function flushReview() {
    window.clearTimeout(saveTimer);
    saveTimer = 0;
    saveReview(false);
  }

  /* ---------------- Navigation & render ---------------- */

  function syncUrl() {
    try {
      const url = new URL(window.location.href);
      if (selectedWeek === thisWeek()) url.searchParams.delete('week');
      else url.searchParams.set('week', selectedWeek);
      window.history.replaceState(null, '', url);
    } catch (err) {
      /* file:// or another locked-down context — the page still works. */
    }
  }

  function renderWeekData() {
    const days = weekDates(selectedWeek).map(day => dayData(day.iso));
    const totals = totalsFor(days);
    const previousDays = weekDates(R.isoOf(R.addDays(R.dateFromIso(selectedWeek), -7)))
      .map(day => dayData(day.iso));
    const previous = totalsFor(previousDays);

    renderChrome();
    renderDays(days, totals);
    renderNumbers(totals, previous);
    renderRituals(days);
    renderHistory();
    syncUrl();
  }

  function renderAll() {
    loadForm();
    renderWeekData();
  }

  function openWeek(iso, scroll) {
    if (!R.isValidIso(iso)) return;
    const monday = R.isoOf(R.startOfWeek(R.dateFromIso(iso)));
    if (monday === selectedWeek) return;
    flushReview();
    selectedWeek = monday;
    renderAll();
    if (scroll && window.innerWidth < 980) {
      main.scrollIntoView({ behavior: reducedMotion ? 'auto' : 'smooth', block: 'start' });
    }
  }

  prevWeek.addEventListener('click', () => {
    if (selectedWeek <= EARLIEST) return;
    const next = R.isoOf(R.addDays(R.dateFromIso(selectedWeek), -7));
    openWeek(next < EARLIEST ? EARLIEST : next);
  });

  nextWeek.addEventListener('click', () => {
    const current = thisWeek();
    if (selectedWeek >= current) return;
    const next = R.isoOf(R.addDays(R.dateFromIso(selectedWeek), 7));
    openWeek(next > current ? current : next);
  });

  currentWeekBtn.addEventListener('click', () => openWeek(thisWeek()));

  document.addEventListener('ritual:daychange', () => {
    const current = thisWeek();
    if (selectedWeek > current) {
      flushReview();
      selectedWeek = current;
      renderAll();
      return;
    }
    flushReview();
    renderWeekData();
  });

  window.addEventListener('beforeunload', flushReview);

  renderAll();
})();

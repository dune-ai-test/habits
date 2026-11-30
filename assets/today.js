/* =========================================================
   Ritual — Today page
   ========================================================= */

(() => {
  'use strict';

  const R = window.Ritual;
  if (!R) return;

  const RING_R = 54;
  const RING_C = 2 * Math.PI * RING_R;

  const groupWrap = document.getElementById('habitGroups');
  const listHead = document.getElementById('listHead');
  const tip = document.getElementById('boardTip');
  const habitCount = document.getElementById('habitCount');
  const bestStreakEl = document.getElementById('bestStreak');
  const weekPctEl = document.getElementById('weekPct');
  const ringValue = document.getElementById('ringValue');
  const ringNum = document.getElementById('ringNum');
  const ringPct = document.getElementById('ringPct');
  const doneCount = document.getElementById('doneCount');
  const totalCount = document.getElementById('totalCount');
  const todayNote = document.getElementById('todayNote');
  const addForm = document.getElementById('addForm');
  const addInput = document.getElementById('addInput');
  const resetDay = document.getElementById('resetDay');
  const intention = document.getElementById('intention');
  const weekdayEl = document.getElementById('weekday');
  const ordinalEl = document.getElementById('ordinal');
  const monthEl = document.getElementById('month');
  const dayNumEl = document.getElementById('dayNum');
  const yearNumEl = document.getElementById('yearNum');

  let scheduled = [];
  let freshId = null;
  let intentionTimer = 0;

  function currentToday() {
    return R.todayISO();
  }

  function sectionOrder(id) {
    const index = R.SECTIONS.findIndex(s => s.id === id);
    return index === -1 ? 99 : index;
  }

  function todayHabits() {
    return R.activeHabits()
      .filter(h => R.wasScheduled(h, new Date()))
      .sort((a, b) => {
        const bySection = sectionOrder(a.section) - sectionOrder(b.section);
        return bySection !== 0 ? bySection : 0;
      });
  }

  function ordinal(n) {
    const mod100 = n % 100;
    if (mod100 >= 11 && mod100 <= 13) return n + 'th';
    if (n % 10 === 1) return n + 'st';
    if (n % 10 === 2) return n + 'nd';
    if (n % 10 === 3) return n + 'rd';
    return n + 'th';
  }

  function renderDate() {
    const now = new Date();
    weekdayEl.textContent = R.DAY_NAME[now.getDay()];
    ordinalEl.textContent = ordinal(now.getDate());
    monthEl.textContent = R.MONTHS[now.getMonth()];
    dayNumEl.textContent = String(R.dayOfYear(now)).padStart(2, '0');
    yearNumEl.textContent = String(now.getFullYear());
  }

  function weekButtons(habit) {
    const fragment = document.createDocumentFragment();
    R.weekStrip(habit).forEach(day => {
      const btn = R.el('button', 'week-day');
      btn.type = 'button';
      btn.dataset.date = day.iso;
      if (day.done) btn.classList.add('is-done');
      if (day.isToday) btn.classList.add('is-today');
      if (!day.scheduled) {
        btn.classList.add('is-off');
        btn.disabled = true;
        btn.setAttribute('aria-label', habit.name + ', ' + R.fmtShort(day.iso) + ', not scheduled');
        btn.title = R.fmtShort(day.iso) + ' · not scheduled';
      } else {
        btn.setAttribute('aria-pressed', day.done ? 'true' : 'false');
        btn.setAttribute('aria-label', habit.name + ', ' + R.fmtShort(day.iso) + ', ' + (day.done ? 'done' : 'not done'));
        btn.title = R.fmtShort(day.iso) + ' · ' + (day.done ? 'done' : 'not done');
      }
      fragment.appendChild(btn);
    });
    return fragment;
  }

  function fillWeek(node, habit) {
    R.clear(node);
    node.appendChild(weekButtons(habit));
  }

  function rowStreak(habit) {
    const streak = R.currentStreak(habit);
    const wrap = R.el('span', 'streak' + (streak ? '' : ' is-zero'));
    const b = R.el('b', null, String(streak));
    const unit = R.el('span', null, 'd');
    unit.setAttribute('aria-hidden', 'true');
    const sr = R.el('span', 'sr-only', ' day streak');
    wrap.append(b, unit, sr);
    return wrap;
  }

  function buildRow(habit, localIndex, flatIndex) {
    const today = currentToday();
    const done = R.isDone(habit, today);
    const li = R.el('li', 'habit' + (done ? ' is-done' : '') + (freshId === habit.id ? ' is-new' : ''));
    li.dataset.id = habit.id;
    li.dataset.index = String(flatIndex);
    li.style.setProperty('--i', String(flatIndex));

    li.appendChild(R.el('span', 'num', String(localIndex + 1).padStart(2, '0')));

    const check = R.el('button', 'check');
    check.type = 'button';
    check.setAttribute('role', 'checkbox');
    check.setAttribute('aria-checked', done ? 'true' : 'false');
    check.setAttribute('aria-label', habit.name + ': ' + (done ? 'done' : 'not done') + ' today');
    check.innerHTML = '<svg viewBox="0 0 16 16" aria-hidden="true"><path d="M3.2 8.4l3.1 3.1 6.5-7"/></svg>';
    li.appendChild(check);

    li.appendChild(R.el('span', 'name', habit.name));
    li.appendChild(rowStreak(habit));

    const week = R.el('span', 'week');
    fillWeek(week, habit);
    li.appendChild(week);

    const open = R.el('a', 'open-link');
    open.href = 'habit.html?id=' + encodeURIComponent(habit.id);
    open.setAttribute('aria-label', 'Open ' + habit.name + ' details');
    open.title = 'Open ' + habit.name;
    open.innerHTML = '<svg viewBox="0 0 16 16" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="1.4"><path d="M4.5 11.5 11.5 4.5M5.7 4.5h5.8v5.8"/></svg>';
    li.appendChild(open);

    return li;
  }

  function emptyState() {
    const box = R.el('div', 'empty-state');
    const p = R.el('p');
    const actions = R.el('div', 'empty-state__actions');
    if (R.activeHabits().length === 0) {
      p.textContent = 'The page is quiet. Name one small ritual below — daily is a fine place to start.';
      const link = R.el('a', 'quiet-link', 'Shape it in detail');
      link.href = 'habits.html';
      const arrow = R.el('span', null, '→');
      arrow.setAttribute('aria-hidden', 'true');
      link.appendChild(arrow);
      actions.appendChild(link);
    } else {
      p.textContent = 'Nothing is scheduled for today. A day off, or a schedule worth revisiting.';
      const link = R.el('a', 'quiet-link', 'Manage schedules');
      link.href = 'habits.html';
      const arrow = R.el('span', null, '→');
      arrow.setAttribute('aria-hidden', 'true');
      link.appendChild(arrow);
      actions.appendChild(link);
    }
    box.append(p, actions);
    return box;
  }

  function renderGroups() {
    R.clear(groupWrap);
    scheduled = todayHabits().slice();

    if (!scheduled.length) {
      listHead.hidden = true;
      if (tip) tip.hidden = true;
      groupWrap.appendChild(emptyState());
      habitCount.textContent = '00';
      freshId = null;
      return;
    }

    listHead.hidden = false;
    if (tip) tip.hidden = false;
    habitCount.textContent = String(scheduled.length).padStart(2, '0');

    let flatIndex = 0;
    R.SECTIONS.forEach(section => {
      const inSection = scheduled.filter(h => h.section === section.id);
      if (!inSection.length) return;

      const group = R.el('section', 'habit-group');
      const headingId = 'group-' + section.id;
      group.setAttribute('aria-labelledby', headingId);

      const head = R.el('div', 'group-head');
      const title = R.el('h3', 'group-title', section.label);
      title.id = headingId;
      const rule = R.el('span', 'group-rule');
      rule.setAttribute('aria-hidden', 'true');
      const count = R.el('span', 'group-count', String(inSection.length).padStart(2, '0'));
      head.append(title, rule, count);

      const list = R.el('ol', 'habits');
      inSection.forEach((habit, localIndex) => {
        list.appendChild(buildRow(habit, localIndex, flatIndex));
        flatIndex++;
      });

      group.append(head, list);
      groupWrap.appendChild(group);
    });

    freshId = null;
  }

  function updateRing(pct, total) {
    const offset = total ? RING_C * (1 - pct / 100) : RING_C;
    ringValue.style.strokeDashoffset = String(offset);
    ringNum.textContent = total ? String(pct) : '—';
    ringPct.textContent = total ? '%' : '';
  }

  function updateSummary(animateRing) {
    const today = currentToday();
    const total = scheduled.length;
    const done = scheduled.filter(h => R.isDone(h, today)).length;
    const pct = total ? Math.round(done / total * 100) : 0;

    doneCount.textContent = String(done);
    totalCount.textContent = String(total);

    if (animateRing !== false) updateRing(pct, total);

    let note;
    if (!total) {
      note = R.activeHabits().length
        ? 'A day off. Nothing scheduled.'
        : 'No rituals yet. Begin below.';
    } else if (done === total) {
      note = 'Complete. Let the day be enough.';
    } else if (done === 0) {
      note = 'A clean page. Begin anywhere.';
    } else {
      const left = total - done;
      note = left + (left === 1 ? ' ritual left today.' : ' rituals left today.');
    }
    todayNote.textContent = note;

    let best = 0;
    R.activeHabits().forEach(h => {
      const value = R.bestStreak(h);
      if (value > best) best = value;
    });
    bestStreakEl.textContent = best ? best + ' d' : '—';

    const week = R.overallRateForDays(7);
    weekPctEl.textContent = week.pct == null ? '—' : week.pct + '%';
  }

  function syncWeek(li, habit) {
    const week = li.querySelector('.week');
    if (week) fillWeek(week, habit);
  }

  function syncRow(li, habit) {
    const today = currentToday();
    const done = R.isDone(habit, today);
    li.classList.toggle('is-done', done);

    const check = li.querySelector('.check');
    if (check) {
      check.setAttribute('aria-checked', done ? 'true' : 'false');
      check.setAttribute('aria-label', habit.name + ': ' + (done ? 'done' : 'not done') + ' today');
    }

    const streak = li.querySelector('.streak');
    if (streak) {
      const next = rowStreak(habit);
      streak.replaceWith(next);
    }
    syncWeek(li, habit);
  }

  function syncAllRows() {
    if (!groupWrap) return;
    groupWrap.querySelectorAll('.habit').forEach(li => {
      const habit = R.habitById(li.dataset.id);
      if (habit) syncRow(li, habit);
    });
  }

  function toggleToday(habit) {
    const today = currentToday();
    if (!R.wasScheduled(habit, R.dateFromIso(today))) return;
    if (R.isDone(habit, today)) delete habit.log[today];
    else habit.log[today] = true;
    R.save();
    const li = groupWrap.querySelector('.habit[data-id="' + cssEscape(habit.id) + '"]');
    if (li) syncRow(li, habit);
    updateSummary();
    R.announce(habit.name + ' marked ' + (R.isDone(habit, today) ? 'done' : 'not done') + ' for today.');
  }

  function toggleDate(habit, iso) {
    const date = R.dateFromIso(iso);
    if (!date || !R.wasScheduled(habit, date)) return;
    if (R.isDone(habit, iso)) delete habit.log[iso];
    else habit.log[iso] = true;
    R.save();
    const li = groupWrap.querySelector('.habit[data-id="' + cssEscape(habit.id) + '"]');
    if (li) syncRow(li, habit);
    updateSummary();
    R.announce(habit.name + ' for ' + R.fmtShort(iso) + ' marked ' + (R.isDone(habit, iso) ? 'done' : 'not done') + '.');
  }

  function cssEscape(value) {
    if (window.CSS && CSS.escape) return CSS.escape(value);
    return String(value).replace(/["\\]/g, '\\$&');
  }

  function selectionInside(node) {
    const selection = window.getSelection();
    if (!selection || selection.isCollapsed || !selection.anchorNode) return false;
    return node.contains(selection.anchorNode);
  }

  groupWrap.addEventListener('click', event => {
    const week = event.target.closest('.week-day');
    if (week) {
      event.preventDefault();
      if (week.disabled) return;
      const li = week.closest('.habit');
      if (!li) return;
      const habit = R.habitById(li.dataset.id);
      if (habit) toggleDate(habit, week.dataset.date);
      return;
    }

    if (event.target.closest('.open-link')) return;

    const li = event.target.closest('.habit');
    if (!li) return;
    if (selectionInside(li)) return;
    const habit = R.habitById(li.dataset.id);
    if (habit) toggleToday(habit);
  });

  groupWrap.addEventListener('keydown', event => {
    if (event.key !== 'Enter' && event.key !== ' ') return;
    if (event.target.closest('.week-day, .open-link, .check')) return;
    const li = event.target.closest('.habit');
    if (!li) return;
    event.preventDefault();
    const habit = R.habitById(li.dataset.id);
    if (habit) toggleToday(habit);
  });

  function sectionForNow() {
    const hour = new Date().getHours();
    if (hour < 12) return 'morning';
    if (hour < 17) return 'afternoon';
    return 'evening';
  }

  addForm.addEventListener('submit', event => {
    event.preventDefault();
    const name = addInput.value.replace(/\s+/g, ' ').trim().slice(0, 64);
    if (!name) {
      addForm.classList.remove('is-nudge');
      void addForm.offsetWidth;
      addForm.classList.add('is-nudge');
      addInput.focus();
      return;
    }
    const habit = {
      id: R.uid(),
      name,
      description: '',
      section: sectionForNow(),
      days: [0, 1, 2, 3, 4, 5, 6],
      createdAt: currentToday(),
      archived: false,
      archivedAt: null,
      log: {},
      notes: {}
    };
    R.state.habits.push(habit);
    R.save();
    freshId = habit.id;
    addInput.value = '';
    renderGroups();
    updateSummary();
    addInput.focus();
    R.announce(name + ' added. It is scheduled every day.');
    R.toast('Added “' + name + '”');
  });

  addForm.addEventListener('animationend', () => addForm.classList.remove('is-nudge'));

  addInput.addEventListener('keydown', event => {
    if (event.key === 'Escape') {
      event.preventDefault();
      if (addInput.value) addInput.value = '';
      else addInput.blur();
    }
  });

  /* ---------- Intention ---------- */

  function saveIntention() {
    const text = (intention.textContent || '').replace(/\s+/g, ' ').trim().slice(0, 160);
    R.state.intention = text;
    R.save();
  }

  function scheduleIntention() {
    window.clearTimeout(intentionTimer);
    intentionTimer = window.setTimeout(saveIntention, 300);
  }

  function placeCaretEnd(node) {
    const range = document.createRange();
    range.selectNodeContents(node);
    range.collapse(false);
    const selection = window.getSelection();
    if (!selection) return;
    selection.removeAllRanges();
    selection.addRange(range);
  }

  intention.textContent = R.state.intention || '';

  intention.addEventListener('input', () => {
    const text = (intention.textContent || '').replace(/[\r\n]+/g, ' ');
    if (text.length > 160) {
      intention.textContent = text.slice(0, 160);
      placeCaretEnd(intention);
    }
    scheduleIntention();
  });
  intention.addEventListener('blur', saveIntention);
  intention.addEventListener('keydown', event => {
    if (event.key === 'Enter') {
      event.preventDefault();
      intention.blur();
    }
    if (event.key === 'Escape') {
      if (intention.textContent) {
        intention.textContent = '';
        saveIntention();
      }
      intention.blur();
    }
  });
  intention.addEventListener('paste', event => {
    event.preventDefault();
    const text = (event.clipboardData || window.clipboardData).getData('text');
    document.execCommand('insertText', false, text.replace(/\s+/g, ' '));
  });

  /* ---------- Reset ---------- */

  resetDay.addEventListener('click', () => {
    const today = currentToday();
    const snapshot = {};
    let count = 0;
    R.state.habits.forEach(h => {
      if (h.log[today]) {
        snapshot[h.id] = true;
        delete h.log[today];
        count++;
      }
    });
    if (!count) {
      R.toast('Today is already clear');
      return;
    }
    R.save();
    syncAllRows();
    updateSummary();
    R.announce('Today’s check-ins were reset.');
    R.toast(count + (count === 1 ? ' check-in cleared' : ' check-ins cleared'), 'Undo', () => {
      Object.keys(snapshot).forEach(id => {
        const habit = R.habitById(id);
        if (habit) habit.log[today] = true;
      });
      R.save();
      syncAllRows();
      updateSummary();
      R.announce('Today’s check-ins restored.');
    });
  });

  /* ---------- Keyboard ---------- */

  document.addEventListener('keydown', event => {
    if (event.metaKey || event.ctrlKey || event.altKey) return;
    if (document.querySelector('dialog[open]')) return;
    const target = event.target;
    const typing = target && (target.isContentEditable || /^(INPUT|TEXTAREA|SELECT)$/.test(target.tagName));
    if (typing) return;

    if (event.key === 'n' || event.key === 'N') {
      event.preventDefault();
      addInput.focus();
      return;
    }

    if (/^[1-9]$/.test(event.key)) {
      const index = Number(event.key) - 1;
      const habit = scheduled[index];
      if (!habit) return;
      event.preventDefault();
      toggleToday(habit);
    }
  });

  /* ---------- Day rollover ---------- */

  document.addEventListener('ritual:daychange', () => {
    renderDate();
    freshId = null;
    renderGroups();
    updateSummary();
  });

  /* ---------- Boot ---------- */

  ringValue.style.strokeDasharray = String(RING_C);
  ringValue.style.strokeDashoffset = String(RING_C);

  renderDate();
  renderGroups();
  updateSummary(false);

  window.requestAnimationFrame(() => {
    window.requestAnimationFrame(() => updateSummary(true));
  });
})();

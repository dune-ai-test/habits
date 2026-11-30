/* =========================================================
   Ritual — Journal page
   ========================================================= */
(function () {
  'use strict';

  const R = window.Ritual;
  if (!R) return;

  const $ = id => document.getElementById(id);
  const dateLabel = $('journalDateText');
  const dateKind = $('journalDateKind');
  const prevBtn = $('prevDate');
  const nextBtn = $('nextDate');
  const todayBtn = $('todayJump');
  const moodSet = $('moodSet');
  const noteInput = $('journalNote');
  const savedNote = $('journalSaved');
  const ritualNotes = $('ritualNotes');
  const ritualMeta = $('ritualNotesMeta');
  const recentList = $('recentEntries');

  const reducedMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  const EARLIEST = '1970-01-01';

  let selected = resolveInitialDate();
  let noteTimer = 0;
  let savedTimer = 0;
  const ritualTimers = new Map();

  function resolveInitialDate() {
    let value = '';
    try {
      value = new URLSearchParams(window.location.search).get('date') || '';
    } catch (err) {
      value = '';
    }
    if (R.isValidIso(value) && value <= R.todayISO() && value >= EARLIEST) return value;
    return R.todayISO();
  }

  function showSaved(message) {
    savedNote.textContent = message || 'Saved';
    window.clearTimeout(savedTimer);
    savedTimer = window.setTimeout(() => {
      savedNote.textContent = '';
    }, 1900);
  }

  function setJournalEntry(iso, note, mood) {
    const cleanNote = String(note || '').trim().slice(0, 4000);
    if (!cleanNote && !mood) {
      delete R.state.journal[iso];
      return;
    }
    R.state.journal[iso] = { note: cleanNote, mood: mood || '' };
  }

  /* ---------------- Daily note ---------------- */

  function autoGrow() {
    noteInput.style.height = 'auto';
    noteInput.style.height = Math.max(noteInput.scrollHeight, 210) + 'px';
  }

  function saveDailyNote(silent) {
    window.clearTimeout(noteTimer);
    noteTimer = 0;
    const entry = R.getJournal(selected);
    const value = noteInput.value.trim().slice(0, 4000);
    const changed = value !== entry.note;
    setJournalEntry(selected, value, entry.mood);
    R.save();
    if (!silent && changed) showSaved('Saved');
  }

  function flushDailyNote() {
    saveDailyNote(true);
  }

  noteInput.addEventListener('input', () => {
    autoGrow();
    window.clearTimeout(noteTimer);
    noteTimer = window.setTimeout(() => saveDailyNote(false), 480);
  });

  noteInput.addEventListener('blur', () => saveDailyNote(false));

  /* ---------------- Mood ---------------- */

  function renderMoods() {
    if (!moodSet.childElementCount) {
      R.MOODS.forEach(mood => {
        const btn = R.el('button', 'mood-btn', mood.label);
        btn.type = 'button';
        btn.dataset.mood = mood.id;
        btn.setAttribute('aria-pressed', 'false');
        btn.addEventListener('click', () => toggleMood(mood.id));
        moodSet.appendChild(btn);
      });
    }

    const entry = R.getJournal(selected);
    Array.from(moodSet.querySelectorAll('.mood-btn')).forEach(btn => {
      const active = entry.mood === btn.dataset.mood;
      btn.classList.toggle('is-active', active);
      btn.setAttribute('aria-pressed', String(active));
    });
  }

  function toggleMood(id) {
    flushDailyNote();
    const entry = R.getJournal(selected);
    const mood = entry.mood === id ? '' : id;
    setJournalEntry(selected, entry.note, mood);
    R.save();
    renderMoods();
    showSaved(mood ? 'Mood noted' : 'Mood cleared');
  }

  /* ---------------- Ritual notes ---------------- */

  function eligibleHabits(iso) {
    const date = R.dateFromIso(iso);
    if (!date) return [];
    return R.state.habits.filter(habit => {
      if (iso < habit.createdAt) return false;
      if (R.wasScheduled(habit, date)) return true;
      return !!(habit.notes && habit.notes[iso]) || !!(habit.log && habit.log[iso]);
    });
  }

  function updateRitualMeta() {
    const inputs = Array.from(ritualNotes.querySelectorAll('.ritual-note-input'));
    if (!inputs.length) {
      ritualMeta.textContent = 'Nothing scheduled';
      return;
    }
    const noted = inputs.filter(input => input.value.trim()).length;
    ritualMeta.textContent = noted
      ? noted + ' of ' + inputs.length + ' noted'
      : inputs.length + (inputs.length === 1 ? ' ritual' : ' rituals');
  }

  function renderRitualNotes() {
    R.clear(ritualNotes);
    const habits = eligibleHabits(selected);

    if (!habits.length) {
      ritualNotes.appendChild(R.el('p', 'notes-empty', 'No rituals were scheduled on this day.'));
      ritualMeta.textContent = 'Nothing scheduled';
      return;
    }

    const date = R.dateFromIso(selected);

    habits.forEach(habit => {
      const scheduled = R.wasScheduled(habit, date);
      const done = !!(habit.log && habit.log[selected]);
      const status = scheduled ? (done ? 'done' : 'not done') : 'not scheduled';

      const row = R.el('div', 'ritual-note-row');
      const nameWrap = R.el('div', 'ritual-note-name');
      const dot = R.el('span', 'note-dot');
      if (scheduled) dot.classList.add(done ? 'is-done' : 'is-missed');
      dot.setAttribute('aria-hidden', 'true');
      nameWrap.append(dot, document.createTextNode(habit.name));

      const input = R.el('input', 'ritual-note-input');
      input.type = 'text';
      input.maxLength = 400;
      input.value = (habit.notes && habit.notes[selected]) || '';
      input.placeholder = 'A small observation…';
      input.dataset.habit = habit.id;
      input.dataset.date = selected;
      input.setAttribute(
        'aria-label',
        'Note on ' + habit.name + ' for ' + R.fmtShort(selected) + ', ' + status
      );

      input.addEventListener('input', () => {
        updateRitualMeta();
        const id = input.dataset.habit;
        if (ritualTimers.has(id)) window.clearTimeout(ritualTimers.get(id));
        ritualTimers.set(id, window.setTimeout(() => {
          ritualTimers.delete(id);
          saveRitualNote(id);
        }, 520));
      });

      input.addEventListener('blur', () => {
        const id = input.dataset.habit;
        if (ritualTimers.has(id)) {
          window.clearTimeout(ritualTimers.get(id));
          ritualTimers.delete(id);
        }
        saveRitualNote(id);
      });

      row.append(nameWrap, input);
      ritualNotes.appendChild(row);
    });

    updateRitualMeta();
  }

  function findRitualInput(habitId) {
    return Array.from(ritualNotes.querySelectorAll('.ritual-note-input'))
      .find(input => input.dataset.habit === habitId) || null;
  }

  function saveRitualNote(habitId) {
    const input = findRitualInput(habitId);
    if (!input) return;
    const habit = R.habitById(habitId);
    if (!habit) return;
    const iso = input.dataset.date;
    const value = input.value.trim().slice(0, 400);
    const current = (habit.notes && habit.notes[iso]) || '';
    if (value === current) return;

    if (!habit.notes) habit.notes = {};
    if (value) habit.notes[iso] = value;
    else delete habit.notes[iso];

    R.save();
    showSaved('Saved');
  }

  function flushRitualNotes() {
    ritualTimers.forEach(timer => window.clearTimeout(timer));
    ritualTimers.clear();
    const inputs = Array.from(ritualNotes.querySelectorAll('.ritual-note-input'));
    let changed = false;

    inputs.forEach(input => {
      const habit = R.habitById(input.dataset.habit);
      if (!habit) return;
      const iso = input.dataset.date;
      const value = input.value.trim().slice(0, 400);
      const current = (habit.notes && habit.notes[iso]) || '';
      if (value === current) return;
      if (!habit.notes) habit.notes = {};
      if (value) habit.notes[iso] = value;
      else delete habit.notes[iso];
      changed = true;
    });

    if (changed) R.save();
  }

  /* ---------------- Recent pages ---------------- */

  function daySummary(iso) {
    const entry = R.getJournal(iso);
    let noteCount = 0;
    let firstRitualNote = '';
    R.state.habits.forEach(habit => {
      const note = habit.notes && habit.notes[iso];
      if (!note) return;
      noteCount += 1;
      if (!firstRitualNote) firstRitualNote = note;
    });
    return { entry, noteCount, firstRitualNote };
  }

  function shorten(text, limit) {
    const clean = String(text || '').replace(/\s+/g, ' ').trim();
    if (clean.length <= limit) return clean;
    return clean.slice(0, limit - 1).replace(/\s+\S*$/, '') + '…';
  }

  function recentExcerpt(iso) {
    const summary = daySummary(iso);
    if (summary.entry.note) return shorten(summary.entry.note, 116);
    if (summary.firstRitualNote) return shorten(summary.firstRitualNote, 116);
    if (summary.entry.mood) {
      return 'A ' + R.moodLabel(summary.entry.mood).toLowerCase() + ' day.';
    }
    return '';
  }

  function renderRecent() {
    R.clear(recentList);
    const today = R.todayISO();
    const cutoff = R.isoOf(R.addDays(R.dateFromIso(today), -29));
    const dates = new Set();

    Object.keys(R.state.journal).forEach(iso => {
      if (R.isValidIso(iso)) dates.add(iso);
    });
    R.state.habits.forEach(habit => {
      Object.keys(habit.notes || {}).forEach(iso => {
        if (R.isValidIso(iso)) dates.add(iso);
      });
    });

    const entries = Array.from(dates)
      .filter(iso => iso !== selected && iso <= today && iso >= cutoff)
      .filter(iso => {
        const summary = daySummary(iso);
        return summary.entry.note || summary.entry.mood || summary.noteCount > 0;
      })
      .sort()
      .reverse()
      .slice(0, 7);

    if (!entries.length) {
      recentList.appendChild(R.el('p', 'recent-empty', 'Written days will collect here.'));
      return;
    }

    entries.forEach(iso => {
      const summary = daySummary(iso);
      const btn = R.el('button', 'recent-entry');
      btn.type = 'button';
      btn.setAttribute('aria-label', 'Open journal for ' + R.fmtLong(iso));

      const head = R.el('span', 'recent-date');
      head.appendChild(R.el('span', null, R.fmtShort(iso)));

      let aside = '';
      if (summary.noteCount) {
        aside = summary.noteCount + (summary.noteCount === 1 ? ' note' : ' notes');
      } else if (summary.entry.mood) {
        aside = R.moodLabel(summary.entry.mood);
      }
      if (aside) head.appendChild(R.el('span', null, aside));

      btn.append(head, R.el('p', 'recent-text', recentExcerpt(iso)));
      btn.addEventListener('click', () => openDate(iso));
      recentList.appendChild(btn);
    });
  }

  /* ---------------- Date navigation & render ---------------- */

  function syncUrl() {
    try {
      const url = new URL(window.location.href);
      if (selected === R.todayISO()) url.searchParams.delete('date');
      else url.searchParams.set('date', selected);
      window.history.replaceState(null, '', url);
    } catch (err) {
      /* file:// or a locked-down context — the page still works. */
    }
  }

  function openDate(iso) {
    if (!R.isValidIso(iso) || iso === selected) return;
    flushDailyNote();
    flushRitualNotes();
    selected = iso;
    render();
    if (window.innerWidth < 900) {
      document.getElementById('main').scrollIntoView({
        behavior: reducedMotion ? 'auto' : 'smooth',
        block: 'start'
      });
    }
  }

  function render() {
    const today = R.todayISO();
    const entry = R.getJournal(selected);

    dateLabel.textContent = R.fmtLong(selected);
    dateKind.textContent = selected === today ? 'Today' : 'Selected day';
    prevBtn.disabled = selected <= EARLIEST;
    nextBtn.disabled = selected >= today;
    todayBtn.hidden = selected === today;

    window.clearTimeout(noteTimer);
    noteTimer = 0;
    savedNote.textContent = '';
    noteInput.value = entry.note;
    autoGrow();

    renderMoods();
    renderRitualNotes();
    renderRecent();
    syncUrl();
  }

  prevBtn.addEventListener('click', () => {
    if (selected <= EARLIEST) return;
    const next = R.isoOf(R.addDays(R.dateFromIso(selected), -1));
    openDate(next < EARLIEST ? EARLIEST : next);
  });

  nextBtn.addEventListener('click', () => {
    const today = R.todayISO();
    if (selected >= today) return;
    const next = R.isoOf(R.addDays(R.dateFromIso(selected), 1));
    openDate(next > today ? today : next);
  });

  todayBtn.addEventListener('click', () => openDate(R.todayISO()));

  document.addEventListener('ritual:daychange', () => {
    const today = R.todayISO();
    if (selected > today) {
      openDate(today);
      return;
    }
    dateKind.textContent = selected === today ? 'Today' : 'Selected day';
    nextBtn.disabled = selected >= today;
    todayBtn.hidden = selected === today;
    renderRecent();
  });

  window.addEventListener('beforeunload', () => {
    flushDailyNote();
    flushRitualNotes();
  });

  if (document.fonts && document.fonts.ready) {
    document.fonts.ready.then(autoGrow).catch(() => {});
  }

  render();
})();

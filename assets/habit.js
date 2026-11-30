/* =========================================================
   Ritual — one habit, seen closely
   ========================================================= */

(() => {
  'use strict';

  const R = window.Ritual;
  if (!R) return;

  const params = new URLSearchParams(window.location.search);
  let habit = R.habitById(params.get('id') || '');

  const detailHead = document.getElementById('detailHead');
  const detailContent = document.getElementById('habitContent');
  const notFound = document.getElementById('notFound');
  const detailSection = document.getElementById('detailSection');
  const detailBadge = document.getElementById('detailBadge');
  const detailName = document.getElementById('detailName');
  const detailWhy = document.getElementById('detailWhy');
  const editHabit = document.getElementById('editHabit');
  const toggleArchive = document.getElementById('toggleArchive');
  const statStreak = document.getElementById('statStreak');
  const statBest = document.getElementById('statBest');
  const statRate = document.getElementById('statRate');
  const statRateNote = document.getElementById('statRateNote');
  const statTotal = document.getElementById('statTotal');
  const heatSummary = document.getElementById('heatSummary');
  const detailHeatmap = document.getElementById('detailHeatmap');
  const heatCaption = document.getElementById('heatCaption');
  const detailRhythm = document.getElementById('detailRhythm');
  const markToday = document.getElementById('markToday');
  const markNote = document.getElementById('markNote');
  const detailScheduleText = document.getElementById('detailScheduleText');
  const detailScheduleChips = document.getElementById('detailScheduleChips');
  const detailMeta = document.getElementById('detailMeta');
  const noteBlock = document.getElementById('noteBlock');
  const detailNote = document.getElementById('detailNote');
  const detailSaved = document.getElementById('detailSaved');
  const detailNotes = document.getElementById('detailNotes');
  const journalLink = document.getElementById('journalLink');
  const deleteHabit = document.getElementById('deleteHabit');

  if (!habit) {
    detailHead.hidden = true;
    detailContent.hidden = true;
    notFound.hidden = false;
    document.title = 'A missing ritual — Ritual';
    return;
  }

  let noteTimer = 0;
  let savedTimer = 0;

  function sectionLabel() {
    const section = R.SECTIONS.find(s => s.id === habit.section);
    return section ? section.label : 'Anytime';
  }

  function flashSaved() {
    detailSaved.textContent = 'Saved';
    window.clearTimeout(savedTimer);
    savedTimer = window.setTimeout(() => {
      if (detailSaved.textContent === 'Saved') detailSaved.textContent = '';
    }, 1600);
  }

  function saveNote() {
    if (habit.archived) return;
    const today = R.todayISO();
    const text = detailNote.value.replace(/\r/g, '').trim().slice(0, 800);
    if (text) habit.notes[today] = text;
    else delete habit.notes[today];
    R.save();
    renderNotes();
    flashSaved();
  }

  function scheduleNoteSave() {
    window.clearTimeout(noteTimer);
    noteTimer = window.setTimeout(saveNote, 400);
  }

  function flushNote() {
    window.clearTimeout(noteTimer);
    saveNote();
  }

  function renderNotes() {
    R.clear(detailNotes);
    const entries = Object.keys(habit.notes)
      .filter(key => R.isValidIso(key) && habit.notes[key])
      .sort((a, b) => b.localeCompare(a))
      .slice(0, 5);

    if (!entries.length) {
      const item = R.el('li', 'note-empty', 'No notes yet. They will gather here.');
      detailNotes.appendChild(item);
      return;
    }

    entries.forEach(key => {
      const item = R.el('li', 'note-item');
      const time = R.el('time', null, R.fmtShort(key));
      time.dateTime = key;
      item.appendChild(time);
      item.appendChild(R.el('p', null, habit.notes[key]));
      detailNotes.appendChild(item);
    });
  }

  function renderHeatmap() {
    R.clear(detailHeatmap);
    const data = R.buildHabitHeatmap(habit, 12);
    const chart = R.el('div', 'heatmap');
    const labels = R.el('div', 'heatmap__labels');
    R.DOW_ORDER.forEach((day, index) => {
      labels.appendChild(R.el('span', null, index % 2 === 0 ? R.DAY_SHORT[day] : ''));
    });

    const weeks = R.el('div', 'heatmap__weeks');
    let kept = 0;
    let scheduledDays = 0;

    data.cells.forEach(cell => {
      const node = R.el('span', 'heat-cell');
      let status = 'not scheduled';
      if (cell.state === 'done') {
        node.classList.add('is-done');
        status = 'kept';
        kept++;
        scheduledDays++;
      } else if (cell.state === 'missed') {
        node.classList.add('is-missed');
        status = 'missed';
        scheduledDays++;
      } else if (cell.state === 'off') {
        node.classList.add('is-off');
      } else if (cell.state === 'future') {
        node.classList.add('is-future');
        status = 'upcoming';
      }
      if (cell.isToday) node.classList.add('is-today');
      node.title = R.fmtLong(cell.iso) + ' · ' + status;
      node.setAttribute('aria-hidden', 'true');
      weeks.appendChild(node);
    });

    chart.append(labels, weeks);
    chart.setAttribute('role', 'img');
    chart.setAttribute('aria-label',
      (scheduledDays ? kept + ' of ' + scheduledDays + ' scheduled days kept' : 'No scheduled days yet') +
      ', last twelve weeks, ending today.');
    detailHeatmap.appendChild(chart);

    heatSummary.textContent = scheduledDays
      ? kept + ' / ' + scheduledDays + ' kept'
      : 'No scheduled days yet';
    heatCaption.textContent = R.fmtMonthDay(data.start) + ' — ' + R.fmtMonthDay(data.end) +
      ' · dashed days fell outside the schedule';
  }

  function renderRhythm() {
    R.clear(detailRhythm);
    const pattern = R.weekdayPattern(habit, 12);
    pattern.forEach(item => {
      const li = R.el('li');
      li.setAttribute('aria-label', R.DAY_NAME[item.day] + ', ' +
        (item.pct == null ? 'no scheduled days' : item.pct + ' percent kept'));
      li.appendChild(R.el('span', 'rhythm__day', R.DAY_SHORT[item.day]));
      const track = R.el('span', 'rhythm__track');
      const fill = R.el('span');
      fill.style.width = (item.pct || 0) + '%';
      track.appendChild(fill);
      track.setAttribute('aria-hidden', 'true');
      li.appendChild(track);
      li.appendChild(R.el('span', 'rhythm__pct', item.pct == null ? '—' : item.pct + '%'));
      detailRhythm.appendChild(li);
    });
  }

  function renderHead() {
    document.title = habit.name + ' — Ritual';
    detailName.textContent = habit.name;
    detailSection.textContent = sectionLabel();
    detailBadge.hidden = !habit.archived;

    if (habit.description) {
      detailWhy.hidden = false;
      detailWhy.textContent = habit.description;
    } else {
      detailWhy.hidden = true;
      detailWhy.textContent = '';
    }

    toggleArchive.textContent = habit.archived ? 'Restore' : 'Archive';
  }

  function renderStats() {
    statStreak.textContent = String(R.currentStreak(habit));
    statBest.textContent = String(R.bestStreak(habit));
    const rate = R.rateFor(habit, 30);
    statRate.textContent = rate.pct == null ? '—' : rate.pct + '%';
    statRateNote.textContent = habit.archived ? 'Scheduled days before archive' : 'Scheduled days kept';
    statTotal.textContent = String(R.totalCheckIns([habit]));
  }

  function renderToday() {
    const today = R.todayISO();
    const scheduled = !habit.archived && R.wasScheduled(habit, new Date());

    if (habit.archived) {
      markToday.hidden = true;
      markNote.textContent = 'Archived' + (habit.archivedAt ? ' on ' + R.fmtShort(habit.archivedAt) : '') +
        '. The history is kept, quietly.';
      return;
    }

    if (!scheduled) {
      markToday.hidden = true;
      markNote.textContent = 'Not scheduled today — ' + R.daysLabel(habit) + '.';
      return;
    }

    const done = R.isDone(habit, today);
    markToday.hidden = false;
    markToday.textContent = done ? 'Done today — undo' : 'Mark today done';
    markToday.className = 'btn btn--block mark-today ' + (done ? 'btn--ghost' : 'btn--ink');
    markToday.setAttribute('aria-pressed', done ? 'true' : 'false');
    markNote.textContent = done ? 'One more day, kept.' : 'A single click adds today.';
  }

  function renderAside() {
    detailScheduleText.textContent = R.daysLabel(habit);

    R.clear(detailScheduleChips);
    detailScheduleChips.setAttribute('role', 'img');
    detailScheduleChips.setAttribute('aria-label', 'Scheduled ' + R.daysAria(habit));
    R.DOW_ORDER.forEach(day => {
      const chip = R.el('span', habit.days.indexOf(day) !== -1 ? 'is-on' : null, R.DAY_LETTER[day]);
      chip.setAttribute('aria-hidden', 'true');
      detailScheduleChips.appendChild(chip);
    });

    let meta = sectionLabel() + ' · kept since ' + R.fmtShort(habit.createdAt);
    if (habit.archived && habit.archivedAt) meta += ' · archived ' + R.fmtShort(habit.archivedAt);
    detailMeta.textContent = meta;

    noteBlock.hidden = habit.archived;
    if (!habit.archived && document.activeElement !== detailNote) {
      detailNote.value = habit.notes[R.todayISO()] || '';
    }

    journalLink.href = 'journal.html?date=' + encodeURIComponent(R.todayISO());
  }

  function renderAll() {
    renderHead();
    renderStats();
    renderHeatmap();
    renderRhythm();
    renderToday();
    renderAside();
    renderNotes();
  }

  markToday.addEventListener('click', () => {
    if (habit.archived) return;
    const today = R.todayISO();
    if (!R.wasScheduled(habit, new Date())) return;
    flushNote();
    if (R.isDone(habit, today)) delete habit.log[today];
    else habit.log[today] = true;
    R.save();
    renderAll();
    R.announce(habit.name + ' marked ' + (R.isDone(habit, today) ? 'done' : 'not done') + ' today.');
  });

  editHabit.addEventListener('click', () => {
    if (!window.RitualHabitForm) return;
    flushNote();
    window.RitualHabitForm.open({
      habit,
      onSaved: updated => {
        habit = updated;
        renderAll();
        R.toast('Updated “' + habit.name + '”');
      }
    });
  });

  toggleArchive.addEventListener('click', () => {
    flushNote();
    if (habit.archived) {
      habit.archived = false;
      habit.archivedAt = null;
      R.save();
      renderAll();
      R.toast('Restored “' + habit.name + '”');
      R.announce(habit.name + ' restored.');
      return;
    }

    habit.archived = true;
    habit.archivedAt = R.todayISO();
    R.save();
    renderAll();
    R.toast('Archived “' + habit.name + '”', 'Undo', () => {
      habit.archived = false;
      habit.archivedAt = null;
      R.save();
      renderAll();
    });
    R.announce(habit.name + ' archived.');
  });

  deleteHabit.addEventListener('click', async () => {
    const name = habit.name;
    const ok = await R.confirm({
      title: 'Delete “' + name + '”?',
      message: 'Every check-in and note for this ritual will be removed. Archiving keeps the history; deleting does not.',
      confirmLabel: 'Delete ritual',
      danger: true
    });
    if (!ok) return;
    const index = R.state.habits.findIndex(h => h.id === habit.id);
    if (index !== -1) R.state.habits.splice(index, 1);
    R.save();
    window.location.href = 'habits.html';
  });

  detailNote.addEventListener('input', scheduleNoteSave);
  detailNote.addEventListener('blur', flushNote);

  document.addEventListener('ritual:daychange', () => {
    window.clearTimeout(noteTimer);
    renderAll();
  });

  renderAll();
})();

/* =========================================================
   Ritual — Habits management page
   ========================================================= */

(() => {
  'use strict';

  const R = window.Ritual;
  if (!R) return;

  const activeList = document.getElementById('activeList');
  const archivedList = document.getElementById('archivedList');
  const activeHead = document.getElementById('activeHead');
  const archivedHead = document.getElementById('archivedHead');
  const activeEmpty = document.getElementById('activeEmpty');
  const archivedEmpty = document.getElementById('archivedEmpty');
  const activeCount = document.getElementById('activeCount');
  const activeMeta = document.getElementById('activeMeta');
  const addHabit = document.getElementById('addHabit');
  const emptyAdd = document.getElementById('emptyAdd');

  function scheduleChips(habit) {
    const wrap = R.el('div', 'manage-schedule');
    wrap.setAttribute('role', 'img');
    wrap.setAttribute('aria-label', 'Scheduled ' + R.daysAria(habit));
    R.DOW_ORDER.forEach(day => {
      const chip = R.el('span', 'schedule-day' + (habit.days.indexOf(day) !== -1 ? ' is-on' : ''), R.DAY_LETTER[day]);
      chip.setAttribute('aria-hidden', 'true');
      wrap.appendChild(chip);
    });
    return wrap;
  }

  function stat(value, label) {
    const wrap = R.el('span', 'manage-stat');
    wrap.appendChild(R.el('b', null, value));
    wrap.appendChild(document.createTextNode(label));
    return wrap;
  }

  function action(label, name, danger) {
    const btn = R.el('button', 'manage-action' + (danger ? ' manage-action--danger' : ''), label);
    btn.type = 'button';
    btn.dataset.action = name;
    return btn;
  }

  function buildRow(habit) {
    const row = R.el('div', 'manage-row' + (habit.archived ? ' is-archived' : ''));
    row.dataset.id = habit.id;

    const main = R.el('div', 'manage-row__main');
    const link = R.el('a', 'manage-name', habit.name);
    link.href = 'habit.html?id=' + encodeURIComponent(habit.id);
    main.appendChild(link);
    if (habit.description) main.appendChild(R.el('p', 'manage-desc', habit.description));

    const rate = R.rateFor(habit, 30);

    const actions = R.el('div', 'manage-actions');
    actions.appendChild(action('Edit', 'edit'));
    if (habit.archived) {
      actions.appendChild(action('Restore', 'restore'));
      actions.appendChild(action('Delete', 'delete', true));
    } else {
      actions.appendChild(action('Archive', 'archive'));
    }

    row.append(
      main,
      scheduleChips(habit),
      stat(String(R.currentStreak(habit)), ' d streak'),
      stat(rate.pct == null ? '—' : rate.pct + '%', ' 30 days'),
      actions
    );
    return row;
  }

  function render() {
    const active = R.state.habits.filter(h => !h.archived);
    const archived = R.state.habits.filter(h => h.archived);

    activeCount.textContent = String(active.length).padStart(2, '0');
    activeMeta.textContent = String(active.length).padStart(2, '0');

    R.clear(activeList);
    active.forEach(habit => activeList.appendChild(buildRow(habit)));
    activeHead.hidden = active.length === 0;
    activeEmpty.hidden = active.length !== 0;

    R.clear(archivedList);
    archived.forEach(habit => archivedList.appendChild(buildRow(habit)));
    archivedHead.hidden = archived.length === 0;
    archivedEmpty.hidden = archived.length !== 0;
  }

  function openNew() {
    if (!window.RitualHabitForm) {
      R.toast('The ritual editor is unavailable');
      return;
    }
    window.RitualHabitForm.open({
      onSaved: habit => {
        render();
        R.toast('Added “' + habit.name + '”');
        R.announce(habit.name + ' added.');
      }
    });
  }

  function openEdit(habit) {
    if (!window.RitualHabitForm) {
      R.toast('The ritual editor is unavailable');
      return;
    }
    window.RitualHabitForm.open({
      habit,
      onSaved: updated => {
        render();
        R.toast('Updated “' + updated.name + '”');
        R.announce(updated.name + ' updated.');
      }
    });
  }

  function archiveHabit(habit) {
    habit.archived = true;
    habit.archivedAt = R.todayISO();
    R.save();
    render();
    R.toast('Archived “' + habit.name + '”', 'Undo', () => {
      habit.archived = false;
      habit.archivedAt = null;
      R.save();
      render();
    });
    R.announce(habit.name + ' archived.');
  }

  function restoreHabit(habit) {
    habit.archived = false;
    habit.archivedAt = null;
    R.save();
    render();
    R.toast('Restored “' + habit.name + '”');
    R.announce(habit.name + ' restored.');
  }

  function deleteHabit(habit) {
    const index = R.state.habits.findIndex(h => h.id === habit.id);
    if (index === -1) return;
    const removed = R.state.habits.splice(index, 1)[0];
    R.save();
    render();
    R.toast('Deleted “' + removed.name + '”', 'Undo', () => {
      R.state.habits.splice(index, 0, removed);
      R.save();
      render();
    });
    R.announce(removed.name + ' deleted.');
  }

  function handleAction(event) {
    const btn = event.target.closest('button[data-action]');
    if (!btn) return;
    const row = btn.closest('.manage-row');
    if (!row) return;
    const habit = R.habitById(row.dataset.id);
    if (!habit) return;
    const actionName = btn.dataset.action;
    if (actionName === 'edit') openEdit(habit);
    else if (actionName === 'archive') archiveHabit(habit);
    else if (actionName === 'restore') restoreHabit(habit);
    else if (actionName === 'delete') deleteHabit(habit);
  }

  activeList.addEventListener('click', handleAction);
  archivedList.addEventListener('click', handleAction);
  addHabit.addEventListener('click', openNew);
  emptyAdd.addEventListener('click', openNew);

  render();
})();

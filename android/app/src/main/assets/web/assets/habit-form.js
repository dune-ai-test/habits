/* =========================================================
   Ritual — shared add / edit habit dialog
   ========================================================= */

(() => {
  'use strict';

  const R = window.Ritual;
  if (!R) return;

  let dialog = null;
  let form = null;
  let nameInput = null;
  let whyInput = null;
  let errorEl = null;
  let eyebrow = null;
  let title = null;
  let intro = null;
  let saveBtn = null;
  let dayWrap = null;
  let sectionWrap = null;
  let editing = null;
  let onSaved = null;

  function build() {
    if (dialog) return;
    dialog = R.el('dialog', 'dialog');
    dialog.id = 'habitDialog';
    dialog.setAttribute('aria-labelledby', 'habitDialogTitle');

    const sectionOptions = R.SECTIONS.map(section =>
      '<label class="seg-option"><input type="radio" name="habitSection" value="' + section.id + '"><span>' + section.label + '</span></label>'
    ).join('');

    const dayOptions = R.DOW_ORDER.map(day =>
      '<label class="day-toggle" title="' + R.DAY_NAME[day] + '">' +
        '<input type="checkbox" value="' + day + '" aria-label="' + R.DAY_NAME[day] + '">' +
        '<span class="day-toggle__face" aria-hidden="true">' + R.DAY_LETTER[day] + '</span>' +
      '</label>'
    ).join('');

    dialog.innerHTML =
      '<div class="dialog__inner">' +
        '<div class="dialog__head">' +
          '<p class="label" id="habitDialogEyebrow">New ritual</p>' +
          '<button class="dialog__close" type="button" data-close-habit aria-label="Close ritual editor">×</button>' +
        '</div>' +
        '<h2 class="dialog__title" id="habitDialogTitle">Shape a ritual</h2>' +
        '<p class="dialog__intro" id="habitDialogIntro">A small thing, repeated. Start with the name.</p>' +
        '<form class="habit-form" id="habitForm" novalidate>' +
          '<div class="field field--title">' +
            '<label for="habitName">Name</label>' +
            '<input id="habitName" type="text" maxlength="80" autocomplete="off" placeholder="e.g. Morning pages" required>' +
          '</div>' +
          '<div class="field">' +
            '<label for="habitWhy">Why it matters <span>(optional)</span></label>' +
            '<input id="habitWhy" type="text" maxlength="160" autocomplete="off" placeholder="A line you want to remember">' +
          '</div>' +
          '<fieldset class="field-group">' +
            '<legend>Time of day</legend>' +
            '<div class="seg" id="habitSection">' + sectionOptions + '</div>' +
          '</fieldset>' +
          '<fieldset class="field-group">' +
            '<legend>Days</legend>' +
            '<div class="day-grid" id="habitDays">' + dayOptions + '</div>' +
            '<p class="form-hint">Unscheduled days stay out of your streaks and rates.</p>' +
          '</fieldset>' +
          '<p class="form-error" id="habitFormError" role="alert" hidden></p>' +
          '<div class="dialog__foot">' +
            '<button class="btn btn--ghost" type="button" data-close-habit>Cancel</button>' +
            '<button class="btn btn--ink" type="submit" id="habitSave">Add ritual</button>' +
          '</div>' +
        '</form>' +
      '</div>';

    document.body.appendChild(dialog);

    form = dialog.querySelector('#habitForm');
    nameInput = dialog.querySelector('#habitName');
    whyInput = dialog.querySelector('#habitWhy');
    errorEl = dialog.querySelector('#habitFormError');
    eyebrow = dialog.querySelector('#habitDialogEyebrow');
    title = dialog.querySelector('#habitDialogTitle');
    intro = dialog.querySelector('#habitDialogIntro');
    saveBtn = dialog.querySelector('#habitSave');
    dayWrap = dialog.querySelector('#habitDays');
    sectionWrap = dialog.querySelector('#habitSection');

    dialog.querySelectorAll('[data-close-habit]').forEach(btn => {
      btn.addEventListener('click', () => dialog.close());
    });
    dialog.addEventListener('click', event => {
      if (event.target === dialog) dialog.close();
    });

    form.addEventListener('submit', submit);
    nameInput.addEventListener('input', () => {
      if (nameInput.value.trim()) hideError();
    });
  }

  function hideError() {
    errorEl.hidden = true;
    errorEl.textContent = '';
  }

  function showError(message) {
    errorEl.hidden = false;
    errorEl.textContent = message;
  }

  function setSection(value) {
    const radios = sectionWrap.querySelectorAll('input[name="habitSection"]');
    let matched = false;
    radios.forEach(radio => {
      radio.checked = radio.value === value;
      if (radio.checked) matched = true;
    });
    if (!matched && radios.length) radios[radios.length - 1].checked = true;
  }

  function setDays(days) {
    const list = Array.isArray(days) ? days : [0, 1, 2, 3, 4, 5, 6];
    dayWrap.querySelectorAll('input[type="checkbox"]').forEach(input => {
      input.checked = list.indexOf(Number(input.value)) !== -1;
    });
  }

  function open(options) {
    build();
    const opts = options || {};
    editing = opts.habit || null;
    onSaved = typeof opts.onSaved === 'function' ? opts.onSaved : null;
    hideError();

    if (editing) {
      eyebrow.textContent = 'Edit ritual';
      title.textContent = 'Refine the ritual';
      intro.textContent = 'Change its shape without losing a day of history.';
      saveBtn.textContent = 'Save changes';
      nameInput.value = editing.name;
      whyInput.value = editing.description || '';
      setSection(editing.section);
      setDays(editing.days);
    } else {
      eyebrow.textContent = 'New ritual';
      title.textContent = 'Shape a ritual';
      intro.textContent = 'A small thing, repeated. Start with the name.';
      saveBtn.textContent = 'Add ritual';
      nameInput.value = '';
      whyInput.value = '';
      setSection(opts.section && R.SECTIONS.some(s => s.id === opts.section) ? opts.section : 'anytime');
      setDays([0, 1, 2, 3, 4, 5, 6]);
    }

    if (dialog.open) dialog.close();
    dialog.showModal();
    window.setTimeout(() => {
      nameInput.focus();
      nameInput.select();
    }, 40);
  }

  function submit(event) {
    event.preventDefault();
    hideError();

    const name = nameInput.value.replace(/\s+/g, ' ').trim().slice(0, 80);
    if (!name) {
      showError('Give the ritual a name.');
      nameInput.focus();
      return;
    }

    const days = Array.from(dayWrap.querySelectorAll('input[type="checkbox"]'))
      .filter(input => input.checked)
      .map(input => Number(input.value));

    if (!days.length) {
      showError('Choose at least one day of the week.');
      return;
    }

    const sectionInput = sectionWrap.querySelector('input[name="habitSection"]:checked');
    const section = sectionInput && R.SECTIONS.some(s => s.id === sectionInput.value) ? sectionInput.value : 'anytime';
    const description = whyInput.value.replace(/\s+/g, ' ').trim().slice(0, 160);
    const orderedDays = R.DOW_ORDER.filter(day => days.indexOf(day) !== -1);

    let habit = editing;
    if (editing) {
      editing.name = name;
      editing.description = description;
      editing.section = section;
      editing.days = orderedDays;
    } else {
      habit = {
        id: R.uid(),
        name,
        description,
        section,
        days: orderedDays,
        createdAt: R.todayISO(),
        archived: false,
        archivedAt: null,
        log: {},
        notes: {}
      };
      R.state.habits.push(habit);
    }

    R.save();
    dialog.close();
    const callback = onSaved;
    const savedHabit = habit;
    onSaved = null;
    editing = null;
    if (callback) callback(savedHabit);
  }

  window.RitualHabitForm = { open };
})();

/* =========================================================
   Ritual — ritual library page
   ========================================================= */
(() => {
  'use strict';

  const R = window.Ritual;
  if (!R) return;

  const filterWrap = document.getElementById('libraryFilter');
  const grid = document.getElementById('libraryGrid');
  const empty = document.getElementById('libraryEmpty');
  const countLabel = document.getElementById('libraryCount');
  const kicker = document.getElementById('libraryKicker');

  const DAILY = [0, 1, 2, 3, 4, 5, 6];
  const WEEKDAYS = [1, 2, 3, 4, 5];
  const WEEKENDS = [0, 6];

  const TEMPLATES = [
    { name: 'Sunlight before screens', description: 'Ten minutes outside before the first inbox.', section: 'morning', days: WEEKDAYS },
    { name: 'Make the bed', description: 'Two quiet minutes before leaving the room.', section: 'morning', days: DAILY },
    { name: 'Plan one thing', description: 'Choose the single task that would make today feel finished.', section: 'morning', days: WEEKDAYS },
    { name: 'Three deep breaths', description: 'Before the day asks anything of you.', section: 'morning', days: DAILY },
    { name: 'Walk after lunch', description: 'Ten minutes outside, with nowhere to be.', section: 'afternoon', days: WEEKDAYS },
    { name: 'One focused hour', description: 'No tabs, no messages, one piece of work.', section: 'afternoon', days: WEEKDAYS },
    { name: 'Read one essay', description: 'A few pages, slowly, away from the feed.', section: 'afternoon', days: WEEKDAYS },
    { name: 'The kitchen reset', description: 'Ten minutes to return the counters to zero.', section: 'evening', days: DAILY },
    { name: 'The phone sleeps first', description: 'Leave it in another room before getting ready for bed.', section: 'evening', days: DAILY },
    { name: 'Tomorrow’s one thing', description: 'Write the first task for tomorrow before closing the day.', section: 'evening', days: DAILY },
    { name: 'Stretch before bed', description: 'Five slow minutes on the floor.', section: 'evening', days: DAILY },
    { name: 'A longer walk', description: 'One unhurried loop, without a podcast.', section: 'anytime', days: WEEKENDS },
    { name: 'A glass of water', description: 'One full glass, first thing or between things.', section: 'anytime', days: DAILY },
    { name: 'One small tidy', description: 'Return one object to its place.', section: 'anytime', days: DAILY },
    { name: 'Five quiet breaths', description: 'A pause between two things.', section: 'anytime', days: DAILY },
    { name: 'Write one line', description: 'A sentence about the day, kept.', section: 'anytime', days: DAILY }
  ];

  const sectionLabel = id => {
    const section = R.SECTIONS.find(item => item.id === id);
    return section ? section.label : 'Anytime';
  };

  const cards = new Map();
  const cardByTemplate = new Map();
  let activeFilter = 'all';

  function scheduleLabel(days) {
    if (days.length === 7) return 'Every day';
    if (days.length === 5 && days.every(day => day >= 1 && day <= 5)) return 'Weekdays';
    if (days.length === 2 && days.indexOf(0) !== -1 && days.indexOf(6) !== -1) return 'Weekends';
    return days.slice()
      .sort((a, b) => R.DOW_ORDER.indexOf(a) - R.DOW_ORDER.indexOf(b))
      .map(day => R.DAY_SHORT[day])
      .join(' · ');
  }

  function existingHabit(name) {
    const needle = name.trim().toLowerCase();
    return R.state.habits.find(habit => habit.name.trim().toLowerCase() === needle) || null;
  }

  function makeCard(template) {
    const card = R.el('article', 'library-card');
    card.dataset.template = template.name;

    const meta = R.el('div', 'library-card__meta');
    meta.append(
      R.el('span', null, sectionLabel(template.section)),
      R.el('span', null, scheduleLabel(template.days))
    );

    const title = R.el('h3', 'library-card__title', template.name);
    const copy = R.el('p', 'library-card__desc', template.description);

    const foot = R.el('div', 'library-card__foot');
    const button = R.el('button', 'library-add');
    button.type = 'button';
    button.dataset.template = template.name;
    foot.appendChild(button);

    card.append(meta, title, copy, foot);
    cards.set(template.name, card);
    cardByTemplate.set(template.name, template);
    return card;
  }

  function updateCard(template) {
    const card = cards.get(template.name);
    if (!card) return;
    const button = card.querySelector('.library-add');
    const existing = existingHabit(template.name);

    if (existing) {
      card.classList.add('is-added');
      button.disabled = true;
      button.textContent = existing.archived ? 'Archived' : 'On the shelf';
      button.setAttribute(
        'aria-label',
        template.name + (existing.archived ? ' is already in your archive' : ' is already in your rituals')
      );
    } else {
      card.classList.remove('is-added');
      button.disabled = false;
      button.textContent = 'Add ritual';
      button.setAttribute('aria-label', 'Add ' + template.name + ' to your rituals');
    }
  }

  function renderFilter() {
    R.clear(filterWrap);
    const filters = [{ id: 'all', label: 'All', count: TEMPLATES.length }].concat(
      R.SECTIONS.map(section => ({
        id: section.id,
        label: section.label,
        count: TEMPLATES.filter(t => t.section === section.id).length
      }))
    );

    filters.forEach(filter => {
      const btn = R.el('button', 'filter-chip');
      btn.type = 'button';
      btn.dataset.filter = filter.id;
      btn.setAttribute('aria-pressed', String(filter.id === activeFilter));
      btn.append(
        R.el('span', null, filter.label),
        R.el('b', null, String(filter.count))
      );
      btn.addEventListener('click', () => {
        activeFilter = filter.id;
        renderFilter();
        applyFilter();
      });
      filterWrap.appendChild(btn);
    });
  }

  function applyFilter() {
    let visible = 0;
    cards.forEach((card, name) => {
      const template = cardByTemplate.get(name);
      const show = activeFilter === 'all' || template.section === activeFilter;
      card.hidden = !show;
      if (show) visible++;
    });

    empty.hidden = visible > 0;
    if (activeFilter === 'all') {
      countLabel.textContent = TEMPLATES.length + ' starting points';
    } else {
      const label = sectionLabel(activeFilter).toLowerCase();
      countLabel.textContent = visible + ' ' + label + (visible === 1 ? ' ritual' : ' rituals');
    }
  }

  function build() {
    TEMPLATES.forEach(template => {
      grid.appendChild(makeCard(template));
      updateCard(template);
    });
    renderFilter();
    applyFilter();
    kicker.textContent = TEMPLATES.length + ' starting points';
  }

  function addTemplate(template) {
    if (existingHabit(template.name)) return;

    const habit = {
      id: R.uid(),
      name: template.name,
      description: template.description,
      section: template.section,
      days: R.DOW_ORDER.filter(day => template.days.indexOf(day) !== -1),
      createdAt: R.todayISO(),
      archived: false,
      archivedAt: null,
      log: {},
      notes: {}
    };

    R.state.habits.push(habit);
    R.save();
    updateCard(template);

    R.toast('Added “' + habit.name + '” to your rituals', 'Open', () => {
      window.location.href = 'habit.html?id=' + encodeURIComponent(habit.id);
    });
    R.announce(habit.name + ' added. ' + scheduleLabel(template.days) + '.');
  }

  grid.addEventListener('click', event => {
    const button = event.target.closest('button[data-template]');
    if (!button || button.disabled) return;
    const template = cardByTemplate.get(button.dataset.template);
    if (template) addTemplate(template);
  });

  function refreshCards() {
    TEMPLATES.forEach(updateCard);
    applyFilter();
  }

  window.addEventListener('pageshow', event => {
    if (event.persisted) refreshCards();
  });

  build();
})();

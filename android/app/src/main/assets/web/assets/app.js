/* =========================================================
   Ritual — native app shell
   Nav bar behavior, tab bar, haptics, and small refinements
   that make the bundled UI behave like a handset app.
   ========================================================= */
(() => {
  'use strict';

  const page = document.body.dataset.page || 'today';
  const reducedMotion = window.matchMedia &&
    window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  const ICONS = {
    today: '<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="4.1"></circle><path d="M12 2.7v2.1M12 19.2v2.1M2.7 12h2.1M19.2 12h2.1M5.55 5.55l1.5 1.5M16.95 16.95l1.5 1.5M18.45 5.55l-1.5 1.5M7.05 16.95l-1.5 1.5"></path></svg>',
    habits: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3.8 7.1l1.7 1.7 3.2-3.2"></path><path d="M12 7.3h8.2"></path><path d="M3.8 16.2l1.7 1.7 3.2-3.2"></path><path d="M12 16.4h8.2"></path></svg>',
    insights: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 20V11.2M9.35 20V4.8M14.7 20v-6.1M20 20V8.1"></path><path d="M2.6 20h18.8"></path></svg>',
    journal: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 5.2A2.2 2.2 0 0 1 7.2 3h9.6A2.2 2.2 0 0 1 19 5.2v15.1H7.2A2.2 2.2 0 0 1 5 18.1V5.2z"></path><path d="M5 17.9a2.2 2.2 0 0 1 2.2-2.2H19"></path><path d="M9 7.1h6"></path></svg>',
    review: '<svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3.7" y="5.1" width="16.6" height="15.2" rx="2.5"></rect><path d="M7.8 2.9v4.3M16.2 2.9v4.3M3.7 9.8h16.6"></path><path d="M8.6 14.3l1.9 1.9 3.8-4"></path></svg>'
  };

  const GEAR = '<svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" ' +
    'stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">' +
    '<circle cx="12" cy="12" r="3.1"></circle>' +
    '<path d="M19.4 15a1.7 1.7 0 0 0 .34 1.87l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.7 1.7 0 0 0-1.87-.34 1.7 1.7 0 0 0-1.03 1.56V21a2 2 0 1 1-4 0v-.09A1.7 1.7 0 0 0 8.9 19.3a1.7 1.7 0 0 0-1.87.34l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06A1.7 1.7 0 0 0 4.6 15a1.7 1.7 0 0 0-1.56-1.03H3a2 2 0 1 1 0-4h.09A1.7 1.7 0 0 0 4.7 8.9a1.7 1.7 0 0 0-.34-1.87l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06A1.7 1.7 0 0 0 9 4.6a1.7 1.7 0 0 0 1.03-1.56V3a2 2 0 1 1 4 0v.09a1.7 1.7 0 0 0 1.03 1.56 1.7 1.7 0 0 0 1.87-.34l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.7 1.7 0 0 0-.34 1.87V9a1.7 1.7 0 0 0 1.56 1.03H21a2 2 0 1 1 0 4h-.09a1.7 1.7 0 0 0-1.51 1.03z"></path></svg>';

  const TABS = [
    { id: 'today', label: 'Today', href: 'index.html' },
    { id: 'habits', label: 'Habits', href: 'habits.html' },
    { id: 'insights', label: 'Insights', href: 'insights.html' },
    { id: 'journal', label: 'Journal', href: 'journal.html' },
    { id: 'review', label: 'Review', href: 'review.html' }
  ];

  const ACTIVE = {
    today: 'today',
    habits: 'habits',
    habit: 'habits',
    library: 'habits',
    insights: 'insights',
    journal: 'journal',
    review: 'review'
  };

  function haptic() {
    const bridge = window.RitualAndroid;
    if (!bridge || typeof bridge.tap !== 'function') return;
    try { bridge.tap(); } catch (err) { /* feedback is optional */ }
  }

  /* ---------- Nav bar: blur + title on scroll ---------- */

  function setupNav() {
    document.querySelectorAll('.app-nav__btn').forEach(button => {
      if (!button.querySelector('svg')) button.innerHTML = GEAR;
    });

    const nav = document.querySelector('[data-app-nav]');
    if (!nav) return;

    let ticking = false;

    function sync() {
      const y = window.scrollY || document.documentElement.scrollTop || 0;
      nav.classList.toggle('is-scrolled', y > 4);
      nav.classList.toggle('is-collapsed', y > 34);
    }

    window.addEventListener('scroll', () => {
      if (ticking) return;
      ticking = true;
      window.requestAnimationFrame(() => {
        ticking = false;
        sync();
      });
    }, { passive: true });

    sync();

    if (page === 'habit') {
      const title = nav.querySelector('.app-nav__title');
      const nameEl = document.getElementById('detailName');
      if (title && nameEl) {
        const apply = () => {
          const value = (nameEl.textContent || '').trim();
          if (value && value !== '—') title.textContent = value;
        };
        apply();
        new MutationObserver(apply).observe(nameEl, {
          childList: true,
          characterData: true,
          subtree: true
        });
      }
    }
  }

  /* ---------- Bottom tab bar ---------- */

  function addTabBar() {
    const active = ACTIVE[page] || 'today';
    const nav = document.createElement('nav');
    nav.className = 'ios-tabbar';
    nav.setAttribute('aria-label', 'Primary');

    const inner = document.createElement('div');
    inner.className = 'ios-tabbar__inner';

    TABS.forEach(tab => {
      const link = document.createElement('a');
      link.className = 'ios-tab';
      link.href = tab.href;
      if (tab.id === active) link.setAttribute('aria-current', 'page');
      link.innerHTML = ICONS[tab.id] + '<span class="ios-tab__label">' + tab.label + '</span>';
      link.addEventListener('click', event => {
        haptic();
        if (tab.id === page) {
          event.preventDefault();
          window.scrollTo({ top: 0, behavior: reducedMotion ? 'auto' : 'smooth' });
        }
      });
      inner.appendChild(link);
    });

    nav.appendChild(inner);
    document.body.appendChild(nav);
  }

  /* ---------- Copy that should read like an app ---------- */

  function appCopy() {
    document.querySelectorAll('.footer__note').forEach(note => {
      if (!note.textContent || note.textContent.indexOf('browser') === -1) return;
      note.innerHTML = 'A quiet record, kept on this device. ' +
        '<button class="inline-link" type="button" data-open-settings>Settings</button>';
    });
  }

  function refineSettings() {
    const dialog = document.getElementById('settingsDialog');
    if (!dialog || dialog.dataset.iosRefined === 'true') return;
    dialog.dataset.iosRefined = 'true';

    const intro = dialog.querySelector('.dialog__intro');
    if (intro) intro.textContent = 'Everything lives locally on this device. No account, no cloud, no audience.';

    dialog.querySelectorAll('.data-action__copy p').forEach(copy => {
      copy.textContent = copy.textContent
        .replace('from this browser', 'from this device')
        .replace('in this browser', 'on this device');
    });

    const note = dialog.querySelector('.settings-note');
    if (note) {
      note.textContent = 'Stored privately on this device under ritual.v2. Clearing app data will remove it.';
    }
  }

  function watchSettings() {
    const observer = new MutationObserver(refineSettings);
    observer.observe(document.body, { childList: true });
  }

  /* ---------- Native backup export ---------- */

  function bridgeExport() {
    document.addEventListener('click', event => {
      const button = event.target.closest ? event.target.closest('#exportData') : null;
      if (!button) return;

      const bridge = window.RitualAndroid;
      if (!bridge || typeof bridge.saveBackup !== 'function') return;

      event.preventDefault();
      event.stopPropagation();

      const R = window.Ritual;
      if (!R) return;
      try {
        bridge.saveBackup(
          JSON.stringify(R.state, null, 2),
          'ritual-backup-' + R.todayISO() + '.json'
        );
      } catch (err) { /* the native picker handles failure feedback */ }
    }, true);
  }

  /* ---------- Haptics on primary touches ---------- */

  function touchFeedback() {
    document.addEventListener('pointerdown', event => {
      const target = event.target.closest ?
        event.target.closest('.ios-tab, .check, .week-day, .rating-btn, .mood-btn, .filter-chip, .add__btn, .habit') : null;
      if (!target || target.disabled) return;
      haptic();
    }, true);
  }

  document.documentElement.classList.add('is-app');
  setupNav();
  addTabBar();
  appCopy();
  watchSettings();
  bridgeExport();
  touchFeedback();
})();

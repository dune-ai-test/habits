/* =========================================================
   Ritual — Insights page
   ========================================================= */

(() => {
  'use strict';

  const R = window.Ritual;
  if (!R) return;

  const empty = document.getElementById('insightsEmpty');
  const content = document.getElementById('insightsContent');
  const statToday = document.getElementById('statToday');
  const statTodayNote = document.getElementById('statTodayNote');
  const statBest = document.getElementById('statBest');
  const statRate = document.getElementById('statRate');
  const statCheckins = document.getElementById('statCheckins');
  const heatSummary = document.getElementById('heatSummary');
  const insightsHeatmap = document.getElementById('insightsHeatmap');
  const heatCaption = document.getElementById('heatCaption');
  const weekChart = document.getElementById('weekChart');
  const weekSummary = document.getElementById('weekSummary');
  const perfectDays = document.getElementById('perfectDays');
  const rateList = document.getElementById('rateList');

  function renderStats() {
    const today = R.overallForDate(new Date());
    statToday.textContent = today.possible ? today.done + ' / ' + today.possible : '—';
    statTodayNote.textContent = today.possible
      ? today.pct + '% kept today'
      : 'Nothing scheduled';

    statBest.textContent = String(R.currentBest());

    const rate = R.overallRateForDays(30);
    statRate.textContent = rate.pct == null ? '—' : rate.pct + '%';

    statCheckins.textContent = String(R.totalCheckIns());
  }

  function renderHeatmap() {
    R.clear(insightsHeatmap);
    const data = R.buildOverallHeatmap(12);

    const chart = R.el('div', 'heatmap');
    const labels = R.el('div', 'heatmap__labels');
    R.DOW_ORDER.forEach((day, index) => {
      labels.appendChild(R.el('span', null, index % 2 === 0 ? R.DAY_SHORT[day] : ''));
    });

    const weeks = R.el('div', 'heatmap__weeks');
    let perfect = 0;

    data.cells.forEach(cell => {
      const node = R.el('span', 'heat-cell');
      if (cell.state === 'level') {
        node.dataset.level = String(cell.level);
        if (cell.possible && cell.done === cell.possible) perfect++;
      } else if (cell.state === 'off') {
        node.classList.add('is-off');
      } else if (cell.state === 'future') {
        node.classList.add('is-future');
      }
      if (cell.isToday) node.classList.add('is-today');

      let status;
      if (cell.state === 'future') status = 'upcoming';
      else if (cell.state === 'off') status = 'nothing scheduled';
      else status = cell.done + ' of ' + cell.possible + ' kept';
      node.title = R.fmtLong(cell.iso) + ' · ' + status;
      node.setAttribute('aria-hidden', 'true');
      weeks.appendChild(node);
    });

    chart.append(labels, weeks);
    const overall = R.overallRateForDays(84);
    const label = overall.pct == null
      ? 'Completion heatmap for the last twelve weeks. No scheduled days yet.'
      : 'Completion heatmap for the last twelve weeks. ' + overall.pct + ' percent overall, ' +
        perfect + ' perfect days.';
    chart.setAttribute('role', 'img');
    chart.setAttribute('aria-label', label);
    insightsHeatmap.appendChild(chart);

    heatSummary.textContent = overall.pct == null ? 'No data yet' : overall.pct + '% overall';
    heatCaption.textContent = R.fmtMonthDay(data.start) + ' — ' + R.fmtMonthDay(data.end) +
      ' · ' + perfect + ' perfect ' + (perfect === 1 ? 'day' : 'days') +
      ' · dashed days had nothing scheduled';
  }

  function renderWeek() {
    R.clear(weekChart);
    const days = R.weekChart();
    let done = 0;
    let possible = 0;

    days.forEach(day => {
      done += day.done;
      possible += day.possible;

      const col = R.el('div', 'week-col');
      if (day.isToday) col.classList.add('is-today');
      if (day.future) col.classList.add('is-future');
      if (!day.future && !day.possible) col.classList.add('is-off');
      col.title = R.fmtLong(day.iso) + ' · ' +
        (day.future ? 'upcoming' : day.possible ? day.pct + '% kept' : 'nothing scheduled');

      col.appendChild(R.el('span', 'week-col__val', day.future || day.pct == null ? '—' : day.pct + '%'));
      const track = R.el('span', 'week-col__track');
      const bar = R.el('span', 'week-col__bar');
      if (!day.future && day.pct != null) {
        bar.style.height = Math.max(day.pct, day.pct > 0 ? 2 : 0) + '%';
      } else {
        bar.style.height = '0%';
      }
      track.appendChild(bar);
      track.setAttribute('aria-hidden', 'true');
      col.append(track, R.el('span', 'week-col__day', day.letter));
      weekChart.appendChild(col);
    });

    weekChart.setAttribute('role', 'img');
    weekChart.setAttribute('aria-label', 'This week: ' + done + ' of ' + possible + ' scheduled check-ins kept.');
    weekSummary.textContent = possible ? done + ' / ' + possible + ' kept' : 'Nothing yet';
  }

  function renderRituals() {
    R.clear(rateList);
    const habits = R.activeHabits();

    habits.forEach(habit => {
      const rate = R.rateFor(habit, 30);
      const row = R.el('li', 'rate-row');

      const link = R.el('a', 'rate-name', habit.name);
      link.href = 'habit.html?id=' + encodeURIComponent(habit.id);

      const schedule = R.el('span', 'rate-schedule',
        R.daysLabel(habit) + ' · ' + R.currentStreak(habit) + 'd streak');

      const track = R.el('span', 'rate-track');
      const fill = R.el('span');
      fill.style.width = (rate.pct || 0) + '%';
      track.appendChild(fill);
      track.setAttribute('aria-hidden', 'true');

      row.append(
        link,
        schedule,
        track,
        R.el('span', 'rate-pct', rate.pct == null ? '—' : rate.pct + '%')
      );
      rateList.appendChild(row);
    });
  }

  function render() {
    if (!R.activeHabits().length) {
      empty.hidden = false;
      content.hidden = true;
      return;
    }
    empty.hidden = true;
    content.hidden = false;

    renderStats();
    renderHeatmap();
    renderWeek();
    perfectDays.textContent = String(R.perfectDays(30));
    renderRituals();
  }

  document.addEventListener('ritual:daychange', render);
  render();
})();

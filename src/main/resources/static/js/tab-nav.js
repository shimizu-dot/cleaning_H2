(function () {
  'use strict';

  var STORAGE_KEY = 'cleaning-tab';
  var DEFAULT_TAB = 'dashboard';
  var VALID_TABS = ['dashboard', 'tasks', 'results', 'register'];

  function showTab(tabId) {
    document.querySelectorAll('[data-tab]').forEach(function (btn) {
      var isActive = btn.dataset.tab === tabId;
      btn.classList.toggle('active', isActive);
      btn.setAttribute('aria-selected', String(isActive));
    });
    document.querySelectorAll('[data-tab-panel]').forEach(function (panel) {
      panel.hidden = panel.dataset.tabPanel !== tabId;
    });
    var menu = document.querySelector('.hamburger-menu');
    if (menu) { menu.removeAttribute('open'); }
    try { localStorage.setItem(STORAGE_KEY, tabId); } catch (_) {}
  }

  function init() {
    var initialTab = DEFAULT_TAB;
    try {
      var params = new URLSearchParams(window.location.search);
      var requestedTab = params.get('tab');
      if (VALID_TABS.indexOf(requestedTab) !== -1) {
        initialTab = requestedTab;
        localStorage.setItem(STORAGE_KEY, requestedTab);
      } else {
        var savedTab = localStorage.getItem(STORAGE_KEY);
        if (VALID_TABS.indexOf(savedTab) !== -1) {
          initialTab = savedTab;
        }
      }
    } catch (_) {}

    document.querySelectorAll('[data-tab]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        showTab(btn.dataset.tab);
      });
    });

    showTab(initialTab);
  }

  function initViewToggles() {
    document.querySelectorAll('[data-view-target]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var target = btn.dataset.viewTarget;
        var view   = btn.dataset.view;

        // ボタンのアクティブ状態を更新
        document.querySelectorAll('[data-view-target="' + target + '"]').forEach(function (b) {
          b.classList.toggle('is-active', b === btn);
        });

        // 対応するパネルの表示切替
        document.querySelectorAll('[data-view-panel^="' + target + '-"]').forEach(function (panel) {
          panel.hidden = panel.dataset.viewPanel !== target + '-' + view;
        });
      });
    });
  }

  function initCalendarFilters() {
    document.querySelectorAll('[data-calendar-filter-scope]').forEach(function (scope) {
      function applyFilter(mode) {
        if (mode === 'all') {
          scope.removeAttribute('data-calendar-filter-mode');
        } else {
          scope.setAttribute('data-calendar-filter-mode', mode);
        }

        scope.querySelectorAll('[data-calendar-filter-btn]').forEach(function (btn) {
          var isActive = btn.dataset.calendarFilterBtn === mode;
          btn.classList.toggle('is-active', isActive);
          btn.setAttribute('aria-pressed', String(isActive));
        });
      }

      scope.querySelectorAll('[data-calendar-filter-btn]').forEach(function (btn) {
        btn.addEventListener('click', function () {
          var nextMode = btn.dataset.calendarFilterBtn;
          var currentMode = scope.getAttribute('data-calendar-filter-mode') || 'all';
          applyFilter(currentMode === nextMode ? 'all' : nextMode);
        });
      });

      applyFilter(scope.getAttribute('data-calendar-filter-mode') || 'all');
    });
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', function () { init(); initViewToggles(); initCalendarFilters(); });
  } else {
    init();
    initViewToggles();
    initCalendarFilters();
  }
})();

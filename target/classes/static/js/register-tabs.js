(function () {
  'use strict';

  var STORAGE_KEY = 'cleaning-register-tab';
  var DEFAULT_TAB = 'site-form';

  function setActive(root, tabId) {
    var tabs = root.querySelectorAll('[data-register-tab]');
    var panels = root.querySelectorAll('[data-register-panel]');

    tabs.forEach(function (tab) {
      var isActive = tab.dataset.registerTab === tabId;
      tab.classList.toggle('is-active', isActive);
      tab.setAttribute('aria-selected', String(isActive));
      tab.tabIndex = isActive ? 0 : -1;
    });

    panels.forEach(function (panel) {
      panel.hidden = panel.dataset.registerPanel !== tabId;
    });

    try {
      localStorage.setItem(STORAGE_KEY, tabId);
    } catch (_) {}
  }

  function initRoot(root) {
    var tabs = Array.prototype.slice.call(root.querySelectorAll('[data-register-tab]'));
    if (!tabs.length) return;

    var initialTab = tabs[0].dataset.registerTab || DEFAULT_TAB;
    try {
      var params = new URLSearchParams(window.location.search);
      var requestedTab = params.get('registerTab');
      var savedTab = localStorage.getItem(STORAGE_KEY);
      var requestedExists = tabs.some(function (tab) {
        return tab.dataset.registerTab === requestedTab;
      });
      var savedExists = tabs.some(function (tab) {
        return tab.dataset.registerTab === savedTab;
      });

      if (requestedExists) {
        initialTab = requestedTab;
      } else if (savedExists) {
        initialTab = savedTab;
      }
    } catch (_) {}

    tabs.forEach(function (tab) {
      tab.addEventListener('click', function () {
        setActive(root, tab.dataset.registerTab);
      });
    });

    setActive(root, initialTab);
  }

  function init() {
    document.querySelectorAll('[data-register-tabs]').forEach(initRoot);
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();

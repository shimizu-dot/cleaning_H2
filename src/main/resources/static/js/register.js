(function () {
  'use strict';

  var countInput = document.getElementById('site-count');
  var section    = document.getElementById('site-names-section');
  var list       = document.getElementById('site-name-list');

  function updateFields(raw) {
    var n = Math.max(0, Math.min(parseInt(raw, 10) || 0, 50));
    var current = list.children.length;

    if (n > current) {
      for (var i = current + 1; i <= n; i++) {
        var row = document.createElement('div');
        row.className = 'member-name-row';
        row.innerHTML =
          '<span class="row-num">' + i + '</span>' +
          '<input type="text" name="siteNames" placeholder="例：本社 A サイト" autocomplete="off">';
        list.appendChild(row);
        row.querySelector('input').focus();
      }
    } else {
      while (list.children.length > n) {
        list.removeChild(list.lastChild);
      }
    }

    section.hidden = n === 0;
  }

  if (countInput) {
    countInput.addEventListener('input', function () {
      updateFields(this.value);
    });
  }
})();

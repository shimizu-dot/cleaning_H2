(function () {
  const root = document.body;
  const button = document.querySelector("[data-theme-toggle]");

  if (!button || !root) {
    return;
  }

  const systemPrefersDark = window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches;
  const initialTheme = root.dataset.theme || (systemPrefersDark ? "dark" : "light");
  const saveUrl = root.dataset.themeSaveUrl || "";
  const csrfToken = document.querySelector('meta[name="_csrf"]')?.content || "";
  const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content || "X-CSRF-TOKEN";

  function getLabels() {
    return root.dataset.lang === "en"
      ? { dark: "Dark Mode", light: "Light Mode" }
      : { dark: "ダークモード", light: "ライトモード" };
  }

  function applyTheme(theme) {
    root.dataset.theme = theme;
    const isDark = theme === "dark";
    button.classList.toggle("is-active", isDark);
    button.setAttribute("aria-pressed", String(isDark));
    const labels = getLabels();
    button.setAttribute("aria-label", isDark ? labels.light : labels.dark);
    button.setAttribute("title", isDark ? labels.light : labels.dark);
    button.innerHTML = `<span class="theme-icon" aria-hidden="true">${isDark ? "☀" : "☾"}</span>`;
  }

  async function persistTheme(theme) {
    if (!saveUrl) {
      return;
    }

    const body = new URLSearchParams();
    body.set("themeMode", theme);

    const response = await fetch(saveUrl, {
      method: "POST",
      credentials: "same-origin",
      headers: {
        [csrfHeader]: csrfToken,
        "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8"
      },
      body: body.toString()
    });

    if (!response.ok) {
      throw new Error("Failed to save theme");
    }
  }

  applyTheme(initialTheme);

  button.addEventListener("click", async () => {
    const previousTheme = root.dataset.theme || initialTheme;
    const nextTheme = root.dataset.theme === "dark" ? "light" : "dark";
    applyTheme(nextTheme);
    try {
      await persistTheme(nextTheme);
    } catch (error) {
      applyTheme(previousTheme);
      console.error(error);
    }
  });

  window.addEventListener("cleaning-languagechange", () => {
    applyTheme(root.dataset.theme || initialTheme);
  });
})();

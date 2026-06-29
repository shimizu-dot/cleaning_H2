(function () {
  const root = document.body;
  const button = document.querySelector("[data-locale-toggle]");

  if (!button || !root) {
    return;
  }

  const saveUrl = root.dataset.languageSaveUrl || "";
  const csrfToken = document.querySelector('meta[name="_csrf"]')?.content || "";
  const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content || "X-CSRF-TOKEN";

  // ── 翻訳辞書 ─────────────────────────────────────────────────────────────
  // ルール:
  //   - キーは data-i18n / data-i18n-placeholder 属性で参照する
  //   - サーバー生成の動的文字列（件数・日付を含む複合文字列、フラッシュメッセージ等）は
  //     このファイルでは扱わない → 今後サーバーサイド i18n へ移行する際の境界線
  //   - "cycle_*" キー: value 属性はDBに日本語で保存されるため変更しない。
  //     テキストコンテンツのみ翻訳する。
  //   - "dow_*" キー: カレンダーセルの曜日ラベル（Java 側が secondaryKey を付与）
  const translations = {
    ja: {
      // ── ブランド ──────────────────────────────────────────────
      brand_kicker: "Cleaning Control",
      locale_button: "EN",
      app_title: "お掃除管理システム",

      // ── ナビ ──────────────────────────────────────────────────
      nav_dashboard: "ダッシュボード",
      nav_tasks: "当番・計画",
      nav_results: "実施記録",
      nav_register: "新規登録",

      // ── ダッシュボード ────────────────────────────────────────
      eyebrow: "Prototype Dashboard",
      site_list_label: "対象サイト",
      today_progress: "今日の進捗",
      today_work: "今日の作業",
      overview_plan: "清掃計画",
      overview_task: "当番",
      overview_status: "実施状況",
      published: "PUBLISHED",

      // ── メンバー ──────────────────────────────────────────────
      member_label: "メンバー登録",
      member_subtitle: "全員参加型",
      member_none: "まだ登録されていません",
      check_auto: "自動割り当て",
      check_manual: "手動変更",
      check_report: "実施報告",
      check_export: "結果表出力",

      // ── 清掃計画パネル ────────────────────────────────────────
      plan_label: "サイト別清掃計画",
      plan_title: "計画の作成と結果表を中心に運用",

      // ── カレンダー ────────────────────────────────────────────
      calendar_weekly_label: "週単位",
      calendar_monthly_label: "月単位",
      calendar_yearly_label: "年単位",
      calendar_weekly_note: "開始日を起点に、1 週間の決定事項を表示します。",
      calendar_monthly_note: "開始日が属する月のカレンダーで決定事項を表示します。",
      calendar_yearly_note: "開始日が属する年の月一覧で決定事項を表示します。",
      calendar_empty: "まだ清掃計画がありません。",
      calendar_decision: "決定",
      calendar_filter_done: "実施済み",
      calendar_filter_pending: "未実施",
      calendar_done: "実施済み",
      calendar_pending: "未実施",

      // ── 曜日（カレンダーセル secondary） ─────────────────────
      dow_mon: "月",
      dow_tue: "火",
      dow_wed: "水",
      dow_thu: "木",
      dow_fri: "金",
      dow_sat: "土",
      dow_sun: "日",

      // ── 周期値（select option のテキスト。value はDB保存値なので変更不可）──
      cycle_daily:         "毎日",
      cycle_weekly:        "毎週",
      cycle_weekly_twice:  "週2回",
      cycle_weekly_three:  "週3回",
      cycle_monthly:       "毎月",
      cycle_monthly_twice: "月2回",
      cycle_monthly_three: "月3回",
      cycle_yearly:        "毎年",
      cycle_yearly_twice:  "年2回",
      cycle_yearly_three:  "年3回",
      cycle_yearly_four:   "年4回",
      cycle_as_needed:     "随時",
      cycle_temporary:     "臨時",

      // ── 計画周期ラベル ────────────────────────────────────────
      plan_weekly: "週単位",
      plan_monthly: "月単位",
      plan_other: "その他",

      // ── 当番割り当て ──────────────────────────────────────────
      assignment_label: "清掃項目管理 / 清掃当番割り当て",
      assignment_title: "サイトごとに項目を分け、担当を回す",
      assignment_auto: "AUTO",
      assignment_manual: "手動",
      auto_assign_button: "AUTO",
      auto_assign_note: "AUTO を押すと担当者を一括で振り分け、あとから各項目で手動変更できます。",
      auto_manual: "AUTO + MANUAL",

      // ── テーブルヘッダー ──────────────────────────────────────
      table_item: "項目",
      table_cycle: "周期",
      table_date: "実施日",
      table_assignee: "担当",
      table_method: "割当方法",
      table_status: "状態",
      table_comment: "コメント",

      // ── ステータス ────────────────────────────────────────────
      status_done: "完了",
      status_pending: "未実施",

      // ── ボタン・アクション ────────────────────────────────────
      complete_button: "完了",
      change_button: "変更",
      update_button: "更新",
      delete_button: "削除",
      logout_button: "ログアウト",

      // ── インプット ────────────────────────────────────────────
      member_unregistered: "メンバー未登録",
      unset: "未設定",
      placeholder_note: "メモ（任意）",

      // ── 当番表 ────────────────────────────────────────────────
      schedule_current_site: "当番表 — 現サイト",
      assignee_label: "担当者",

      // ── 実施記録 ──────────────────────────────────────────────
      result_label: "実施状況確認",
      result_title: "完了・未完了をすぐ見分ける",
      timeline_label: "操作ログ",
      timeline_title: "誰がいつ動いたかを追える",

      // ── 新規登録タブ ──────────────────────────────────────────
      // サイト
      site_form_label: "サイト管理",
      site_form_title: "サイトを追加・編集・削除する",
      site_name_label: "サイト名",
      site_save: "登録する",
      site_count_label: "初期サイト数（任意）",
      site_count_note: "0 のままでも登録できます。サイトは後から追加できます。",
      site_manage_label: "サイト管理",
      site_manage_title: "登録済みサイトを編集・削除する",
      // メンバー
      member_form_label: "メンバー管理",
      member_form_title: "メンバーを追加・編集・削除する",
      member_name_label: "メンバー名",
      member_save: "登録する",
      member_manage_label: "メンバー管理",
      member_manage_title: "担当者名を更新・削除する",
      // 清掃項目
      item_form_label: "清掃項目登録",
      item_form_title: "選択中サイトに項目を追加する",
      item_name_label: "項目名",
      item_cycle_label: "頻度",
      item_save: "登録する",
      item_manage_label: "清掃項目管理",
      item_manage_title: "項目を追加・更新・削除する",
      // 清掃計画
      plan_form_label: "清掃計画作成",
      plan_form_title: "週単位か月単位を選ぶ",
      plan_period_label: "計画周期",
      plan_note: "担当者は清掃項目ごとに設定します。開始日は登録日を使います。",
      plan_save: "登録する",
      plan_manage_label: "清掃計画管理",
      plan_manage_title: "週・月・年のカレンダーで決定事項を表示する",
      plan_manage_all_label: "全サイト",
      plan_manage_all_title: "サイトごとの清掃計画を一覧とカレンダーで確認する",
      plan_manage_all_note: "サイトごとの項目一覧と、実施済みが分かるカレンダーをまとめて表示します。",
      plan_manage_all_empty: "サイトがありません。",
      plan_manage_all_no_items: "清掃項目がありません。",
      plan_manage_all_plan_label: "計画周期",

      // ── トップページ ──────────────────────────────────────────
      registered_sites: "登録済みサイト",
      top_site_count_suffix: "サイト",
      open_dashboard: "ダッシュボードを開く →"
    },

    en: {
      // ── Brand ─────────────────────────────────────────────────
      brand_kicker: "Cleaning Control",
      locale_button: "JP",
      app_title: "Cleaning Management System",

      // ── Nav ───────────────────────────────────────────────────
      nav_dashboard: "Dashboard",
      nav_tasks: "Tasks & Plans",
      nav_results: "Results",
      nav_register: "Register",

      // ── Dashboard ─────────────────────────────────────────────
      eyebrow: "Prototype Dashboard",
      site_list_label: "Selected Site",
      today_progress: "Today's Progress",
      today_work: "Today's Work",
      overview_plan: "Cleaning Plan",
      overview_task: "Shift",
      overview_status: "Status",
      published: "PUBLISHED",

      // ── Members ───────────────────────────────────────────────
      member_label: "Member Registration",
      member_subtitle: "All Members Participate",
      member_none: "No members registered",
      check_auto: "Auto assignment",
      check_manual: "Manual change",
      check_report: "Execution report",
      check_export: "Result sheet output",

      // ── Plan panel ────────────────────────────────────────────
      plan_label: "Site Cleaning Plans",
      plan_title: "Plan creation and result sheets are the core",

      // ── Calendar ──────────────────────────────────────────────
      calendar_weekly_label: "Weekly",
      calendar_monthly_label: "Monthly",
      calendar_yearly_label: "Yearly",
      calendar_weekly_note: "Show decided items for the week starting from the selected date.",
      calendar_monthly_note: "Show decided items in the month containing the selected date.",
      calendar_yearly_note: "Show decided items in the year containing the selected date.",
      calendar_empty: "No cleaning plans yet.",
      calendar_decision: "Decision",
      calendar_filter_done: "Done",
      calendar_filter_pending: "Pending",
      calendar_done: "Done",
      calendar_pending: "Pending",

      // ── Day of week (calendar cell secondary) ─────────────────
      dow_mon: "Mon",
      dow_tue: "Tue",
      dow_wed: "Wed",
      dow_thu: "Thu",
      dow_fri: "Fri",
      dow_sat: "Sat",
      dow_sun: "Sun",

      // ── Cycle values (option text only; value = DB key, unchanged) ──
      cycle_daily:         "Daily",
      cycle_weekly:        "Weekly",
      cycle_weekly_twice:  "Twice/week",
      cycle_weekly_three:  "3×/week",
      cycle_monthly:       "Monthly",
      cycle_monthly_twice: "Twice/month",
      cycle_monthly_three: "3×/month",
      cycle_yearly:        "Annually",
      cycle_yearly_twice:  "Twice/year",
      cycle_yearly_three:  "3×/year",
      cycle_yearly_four:   "4×/year",
      cycle_as_needed:     "As needed",
      cycle_temporary:     "Temporary",

      // ── Period type labels ────────────────────────────────────
      plan_weekly: "Weekly",
      plan_monthly: "Monthly",
      plan_other: "Other",

      // ── Assignment ────────────────────────────────────────────
      assignment_label: "Cleaning Item Management / Shift Assignment",
      assignment_title: "Split items by site and rotate the assignments",
      assignment_auto: "AUTO",
      assignment_manual: "Manual",
      auto_assign_button: "AUTO",
      auto_assign_note: "Press AUTO to assign assignees in bulk, then change each item manually.",
      auto_manual: "AUTO + MANUAL",

      // ── Table headers ─────────────────────────────────────────
      table_item: "Item",
      table_cycle: "Cycle",
      table_date: "Date",
      table_assignee: "Assignee",
      table_method: "Method",
      table_status: "Status",
      table_comment: "Comment",

      // ── Status ────────────────────────────────────────────────
      status_done: "Done",
      status_pending: "Pending",

      // ── Buttons / actions ─────────────────────────────────────
      complete_button: "Complete",
      change_button: "Change",
      update_button: "Update",
      delete_button: "Delete",
      logout_button: "Logout",

      // ── Inputs ───────────────────────────────────────────────
      member_unregistered: "No members",
      unset: "Unset",
      placeholder_note: "Note (optional)",

      // ── Schedule ──────────────────────────────────────────────
      schedule_current_site: "Schedule — This Site",
      assignee_label: "Assignee",

      // ── Results ───────────────────────────────────────────────
      result_label: "Execution Status",
      result_title: "See completed and pending work quickly",
      timeline_label: "Activity Log",
      timeline_title: "See who did what and when",

      // ── Register tab ──────────────────────────────────────────
      // Site
      site_form_label: "Site Management",
      site_form_title: "Add, edit, or delete sites",
      site_name_label: "Site name",
      site_save: "Save",
      site_count_label: "Initial site count (optional)",
      site_count_note: "You can register with 0 sites and add them later.",
      site_manage_label: "Site Management",
      site_manage_title: "Edit or delete registered sites",
      // Member
      member_form_label: "Member Management",
      member_form_title: "Add, edit, or delete members",
      member_name_label: "Member name",
      member_save: "Save",
      member_manage_label: "Member Management",
      member_manage_title: "Update or remove assignees",
      // Item
      item_form_label: "Cleaning Item Registration",
      item_form_title: "Add an item to the selected site",
      item_name_label: "Item name",
      item_cycle_label: "Frequency",
      item_save: "Save",
      item_manage_label: "Cleaning Item Management",
      item_manage_title: "Add, update, or delete items",
      // Plan
      plan_form_label: "Cleaning Plan Creation",
      plan_form_title: "Choose weekly or monthly",
      plan_period_label: "Plan cycle",
      plan_note: "Assignees are set per cleaning item. Start date uses today.",
      plan_save: "Save",
      plan_manage_label: "Cleaning Plan Management",
      plan_manage_title: "Show decided items as weekly, monthly, and yearly calendars",
      plan_manage_all_label: "All Sites",
      plan_manage_all_title: "Review each site's plan in a list and calendar",
      plan_manage_all_note: "Shows each site's item list together with calendars that make completed work easy to spot.",
      plan_manage_all_empty: "No sites yet.",
      plan_manage_all_no_items: "No cleaning items.",
      plan_manage_all_plan_label: "Plan cycle",

      // ── Top page ──────────────────────────────────────────────
      registered_sites: "Registered Sites",
      top_site_count_suffix: "site(s)",
      open_dashboard: "Open Dashboard →"
    }
  };

  // ── 言語を適用する ──────────────────────────────────────────────────────
  function applyLanguage(lang) {
    const dictionary = translations[lang] || translations.ja;
    root.dataset.lang = lang;
    document.documentElement.lang = lang;

    // textContent を翻訳
    document.querySelectorAll("[data-i18n]").forEach((node) => {
      const key = node.getAttribute("data-i18n");
      const value = dictionary[key];
      if (value !== undefined) {
        node.textContent = value;
      }
    });

    // input[value] を翻訳
    document.querySelectorAll("[data-i18n-value]").forEach((node) => {
      const key = node.getAttribute("data-i18n-value");
      const value = dictionary[key];
      if (value !== undefined) {
        node.value = value;
      }
    });

    // placeholder を翻訳
    document.querySelectorAll("[data-i18n-placeholder]").forEach((node) => {
      const key = node.getAttribute("data-i18n-placeholder");
      const value = dictionary[key];
      if (value !== undefined) {
        node.placeholder = value;
      }
    });

    const siteName = document.querySelector("h1")?.textContent?.trim() || "";
    document.title = siteName ? `${siteName} | ${dictionary.app_title}` : dictionary.app_title;
    button.classList.toggle("is-active", lang === "en");
    button.setAttribute("aria-pressed", String(lang === "en"));
    button.textContent = dictionary.locale_button;
    window.dispatchEvent(new Event("cleaning-languagechange"));
  }

  // ── 言語設定をサーバーに保存する ────────────────────────────────────────
  async function persistLanguage(lang) {
    if (!saveUrl) {
      return;
    }

    const body = new URLSearchParams();
    body.set("languageCode", lang);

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
      throw new Error("Failed to save language");
    }
  }

  const systemLang = navigator.language && navigator.language.toLowerCase().startsWith("en") ? "en" : "ja";
  const initialLang = root.dataset.lang || systemLang;

  applyLanguage(initialLang);

  button.addEventListener("click", async () => {
    const previousLang = root.dataset.lang || initialLang;
    const nextLang = root.dataset.lang === "en" ? "ja" : "en";
    applyLanguage(nextLang);
    try {
      await persistLanguage(nextLang);
    } catch (error) {
      applyLanguage(previousLang);
      console.error(error);
    }
  });
})();

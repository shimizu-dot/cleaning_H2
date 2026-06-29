package com.example.clean.web;

import com.example.clean.domain.Contractor;
import com.example.clean.domain.CleaningItem;
import com.example.clean.domain.CleaningPlan;
import com.example.clean.domain.CleaningResult;
import com.example.clean.domain.Member;
import com.example.clean.domain.Site;
import com.example.clean.mapper.CleaningItemMapper;
import com.example.clean.mapper.CleaningPlanMapper;
import com.example.clean.mapper.CleaningResultMapper;
import com.example.clean.mapper.ContractorMapper;
import com.example.clean.mapper.MemberMapper;
import com.example.clean.mapper.SiteMapper;
import com.example.clean.security.ContractorUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Controller
public class CleaningDashboardController {

    private final ContractorMapper contractorMapper;
    private final SiteMapper siteMapper;
    private final MemberMapper memberMapper;
    private final CleaningItemMapper cleaningItemMapper;
    private final CleaningPlanMapper cleaningPlanMapper;
    private final CleaningResultMapper cleaningResultMapper;
    private final PasswordEncoder passwordEncoder;

    public CleaningDashboardController(
            ContractorMapper contractorMapper,
            SiteMapper siteMapper,
            MemberMapper memberMapper,
            CleaningItemMapper cleaningItemMapper,
            CleaningPlanMapper cleaningPlanMapper,
            CleaningResultMapper cleaningResultMapper,
            PasswordEncoder passwordEncoder) {
        this.contractorMapper = contractorMapper;
        this.siteMapper = siteMapper;
        this.memberMapper = memberMapper;
        this.cleaningItemMapper = cleaningItemMapper;
        this.cleaningPlanMapper = cleaningPlanMapper;
        this.cleaningResultMapper = cleaningResultMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/")
    public String root() {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginForm() {
        return "login";
    }

    // ─── 登録フォーム ────────────────────────────────────
    @GetMapping("/register")
    public String registerForm() {
        return "register";
    }

    @PostMapping("/register")
    public String registerSubmit(
            @RequestParam String contractorName,
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam(required = false) List<String> siteNames,
            Model model) {

        if (contractorName.isBlank() || username.isBlank() || password.isBlank()) {
            model.addAttribute("error", "すべての項目を入力してください");
            return "register";
        }

        if (contractorMapper.findByUsername(username) != null) {
            model.addAttribute("error", "そのユーザー名はすでに使用されています");
            return "register";
        }

        var names = siteNames == null ? List.<String>of()
                : siteNames.stream().filter(s -> s != null && !s.isBlank()).toList();

        var contractor = new Contractor();
        contractor.setName(contractorName);
        contractor.setUsername(username);
        contractor.setPasswordHash(passwordEncoder.encode(password));
        contractorMapper.insert(contractor);

        int order = 0;
        for (String name : names) {
            var site = new Site();
            site.setContractorId(contractor.getId());
            site.setName(name);
            site.setSortOrder(order++);
            siteMapper.insert(site);
        }

        return "redirect:/login?registered";
    }

    // ─── ログイン後のポータルリダイレクト ─────────────────
    @GetMapping("/portal")
    public String portalRedirect(@AuthenticationPrincipal ContractorUserDetails principal) {
        var siteList = siteMapper.findByContractorId(principal.getContractorId());
        if (siteList.isEmpty()) {
            return "redirect:/portal/" + principal.getContractorId();
        }
        return "redirect:/portal/" + principal.getContractorId() + "/site/" + siteList.getFirst().getId() + "?tab=dashboard";
    }

    // ─── サブスク契約者ポータル（サイト一覧）─────────────
    @GetMapping("/portal/{contractorId}")
    public String portal(
            @PathVariable long contractorId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            Model model) {

        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }

        var contractor = contractorMapper.findById(contractorId);
        var siteList = siteMapper.findByContractorId(contractorId);
        var siteRows = siteList.stream()
                .map(site -> new SiteRow(site.getId(), site.getName()))
                .toList();
        addPreferenceAttributes(model, contractor);
        model.addAttribute("contractorId", contractorId);
        model.addAttribute("contractorName", contractor == null ? "登録済みサイト" : contractor.getName());
        model.addAttribute("siteList", siteList);
        model.addAttribute("siteRows", siteRows);
        return "top";
    }

    // ─── サイトダッシュボード ─────────────────────────────
    @GetMapping("/portal/{contractorId}/site/{siteId}")
    public String siteDashboard(
            @PathVariable long contractorId,
            @PathVariable long siteId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            Model model) {

        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }

        var contractor = contractorMapper.findById(contractorId);
        var site = siteMapper.findByIdAndContractorId(siteId, contractorId);
        if (contractor == null || site == null) return "redirect:/portal/" + contractorId;

        addPreferenceAttributes(model, contractor);
        var siteList = siteMapper.findByContractorId(contractorId);
        var chips = siteList.stream()
                .map(s -> new SiteChip(s.getId(), s.getName(), s.getId() == siteId, contractorId))
                .toList();
        var members = memberMapper.findBySiteId(siteId);
        var items = cleaningItemMapper.findBySiteId(siteId);
        var plans = cleaningPlanMapper.findBySiteId(siteId);
        var siteManageRows = siteList.stream()
                .map(rowSite -> {
                    var siteMembers = memberMapper.findBySiteId(rowSite.getId());
                    var siteItems = cleaningItemMapper.findBySiteId(rowSite.getId());
                    var sitePlans = cleaningPlanMapper.findBySiteId(rowSite.getId());
                    return new SiteManageRow(
                            rowSite.getId(),
                            rowSite.getName(),
                            siteMembers.size(),
                            siteItems.size(),
                            formatPlanUnitLabel(sitePlans));
                })
                .toList();
        var memberById = members.stream().collect(Collectors.toMap(Member::getId, Member::getName, (a, b) -> a));
        var memberOptions = members.stream()
                .map(m -> new SelectOption(m.getId(), m.getName()))
                .toList();
        var memberRows = members.stream()
                .map(member -> new MemberRow(member.getId(), member.getName()))
                .toList();
        var itemRows = items.stream()
                .map(item -> new ItemRow(
                        item.getId(),
                        item.getName(),
                        item.getCycle(),
                        item.getComment(),
                        item.getAssigneeMemberId(),
                        item.getAssigneeMemberId() == null ? "未設定" : memberById.getOrDefault(item.getAssigneeMemberId(), "未設定"),
                        formatAssignmentMethodLabel(item.getAssignmentMethod())))
                .toList();
        var planRows = plans.stream()
                .map(plan -> new PlanRow(
                        plan.getId(),
                        plan.getPeriodType(),
                        formatPeriodTypeLabel(plan.getPeriodType()),
                        plan.getStartDate()))
                .toList();
        var rawResults = cleaningResultMapper.findBySiteId(siteId);
        var planCalendarSections = buildPlanCalendarSections(plans, items, rawResults);
        var taskCards = items.stream()
                .map(item -> new TaskCard(
                        item.getName(),
                        item.getCycle(),
                        item.getAssigneeMemberId() == null ? "未設定" : memberById.getOrDefault(item.getAssigneeMemberId(), "未設定"),
                        formatAssignmentMethodLabel(item.getAssignmentMethod()),
                        "登録済み"))
                .toList();
        var planCards = plans.stream()
                .map(plan -> new PlanCard(
                        formatPeriodTypeLabel(plan.getPeriodType()) + "の計画",
                        plan.getPeriodType(),
                        plan.getStartDate(),
                        "登録済み",
                        formatPeriodTypeLabel(plan.getPeriodType()) + "で運用"))
                .toList();

        model.addAttribute("contractorId", contractorId);
        model.addAttribute("siteId", siteId);
        model.addAttribute("siteName", site.getName());
        model.addAttribute("contractorName", contractor.getName());
        model.addAttribute("sites", chips);
        model.addAttribute("memberOptions", memberOptions);
        model.addAttribute("siteRows", siteManageRows);
        model.addAttribute("members", members);
        model.addAttribute("memberRows", memberRows);
        model.addAttribute("itemRows", itemRows);
        model.addAttribute("planRows", planRows);
        model.addAttribute("planCalendarSections", planCalendarSections);
        model.addAttribute("memberCount", members.size());
        model.addAttribute("itemCount", items.size());
        model.addAttribute("planCount", plans.size());

        model.addAttribute("stats", List.of(
                new StatCard("清掃項目", String.valueOf(items.size()), items.isEmpty() ? "まだ登録がありません" : "登録済みの項目です"),
                new StatCard("参加メンバー", String.valueOf(members.size()), members.isEmpty() ? "まだ登録がありません" : "担当者候補です"),
                new StatCard("清掃計画", String.valueOf(plans.size()), plans.isEmpty() ? "週単位 / 月単位の計画を作成してください" : "最新の計画を確認できます"),
                new StatCard("対象サイト", String.valueOf(siteList.size()), "選択中: " + site.getName())
        ));
        model.addAttribute("plans", planCards);
        model.addAttribute("tasks", taskCards);
        var results = rawResults.stream()
                .map(r -> new ResultRow(
                        r.getItemName(),
                        r.getAssigneeName() != null ? r.getAssigneeName() : "—",
                        r.getExecutedDate(),
                        r.getCreatedAt() != null
                                ? r.getCreatedAt().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")) : "",
                        "完了",
                        r.getNote() != null ? r.getNote() : ""))
                .toList();
        model.addAttribute("results", results);
        model.addAttribute("timeline", List.<TimelineEntry>of());
        model.addAttribute("summaryPlan", plans.isEmpty() ? "未作成" : planCards.getFirst().name() + " / " + planCards.getFirst().periodType());
        model.addAttribute("summaryTask", items.isEmpty() ? "未登録" : taskCards.getFirst().itemName() + " / " + taskCards.getFirst().assignee());
        model.addAttribute("summaryResult", members.isEmpty() ? "メンバー未登録" : members.size() + "名登録済み");
        var todayTasks = buildTodayTasks(plans, items, memberById, rawResults);
        long todayDoneCount = todayTasks.stream().filter(TodayTask::done).count();
        boolean todayAllDone = !todayTasks.isEmpty() && todayDoneCount == todayTasks.size();
        model.addAttribute("todayTasks", todayTasks);
        model.addAttribute("todayDoneCount", todayDoneCount);
        model.addAttribute("todayAllDone", todayAllDone);
        model.addAttribute("progressLabel", todayTasks.isEmpty()
                ? "今日の予定なし"
                : todayDoneCount + " / " + todayTasks.size() + " 件完了");
        model.addAttribute("progressNote", todayTasks.isEmpty()
                ? (plans.isEmpty() ? "清掃計画を登録してください" : "今日は予定された清掃項目がありません")
                : (todayDoneCount == todayTasks.size() ? "すべて完了しています" : (todayTasks.size() - todayDoneCount) + " 件未実施です"));

        // ─── 当番表（現サイト）─────────────────────────────
        var siteScheduleSections = plans.stream()
                .map(plan -> new ScheduleSection(
                        plan.getPeriodType(),
                        formatPeriodTypeLabel(plan.getPeriodType()),
                        plan.getStartDate(),
                        items.stream()
                                .map(item -> new ScheduleItem(
                                        item.getName(),
                                        item.getCycle(),
                                        item.getComment() != null ? item.getComment() : "",
                                        item.getAssigneeMemberId() == null ? "未設定"
                                                : memberById.getOrDefault(item.getAssigneeMemberId(), "未設定")))
                                .toList()))
                .toList();

        model.addAttribute("siteScheduleSections", siteScheduleSections);
        model.addAttribute("allSiteViews", siteList.stream()
                .map(rowSite -> {
                    var rowItems = cleaningItemMapper.findBySiteId(rowSite.getId());
                    var rowPlans = cleaningPlanMapper.findBySiteId(rowSite.getId());
                    var rowResults = cleaningResultMapper.findBySiteId(rowSite.getId());
                    var rowMemberById = memberMapper.findBySiteId(rowSite.getId()).stream()
                            .collect(Collectors.toMap(Member::getId, Member::getName, (a, b) -> a));
                    var planLabel = rowPlans.isEmpty() ? "計画未登録"
                            : rowPlans.stream()
                                    .map(p -> formatPeriodTypeLabel(p.getPeriodType()))
                                    .distinct()
                                    .collect(Collectors.joining(" / "));
                    var allSiteItemRows = rowItems.stream()
                            .map(item -> new AllSiteItemRow(
                                    item.getName(),
                                    item.getCycle(),
                                    item.getComment() != null ? item.getComment() : "",
                                    item.getAssigneeMemberId() == null ? "未設定"
                                            : rowMemberById.getOrDefault(item.getAssigneeMemberId(), "未設定")))
                            .toList();
                    return new AllSitePlanView(
                            rowSite.getId(),
                            rowSite.getName(),
                            planLabel,
                            allSiteItemRows,
                            buildPlanCalendarSections(rowPlans, rowItems, rowResults));
                })
                .toList());

        return "index";
    }

    @PostMapping("/portal/{contractorId}/preferences/theme")
    @ResponseBody
    public ResponseEntity<Void> updateThemePreference(
            @PathVariable long contractorId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            @RequestParam String themeMode) {
        if (principal.getContractorId() != contractorId) {
            return ResponseEntity.status(403).build();
        }
        var normalizedTheme = normalizeThemeMode(themeMode);
        contractorMapper.updateThemeMode(contractorId, normalizedTheme);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/portal/{contractorId}/preferences/language")
    @ResponseBody
    public ResponseEntity<Void> updateLanguagePreference(
            @PathVariable long contractorId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            @RequestParam String languageCode) {
        if (principal.getContractorId() != contractorId) {
            return ResponseEntity.status(403).build();
        }
        var normalizedLanguage = normalizeLanguageCode(languageCode);
        contractorMapper.updateLanguageCode(contractorId, normalizedLanguage);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/portal/{contractorId}/sites")
    public String createSite(
            @PathVariable long contractorId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            @RequestParam String siteName,
            RedirectAttributes redirectAttributes) {
        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }
        if (siteName == null || siteName.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "サイト名を入力してください");
            return "redirect:/portal/" + contractorId + "?tab=register";
        }

        var site = new Site();
        site.setName(siteName.trim());
        site.setContractorId(contractorId);
        site.setSortOrder(siteMapper.findByContractorId(contractorId).size());
        siteMapper.insert(site);

        redirectAttributes.addFlashAttribute("message", "サイトを登録しました");
        return "redirect:/portal/" + contractorId + "/site/" + site.getId() + "?tab=register";
    }

    @PostMapping("/portal/{contractorId}/site/{siteId}/members")
    public String createMember(
            @PathVariable long contractorId,
            @PathVariable long siteId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            @RequestParam String memberName,
            RedirectAttributes redirectAttributes) {
        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }
        if (!siteExistsForContractor(contractorId, siteId)) {
            return "redirect:/portal/" + contractorId;
        }
        if (memberName == null || memberName.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "メンバー名を入力してください");
            return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
        }

        var member = new Member();
        member.setSiteId(siteId);
        member.setName(memberName.trim());
        member.setSortOrder(memberMapper.findBySiteId(siteId).size());
        memberMapper.insert(member);

        redirectAttributes.addFlashAttribute("message", "メンバーを登録しました");
        return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
    }

    @PostMapping("/portal/{contractorId}/site/{siteId}/items")
    public String createItem(
            @PathVariable long contractorId,
            @PathVariable long siteId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            @RequestParam String itemName,
            @RequestParam String cycle,
            @RequestParam(required = false) String comment,
            RedirectAttributes redirectAttributes) {
        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }
        if (!siteExistsForContractor(contractorId, siteId)) {
            return "redirect:/portal/" + contractorId;
        }
        if (itemName == null || itemName.isBlank() || cycle == null || cycle.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "項目名と頻度を入力してください");
            return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
        }

        var item = new CleaningItem();
        item.setSiteId(siteId);
        item.setName(itemName.trim());
        item.setCycle(cycle.trim());
        item.setComment(comment != null ? comment.trim() : null);
        item.setAssigneeMemberId(null);
        item.setAssignmentMethod("MANUAL");
        item.setSortOrder(cleaningItemMapper.findBySiteId(siteId).size());
        cleaningItemMapper.insert(item);

        redirectAttributes.addFlashAttribute("message", "清掃項目を登録しました");
        return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
    }

    @PostMapping("/portal/{contractorId}/site/{siteId}/items/{itemId}/complete")
    public String recordComplete(
            @PathVariable long contractorId,
            @PathVariable long siteId,
            @PathVariable long itemId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            @RequestParam String itemName,
            @RequestParam(required = false) String assigneeName,
            @RequestParam(required = false) String note,
            RedirectAttributes redirectAttributes) {
        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }
        if (!siteExistsForContractor(contractorId, siteId)) {
            return "redirect:/portal/" + contractorId;
        }
        var result = new CleaningResult();
        result.setSiteId(siteId);
        result.setCleaningItemId(itemId);
        result.setItemName(itemName);
        result.setAssigneeName(assigneeName != null && !assigneeName.isBlank() ? assigneeName : null);
        result.setExecutedDate(LocalDate.now());
        result.setNote(note != null && !note.isBlank() ? note.trim() : null);
        cleaningResultMapper.insert(result);

        redirectAttributes.addFlashAttribute("message", "「" + itemName + "」の実施を記録しました");
        return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=tasks";
    }

    @PostMapping("/portal/{contractorId}/site/{siteId}/plans")
    public String createPlan(
            @PathVariable long contractorId,
            @PathVariable long siteId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            @RequestParam String periodType,
            RedirectAttributes redirectAttributes) {
        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }
        if (!siteExistsForContractor(contractorId, siteId)) {
            return "redirect:/portal/" + contractorId;
        }
        if (!isValidPeriodType(periodType)) {
            redirectAttributes.addFlashAttribute("error", "週単位、月単位、年単位、その他から選択してください");
            return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
        }

        var existingPlans = cleaningPlanMapper.findBySiteId(siteId);
        if (existingPlans.isEmpty()) {
            var plan = new CleaningPlan();
            plan.setSiteId(siteId);
            plan.setPeriodType(periodType);
            plan.setStartDate(LocalDate.now());
            cleaningPlanMapper.insert(plan);
        } else {
            var first = existingPlans.get(0);
            cleaningPlanMapper.update(first.getId(), siteId, periodType, LocalDate.now());
            existingPlans.stream().skip(1).forEach(p -> cleaningPlanMapper.deleteById(p.getId(), siteId));
        }

        redirectAttributes.addFlashAttribute("message", "清掃計画を登録しました");
        return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
    }

    @PostMapping("/portal/{contractorId}/sites/{siteId}/update")
    public String updateSite(
            @PathVariable long contractorId,
            @PathVariable long siteId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            @RequestParam String siteName,
            RedirectAttributes redirectAttributes) {
        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }
        if (siteName == null || siteName.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "サイト名を入力してください");
            return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
        }
        if (siteMapper.updateName(siteId, contractorId, siteName.trim()) == 0) {
            redirectAttributes.addFlashAttribute("error", "サイトが見つかりません");
        } else {
            redirectAttributes.addFlashAttribute("message", "サイトを更新しました");
        }
        return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
    }

    @PostMapping("/portal/{contractorId}/sites/{siteId}/delete")
    public String deleteSite(
            @PathVariable long contractorId,
            @PathVariable long siteId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            RedirectAttributes redirectAttributes) {
        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }
        siteMapper.deleteById(siteId, contractorId);
        redirectAttributes.addFlashAttribute("message", "サイトを削除しました");
        return "redirect:/portal/" + contractorId;
    }

    @PostMapping("/portal/{contractorId}/site/{siteId}/members/{memberId}/update")
    public String updateMember(
            @PathVariable long contractorId,
            @PathVariable long siteId,
            @PathVariable long memberId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            @RequestParam String memberName,
            RedirectAttributes redirectAttributes) {
        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }
        if (!siteExistsForContractor(contractorId, siteId)) {
            return "redirect:/portal/" + contractorId;
        }
        if (memberName == null || memberName.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "メンバー名を入力してください");
            return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
        }
        if (memberMapper.updateName(memberId, siteId, memberName.trim()) == 0) {
            redirectAttributes.addFlashAttribute("error", "メンバーが見つかりません");
        } else {
            redirectAttributes.addFlashAttribute("message", "メンバーを更新しました");
        }
        return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
    }

    @PostMapping("/portal/{contractorId}/site/{siteId}/members/{memberId}/delete")
    public String deleteMember(
            @PathVariable long contractorId,
            @PathVariable long siteId,
            @PathVariable long memberId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            RedirectAttributes redirectAttributes) {
        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }
        memberMapper.deleteById(memberId, siteId);
        redirectAttributes.addFlashAttribute("message", "メンバーを削除しました");
        return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
    }

    @PostMapping("/portal/{contractorId}/site/{siteId}/items/{itemId}/update")
    public String updateItem(
            @PathVariable long contractorId,
            @PathVariable long siteId,
            @PathVariable long itemId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            @RequestParam String itemName,
            @RequestParam String cycle,
            @RequestParam(required = false) String comment,
            @RequestParam(required = false) Long assigneeMemberId,
            RedirectAttributes redirectAttributes) {
        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }
        if (!siteExistsForContractor(contractorId, siteId)) {
            return "redirect:/portal/" + contractorId;
        }
        if (itemName == null || itemName.isBlank() || cycle == null || cycle.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "項目名と頻度を入力してください");
            return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
        }
        if (assigneeMemberId != null && memberMapper.findByIdAndSiteId(assigneeMemberId, siteId) == null) {
            redirectAttributes.addFlashAttribute("error", "担当者を選択してください");
            return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
        }
        if (cleaningItemMapper.update(itemId, siteId, itemName.trim(), cycle.trim(), comment != null ? comment.trim() : null, assigneeMemberId, "MANUAL") == 0) {
            redirectAttributes.addFlashAttribute("error", "清掃項目が見つかりません");
        } else {
            redirectAttributes.addFlashAttribute("message", "清掃項目を更新しました");
        }
        return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
    }

    @PostMapping("/portal/{contractorId}/site/{siteId}/items/auto-assign")
    public String autoAssignItems(
            @PathVariable long contractorId,
            @PathVariable long siteId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            RedirectAttributes redirectAttributes) {
        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }
        if (!siteExistsForContractor(contractorId, siteId)) {
            return "redirect:/portal/" + contractorId;
        }

        var members = memberMapper.findBySiteId(siteId);
        var items = cleaningItemMapper.findBySiteId(siteId);
        if (members.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "先にメンバーを登録してください");
            return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
        }
        if (items.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "先に清掃項目を登録してください");
            return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
        }

        int memberCount = members.size();
        for (int i = 0; i < items.size(); i++) {
            var item = items.get(i);
            var member = members.get(i % memberCount);
            cleaningItemMapper.updateAssignment(item.getId(), siteId, member.getId(), "AUTO");
        }

        redirectAttributes.addFlashAttribute("message", "担当者を自動振り分けしました");
        return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=tasks";
    }

    @PostMapping("/portal/{contractorId}/site/{siteId}/items/{itemId}/assign")
    public String assignItem(
            @PathVariable long contractorId,
            @PathVariable long siteId,
            @PathVariable long itemId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            @RequestParam(required = false) Long assigneeMemberId,
            RedirectAttributes redirectAttributes) {
        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }
        if (!siteExistsForContractor(contractorId, siteId)) {
            return "redirect:/portal/" + contractorId;
        }
        if (assigneeMemberId != null && memberMapper.findByIdAndSiteId(assigneeMemberId, siteId) == null) {
            redirectAttributes.addFlashAttribute("error", "担当者が見つかりません");
            return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=tasks";
        }
        cleaningItemMapper.updateAssignment(itemId, siteId, assigneeMemberId, "MANUAL");
        redirectAttributes.addFlashAttribute("message", "担当者を変更しました");
        return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=tasks";
    }

    @PostMapping("/portal/{contractorId}/site/{siteId}/items/{itemId}/delete")
    public String deleteItem(
            @PathVariable long contractorId,
            @PathVariable long siteId,
            @PathVariable long itemId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            RedirectAttributes redirectAttributes) {
        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }
        cleaningItemMapper.deleteById(itemId, siteId);
        redirectAttributes.addFlashAttribute("message", "清掃項目を削除しました");
        return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
    }

    @PostMapping("/portal/{contractorId}/site/{siteId}/plans/{planId}/update")
    public String updatePlan(
            @PathVariable long contractorId,
            @PathVariable long siteId,
            @PathVariable long planId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            @RequestParam String periodType,
            @RequestParam LocalDate startDate,
            RedirectAttributes redirectAttributes) {
        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }
        if (!siteExistsForContractor(contractorId, siteId)) {
            return "redirect:/portal/" + contractorId;
        }
        if (!isValidPeriodType(periodType)) {
            redirectAttributes.addFlashAttribute("error", "週単位、月単位、年単位、その他から選択してください");
            return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
        }
        if (cleaningPlanMapper.update(planId, siteId, periodType, startDate) == 0) {
            redirectAttributes.addFlashAttribute("error", "清掃計画が見つかりません");
        } else {
            redirectAttributes.addFlashAttribute("message", "清掃計画を更新しました");
        }
        return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
    }

    @PostMapping("/portal/{contractorId}/site/{siteId}/plans/{planId}/delete")
    public String deletePlan(
            @PathVariable long contractorId,
            @PathVariable long siteId,
            @PathVariable long planId,
            @AuthenticationPrincipal ContractorUserDetails principal,
            RedirectAttributes redirectAttributes) {
        if (principal.getContractorId() != contractorId) {
            return "redirect:/portal/" + principal.getContractorId();
        }
        cleaningPlanMapper.deleteById(planId, siteId);
        redirectAttributes.addFlashAttribute("message", "清掃計画を削除しました");
        return "redirect:/portal/" + contractorId + "/site/" + siteId + "?tab=register";
    }

    private boolean siteExistsForContractor(long contractorId, long siteId) {
        return siteMapper.findByIdAndContractorId(siteId, contractorId) != null;
    }

    private boolean isValidPeriodType(String periodType) {
        return "WEEKLY".equals(periodType)
                || "MONTHLY".equals(periodType)
                || "YEARLY".equals(periodType)
                || "OTHER".equals(periodType);
    }

    private String formatPeriodTypeLabel(String periodType) {
        return switch (periodType) {
            case "WEEKLY" -> "週単位";
            case "MONTHLY" -> "月単位";
            case "YEARLY" -> "年単位";
            case "OTHER" -> "その他";
            default -> periodType;
        };
    }

    private String formatPlanUnitLabel(List<CleaningPlan> plans) {
        if (plans.isEmpty()) {
            return "未登録";
        }
        return plans.stream()
                .map(plan -> formatPeriodTypeLabel(plan.getPeriodType()))
                .distinct()
                .collect(Collectors.joining(" / "));
    }

    private List<PlanCalendarSection> buildPlanCalendarSections(List<CleaningPlan> plans, List<CleaningItem> items, List<CleaningResult> results) {
        return List.of(
                new PlanCalendarSection("WEEKLY",  "calendar_weekly_label",  "calendar_weekly_note",  "calendar_empty", buildPlanCalendarCards(plans, "WEEKLY",  items, results)),
                new PlanCalendarSection("MONTHLY", "calendar_monthly_label", "calendar_monthly_note", "calendar_empty", buildPlanCalendarCards(plans, "MONTHLY", items, results)),
                new PlanCalendarSection("YEARLY",  "calendar_yearly_label",  "calendar_yearly_note",  "calendar_empty", buildPlanCalendarCards(plans, "YEARLY",  items, results)));
    }

    private List<PlanCalendarCard> buildPlanCalendarCards(List<CleaningPlan> plans, String periodType, List<CleaningItem> items, List<CleaningResult> results) {
        return plans.stream()
                .filter(plan -> periodType.equals(plan.getPeriodType()))
                .map(plan -> buildPlanCalendarCard(plan, items, results))
                .toList();
    }

    private PlanCalendarCard buildPlanCalendarCard(CleaningPlan plan, List<CleaningItem> items, List<CleaningResult> results) {
        return switch (plan.getPeriodType()) {
            case "WEEKLY"  -> buildWeeklyCalendarCard(plan, items, results);
            case "MONTHLY" -> buildMonthlyCalendarCard(plan, items, results);
            case "YEARLY"  -> buildYearlyCalendarCard(plan, items, results);
            default        -> buildWeeklyCalendarCard(plan, items, results);
        };
    }

    private PlanCalendarCard buildWeeklyCalendarCard(CleaningPlan plan, List<CleaningItem> items, List<CleaningResult> results) {
        var start = plan.getStartDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        var end   = start.plusDays(6);

        var doneByName = results.stream().collect(
                Collectors.groupingBy(CleaningResult::getItemName,
                        Collectors.mapping(CleaningResult::getExecutedDate, Collectors.toSet())));

        Map<Integer, List<CellItem>> byDay = new HashMap<>();
        for (int i = 0; i < 7; i++) byDay.put(i, new ArrayList<>());
        for (var item : items) {
            var commentDays = parseDaysOfWeekFromComment(item.getComment());
            for (int idx : weeklyDayIndices(item.getCycle(), commentDays)) {
                var cellDate = start.plusDays(idx);
                boolean done = doneByName.getOrDefault(item.getName(), Set.of()).contains(cellDate);
                byDay.get(idx).add(new CellItem(item.getName(), done));
            }
        }

        var cells = new ArrayList<CalendarCell>(7);
        for (int i = 0; i < 7; i++) {
            var date = start.plusDays(i);
            var dow  = date.getDayOfWeek();
            cells.add(new CalendarCell(
                    String.valueOf(date.getDayOfMonth()),
                    formatDayOfWeekLabel(dow),
                    dowKey(dow),
                    date.equals(plan.getStartDate()),
                    false,
                    dow == DayOfWeek.SUNDAY,
                    List.copyOf(byDay.get(i))));
        }
        return new PlanCalendarCard(plan.getId(), plan.getPeriodType(),
                formatPeriodTypeLabel(plan.getPeriodType()), plan.getStartDate(),
                formatRangeLabel(start, end), "weekly", cells);
    }

    private PlanCalendarCard buildMonthlyCalendarCard(CleaningPlan plan, List<CleaningItem> items, List<CleaningResult> results) {
        var yearMonth = YearMonth.from(plan.getStartDate());
        var firstDay  = yearMonth.atDay(1);

        var doneByName = results.stream().collect(
                Collectors.groupingBy(CleaningResult::getItemName,
                        Collectors.mapping(CleaningResult::getExecutedDate, Collectors.toSet())));

        Map<Integer, List<CellItem>> byDom = new HashMap<>();
        for (int d = 1; d <= yearMonth.lengthOfMonth(); d++) byDom.put(d, new ArrayList<>());
        for (var item : items) {
            var commentDays = parseDaysOfWeekFromComment(item.getComment());
            for (int day : monthlyDayOfMonth(item.getCycle(), commentDays, yearMonth)) {
                if (byDom.containsKey(day)) {
                    var cellDate = yearMonth.atDay(day);
                    boolean done = doneByName.getOrDefault(item.getName(), Set.of()).contains(cellDate);
                    byDom.get(day).add(new CellItem(item.getName(), done));
                }
            }
        }

        var cells = new ArrayList<CalendarCell>(42);
        int leading = firstDay.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue();
        for (int i = 0; i < leading; i++) cells.add(new CalendarCell("", "", "", false, true, false, List.of()));
        for (int day = 1; day <= yearMonth.lengthOfMonth(); day++) {
            var date = yearMonth.atDay(day);
            var dow  = date.getDayOfWeek();
            cells.add(new CalendarCell(
                    String.valueOf(day),
                    formatDayOfWeekLabel(dow),
                    dowKey(dow),
                    date.equals(plan.getStartDate()),
                    false,
                    dow == DayOfWeek.SUNDAY,
                    List.copyOf(byDom.get(day))));
        }
        while (cells.size() < 42) cells.add(new CalendarCell("", "", "", false, true, false, List.of()));
        return new PlanCalendarCard(plan.getId(), plan.getPeriodType(),
                formatPeriodTypeLabel(plan.getPeriodType()), plan.getStartDate(),
                yearMonth.getYear() + "年" + yearMonth.getMonthValue() + "月", "monthly", cells);
    }

    private PlanCalendarCard buildYearlyCalendarCard(CleaningPlan plan, List<CleaningItem> items, List<CleaningResult> results) {
        var year = plan.getStartDate().getYear();

        var doneByName = results.stream()
                .filter(r -> r.getExecutedDate().getYear() == year)
                .collect(Collectors.groupingBy(CleaningResult::getItemName,
                        Collectors.mapping(r -> r.getExecutedDate().getMonthValue(), Collectors.toSet())));

        Map<Integer, List<CellItem>> byMonth = new HashMap<>();
        for (int m = 1; m <= 12; m++) byMonth.put(m, new ArrayList<>());
        for (var item : items) {
            for (int m : yearlyMonthIndices(item.getCycle(), plan.getStartDate())) {
                if (byMonth.containsKey(m)) {
                    boolean done = doneByName.getOrDefault(item.getName(), Set.of()).contains(m);
                    byMonth.get(m).add(new CellItem(item.getName(), done));
                }
            }
        }

        var cells = new ArrayList<CalendarCell>(12);
        for (int month = 1; month <= 12; month++) {
            cells.add(new CalendarCell(
                    month + "月",
                    year + "年",
                    "",
                    plan.getStartDate().getMonthValue() == month,
                    false,
                    false,
                    List.copyOf(byMonth.get(month))));
        }
        return new PlanCalendarCard(plan.getId(), plan.getPeriodType(),
                formatPeriodTypeLabel(plan.getPeriodType()), plan.getStartDate(),
                year + "年", "yearly", cells);
    }

    // ── コメントから曜日を抽出 (例: "火曜日", "月曜") ────────────
    private static final Pattern DOW_PATTERN = Pattern.compile("[月火水木金土日]曜日?");

    private List<DayOfWeek> parseDaysOfWeekFromComment(String comment) {
        if (comment == null || comment.isBlank()) return List.of();
        var result = new ArrayList<DayOfWeek>();
        var matcher = DOW_PATTERN.matcher(comment);
        while (matcher.find()) {
            DayOfWeek dow = switch (matcher.group().charAt(0)) {
                case '月' -> DayOfWeek.MONDAY;
                case '火' -> DayOfWeek.TUESDAY;
                case '水' -> DayOfWeek.WEDNESDAY;
                case '木' -> DayOfWeek.THURSDAY;
                case '金' -> DayOfWeek.FRIDAY;
                case '土' -> DayOfWeek.SATURDAY;
                case '日' -> DayOfWeek.SUNDAY;
                default   -> null;
            };
            if (dow != null && !result.contains(dow)) result.add(dow);
        }
        return result;
    }

    // ── 頻度 → 週カレンダー曜日インデックス (0=月…6=日) ──────────
    private Set<Integer> weeklyDayIndices(String cycle, List<DayOfWeek> commentDays) {
        if (!commentDays.isEmpty()) {
            // コメント指定曜日を優先 (MONDAY.getValue()=1 → index 0)
            return commentDays.stream().map(d -> d.getValue() - 1).collect(Collectors.toSet());
        }
        return switch (cycle == null ? "" : cycle) {
            case "毎日"  -> new HashSet<>(Set.of(0, 1, 2, 3, 4, 5, 6));
            case "毎週"  -> Set.of(0);
            case "週2回" -> Set.of(0, 3);
            case "週3回" -> Set.of(0, 2, 4);
            default      -> Set.of();
        };
    }

    // ── 頻度 → 月カレンダー日付セット ────────────────────────────
    private Set<Integer> monthlyDayOfMonth(String cycle, List<DayOfWeek> commentDays, YearMonth ym) {
        int len = ym.lengthOfMonth();
        if (!commentDays.isEmpty()) {
            var targetSet = new HashSet<>(commentDays);
            return switch (cycle == null ? "" : cycle) {
                case "毎日" -> IntStream.rangeClosed(1, len).boxed().collect(Collectors.toSet());
                // 週単位サイクル：月内で指定曜日が出現する全日
                case "毎週", "週2回", "週3回" -> {
                    var days = new HashSet<Integer>();
                    for (int d = 1; d <= len; d++)
                        if (targetSet.contains(ym.atDay(d).getDayOfWeek())) days.add(d);
                    yield days;
                }
                // 月単位サイクル：各指定曜日の月内初出日
                default -> {
                    var days = new HashSet<Integer>();
                    for (var target : commentDays) {
                        for (int d = 1; d <= len; d++) {
                            if (ym.atDay(d).getDayOfWeek() == target) { days.add(d); break; }
                        }
                    }
                    yield days;
                }
            };
        }
        return switch (cycle == null ? "" : cycle) {
            case "毎日" -> IntStream.rangeClosed(1, len).boxed().collect(Collectors.toSet());
            case "毎週" -> {
                var days = new HashSet<Integer>();
                for (int d = 1; d <= len; d++)
                    if (ym.atDay(d).getDayOfWeek() == DayOfWeek.MONDAY) days.add(d);
                yield days;
            }
            case "週2回" -> {
                var days = new HashSet<Integer>();
                for (int d = 1; d <= len; d++) {
                    var dow = ym.atDay(d).getDayOfWeek();
                    if (dow == DayOfWeek.MONDAY || dow == DayOfWeek.THURSDAY) days.add(d);
                }
                yield days;
            }
            case "週3回" -> {
                var days = new HashSet<Integer>();
                for (int d = 1; d <= len; d++) {
                    var dow = ym.atDay(d).getDayOfWeek();
                    if (dow == DayOfWeek.MONDAY || dow == DayOfWeek.WEDNESDAY || dow == DayOfWeek.FRIDAY) days.add(d);
                }
                yield days;
            }
            case "毎月"  -> Set.of(1);
            case "月2回" -> Set.of(1, 15);
            case "月3回" -> Set.of(1, 10, 20);
            default      -> Set.of();
        };
    }

    // ── 頻度 → 年カレンダー月セット (1〜12) ──────────────────────
    private Set<Integer> yearlyMonthIndices(String cycle, LocalDate startDate) {
        int sm = startDate.getMonthValue();
        return switch (cycle == null ? "" : cycle) {
            case "毎日", "毎週", "週2回", "週3回", "毎月", "月2回", "月3回" ->
                IntStream.rangeClosed(1, 12).boxed().collect(Collectors.toSet());
            case "毎年"  -> Set.of(sm);
            case "年2回" -> Set.of(sm, (sm - 1 + 6)  % 12 + 1);
            case "年3回" -> Set.of(sm, (sm - 1 + 4)  % 12 + 1, (sm - 1 + 8) % 12 + 1);
            case "年4回" -> Set.of(sm, (sm - 1 + 3)  % 12 + 1, (sm - 1 + 6) % 12 + 1, (sm - 1 + 9) % 12 + 1);
            default      -> Set.of();
        };
    }

    private List<TodayTask> buildTodayTasks(List<CleaningPlan> plans, List<CleaningItem> items,
                                              Map<Long, String> memberById, List<CleaningResult> results) {
        if (plans.isEmpty() || items.isEmpty()) return List.of();
        var today = LocalDate.now();
        var plan  = plans.get(0);
        var completedToday = results.stream()
                .filter(r -> today.equals(r.getExecutedDate()))
                .map(CleaningResult::getItemName)
                .collect(Collectors.toSet());
        return items.stream()
                .filter(item -> isScheduledToday(item, plan, today))
                .map(item -> new TodayTask(
                        item.getName(),
                        item.getCycle(),
                        item.getAssigneeMemberId() == null ? "未設定"
                                : memberById.getOrDefault(item.getAssigneeMemberId(), "未設定"),
                        completedToday.contains(item.getName())))
                .toList();
    }

    private boolean isScheduledToday(CleaningItem item, CleaningPlan plan, LocalDate today) {
        var commentDays = parseDaysOfWeekFromComment(item.getComment());
        return switch (plan.getPeriodType()) {
            case "WEEKLY" -> {
                int idx = today.getDayOfWeek().getValue() - 1;
                yield weeklyDayIndices(item.getCycle(), commentDays).contains(idx);
            }
            case "MONTHLY" -> {
                var ym = YearMonth.from(today);
                yield monthlyDayOfMonth(item.getCycle(), commentDays, ym).contains(today.getDayOfMonth());
            }
            case "YEARLY" -> yearlyMonthIndices(item.getCycle(), plan.getStartDate()).contains(today.getMonthValue());
            default -> false;
        };
    }

    private String formatDayOfWeekLabel(DayOfWeek dayOfWeek) {
        return switch (dayOfWeek) {
            case MONDAY -> "月";
            case TUESDAY -> "火";
            case WEDNESDAY -> "水";
            case THURSDAY -> "木";
            case FRIDAY -> "金";
            case SATURDAY -> "土";
            case SUNDAY -> "日";
        };
    }

    private String dowKey(DayOfWeek dayOfWeek) {
        return "dow_" + dayOfWeek.name().substring(0, 3).toLowerCase();
    }

    private String formatRangeLabel(LocalDate start, LocalDate end) {
        var formatter = DateTimeFormatter.ofPattern("yyyy/MM/dd");
        return formatter.format(start) + " - " + formatter.format(end);
    }

    private void addPreferenceAttributes(Model model, Contractor contractor) {
        model.addAttribute("themeMode", normalizeThemeMode(contractor == null ? null : contractor.getThemeMode()));
        model.addAttribute("languageCode", normalizeLanguageCode(contractor == null ? null : contractor.getLanguageCode()));
    }

    private String normalizeThemeMode(String themeMode) {
        return "dark".equals(themeMode) ? "dark" : "light";
    }

    private String normalizeLanguageCode(String languageCode) {
        return "en".equals(languageCode) ? "en" : "ja";
    }

    private String formatAssignmentMethodLabel(String assignmentMethod) {
        if (assignmentMethod == null || assignmentMethod.isBlank()) {
            return "未設定";
        }
        return switch (assignmentMethod) {
            case "AUTO" -> "AUTO";
            case "MANUAL" -> "手動";
            default -> assignmentMethod;
        };
    }

    // ─── Records ─────────────────────────────────────────
    public record SiteChip(long id, String name, boolean active, long contractorId) {}

    public record StatCard(String label, String value, String note) {}

    public record PlanCard(String name, String periodType, java.time.LocalDate startDate, String status, String note) {}

    public record TaskCard(String itemName, String cycle, String assignee, String method, String status) {}

    public record ResultRow(String itemName, String assignee, java.time.LocalDate completedDate, String completedTime, String status, String note) {}

    public record TimelineEntry(String time, String action, String siteName, String actor) {}

    public record SelectOption(long value, String label) {}

    public record SiteRow(long id, String name) {}

    public record SiteManageRow(long id, String name, int memberCount, int itemCount, String planUnitLabel) {}

    public record MemberRow(long id, String name) {}

    public record ItemRow(long id, String name, String cycle, String comment, Long assigneeMemberId, String assigneeName, String assignmentMethod) {}

    public record PlanRow(long id, String periodType, String periodLabel, java.time.LocalDate startDate) {}

    public record PlanCalendarSection(String periodType, String labelKey, String noteKey, String emptyKey, List<PlanCalendarCard> cards) {}

    public record PlanCalendarCard(long id, String periodType, String periodLabel, java.time.LocalDate startDate, String rangeLabel, String gridClass, List<CalendarCell> cells) {}

    public record CellItem(String name, boolean done) {}

    public record CalendarCell(String primary, String secondary, String secondaryKey, boolean start, boolean blank, boolean sunday, List<CellItem> cellItems) {}

    public record AllSitePlanView(long siteId, String siteName, String planLabel, List<AllSiteItemRow> items, List<PlanCalendarSection> calendarSections) {}

    public record AllSiteItemRow(String name, String cycle, String comment, String assigneeName) {}

    public record ScheduleSection(String periodType, String periodLabel, java.time.LocalDate startDate, List<ScheduleItem> items) {}

    public record ScheduleItem(String name, String cycle, String comment, String assigneeName) {}

    public record AllSiteScheduleRow(String siteName, String planLabel, String itemName, String cycle, String comment, String assigneeName) {}

    public record TodayTask(String itemName, String cycle, String assigneeName, boolean done) {}
}

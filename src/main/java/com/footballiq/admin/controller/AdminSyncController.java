package com.footballiq.admin.controller;

import com.footballiq.admin.dto.AdminSyncDashboardResponse;
import com.footballiq.admin.service.AdminSyncService;
import com.footballiq.common.response.ApiResponse;
import com.footballiq.common.exception.ResourceNotFoundException;
import com.footballiq.competition.service.CompetitionCatalogService;
import com.footballiq.competition.service.CompetitionSeasonService;
import com.footballiq.sync.config.SyncProperties;
import com.footballiq.sync.provider.FootballApiException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.LinkedHashMap;

@Controller
@Profile("!ai-lab")
public class AdminSyncController {

    private final AdminSyncService adminSyncService;
    private final CompetitionCatalogService competitionCatalogService;
    private final CompetitionSeasonService competitionSeasonService;
    private final SyncProperties syncProperties;

    public AdminSyncController(
            AdminSyncService adminSyncService,
            CompetitionCatalogService competitionCatalogService,
            CompetitionSeasonService competitionSeasonService,
            SyncProperties syncProperties
    ) {
        this.adminSyncService = adminSyncService;
        this.competitionCatalogService = competitionCatalogService;
        this.competitionSeasonService = competitionSeasonService;
        this.syncProperties = syncProperties;
    }

    @GetMapping("/admin")
    public String dashboard(Model model) {
        model.addAttribute("dashboard", adminSyncService.getDashboard());
        List<com.footballiq.competition.dto.CompetitionSeasonOption> catalog =
                competitionSeasonService.listCatalog(syncProperties.getSourceName());
        model.addAttribute("competitionSeasons", catalog);
        model.addAttribute(
                "competitionOptions",
                catalog.stream()
                        .collect(LinkedHashMap::new,
                                (map, season) -> map.putIfAbsent(
                                        season.competitionId(),
                                        season.competitionName()
                                ),
                                LinkedHashMap::putAll)
        );
        return "admin/dashboard";
    }

    @PostMapping("/admin/catalog/refresh")
    public String refreshCatalog(RedirectAttributes redirectAttributes) {
        try {
            CompetitionCatalogService.RefreshResult result =
                    competitionCatalogService.refresh();
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Catalog đã cập nhật: "
                            + result.competitions() + " giải, "
                            + result.seasons() + " mùa."
            );
        } catch (FootballApiException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Không thể làm mới catalog từ Football API: " + exception.getMessage()
            );
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/competition-seasons/{seasonId}/sync")
    public String setSeasonSyncEnabled(
            @PathVariable Long seasonId,
            @RequestParam boolean enabled,
            RedirectAttributes redirectAttributes
    ) {
        competitionSeasonService.setSyncEnabled(seasonId, enabled);
        redirectAttributes.addFlashAttribute(
                "successMessage",
                enabled
                        ? "Đã bật đồng bộ cho mùa giải. Mỗi giải chỉ đồng bộ một mùa tại một thời điểm."
                        : "Đã tắt đồng bộ cho mùa giải."
        );
        return "redirect:/admin";
    }

    @PostMapping("/admin/competition-seasons/{seasonId}/sync-now")
    public String triggerSync(
            @PathVariable Long seasonId,
            RedirectAttributes redirectAttributes
    ) {
        AdminSyncDashboardResponse.SyncTriggerResult result;
        try {
            result = adminSyncService.triggerSync(seasonId);
        } catch (ResourceNotFoundException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
            return "redirect:/admin";
        }

        if (!result.accepted()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Mùa này chưa được bật hoặc đang có một lần đồng bộ khác chạy."
            );
            return "redirect:/admin";
        }

        if (result.run() == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Không thể khởi tạo lượt đồng bộ cho mùa đã chọn. Kiểm tra trạng thái và log hệ thống."
            );
            return "redirect:/admin";
        }

        switch (result.run().status()) {
            case "SUCCESS" -> redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Đồng bộ hoàn tất. Đã xử lý "
                            + result.run().processedRecords() + " bản ghi."
            );
            case "PARTIAL_SUCCESS" -> redirectAttributes.addFlashAttribute(
                    "warningMessage",
                    "Đồng bộ hoàn tất một phần. Đã xử lý "
                            + result.run().processedRecords() + "/"
                            + result.run().totalRecords() + " bản ghi."
            );
            default -> redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Đồng bộ thất bại. Xem chi tiết lỗi trong lịch sử bên dưới."
            );
        }

        return "redirect:/admin";
    }

    @GetMapping("/api/v1/admin/dashboard")
    @ResponseBody
    public ApiResponse<AdminSyncDashboardResponse> getDashboardApi() {
        return ApiResponse.success(
                "Lấy trạng thái đồng bộ thành công",
                adminSyncService.getDashboard()
        );
    }

    @GetMapping("/api/v1/admin/sync-runs")
    @ResponseBody
    public ApiResponse<List<AdminSyncDashboardResponse.SyncRunSummary>> getSyncRunsApi() {
        return ApiResponse.success(
                "Lấy lịch sử đồng bộ thành công",
                adminSyncService.getRecentRuns()
        );
    }

    @PostMapping("/api/v1/admin/sync")
    @ResponseBody
    public ResponseEntity<ApiResponse<AdminSyncDashboardResponse.SyncRunSummary>> triggerSyncApi(
            @RequestParam Long competitionSeasonId
    ) {
        AdminSyncDashboardResponse.SyncTriggerResult result;
        try {
            result = adminSyncService.triggerSync(competitionSeasonId);
        } catch (ResourceNotFoundException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    ApiResponse.<AdminSyncDashboardResponse.SyncRunSummary>error(
                            exception.getMessage()
                    )
            );
        }

        if (!result.accepted()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    ApiResponse.<AdminSyncDashboardResponse.SyncRunSummary>error(
                            "Season is not sync-enabled or another sync is already running"
                    )
            );
        }

        if (result.run() == null) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                    ApiResponse.<AdminSyncDashboardResponse.SyncRunSummary>error(
                            "The selected sync could not start."
                    )
            );
        }

        return ResponseEntity.ok(ApiResponse.success(
                "Sync finished with status " + result.run().status(),
                result.run()
        ));
    }
}
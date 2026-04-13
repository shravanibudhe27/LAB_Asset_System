package com.college.labasset.controller;

import com.college.labasset.model.Asset;
import com.college.labasset.model.User;
import com.college.labasset.repository.UserRepository;
import com.college.labasset.repository.LabRepository;
import com.college.labasset.repository.MovementRepository;
import com.college.labasset.service.AssetService;
import com.college.labasset.model.AssetType;
import com.college.labasset.model.AssetMovement;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/assistant")
public class AssistantController {

    private final AssetService assetService;
    private final UserRepository userRepo;
    private final LabRepository labRepo;
    private final MovementRepository movementRepo;

    public AssistantController(AssetService assetService,
                               UserRepository userRepo,
                               LabRepository labRepo,
                               MovementRepository movementRepo) {
        this.assetService = assetService;
        this.userRepo = userRepo;
        this.labRepo = labRepo;
        this.movementRepo = movementRepo;
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication,
                            Model model,
                            @RequestParam(required = false) String search,
                            @RequestParam(required = false) String status,
                            @RequestParam(required = false) String type) {

        String username = authentication.getName();
        User user = userRepo.findByUsername(username);

        if (user == null || user.getLab() == null) {
            return "redirect:/login?error";
        }

        // 🔥 FIX: normalize old status value
        if (status != null) {
            if (status.equalsIgnoreCase("FAULTY")) {
                status = "UNDER_REPAIR";
            }
        }

        AssetType assetType = null;
        if (type != null && !type.isEmpty()) {
            assetType = AssetType.valueOf(type);
        }


        List<Asset> assets = assetService.filterAssets(
                user.getLab().getId(),
                search,
                assetType,
                status
        );

        long totalAssets = assetService.filterAssets(user.getLab().getId()).size();
        // Assets that ORIGINALLY belong to this lab but are currently in another lab
        List<Asset> outsideAssets = assetService.getAssetsOriginatingFromLab(user.getLab().getId());
        model.addAttribute("outsideAssets", outsideAssets);
        model.addAttribute("assets", assets);
        model.addAttribute("totalAssets", totalAssets);

        model.addAttribute("lab", user.getLab());
        model.addAttribute("labs", labRepo.findAll());
        model.addAttribute("requests", assetService.getRequestsByUser(username));

        // 🔥 Type summary
        Map<String, Long> typeCount = assets.stream()
                .collect(Collectors.groupingBy(
                        a -> a.getAssetType().name(),
                        Collectors.counting()
                ));

        model.addAttribute("typeCount", typeCount);

// --- UPDATED NOTIFICATION LOGIC ---
        List<AssetMovement> movements = movementRepo.findByLabId(user.getLab().getId());

        List<Map<String, String>> notifications = movements.stream()
                .filter(m -> {
                    boolean isMyRequest =
                            m.getMovedBy() != null &&
                                    m.getMovedBy().getUsername().equals(username);

                    boolean addedToMyLab =
                            m.getToLab() != null &&
                                    user.getLab().getId().equals(m.getToLab().getId()) &&
                                    m.getFromLab() == null;

                    boolean removedFromMyLab =
                            m.getFromLab() != null &&
                                    user.getLab().getId().equals(m.getFromLab().getId()) &&
                                    m.getToLab() == null;

                    // 🔥 FIX: include ALL delete movements even if asset is deleted
                    boolean isDeleteEvent =
                            m.getToLab() == null &&
                                    m.getFromLab() != null;

                    return isMyRequest || addedToMyLab || removedFromMyLab || isDeleteEvent;
                })
                .filter(m -> m.getStatus() != null)

                .map(m -> {
                    String statusStr = m.getStatus().name();
                    String title = statusStr;


                    String assetCode = (m.getAsset() != null)
                            ? m.getAsset().getAssetCode()
                            : (m.getReason() != null ? m.getReason().split(" ")[1] : "Unknown");
                    String message = "Asset " + assetCode;

                    if (m.getFromLab() == null && m.getToLab() != null) {
                        title = "NEW ASSET";
                        message += " was added to your lab.";
                    }
                    if (m.getToLab() == null && m.getFromLab() != null) {
                        title = "REMOVED";
                        message += " was deleted from system.";

                        return Map.of(
                                "title", title,
                                "message", message,
                                "type", "REJECTED"
                        );
                    }

                    else {
                        message += " transfer was " + statusStr.toLowerCase();
                    }

                    return Map.of(
                            "title", title,
                            "message", message,
                            "type", title.equals("REMOVED") ? "REJECTED" : (title.equals("NEW ASSET") ? "APPROVED" : statusStr)
                    );
                })
                .collect(Collectors.toList());

        model.addAttribute("notifications", notifications);
        model.addAttribute("notifCount", notifications.size());
// -----------------------------------
        return "assistant/dashboard";
    }

    @PostMapping("/move")
    public String moveAsset(@RequestParam Long assetId,
                            @RequestParam Long toLabId,
                            @RequestParam String reason,
                            Authentication authentication,
                            RedirectAttributes redirectAttributes) {

        try {
            String username = authentication.getName();
            User user = userRepo.findByUsername(username);

            if (user == null || user.getLab() == null) {
                throw new RuntimeException("Invalid user or lab");
            }

            // 🔥 extra safety check (UI + backend protection)
            if (user.getLab().getId().equals(toLabId)) {
                throw new RuntimeException("Cannot transfer asset to same lab");
            }

            assetService.requestTransfer(assetId, toLabId, user, reason);

            redirectAttributes.addFlashAttribute("success",
                    "Transfer request sent successfully!");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/assistant/dashboard";
    }
    @PostMapping("/updateStatus")
    public String updateStatus(@RequestParam Long assetId,
                               @RequestParam String status,
                               RedirectAttributes redirectAttributes) {
        try {
            assetService.updateAssetStatus(assetId, status);
            redirectAttributes.addFlashAttribute("success", "Asset status updated!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/assistant/dashboard";
    }

    @PostMapping("/return")
    public String returnAsset(@RequestParam Long assetId,
                              Authentication authentication,
                              RedirectAttributes redirectAttributes) {
        try {
            String username = authentication.getName();
            User user = userRepo.findByUsername(username);
            assetService.returnAssetToOriginalLab(assetId, user);
            redirectAttributes.addFlashAttribute("success", "Asset returned to original lab!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/assistant/dashboard";
    }
    @GetMapping("/history")
    public String viewHistory(Authentication authentication, Model model) {
        String username = authentication.getName();
        User user = userRepo.findByUsername(username);

        if (user == null || user.getLab() == null) {
            return "redirect:/login?error";
        }

        // Use the custom query from the repository to only get history for THIS lab
        List<AssetMovement> myLabHistory = movementRepo.findByLabId(user.getLab().getId());
        List<AssetMovement> movements = myLabHistory.stream()
                .filter(m -> m.getFromLab() != null && m.getToLab() != null)
                .toList();

        List<AssetMovement> additions = myLabHistory.stream()
                .filter(m -> m.getFromLab() == null && m.getToLab() != null)
                .toList();

        List<AssetMovement> deletions = myLabHistory.stream()
                .filter(m -> m.getFromLab() != null && m.getToLab() == null)
                .toList();

        model.addAttribute("movements", movements);
        model.addAttribute("additions", additions);
        model.addAttribute("deletions", deletions);

        return "assistant/history";
    }

    @GetMapping("/asset-history/{id}")
    public String assetHistory(@PathVariable Long id, Model model) {

        var movements = movementRepo.findByAssetId(id);

        model.addAttribute("movements", movements);

        return "assistant/asset-history";
    }
}
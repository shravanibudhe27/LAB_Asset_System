package com.college.labasset.controller;

import com.college.labasset.model.*;
import com.college.labasset.repository.LabRepository;
import com.college.labasset.repository.UserRepository;
import com.college.labasset.repository.MovementRepository;
import com.college.labasset.service.AssetService;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final AssetService assetService;
    private final LabRepository labRepository;
    private final UserRepository userRepo;
    private final MovementRepository movementRepository;

    public AdminController(AssetService assetService,
                           LabRepository labRepository,
                           UserRepository userRepo,
                           MovementRepository movementRepository) {
        this.assetService = assetService;
        this.labRepository = labRepository;
        this.userRepo = userRepo;
        this.movementRepository = movementRepository;
    }

    // ================= DASHBOARD =================
    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(required = false) String search,
                            Model model) {

        List<Lab> labs;

        if (search == null || search.isEmpty()) {
            labs = labRepository.findAll();
        } else {
            labs = labRepository
                    .findByCodeContainingIgnoreCaseOrInchargeContainingIgnoreCase(
                            search, search);
        }

        // ✅ NEW: Dashboard stats
        long totalLabs = labRepository.count();
        long totalAssets = assetService.getAllAssets().size();
        long pendingCount = assetService.getPendingRequests().size();

        List<Asset> displacedAssets = assetService.getAllDisplacedAssets();
        long displacedCount = displacedAssets.size();
        // ✅ NEW: Asset type count
        Map<String, Long> typeCount = assetService.getAssetTypeCount();

        // ✅ NEW: Movement history
        List<AssetMovement> movements = movementRepository.findAll();

        model.addAttribute("labs", labs);
        model.addAttribute("search", search);

        // ✅ ADD TO MODEL
        model.addAttribute("totalLabs", totalLabs);
        model.addAttribute("totalAssets", totalAssets);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("displacedCount", displacedCount);
        model.addAttribute("displacedAssets", displacedAssets);
        model.addAttribute("typeCount", typeCount);
        model.addAttribute("movements", movements);

        return "admin/dashboard";
    }

    // ================= VIEW LAB =================
    @GetMapping("/lab/{labId}")
    public String viewLab(@PathVariable Long labId,
                          @RequestParam(required = false) String search,
                          @RequestParam(required = false) AssetType type,
                          @RequestParam(required = false) String status,
                          Model model) {

        Lab lab = labRepository.findById(labId)
                .orElseThrow(() -> new RuntimeException("Lab not found"));

        List<Asset> assets =
                assetService.filterAssets(labId, search, type, status);

        // ✅ ADD THESE 2 LINES
        long totalAssets = assets.size();
        Map<String, Long> assetCountByType =
                assetService.getAssetCountByTypeForLab(labId);

        model.addAttribute("lab", lab);
        model.addAttribute("assets", assets);
        model.addAttribute("labs", labRepository.findAll());
        model.addAttribute("assetTypes", AssetType.values());

        // ✅ ADD TO MODEL
        model.addAttribute("totalAssets", totalAssets);
        model.addAttribute("assetCountByType", assetCountByType);

        model.addAttribute("search", search);
        model.addAttribute("status", status);
        model.addAttribute("type", type);

        return "admin/lab-view";
    }
    // ================= DIRECT MOVE (ADMIN ONLY) =================
    @PostMapping("/move")
    public String moveAsset(@RequestParam Long assetId,
                            @RequestParam Long toLabId,
                            Authentication authentication) {

        User admin = userRepo.findByUsername(authentication.getName());

        assetService.transferAsset(assetId, toLabId, admin);

        return "redirect:/admin/dashboard";
    }

    // ================= ADD ASSET =================
    @PostMapping("/addAsset")
    public String addAsset(@RequestParam String assetCode,
                           @RequestParam AssetType type,
                           @RequestParam Long labId) {

        try {
            assetService.addAsset(assetCode, type, labId);

            // ✅ success message
            return "redirect:/admin/lab/" + labId + "?added";

        } catch (RuntimeException e) {

            // ✅ send error message to UI
            // ✅ simple flag (no URL issues)
            return "redirect:/admin/lab/" + labId + "?exists";
        }
    }
    // ================= DELETE ASSET =================
    @PostMapping("/deleteAsset")
    public String deleteAsset(@RequestParam Long assetId,
                              @RequestParam Long labId) {

        assetService.deleteById(assetId);

        // ✅ send message using redirect attribute
        return "redirect:/admin/lab/" + labId + "?deleted";
    }

    // =====================================================
    // VIEW REQUESTS (PENDING)
    // =====================================================
    @GetMapping("/requests")
    public String viewRequests(Model model) {

        List<AssetMovement> requests = assetService.getPendingRequests();

        model.addAttribute("requests", requests);

        return "admin/pending-requests";
    }

    // =====================================================
    // APPROVE REQUEST
    // =====================================================
    @PostMapping("/approve")
    public String approve(@RequestParam Long movementId) {

        assetService.approveRequest(movementId);

        return "redirect:/admin/requests?approved";
    }

    // =====================================================
    // REJECT REQUEST
    // =====================================================
    @PostMapping("/reject")
    public String reject(@RequestParam Long movementId) {

        assetService.rejectRequest(movementId);

        return "redirect:/admin/requests?rejected";
    }
    // =====================================================
// ASSET MOVEMENT HISTORY
// =====================================================
    @GetMapping("/history")
    public String viewHistory(Model model) {

        List<AssetMovement> movements = movementRepository.findAll();

        model.addAttribute("movements", movements);

        return "admin/history";
    }

    @GetMapping("/history/{id}")
    public String assetHistory(@PathVariable Long id, Model model) {

        List<AssetMovement> movements =
                movementRepository.findByAssetIdOrderByMovedAtDesc(id);

        model.addAttribute("movements", movements);

        return "admin/history"; // your Thymeleaf page
    }
}
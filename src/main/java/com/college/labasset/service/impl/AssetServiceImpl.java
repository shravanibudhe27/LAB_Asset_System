package com.college.labasset.service.impl;

import com.college.labasset.model.*;
import com.college.labasset.repository.*;
import com.college.labasset.service.AssetService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AssetServiceImpl implements AssetService {

    private final AssetRepository assetRepo;
    private final LabRepository labRepo;
    private final MovementRepository movementRepo;

    public AssetServiceImpl(AssetRepository assetRepo,
                            LabRepository labRepo,
                            MovementRepository movementRepo) {
        this.assetRepo = assetRepo;
        this.labRepo = labRepo;
        this.movementRepo = movementRepo;
    }

    // ===================== ADD ASSET =====================
    @Override
    public void addAsset(String assetCode, AssetType type, Long labId) {

        Lab lab = labRepo.findById(labId)
                .orElseThrow(() -> new RuntimeException("Lab not found"));

        // ✅ OPTIONAL: prevent duplicate asset
        if (assetRepo.findByAssetCode(assetCode).isPresent()) {
            throw new RuntimeException("Asset already exists");
        }

        Asset asset = new Asset();
        asset.setAssetCode(assetCode);
        asset.setAssetType(type);
        asset.setCurrentLab(lab);
        asset.setStatus("WORKING");

        assetRepo.save(asset);
        // ✅ ADD THIS: Create the notification record
        AssetMovement movement = new AssetMovement();
        movement.setAsset(asset);
        movement.setFromLab(null); // NULL fromLab = New Asset notification
        movement.setToLab(lab);
        movement.setStatus(MovementStatus.APPROVED); // Auto-approved since Admin did it
        movement.setMovedAt(LocalDateTime.now());
        movement.setRequestedAt(LocalDateTime.now()); // ⭐ ADD THIS
        movement.setReason("New asset added by Admin");
        movementRepo.save(movement);
    }

    // =====================================================
    // 🔴 ADMIN DIRECT TRANSFER
    // =====================================================
    @Override
    public void transferAsset(Long assetId, Long toLabId, User user) {

        Asset asset = assetRepo.findById(assetId)
                .orElseThrow(() -> new RuntimeException("Asset not found"));

        Lab fromLab = asset.getCurrentLab();

        Lab toLab = labRepo.findById(toLabId)
                .orElseThrow(() -> new RuntimeException("Target lab not found"));

        if (fromLab.getId().equals(toLab.getId())) {
            throw new RuntimeException("Asset already in this lab");
        }

        asset.setCurrentLab(toLab);
        assetRepo.save(asset);

        AssetMovement movement = new AssetMovement();
        movement.setAsset(asset);
        movement.setFromLab(fromLab);
        movement.setToLab(toLab);
        movement.setMovedBy(user);
        movement.setMovedAt(LocalDateTime.now());
        movement.setRequestedAt(LocalDateTime.now());
        movement.setStatus(MovementStatus.APPROVED);

        movementRepo.save(movement);
    }

    // =====================================================
    // 🟡 ASSISTANT REQUEST TRANSFER
    // =====================================================
    @Override
    public void requestTransfer(Long assetId, Long toLabId, User user, String reason) {

        Asset asset = assetRepo.findById(assetId)
                .orElseThrow(() -> new RuntimeException("Asset not found"));

        if (user == null || user.getLab() == null) {
            throw new RuntimeException("Invalid user or lab");
        }

        Lab fromLab = asset.getCurrentLab();

        Lab toLab = labRepo.findById(toLabId)
                .orElseThrow(() -> new RuntimeException("Target lab not found"));

        if (!fromLab.getId().equals(user.getLab().getId())) {
            throw new RuntimeException("Unauthorized move attempt");
        }

        if (fromLab.getId().equals(toLab.getId())) {
            throw new RuntimeException("Cannot transfer asset to the same lab");
        }

        boolean alreadyRequested = movementRepo
                .existsByAsset_IdAndStatus(assetId, MovementStatus.PENDING);

        if (alreadyRequested) {
            throw new RuntimeException("Request already pending for this asset");
        }

        AssetMovement movement = new AssetMovement();
        movement.setAsset(asset);
        movement.setFromLab(fromLab);
        movement.setToLab(toLab);
        movement.setMovedBy(user);
        movement.setRequestedAt(LocalDateTime.now());
        movement.setMovedAt(LocalDateTime.now());
        movement.setStatus(MovementStatus.PENDING);

        // ✅ NEW LINE
        movement.setReason(reason);

        movementRepo.save(movement);
    }

    // =====================================================
    // 🟢 APPROVE REQUEST
    // =====================================================
    @Override
    public void approveRequest(Long movementId) {

        AssetMovement movement = movementRepo.findById(movementId)
                .orElseThrow(() -> new RuntimeException("Request not found"));

        if (movement.getStatus() != MovementStatus.PENDING) {
            throw new RuntimeException("Request already processed");
        }

        Asset asset = movement.getAsset();

        if (asset == null) {
            throw new RuntimeException("Asset not found for this request");
        }

        // Move asset ONLY here
        asset.setCurrentLab(movement.getToLab());

        movement.setStatus(MovementStatus.APPROVED);
        movement.setMovedAt(LocalDateTime.now());
        assetRepo.save(asset);
        movementRepo.save(movement);
    }

    // =====================================================
    // 🔴 REJECT REQUEST
    // =====================================================
    @Override
    public void rejectRequest(Long movementId) {

        AssetMovement movement = movementRepo.findById(movementId)
                .orElseThrow(() -> new RuntimeException("Request not found"));

        if (movement.getStatus() != MovementStatus.PENDING) {
            throw new RuntimeException("Request already processed");
        }

        movement.setStatus(MovementStatus.REJECTED);
        movement.setMovedAt(LocalDateTime.now());
        movementRepo.save(movement);
    }

    // =====================================================
    // 📋 GET PENDING REQUESTS
    // =====================================================
    @Override
    public List<AssetMovement> getPendingRequests() {
        return movementRepo.findByStatus(MovementStatus.PENDING);
    }
    // =====================================================
// 📋 GET ALL REQUESTS (ADMIN HISTORY)
// =====================================================
    @Override
    public List<AssetMovement> getAllRequests() {
        return movementRepo.findAll();
    }
    // =====================================================
    // 👤 GET REQUESTS BY USER (NEW FEATURE)
    // =====================================================
    @Override
    public List<AssetMovement> getRequestsByUser(String username) {
        return movementRepo.findByMovedBy_Username(username);
    }

    // ===================== DELETE =====================
    @Override
    public void deleteByAssetCode(String assetCode) {

        Asset asset = assetRepo.findByAssetCode(assetCode)
                .orElseThrow(() -> new RuntimeException("Asset not found"));

        // 🔥 STEP 1: CREATE MOVEMENT FIRST
        AssetMovement movement = new AssetMovement();

        movement.setAsset(asset);
        movement.setFromLab(asset.getCurrentLab());
        movement.setToLab(null);   // DELETE = null
        movement.setStatus(MovementStatus.APPROVED);
        movement.setMovedAt(LocalDateTime.now());
        movement.setRequestedAt(LocalDateTime.now());
        movement.setReason("Asset removed by Admin");

        // ⭐ IMPORTANT FIX (ADD THIS LINE IF YOU HAVE assetCode FIELD)
        //movement.setAssetCode(asset.getAssetCode());

        movementRepo.save(movement);

        // 🔥 STEP 2: FORCE SAVE BEFORE DELETE
        movementRepo.flush();

        // 🔥 STEP 3: DELETE ASSET
        assetRepo.delete(asset);
    }

    // ===================== GET ASSETS =====================
    @Override
    public List<Asset> getAssetsByLab(Long labId) {
        return assetRepo.findByCurrentLab_Id(labId);
    }

    @Override
    public List<Asset> filterAssets(Long labId, String search,
                                    AssetType type, String status) {

        List<Asset> assets = assetRepo.findByCurrentLab_Id(labId);

        if (search != null && !search.isEmpty()) {
            assets = assets.stream()
                    .filter(a -> a.getAssetCode().toLowerCase().contains(search.toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (type != null) {
            assets = assets.stream()
                    .filter(a -> a.getAssetType() == type)
                    .collect(Collectors.toList());
        }

        if (status != null && !status.isEmpty()) {
            assets = assets.stream()
                    .filter(a -> a.getStatus().equalsIgnoreCase(status))
                    .collect(Collectors.toList());
        }

        return assets;
    }

    @Override
    public List<Asset> filterAssets(Long labId) {
        return  assetRepo.findByCurrentLab_Id(labId);
    }

    @Override
    @Transactional
    public void deleteById(Long assetId) {

        Asset asset = assetRepo.findById(assetId)
                .orElseThrow(() -> new RuntimeException("Asset not found"));

        String codeSnapshot = asset.getAssetCode(); // 🔥 STORE FIRST (VERY IMPORTANT)

        // STEP 1: DELETE OLD MOVEMENTS FIRST (IMPORTANT CHANGE)
        movementRepo.deleteByAsset_Id(assetId);

        // STEP 2: CREATE SNAPSHOT AFTER CLEANUP
        AssetMovement deletionRecord = new AssetMovement();
        deletionRecord.setAssetCodeSnapshot(codeSnapshot);
        deletionRecord.setFromLab(asset.getCurrentLab());
        deletionRecord.setToLab(null);
        deletionRecord.setStatus(MovementStatus.APPROVED);
        deletionRecord.setMovedAt(LocalDateTime.now());
        deletionRecord.setRequestedAt(LocalDateTime.now());
        deletionRecord.setReason("Asset " + codeSnapshot + " deleted by Admin");

        movementRepo.save(deletionRecord);

        // STEP 3: DELETE ASSET LAST
        assetRepo.delete(asset);
    }
    // =====================================================
// 📊 ADMIN DASHBOARD METHODS
// =====================================================
    @Override
    public List<Asset> getAssetsOutsideLab(Long labId) {
        return assetRepo.findAll()
                .stream()
                .filter(a -> a.getCurrentLab() != null)
                .filter(a -> !a.getCurrentLab().getId().equals(labId))
                .toList();
    }
    @Override
    public List<Asset> getAssetsOriginatingFromLab(Long labId) {
        return assetRepo.findAssetsOriginatingFromLab(labId);
    }

    // Get all assets
    @Override
    public List<Asset> getAllAssets() {
        return assetRepo.findAll();
    }

    // Get asset count by type
    @Override
    public Map<String, Long> getAssetTypeCount() {

        return assetRepo.findAll()
                .stream()
                .collect(Collectors.groupingBy(
                        a -> a.getAssetType().name(),
                        Collectors.counting()
                ));
    }

    // Get full movement history
    @Override
    public List<AssetMovement> getAllMovements() {
        return movementRepo.findAll();
    }

    @Override
    public Map<String, Long> getAssetCountByTypeForLab(Long labId) {

        List<Asset> assets = assetRepo.findByCurrentLab_Id(labId); // ✅ FIXED

        return assets.stream()
                .collect(Collectors.groupingBy(
                        a -> a.getAssetType().name(),
                        Collectors.counting()
                ));
    }

    // =====================================================
// 🔄 UPDATE ASSET STATUS
// =====================================================
    @Override
    public void updateAssetStatus(Long assetId, String status) {
        Asset asset = assetRepo.findById(assetId)
                .orElseThrow(() -> new RuntimeException("Asset not found"));
        asset.setStatus(status);
        assetRepo.save(asset);
    }

    // =====================================================
// 🔙 RETURN ASSET TO ORIGINAL LAB
// =====================================================
    @Override
    public void returnAssetToOriginalLab(Long assetId, User user) {
        Asset asset = assetRepo.findById(assetId)
                .orElseThrow(() -> new RuntimeException("Asset not found"));

        Lab originalLab = asset.getOriginalLab();
        Lab currentLab = asset.getCurrentLab();

        if (originalLab == null) {
            throw new RuntimeException("Original lab not found for this asset");
        }

        if (currentLab.getId().equals(originalLab.getId())) {
            throw new RuntimeException("Asset is already in its original lab");
        }

        AssetMovement movement = new AssetMovement();
        movement.setAsset(asset);
        movement.setFromLab(currentLab);
        movement.setToLab(originalLab);
        movement.setMovedBy(user);
        movement.setMovedAt(LocalDateTime.now());
        movement.setRequestedAt(LocalDateTime.now());
        movement.setStatus(MovementStatus.APPROVED);
        movement.setReason("Returned to original lab");
        movementRepo.save(movement);

        asset.setCurrentLab(originalLab);
        assetRepo.save(asset);
    }

    // =====================================================
// 📋 GET ALL DISPLACED ASSETS (ADMIN)
// =====================================================
    @Override
    public List<Asset> getAllDisplacedAssets() {
        return assetRepo.findAll()
                .stream()
                .filter(a -> a.getOriginalLab() != null && a.getCurrentLab() != null)
                .filter(a -> !a.getOriginalLab().getId().equals(a.getCurrentLab().getId()))
                .toList();
    }
}
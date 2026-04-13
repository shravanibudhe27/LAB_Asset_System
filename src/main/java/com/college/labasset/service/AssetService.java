package com.college.labasset.service;

import com.college.labasset.model.Asset;
import com.college.labasset.model.AssetMovement;
import com.college.labasset.model.AssetType;
import com.college.labasset.model.User;

import java.util.List;
import java.util.Map;

public interface AssetService {

    // ================= BASIC =================

    void addAsset(String assetCode, AssetType type, Long labId);

    void transferAsset(Long assetId, Long toLabId, User user);

    void deleteByAssetCode(String assetCode);
    void deleteById(Long assetId);
    List<Asset> getAssetsByLab(Long labId);

    List<Asset> filterAssets(Long labId, String search,
                             AssetType type, String status);


    List<Asset> filterAssets(Long labId);


    // ================= TRANSFER WORKFLOW =================


    void requestTransfer(Long assetId, Long toLabId, User user, String reason);
    void approveRequest(Long movementId);

    void rejectRequest(Long movementId);

    List<AssetMovement> getPendingRequests();

    List<Asset> getAssetsOutsideLab(Long labId);

    List<Asset> getAssetsOriginatingFromLab(Long labId);

    // ================= OPTIONAL =================

    List<AssetMovement> getAllRequests();

    List<AssetMovement> getRequestsByUser(String username);


    // =====================================================
    // ✅ NEW METHODS (FOR ADMIN DASHBOARD)
    // =====================================================

    // Get all assets (for total count)
    List<Asset> getAllAssets();

    // Get count of each asset type (Computer, CPU, etc.)
    Map<String, Long> getAssetTypeCount();

    // Get all movement history
    List<AssetMovement> getAllMovements();

    // ✅ LAB-WISE SUMMARY
    Map<String, Long> getAssetCountByTypeForLab(Long labId);
    // ================= NEW FEATURES =================

    void updateAssetStatus(Long assetId, String status);

    void returnAssetToOriginalLab(Long assetId, User user);

    List<Asset> getAllDisplacedAssets();
}
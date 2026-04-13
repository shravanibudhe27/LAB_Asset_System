package com.college.labasset.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.college.labasset.model.AssetMovement;
import com.college.labasset.model.Asset;
import com.college.labasset.model.MovementStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface MovementRepository extends JpaRepository<AssetMovement, Long> {

    // ✅ Admin: view pending requests
    List<AssetMovement> findByStatus(MovementStatus status);

    // ✅ IMPORTANT: prevent duplicate requests
    boolean existsByAssetAndStatus(Asset asset, MovementStatus status);

    List<AssetMovement> findByMovedBy_Username(String username);

    boolean existsByAsset_IdAndStatus(Long assetId, MovementStatus status);

    void deleteByAsset_Id(Long assetId);

    List<AssetMovement> findByAssetId(Long assetId);
    List<AssetMovement> findByAssetIdOrderByMovedAtDesc(Long assetId);
    @Query("""
SELECT m FROM AssetMovement m 
WHERE 
    (m.fromLab IS NULL AND m.toLab IS NOT NULL AND m.toLab.id = :labId)
    OR 
    (m.toLab IS NULL AND m.fromLab IS NOT NULL AND m.fromLab.id = :labId)
    OR 
    (m.fromLab IS NOT NULL AND m.toLab IS NOT NULL AND 
        (m.fromLab.id = :labId OR m.toLab.id = :labId))
ORDER BY m.movedAt DESC
""")
    List<AssetMovement> findByLabId(@Param("labId") Long labId);
}

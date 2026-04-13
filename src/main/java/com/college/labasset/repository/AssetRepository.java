package com.college.labasset.repository;

import com.college.labasset.model.Asset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AssetRepository extends JpaRepository<Asset, Long> {

    Optional<Asset> findByAssetCode(String assetCode);

    List<Asset> findByCurrentLab_Id(Long labId);

    // Assets originally added to this lab but now in a different lab
    @Query("SELECT a FROM Asset a WHERE a.originalLab.id = :labId AND a.currentLab.id <> :labId")

    List<Asset> findAssetsOriginatingFromLab(@Param("labId") Long labId);
}
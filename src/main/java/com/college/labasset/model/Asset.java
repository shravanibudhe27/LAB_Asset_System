package com.college.labasset.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "asset")
public class Asset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "asset_code", nullable = false, unique = true)
    private String assetCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "asset_type", nullable = false)
    private AssetType assetType;

    @Column(name = "purchase_date")
    private LocalDate purchaseDate;

    @ManyToOne
    @JoinColumn(name = "current_lab_id")
    private Lab currentLab;

    @Column(name = "status")
    private String status; // WORKING, DAMAGED, etc.
    @ManyToOne
    @JoinColumn(name = "original_lab_id")
    private Lab originalLab;

    public Lab getOriginalLab() { return originalLab; }
    public void setOriginalLab(Lab originalLab) { this.originalLab = originalLab; }

    // -------- Getters --------
    public Long getId() { return id; }

    public String getAssetCode() { return assetCode; }

    public AssetType getAssetType() { return assetType; }

    public LocalDate getPurchaseDate() { return purchaseDate; }

    public Lab getCurrentLab() { return currentLab; }

    public String getStatus() { return status; }

    // -------- Setters --------
    public void setAssetCode(String assetCode) { this.assetCode = assetCode; }

    public void setAssetType(AssetType assetType) { this.assetType = assetType; }

    public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }

    public void setCurrentLab(Lab currentLab) { this.currentLab = currentLab; }

    public void setStatus(String status) { this.status = status; }
}
package com.college.labasset.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "asset_movement")
public class AssetMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "asset_id")
    private Asset asset;

    @ManyToOne
    @JoinColumn(name = "from_lab_id")
    private Lab fromLab;

    @ManyToOne
    @JoinColumn(name = "to_lab_id")
    private Lab toLab;

    @ManyToOne
    @JoinColumn(name = "moved_by_id")
    private User movedBy;

    @Enumerated(EnumType.STRING)
    private MovementStatus status;   // ✅ NEW

    private LocalDateTime movedAt;
    private LocalDateTime returnedAt;
    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(LocalDateTime requestedAt) {
        this.requestedAt = requestedAt;
    }

    @Column(name = "requested_at")
    private LocalDateTime requestedAt;
    private String reason;

    @Column(name = "asset_code_snapshot")
    private String assetCodeSnapshot;
    // ===== Getters & Setters =====

    public Long getId() { return id; }

    public Asset getAsset() { return asset; }
    public void setAsset(Asset asset) { this.asset = asset; }

    public Lab getFromLab() { return fromLab; }
    public void setFromLab(Lab fromLab) { this.fromLab = fromLab; }

    public Lab getToLab() { return toLab; }
    public void setToLab(Lab toLab) { this.toLab = toLab; }

    public User getMovedBy() { return movedBy; }
    public void setMovedBy(User movedBy) { this.movedBy = movedBy; }

    public MovementStatus getStatus() { return status; }
    public void setStatus(MovementStatus status) { this.status = status; }

    public LocalDateTime getMovedAt() { return movedAt; }
    public void setMovedAt(LocalDateTime movedAt) { this.movedAt = movedAt; }

    public LocalDateTime getReturnedAt() { return returnedAt; }
    public void setReturnedAt(LocalDateTime returnedAt) { this.returnedAt = returnedAt; }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getAssetCodeSnapshot() {
        return assetCodeSnapshot;
    }

    public void setAssetCodeSnapshot(String assetCodeSnapshot) {
        this.assetCodeSnapshot = assetCodeSnapshot;
    }
}
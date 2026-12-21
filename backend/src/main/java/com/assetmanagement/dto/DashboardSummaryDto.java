package com.assetmanagement.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardSummaryDto {
    private int openingBalance;
    private int purchases;
    private int transferIn;
    private int transferOut;
    private int netMovement;
    private int assignedAssets;
    private int expendedAssets;
    private int closingBalance;
    private long totalEquipmentTypes;
    private long totalBases;
    private List<BaseInventoryOverview> baseOverview;
    private List<CategoryDistribution> categoryDistribution;
    private List<MovementChartPoint> movementChart;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BaseInventoryOverview {
        private Long baseId;
        private String baseCode;
        private String baseName;
        private int openingBalance;
        private int netMovement;
        private int assigned;
        private int expended;
        private int closingBalance;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CategoryDistribution {
        private String category;
        private int closingBalance;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MovementChartPoint {
        private String label;
        private int purchases;
        private int transferIn;
        private int transferOut;
        private int expenditures;
    }
}

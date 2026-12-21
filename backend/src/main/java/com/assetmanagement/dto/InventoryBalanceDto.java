package com.assetmanagement.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryBalanceDto {
    private Long baseId;
    private String baseCode;
    private String baseName;
    private Long equipmentTypeId;
    private String equipmentCode;
    private String equipmentName;
    private String category;
    private String unitOfMeasure;
    private int openingBalance;
    private int purchases;
    private int transferIn;
    private int transferOut;
    private int netMovement;
    private int assigned;
    private int expended;
    private int closingBalance;
    private int availableToAssign;
}

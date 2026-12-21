package com.assetmanagement.dto;

import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MovementBreakdownDto {
    private int totalPurchases;
    private int totalTransferIn;
    private int totalTransferOut;
    private int netMovement;
    private List<MovementTransactionItem> transactions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MovementTransactionItem {
        private String type; // PURCHASE, TRANSFER_IN, TRANSFER_OUT
        private String reference;
        private String baseName;
        private String counterpartyBaseName;
        private String equipmentName;
        private int quantity;
        private String date;
        private LocalDateTime timestamp;
    }
}

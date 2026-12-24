package com.assetmanagement.service;

import com.assetmanagement.dto.InventoryBalanceDto;
import com.assetmanagement.entity.*;
import com.assetmanagement.enums.AssignmentStatus;
import com.assetmanagement.enums.TransferStatus;
import com.assetmanagement.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class InventoryAccountingService {

    private final InventoryBalanceRepository inventoryBalanceRepository;
    private final PurchaseRepository purchaseRepository;
    private final TransferRepository transferRepository;
    private final AssignmentRepository assignmentRepository;
    private final ExpenditureRepository expenditureRepository;
    private final AccessControlService accessControlService;

    /**
     * Computes period-accurate inventory balances using database-level SUM/GROUP BY aggregations:
     * - Period Opening Balance = initialOpening + priorPurchases + priorTransferIn - priorTransferOut - priorExpenditures
     * - Net Movement = purchases + transferIn - transferOut (only COMPLETED transfers count)
     * - Closing Balance = Period Opening Balance + Net Movement - expenditures
     * - Assigned = currently active ASSIGNED quantities (tracked separately, not subtracted from Closing Balance)
     */
    @Transactional(readOnly = true)
    public List<InventoryBalanceDto> getInventoryBalances(
            User currentUser,
            Long requestedBaseId,
            Long equipmentTypeId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        Long effectiveBaseId = accessControlService.resolveEffectiveBaseId(currentUser, requestedBaseId);
        LocalDate effectiveStart = (startDate != null) ? startDate : LocalDate.now().minusDays(30);
        LocalDate effectiveEnd = (endDate != null) ? endDate : LocalDate.now();
        LocalDateTime startTs = effectiveStart.atStartOfDay();
        LocalDateTime endExclusiveTs = effectiveEnd.plusDays(1).atStartOfDay();

        List<InventoryBalance> balances = (effectiveBaseId != null)
                ? inventoryBalanceRepository.findByBaseId(effectiveBaseId)
                : inventoryBalanceRepository.findAll();

        Map<String, Integer> priorPurchasesMap = toKeyMap(purchaseRepository.sumQuantitiesBefore(effectiveBaseId, equipmentTypeId, effectiveStart));
        Map<String, Integer> periodPurchasesMap = toKeyMap(purchaseRepository.sumQuantitiesBetween(effectiveBaseId, equipmentTypeId, effectiveStart, effectiveEnd));

        Map<String, Integer> priorTrfInMap = toKeyMap(transferRepository.sumCompletedInBefore(effectiveBaseId, equipmentTypeId, startTs));
        Map<String, Integer> periodTrfInMap = toKeyMap(transferRepository.sumCompletedInBetween(effectiveBaseId, equipmentTypeId, startTs, endExclusiveTs));

        Map<String, Integer> priorTrfOutMap = toKeyMap(transferRepository.sumCompletedOutBefore(effectiveBaseId, equipmentTypeId, startTs));
        Map<String, Integer> periodTrfOutMap = toKeyMap(transferRepository.sumCompletedOutBetween(effectiveBaseId, equipmentTypeId, startTs, endExclusiveTs));

        Map<String, Integer> priorExpMap = toKeyMap(expenditureRepository.sumQuantitiesBefore(effectiveBaseId, equipmentTypeId, effectiveStart));
        Map<String, Integer> periodExpMap = toKeyMap(expenditureRepository.sumQuantitiesBetween(effectiveBaseId, equipmentTypeId, effectiveStart, effectiveEnd));

        Map<String, Integer> assignedMap = toKeyMap(assignmentRepository.sumActiveAssignedUpTo(effectiveBaseId, equipmentTypeId, effectiveEnd));

        List<InventoryBalanceDto> result = new ArrayList<>();

        for (InventoryBalance ib : balances) {
            Long bId = ib.getBase().getId();
            Long eId = ib.getEquipmentType().getId();

            if (equipmentTypeId != null && !equipmentTypeId.equals(eId)) {
                continue;
            }

            String key = bId + ":" + eId;
            int priorPurchases = priorPurchasesMap.getOrDefault(key, 0);
            int periodPurchases = periodPurchasesMap.getOrDefault(key, 0);
            int priorTransferIn = priorTrfInMap.getOrDefault(key, 0);
            int periodTransferIn = periodTrfInMap.getOrDefault(key, 0);
            int priorTransferOut = priorTrfOutMap.getOrDefault(key, 0);
            int periodTransferOut = periodTrfOutMap.getOrDefault(key, 0);
            int priorExpenditures = priorExpMap.getOrDefault(key, 0);
            int periodExpenditures = periodExpMap.getOrDefault(key, 0);
            int assignedQty = assignedMap.getOrDefault(key, 0);

            int periodOpening = ib.getOpeningBalance() + priorPurchases + priorTransferIn - priorTransferOut - priorExpenditures;
            int netMovement = periodPurchases + periodTransferIn - periodTransferOut;
            int closingBalance = periodOpening + netMovement - periodExpenditures;
            int availableToAssign = Math.max(0, closingBalance - assignedQty);

            result.add(InventoryBalanceDto.builder()
                    .baseId(bId)
                    .baseCode(ib.getBase().getBaseCode())
                    .baseName(ib.getBase().getBaseName())
                    .equipmentTypeId(eId)
                    .equipmentCode(ib.getEquipmentType().getEquipmentCode())
                    .equipmentName(ib.getEquipmentType().getEquipmentName())
                    .category(ib.getEquipmentType().getCategory())
                    .unitOfMeasure(ib.getEquipmentType().getUnitOfMeasure())
                    .openingBalance(periodOpening)
                    .purchases(periodPurchases)
                    .transferIn(periodTransferIn)
                    .transferOut(periodTransferOut)
                    .netMovement(netMovement)
                    .assigned(assignedQty)
                    .expended(periodExpenditures)
                    .closingBalance(closingBalance)
                    .availableToAssign(availableToAssign)
                    .build());
        }

        result.sort(Comparator.comparing(InventoryBalanceDto::getBaseName)
                .thenComparing(InventoryBalanceDto::getEquipmentName));
        return result;
    }

    /**
     * Computes current real-time physical balance across all recorded history up to today.
     */
    @Transactional(readOnly = true)
    public int getCurrentPhysicalBalance(Long baseId, Long equipmentTypeId) {
        int opening = inventoryBalanceRepository.findByBaseIdAndEquipmentTypeId(baseId, equipmentTypeId)
                .map(InventoryBalance::getOpeningBalance)
                .orElse(0);

        LocalDate farFutureDate = LocalDate.of(2999, 12, 31);
        LocalDateTime farFutureTs = farFutureDate.atStartOfDay();
        String key = baseId + ":" + equipmentTypeId;

        int purchases = toKeyMap(purchaseRepository.sumQuantitiesBefore(baseId, equipmentTypeId, farFutureDate)).getOrDefault(key, 0);
        int transferIn = toKeyMap(transferRepository.sumCompletedInBefore(baseId, equipmentTypeId, farFutureTs)).getOrDefault(key, 0);
        int transferOut = toKeyMap(transferRepository.sumCompletedOutBefore(baseId, equipmentTypeId, farFutureTs)).getOrDefault(key, 0);
        int expenditures = toKeyMap(expenditureRepository.sumQuantitiesBefore(baseId, equipmentTypeId, farFutureDate)).getOrDefault(key, 0);

        return opening + purchases + transferIn - transferOut - expenditures;
    }

    @Transactional(readOnly = true)
    public int getCurrentlyAssignedQuantity(Long baseId, Long equipmentTypeId) {
        String key = baseId + ":" + equipmentTypeId;
        return toKeyMap(assignmentRepository.sumActiveAssignedUpTo(baseId, equipmentTypeId, LocalDate.of(2999, 12, 31)))
                .getOrDefault(key, 0);
    }

    @Transactional(readOnly = true)
    public int getAvailableToAssign(Long baseId, Long equipmentTypeId) {
        return getCurrentPhysicalBalance(baseId, equipmentTypeId) - getCurrentlyAssignedQuantity(baseId, equipmentTypeId);
    }

    @Transactional
    public InventoryBalance ensureInventoryRowExists(Base base, EquipmentType equipmentType) {
        return inventoryBalanceRepository.findForUpdate(base.getId(), equipmentType.getId())
                .orElseGet(() -> inventoryBalanceRepository.save(
                        InventoryBalance.builder()
                                .base(base)
                                .equipmentType(equipmentType)
                                .openingBalance(0)
                                .build()
                ));
    }

    private Map<String, Integer> toKeyMap(List<Object[]> rows) {
        Map<String, Integer> map = new HashMap<>();
        for (Object[] row : rows) {
            Long bId = ((Number) row[0]).longValue();
            Long eId = ((Number) row[1]).longValue();
            int sum = row[2] != null ? ((Number) row[2]).intValue() : 0;
            map.put(bId + ":" + eId, sum);
        }
        return map;
    }
}

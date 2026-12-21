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
     * Computes period-accurate inventory balances from actual database transaction records:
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

        List<InventoryBalance> balances = (effectiveBaseId != null)
                ? inventoryBalanceRepository.findByBaseId(effectiveBaseId)
                : inventoryBalanceRepository.findAll();

        List<Purchase> allPurchases = purchaseRepository.findAll();
        List<Transfer> completedTransfers = transferRepository.findByStatus(TransferStatus.COMPLETED);
        List<Expenditure> allExpenditures = expenditureRepository.findAll();
        List<Assignment> activeAssignments = assignmentRepository.findByStatus(AssignmentStatus.ASSIGNED);

        List<InventoryBalanceDto> result = new ArrayList<>();

        for (InventoryBalance ib : balances) {
            Long bId = ib.getBase().getId();
            Long eId = ib.getEquipmentType().getId();

            if (equipmentTypeId != null && !equipmentTypeId.equals(eId)) {
                continue;
            }

            int priorPurchases = 0;
            int periodPurchases = 0;
            for (Purchase p : allPurchases) {
                if (p.getBase().getId().equals(bId) && p.getEquipmentType().getId().equals(eId)) {
                    if (p.getPurchaseDate().isBefore(effectiveStart)) {
                        priorPurchases += p.getQuantity();
                    } else if (!p.getPurchaseDate().isAfter(effectiveEnd)) {
                        periodPurchases += p.getQuantity();
                    }
                }
            }

            int priorTransferIn = 0;
            int periodTransferIn = 0;
            int priorTransferOut = 0;
            int periodTransferOut = 0;
            for (Transfer t : completedTransfers) {
                if (!t.getEquipmentType().getId().equals(eId)) continue;
                LocalDate txDate = t.getUpdatedAt().toLocalDate();
                if (t.getDestinationBase().getId().equals(bId)) {
                    if (txDate.isBefore(effectiveStart)) priorTransferIn += t.getQuantity();
                    else if (!txDate.isAfter(effectiveEnd)) periodTransferIn += t.getQuantity();
                }
                if (t.getSourceBase().getId().equals(bId)) {
                    if (txDate.isBefore(effectiveStart)) priorTransferOut += t.getQuantity();
                    else if (!txDate.isAfter(effectiveEnd)) periodTransferOut += t.getQuantity();
                }
            }

            int priorExpenditures = 0;
            int periodExpenditures = 0;
            for (Expenditure exp : allExpenditures) {
                if (exp.getBase().getId().equals(bId) && exp.getEquipmentType().getId().equals(eId)) {
                    if (exp.getExpenditureDate().isBefore(effectiveStart)) {
                        priorExpenditures += exp.getQuantity();
                    } else if (!exp.getExpenditureDate().isAfter(effectiveEnd)) {
                        periodExpenditures += exp.getQuantity();
                    }
                }
            }

            int assignedQty = 0;
            for (Assignment a : activeAssignments) {
                if (a.getBase().getId().equals(bId) && a.getEquipmentType().getId().equals(eId)) {
                    if (!a.getAssignmentDate().isAfter(effectiveEnd)) {
                        assignedQty += a.getQuantity();
                    }
                }
            }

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

        int purchases = purchaseRepository.findAllMatching(baseId, equipmentTypeId, null, null)
                .stream().mapToInt(Purchase::getQuantity).sum();

        List<Transfer> completed = transferRepository.findByStatus(TransferStatus.COMPLETED);
        int transferIn = completed.stream()
                .filter(t -> t.getDestinationBase().getId().equals(baseId) && t.getEquipmentType().getId().equals(equipmentTypeId))
                .mapToInt(Transfer::getQuantity).sum();
        int transferOut = completed.stream()
                .filter(t -> t.getSourceBase().getId().equals(baseId) && t.getEquipmentType().getId().equals(equipmentTypeId))
                .mapToInt(Transfer::getQuantity).sum();

        int expenditures = expenditureRepository.findAllMatching(baseId, equipmentTypeId, null, null)
                .stream().mapToInt(Expenditure::getQuantity).sum();

        return opening + purchases + transferIn - transferOut - expenditures;
    }

    @Transactional(readOnly = true)
    public int getCurrentlyAssignedQuantity(Long baseId, Long equipmentTypeId) {
        return assignmentRepository.findByStatus(AssignmentStatus.ASSIGNED).stream()
                .filter(a -> a.getBase().getId().equals(baseId) && a.getEquipmentType().getId().equals(equipmentTypeId))
                .mapToInt(Assignment::getQuantity)
                .sum();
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
}

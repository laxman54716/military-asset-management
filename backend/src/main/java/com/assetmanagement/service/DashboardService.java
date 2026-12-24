package com.assetmanagement.service;

import com.assetmanagement.dto.DashboardSummaryDto;
import com.assetmanagement.dto.InventoryBalanceDto;
import com.assetmanagement.dto.MovementBreakdownDto;
import com.assetmanagement.entity.*;
import com.assetmanagement.enums.TransferStatus;
import com.assetmanagement.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final int DEFAULT_LOOKBACK_DAYS = 30;

    private final InventoryAccountingService accountingService;
    private final AccessControlService accessControlService;
    private final PurchaseRepository purchaseRepository;
    private final TransferRepository transferRepository;
    private final ExpenditureRepository expenditureRepository;
    private final AssignmentRepository assignmentRepository;
    private final BaseRepository baseRepository;
    private final EquipmentTypeRepository equipmentTypeRepository;

    @Transactional(readOnly = true)
    public DashboardSummaryDto getSummary(
            User currentUser,
            Long requestedBaseId,
            Long equipmentTypeId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        LocalDate effectiveStart = (startDate != null) ? startDate : LocalDate.now().minusDays(DEFAULT_LOOKBACK_DAYS);
        LocalDate effectiveEnd = (endDate != null) ? endDate : LocalDate.now();
        Long effectiveBaseId = accessControlService.resolveEffectiveBaseId(currentUser, requestedBaseId);

        List<InventoryBalanceDto> balances = accountingService.getInventoryBalances(
                currentUser, effectiveBaseId, equipmentTypeId, effectiveStart, effectiveEnd
        );

        int opening = balances.stream().mapToInt(InventoryBalanceDto::getOpeningBalance).sum();
        int purchases = balances.stream().mapToInt(InventoryBalanceDto::getPurchases).sum();
        int transferIn = balances.stream().mapToInt(InventoryBalanceDto::getTransferIn).sum();
        int transferOut = balances.stream().mapToInt(InventoryBalanceDto::getTransferOut).sum();
        int netMovement = purchases + transferIn - transferOut;
        int assigned = balances.stream().mapToInt(InventoryBalanceDto::getAssigned).sum();
        int expended = balances.stream().mapToInt(InventoryBalanceDto::getExpended).sum();
        int closing = opening + netMovement - expended;

        // Base-wise overview
        Map<Long, List<InventoryBalanceDto>> byBase = balances.stream()
                .collect(Collectors.groupingBy(InventoryBalanceDto::getBaseId));
        List<DashboardSummaryDto.BaseInventoryOverview> baseOverview = byBase.values().stream()
                .map(list -> {
                    InventoryBalanceDto first = list.get(0);
                    return DashboardSummaryDto.BaseInventoryOverview.builder()
                            .baseId(first.getBaseId())
                            .baseCode(first.getBaseCode())
                            .baseName(first.getBaseName())
                            .openingBalance(list.stream().mapToInt(InventoryBalanceDto::getOpeningBalance).sum())
                            .netMovement(list.stream().mapToInt(InventoryBalanceDto::getNetMovement).sum())
                            .assigned(list.stream().mapToInt(InventoryBalanceDto::getAssigned).sum())
                            .expended(list.stream().mapToInt(InventoryBalanceDto::getExpended).sum())
                            .closingBalance(list.stream().mapToInt(InventoryBalanceDto::getClosingBalance).sum())
                            .build();
                })
                .sorted(Comparator.comparing(DashboardSummaryDto.BaseInventoryOverview::getBaseName))
                .toList();

        // Category distribution
        Map<String, Integer> byCat = new LinkedHashMap<>();
        for (InventoryBalanceDto b : balances) {
            byCat.merge(b.getCategory(), b.getClosingBalance(), Integer::sum);
        }
        List<DashboardSummaryDto.CategoryDistribution> categoryDist = byCat.entrySet().stream()
                .map(e -> new DashboardSummaryDto.CategoryDistribution(e.getKey(), e.getValue()))
                .toList();

        // Movement chart grouped by date
        List<DashboardSummaryDto.MovementChartPoint> chartPoints = buildMovementChart(
                effectiveBaseId, equipmentTypeId, effectiveStart, effectiveEnd
        );

        long totalBases = (effectiveBaseId != null) ? 1 : baseRepository.count();

        return DashboardSummaryDto.builder()
                .openingBalance(opening)
                .purchases(purchases)
                .transferIn(transferIn)
                .transferOut(transferOut)
                .netMovement(netMovement)
                .assignedAssets(assigned)
                .expendedAssets(expended)
                .closingBalance(closing)
                .totalEquipmentTypes(equipmentTypeRepository.count())
                .totalBases(totalBases)
                .baseOverview(baseOverview)
                .categoryDistribution(categoryDist)
                .movementChart(chartPoints)
                .build();
    }

    @Transactional(readOnly = true)
    public MovementBreakdownDto getMovementBreakdown(
            User currentUser,
            Long requestedBaseId,
            Long equipmentTypeId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        LocalDate effectiveStart = (startDate != null) ? startDate : LocalDate.now().minusDays(DEFAULT_LOOKBACK_DAYS);
        LocalDate effectiveEnd = (endDate != null) ? endDate : LocalDate.now();
        Long effectiveBaseId = accessControlService.resolveEffectiveBaseId(currentUser, requestedBaseId);

        List<MovementBreakdownDto.MovementTransactionItem> items = new ArrayList<>();
        int totalPurchases = 0;
        int totalTransferIn = 0;
        int totalTransferOut = 0;

        for (Purchase p : purchaseRepository.findAllMatching(effectiveBaseId, equipmentTypeId, effectiveStart, effectiveEnd)) {
            totalPurchases += p.getQuantity();
            items.add(MovementBreakdownDto.MovementTransactionItem.builder()
                    .type("PURCHASE")
                    .reference(p.getPurchaseReference())
                    .baseName(p.getBase().getBaseName())
                    .counterpartyBaseName(p.getSupplierName())
                    .equipmentName(p.getEquipmentType().getEquipmentName())
                    .quantity(p.getQuantity())
                    .date(p.getPurchaseDate().toString())
                    .timestamp(p.getCreatedAt())
                    .build());
        }

        for (Transfer t : transferRepository.findByStatus(TransferStatus.COMPLETED)) {
            if (equipmentTypeId != null && !equipmentTypeId.equals(t.getEquipmentType().getId())) continue;
            LocalDate txDate = t.getUpdatedAt().toLocalDate();
            if (txDate.isBefore(effectiveStart) || txDate.isAfter(effectiveEnd)) continue;

            boolean isDstMatch = effectiveBaseId == null || t.getDestinationBase().getId().equals(effectiveBaseId);
            boolean isSrcMatch = effectiveBaseId == null || t.getSourceBase().getId().equals(effectiveBaseId);

            if (isDstMatch) {
                totalTransferIn += t.getQuantity();
                items.add(MovementBreakdownDto.MovementTransactionItem.builder()
                        .type("TRANSFER_IN")
                        .reference(t.getTransferReference())
                        .baseName(t.getDestinationBase().getBaseName())
                        .counterpartyBaseName("From " + t.getSourceBase().getBaseName())
                        .equipmentName(t.getEquipmentType().getEquipmentName())
                        .quantity(t.getQuantity())
                        .date(txDate.toString())
                        .timestamp(t.getUpdatedAt())
                        .build());
            }
            if (isSrcMatch) {
                totalTransferOut += t.getQuantity();
                items.add(MovementBreakdownDto.MovementTransactionItem.builder()
                        .type("TRANSFER_OUT")
                        .reference(t.getTransferReference())
                        .baseName(t.getSourceBase().getBaseName())
                        .counterpartyBaseName("To " + t.getDestinationBase().getBaseName())
                        .equipmentName(t.getEquipmentType().getEquipmentName())
                        .quantity(t.getQuantity())
                        .date(txDate.toString())
                        .timestamp(t.getUpdatedAt())
                        .build());
            }
        }

        items.sort(Comparator.comparing(MovementBreakdownDto.MovementTransactionItem::getTimestamp).reversed());

        return MovementBreakdownDto.builder()
                .totalPurchases(totalPurchases)
                .totalTransferIn(totalTransferIn)
                .totalTransferOut(totalTransferOut)
                .netMovement(totalPurchases + totalTransferIn - totalTransferOut)
                .transactions(items)
                .build();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getRecentTransactions(User currentUser, Long requestedBaseId, int limit) {
        Long effectiveBaseId = accessControlService.resolveEffectiveBaseId(currentUser, requestedBaseId);
        List<Map<String, Object>> events = new ArrayList<>();

        for (Purchase p : purchaseRepository.findAllMatching(effectiveBaseId, null, null, null)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("type", "PURCHASE");
            row.put("reference", p.getPurchaseReference());
            row.put("baseName", p.getBase().getBaseName());
            row.put("equipmentName", p.getEquipmentType().getEquipmentName());
            row.put("quantity", p.getQuantity());
            row.put("status", "RECORDED");
            row.put("date", p.getPurchaseDate().toString());
            row.put("timestamp", p.getCreatedAt());
            events.add(row);
        }

        for (Transfer t : transferRepository.findAll()) {
            if (effectiveBaseId != null && !t.getSourceBase().getId().equals(effectiveBaseId) && !t.getDestinationBase().getId().equals(effectiveBaseId)) {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("type", "TRANSFER");
            row.put("reference", t.getTransferReference());
            row.put("baseName", t.getSourceBase().getBaseCode() + " -> " + t.getDestinationBase().getBaseCode());
            row.put("equipmentName", t.getEquipmentType().getEquipmentName());
            row.put("quantity", t.getQuantity());
            row.put("status", t.getStatus().name());
            row.put("date", t.getUpdatedAt().toLocalDate().toString());
            row.put("timestamp", t.getUpdatedAt());
            events.add(row);
        }

        for (Assignment a : assignmentRepository.findAll()) {
            if (effectiveBaseId != null && !a.getBase().getId().equals(effectiveBaseId)) continue;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("type", "ASSIGNMENT");
            row.put("reference", a.getAssignmentReference());
            row.put("baseName", a.getBase().getBaseName());
            row.put("equipmentName", a.getEquipmentType().getEquipmentName() + " (" + a.getPersonnelName() + ")");
            row.put("quantity", a.getQuantity());
            row.put("status", a.getStatus().name());
            row.put("date", a.getAssignmentDate().toString());
            row.put("timestamp", a.getCreatedAt());
            events.add(row);
        }

        for (Expenditure e : expenditureRepository.findAllMatching(effectiveBaseId, null, null, null)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("type", "EXPENDITURE");
            row.put("reference", e.getExpenditureReference());
            row.put("baseName", e.getBase().getBaseName());
            row.put("equipmentName", e.getEquipmentType().getEquipmentName());
            row.put("quantity", e.getQuantity());
            row.put("status", "EXPENDED");
            row.put("date", e.getExpenditureDate().toString());
            row.put("timestamp", e.getCreatedAt());
            events.add(row);
        }

        return events.stream()
                .sorted((a, b) -> ((java.time.LocalDateTime) b.get("timestamp")).compareTo((java.time.LocalDateTime) a.get("timestamp")))
                .limit(limit)
                .toList();
    }

    private List<DashboardSummaryDto.MovementChartPoint> buildMovementChart(
            Long baseId, Long equipId, LocalDate start, LocalDate end
    ) {
        Map<LocalDate, int[]> daily = new TreeMap<>();

        for (Purchase p : purchaseRepository.findAllMatching(baseId, equipId, start, end)) {
            daily.computeIfAbsent(p.getPurchaseDate(), k -> new int[4])[0] += p.getQuantity();
        }
        for (Transfer t : transferRepository.findByStatus(TransferStatus.COMPLETED)) {
            if (equipId != null && !equipId.equals(t.getEquipmentType().getId())) continue;
            LocalDate d = t.getUpdatedAt().toLocalDate();
            if (d.isBefore(start) || d.isAfter(end)) continue;
            if (baseId == null || t.getDestinationBase().getId().equals(baseId)) {
                daily.computeIfAbsent(d, k -> new int[4])[1] += t.getQuantity();
            }
            if (baseId == null || t.getSourceBase().getId().equals(baseId)) {
                daily.computeIfAbsent(d, k -> new int[4])[2] += t.getQuantity();
            }
        }
        for (Expenditure e : expenditureRepository.findAllMatching(baseId, equipId, start, end)) {
            daily.computeIfAbsent(e.getExpenditureDate(), k -> new int[4])[3] += e.getQuantity();
        }

        return daily.entrySet().stream()
                .map(entry -> DashboardSummaryDto.MovementChartPoint.builder()
                        .label(entry.getKey().toString())
                        .purchases(entry.getValue()[0])
                        .transferIn(entry.getValue()[1])
                        .transferOut(entry.getValue()[2])
                        .expenditures(entry.getValue()[3])
                        .build())
                .toList();
    }
}

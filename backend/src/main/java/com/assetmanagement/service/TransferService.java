package com.assetmanagement.service;

import com.assetmanagement.audit.AuditService;
import com.assetmanagement.dto.TransferDto;
import com.assetmanagement.dto.TransferRequest;
import com.assetmanagement.entity.Base;
import com.assetmanagement.entity.EquipmentType;
import com.assetmanagement.entity.Transfer;
import com.assetmanagement.entity.User;
import com.assetmanagement.enums.Role;
import com.assetmanagement.enums.TransferStatus;
import com.assetmanagement.exception.BadRequestException;
import com.assetmanagement.exception.ForbiddenOperationException;
import com.assetmanagement.exception.ResourceNotFoundException;
import com.assetmanagement.repository.BaseRepository;
import com.assetmanagement.repository.EquipmentTypeRepository;
import com.assetmanagement.repository.TransferRepository;
import com.assetmanagement.util.ReferenceGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class TransferService {

    private final TransferRepository transferRepository;
    private final BaseRepository baseRepository;
    private final EquipmentTypeRepository equipmentTypeRepository;
    private final InventoryAccountingService accountingService;
    private final AccessControlService accessControlService;
    private final AuditService auditService;

    @Transactional
    public TransferDto initiateTransfer(User currentUser, TransferRequest req, String ipAddress) {
        accessControlService.assertHasAnyRole(
                currentUser,
                "Only Administrators or Logistics Officers can initiate transfers.",
                Role.ADMIN, Role.LOGISTICS_OFFICER
        );
        if (req.getSourceBaseId().equals(req.getDestinationBaseId())) {
            throw new BadRequestException("Source base and destination base cannot be identical.");
        }
        accessControlService.assertBaseAccess(currentUser, req.getSourceBaseId());

        Base srcBase = baseRepository.findById(req.getSourceBaseId())
                .orElseThrow(() -> new ResourceNotFoundException("Source base not found"));
        Base dstBase = baseRepository.findById(req.getDestinationBaseId())
                .orElseThrow(() -> new ResourceNotFoundException("Destination base not found"));
        EquipmentType equip = equipmentTypeRepository.findById(req.getEquipmentTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Equipment type not found"));

        int availableBalance = accountingService.getCurrentPhysicalBalance(srcBase.getId(), equip.getId());
        if (availableBalance < req.getQuantity()) {
            throw new BadRequestException(
                    "Insufficient inventory at " + srcBase.getBaseName() + ". Available: " + availableBalance + ", Requested: " + req.getQuantity()
            );
        }

        String ref = ReferenceGenerator.nextReference("TRF");

        Transfer saved = transferRepository.save(Transfer.builder()
                .transferReference(ref)
                .sourceBase(srcBase)
                .destinationBase(dstBase)
                .equipmentType(equip)
                .quantity(req.getQuantity())
                .status(TransferStatus.PENDING)
                .remarks(req.getRemarks())
                .initiatedBy(currentUser)
                .build());

        auditService.record(
                currentUser,
                "TRANSFER_INITIATED",
                "TRANSFER",
                saved.getId(),
                srcBase,
                null,
                auditService.toJson(Map.of("ref", ref, "status", "PENDING", "qty", saved.getQuantity())),
                "Initiated transfer " + ref + " from " + srcBase.getBaseName() + " to " + dstBase.getBaseName(),
                ipAddress
        );

        return toDto(saved);
    }

    @Transactional
    public TransferDto approveTransfer(User currentUser, Long transferId, String ipAddress) {
        accessControlService.assertHasAnyRole(
                currentUser,
                "Only Administrators can approve transfers.",
                Role.ADMIN
        );
        Transfer transfer = transferRepository.findByIdForUpdate(transferId)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer not found"));

        if (transfer.getStatus() != TransferStatus.PENDING) {
            throw new BadRequestException("Only PENDING transfers can be approved. Current status: " + transfer.getStatus());
        }

        transfer.setStatus(TransferStatus.APPROVED);
        transfer.setApprovedBy(currentUser);
        Transfer saved = transferRepository.save(transfer);

        auditService.record(
                currentUser,
                "TRANSFER_APPROVED",
                "TRANSFER",
                saved.getId(),
                saved.getSourceBase(),
                "{\"status\":\"PENDING\"}",
                "{\"status\":\"APPROVED\"}",
                "Approved transfer " + saved.getTransferReference(),
                ipAddress
        );

        return toDto(saved);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransferDto completeTransfer(User currentUser, Long transferId, String ipAddress) {
        accessControlService.assertHasAnyRole(
                currentUser,
                "You do not have permission to complete transfers.",
                Role.ADMIN, Role.LOGISTICS_OFFICER
        );

        Transfer transfer = transferRepository.findByIdForUpdate(transferId)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer not found"));

        if (currentUser.getRole() == Role.LOGISTICS_OFFICER) {
            if (currentUser.getBase() == null ||
                (!currentUser.getBase().getId().equals(transfer.getSourceBase().getId()) &&
                 !currentUser.getBase().getId().equals(transfer.getDestinationBase().getId()))) {
                throw new ForbiddenOperationException("You can only complete transfers involving your assigned base.");
            }
        }

        if (transfer.getStatus() != TransferStatus.APPROVED) {
            throw new BadRequestException(
                    "Transfer " + transfer.getTransferReference() + " must be APPROVED before completion. Current status: " + transfer.getStatus()
            );
        }

        // Lock both source and destination inventory rows in deterministic base-ID order to avoid deadlocks
        Long firstBaseId = Math.min(transfer.getSourceBase().getId(), transfer.getDestinationBase().getId());
        Long secondBaseId = Math.max(transfer.getSourceBase().getId(), transfer.getDestinationBase().getId());
        Base firstBase = firstBaseId.equals(transfer.getSourceBase().getId()) ? transfer.getSourceBase() : transfer.getDestinationBase();
        Base secondBase = secondBaseId.equals(transfer.getSourceBase().getId()) ? transfer.getSourceBase() : transfer.getDestinationBase();
        accountingService.ensureInventoryRowExists(firstBase, transfer.getEquipmentType());
        accountingService.ensureInventoryRowExists(secondBase, transfer.getEquipmentType());

        int currentSourceBalance = accountingService.getCurrentPhysicalBalance(
                transfer.getSourceBase().getId(),
                transfer.getEquipmentType().getId()
        );
        if (currentSourceBalance < transfer.getQuantity()) {
            throw new BadRequestException(
                    "Cannot complete transfer: insufficient inventory at " + transfer.getSourceBase().getBaseName() +
                    " (Available: " + currentSourceBalance + ", Required: " + transfer.getQuantity() + ")"
            );
        }

        String oldStatus = transfer.getStatus().name();
        transfer.setStatus(TransferStatus.COMPLETED);
        if (transfer.getApprovedBy() == null) {
            transfer.setApprovedBy(currentUser);
        }
        Transfer saved = transferRepository.save(transfer);

        auditService.record(
                currentUser,
                "TRANSFER_COMPLETED",
                "TRANSFER",
                saved.getId(),
                saved.getSourceBase(),
                auditService.toJson(Map.of("status", oldStatus)),
                auditService.toJson(Map.of("status", "COMPLETED", "qty", saved.getQuantity())),
                "Completed transfer " + saved.getTransferReference() + " (" + saved.getSourceBase().getBaseCode() + " -> " + saved.getDestinationBase().getBaseCode() + ")",
                ipAddress
        );

        return toDto(saved);
    }

    @Transactional
    public TransferDto cancelTransfer(User currentUser, Long transferId, String ipAddress) {
        accessControlService.assertHasAnyRole(
                currentUser,
                "You do not have permission to cancel transfers.",
                Role.ADMIN, Role.LOGISTICS_OFFICER
        );
        Transfer transfer = transferRepository.findByIdForUpdate(transferId)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer not found"));

        if (currentUser.getRole() == Role.LOGISTICS_OFFICER) {
            accessControlService.assertBaseAccess(currentUser, transfer.getSourceBase().getId());
        }

        if (transfer.getStatus() == TransferStatus.COMPLETED) {
            throw new BadRequestException("Completed transfers cannot be cancelled.");
        }
        if (transfer.getStatus() == TransferStatus.CANCELLED) {
            throw new BadRequestException("Transfer is already cancelled.");
        }

        String oldStatus = transfer.getStatus().name();
        transfer.setStatus(TransferStatus.CANCELLED);
        Transfer saved = transferRepository.save(transfer);

        auditService.record(
                currentUser,
                "TRANSFER_CANCELLED",
                "TRANSFER",
                saved.getId(),
                saved.getSourceBase(),
                auditService.toJson(Map.of("status", oldStatus)),
                auditService.toJson(Map.of("status", "CANCELLED")),
                "Cancelled transfer " + saved.getTransferReference(),
                ipAddress
        );

        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public Page<TransferDto> getTransfers(
            User currentUser,
            Long requestedBaseId,
            Long equipmentTypeId,
            TransferStatus status,
            Pageable pageable
    ) {
        Long effectiveBaseId = accessControlService.resolveEffectiveBaseId(currentUser, requestedBaseId);
        return transferRepository.findFiltered(effectiveBaseId, equipmentTypeId, status, pageable)
                .map(this::toDto);
    }

    private TransferDto toDto(Transfer t) {
        return TransferDto.builder()
                .id(t.getId())
                .transferReference(t.getTransferReference())
                .sourceBaseId(t.getSourceBase().getId())
                .sourceBaseCode(t.getSourceBase().getBaseCode())
                .sourceBaseName(t.getSourceBase().getBaseName())
                .destinationBaseId(t.getDestinationBase().getId())
                .destinationBaseCode(t.getDestinationBase().getBaseCode())
                .destinationBaseName(t.getDestinationBase().getBaseName())
                .equipmentTypeId(t.getEquipmentType().getId())
                .equipmentCode(t.getEquipmentType().getEquipmentCode())
                .equipmentName(t.getEquipmentType().getEquipmentName())
                .quantity(t.getQuantity())
                .status(t.getStatus())
                .remarks(t.getRemarks())
                .initiatedById(t.getInitiatedBy().getId())
                .initiatedByName(t.getInitiatedBy().getFullName())
                .approvedById(t.getApprovedBy() != null ? t.getApprovedBy().getId() : null)
                .approvedByName(t.getApprovedBy() != null ? t.getApprovedBy().getFullName() : null)
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build();
    }
}

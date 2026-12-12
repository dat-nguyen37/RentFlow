package com.rentflow.module.contract.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.common.port.PresignedUploadPort;
import com.rentflow.config.MinioProperties;
import com.rentflow.module.building.dto.PresignedPhotoUploadRequest;
import com.rentflow.module.building.dto.PresignedPhotoUploadResponse;
import com.rentflow.module.contract.domain.ContractMember;
import com.rentflow.module.contract.dto.ContractMemberRequest;
import com.rentflow.module.contract.dto.ContractMemberResponse;
import com.rentflow.module.contract.repository.ContractMemberRepository;
import com.rentflow.security.UserPrincipal;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ContractMemberService {

    private static final Duration PRESIGN_TTL = Duration.ofMinutes(15);
    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private final ContractMemberRepository contractMemberRepository;
    private final ContractLifecycleService contractLifecycleService;
    private final PresignedUploadPort presignedUploadPort;
    private final MinioProperties minioProperties;

    @Transactional(readOnly = true)
    public List<ContractMemberResponse> listMembers(UUID contractId, UserPrincipal principal) {
        contractLifecycleService.requireContractForManage(contractId, principal);
        return contractMemberRepository.findByContractIdOrderByIsPrimaryTenantDescCreatedAtAsc(contractId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ContractMemberResponse addMember(
            UUID contractId,
            ContractMemberRequest request,
            UserPrincipal principal
    ) {
        contractLifecycleService.requireContractForManage(contractId, principal);
        ContractMember member = ContractMember.builder()
                .contractId(contractId)
                .fullName(request.fullName().trim())
                .phone(trimToNull(request.phone()))
                .identityNumber(trimToNull(request.identityNumber()))
                .dateOfBirth(request.dateOfBirth())
                .isPrimaryTenant(Boolean.TRUE.equals(request.isPrimaryTenant()))
                .idCardFrontKey(trimToNull(request.idCardFrontKey()))
                .idCardBackKey(trimToNull(request.idCardBackKey()))
                .moveInDate(request.moveInDate())
                .moveOutDate(request.moveOutDate())
                .isActive(request.isActive() == null || request.isActive())
                .build();

        return toResponse(contractMemberRepository.save(member));
    }

    @Transactional
    public ContractMemberResponse updateMember(
            UUID contractId,
            UUID memberId,
            ContractMemberRequest request,
            UserPrincipal principal
    ) {
        contractLifecycleService.requireContractForManage(contractId, principal);
        ContractMember member = contractMemberRepository.findById(memberId)
                .filter(m -> m.getContractId().equals(contractId))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy thành viên hợp đồng"));

        member.setFullName(request.fullName().trim());
        member.setPhone(trimToNull(request.phone()));
        member.setIdentityNumber(trimToNull(request.identityNumber()));
        member.setDateOfBirth(request.dateOfBirth());
        if (request.isPrimaryTenant() != null) {
            member.setIsPrimaryTenant(request.isPrimaryTenant());
        }
        if (request.idCardFrontKey() != null) {
            member.setIdCardFrontKey(trimToNull(request.idCardFrontKey()));
        }
        if (request.idCardBackKey() != null) {
            member.setIdCardBackKey(trimToNull(request.idCardBackKey()));
        }
        member.setMoveInDate(request.moveInDate());
        member.setMoveOutDate(request.moveOutDate());
        if (request.isActive() != null) {
            member.setIsActive(request.isActive());
        }

        return toResponse(contractMemberRepository.save(member));
    }

    @Transactional
    public void removeMember(UUID contractId, UUID memberId, UserPrincipal principal) {
        contractLifecycleService.requireContractForManage(contractId, principal);
        ContractMember member = contractMemberRepository.findById(memberId)
                .filter(m -> m.getContractId().equals(contractId))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy thành viên hợp đồng"));
        if (Boolean.TRUE.equals(member.getIsPrimaryTenant())) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "Không thể xóa khách thuê chính của hợp đồng");
        }
        contractMemberRepository.delete(member);
    }

    public PresignedPhotoUploadResponse createIdCardPresignedUpload(
            UUID contractId,
            UUID memberId,
            String side,
            PresignedPhotoUploadRequest request,
            UserPrincipal principal
    ) {
        contractLifecycleService.requireContractForManage(contractId, principal);
        String contentType = request.contentType().trim().toLowerCase(Locale.ROOT);
        String ext = ALLOWED_CONTENT_TYPES.get(contentType);
        if (ext == null) {
            throw new BusinessException(ErrorCode.INVALID_FILE_TYPE, "Chỉ hỗ trợ ảnh CCCD định dạng JPEG, PNG hoặc WebP");
        }

        String normalizedSide = "back".equalsIgnoreCase(side) ? "back" : "front";
        String objectKey = String.format(
                "contracts/%s/kyc/%s-%s-%s.%s",
                contractId,
                memberId,
                normalizedSide,
                UUID.randomUUID(),
                ext
        );
        String bucket = minioProperties.getBuckets().getDocumentsPdf();
        PresignedUploadPort.PresignedUrlResult result =
                presignedUploadPort.generatePutUrl(bucket, objectKey, contentType, PRESIGN_TTL);

        return new PresignedPhotoUploadResponse(result.uploadUrl(), result.objectKey(), result.publicUrl());
    }

    private ContractMemberResponse toResponse(ContractMember m) {
        String bucket = minioProperties.getBuckets().getDocumentsPdf();
        String frontUrl = m.getIdCardFrontKey() != null
                ? presignedUploadPort.generateGetUrl(bucket, m.getIdCardFrontKey(), PRESIGN_TTL)
                : null;
        String backUrl = m.getIdCardBackKey() != null
                ? presignedUploadPort.generateGetUrl(bucket, m.getIdCardBackKey(), PRESIGN_TTL)
                : null;

        return new ContractMemberResponse(
                m.getId(),
                m.getContractId(),
                m.getFullName(),
                m.getPhone(),
                m.getIdentityNumber(),
                m.getDateOfBirth(),
                m.getIsPrimaryTenant(),
                m.getIdCardFrontKey(),
                frontUrl,
                m.getIdCardBackKey(),
                backUrl,
                m.getMoveInDate(),
                m.getMoveOutDate(),
                m.getIsActive(),
                m.getCreatedAt()
        );
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}

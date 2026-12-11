package com.rentflow.module.building.service;

import com.rentflow.common.exception.BusinessException;
import com.rentflow.common.exception.ErrorCode;
import com.rentflow.module.building.domain.PricingModel;
import com.rentflow.module.building.domain.ServiceConfig;
import com.rentflow.module.building.domain.TierRule;
import com.rentflow.module.building.dto.ServiceConfigRequest;
import com.rentflow.module.building.dto.ServiceConfigResponse;
import com.rentflow.module.building.mapper.BuildingMapper;
import com.rentflow.module.building.repository.ServiceConfigRepository;
import com.rentflow.security.UserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ServiceConfigService {

    private final ServiceConfigRepository serviceConfigRepository;
    private final BuildingAccessService buildingAccessService;
    private final BuildingMapper buildingMapper;

    @Transactional(readOnly = true)
    public List<ServiceConfigResponse> listServices(UUID buildingId, UserPrincipal principal) {
        buildingAccessService.requireBuildingAccess(buildingId, principal);
        return serviceConfigRepository.findByBuildingIdOrderByServiceTypeAscCreatedAtAsc(buildingId)
                .stream()
                .map(buildingMapper::toServiceConfigResponse)
                .toList();
    }

    @Transactional
    public ServiceConfigResponse createService(UUID buildingId, ServiceConfigRequest request, UserPrincipal principal) {
        buildingAccessService.requireBuildingAccess(buildingId, principal);
        List<TierRule> validatedTiers = validateAndNormalizeTiers(request.pricingModel(), request.tierRules());

        ServiceConfig config = ServiceConfig.builder()
                .buildingId(buildingId)
                .serviceType(request.serviceType())
                .name(request.name().trim())
                .pricingModel(request.pricingModel())
                .unitPrice(request.unitPrice().setScale(2, RoundingMode.HALF_UP))
                .unitLabel(request.unitLabel().trim())
                .tierRules(validatedTiers)
                .isMandatory(request.isMandatory() == null || request.isMandatory())
                .isActive(request.isActive() == null || request.isActive())
                .build();

        return buildingMapper.toServiceConfigResponse(serviceConfigRepository.save(config));
    }

    @Transactional
    public ServiceConfigResponse updateService(
            UUID buildingId,
            UUID serviceId,
            ServiceConfigRequest request,
            UserPrincipal principal
    ) {
        buildingAccessService.requireBuildingAccess(buildingId, principal);
        ServiceConfig config = serviceConfigRepository.findById(serviceId)
                .filter(c -> c.getBuildingId().equals(buildingId))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy cấu hình dịch vụ"));

        List<TierRule> validatedTiers = validateAndNormalizeTiers(request.pricingModel(), request.tierRules());

        config.setServiceType(request.serviceType());
        config.setName(request.name().trim());
        config.setPricingModel(request.pricingModel());
        config.setUnitPrice(request.unitPrice().setScale(2, RoundingMode.HALF_UP));
        config.setUnitLabel(request.unitLabel().trim());
        config.setTierRules(validatedTiers);
        if (request.isMandatory() != null) {
            config.setIsMandatory(request.isMandatory());
        }
        if (request.isActive() != null) {
            config.setIsActive(request.isActive());
        }

        return buildingMapper.toServiceConfigResponse(serviceConfigRepository.save(config));
    }

    @Transactional
    public void deleteService(UUID buildingId, UUID serviceId, UserPrincipal principal) {
        buildingAccessService.requireBuildingAccess(buildingId, principal);
        ServiceConfig config = serviceConfigRepository.findById(serviceId)
                .filter(c -> c.getBuildingId().equals(buildingId))
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy cấu hình dịch vụ"));
        serviceConfigRepository.delete(config);
    }

    private List<TierRule> validateAndNormalizeTiers(PricingModel pricingModel, List<TierRule> tierRules) {
        if (pricingModel != PricingModel.TIERED) {
            return null;
        }
        if (tierRules == null || tierRules.isEmpty()) {
            throw new BusinessException(
                    ErrorCode.INVALID_TIER_RULES,
                    "Phương thức tính bậc thang (TIERED) phải có ít nhất 1 bậc đơn giá"
            );
        }

        List<TierRule> sorted = tierRules.stream()
                .map(tier -> {
                    if (tier.fromUsage() == null || tier.unitPrice() == null) {
                        throw new BusinessException(ErrorCode.INVALID_TIER_RULES, "Mỗi bậc thang phải có mức bắt đầu và đơn giá");
                    }
                    if (tier.fromUsage().compareTo(BigDecimal.ZERO) < 0 || tier.unitPrice().compareTo(BigDecimal.ZERO) < 0) {
                        throw new BusinessException(ErrorCode.INVALID_TIER_RULES, "Mức tiêu thụ và đơn giá bậc thang không được âm");
                    }
                    if (tier.toUsage() != null && tier.toUsage().compareTo(tier.fromUsage()) <= 0) {
                        throw new BusinessException(ErrorCode.INVALID_TIER_RULES, "Mức kết thúc của bậc phải lớn hơn mức bắt đầu");
                    }
                    return new TierRule(
                            tier.fromUsage().setScale(2, RoundingMode.HALF_UP),
                            tier.toUsage() != null ? tier.toUsage().setScale(2, RoundingMode.HALF_UP) : null,
                            tier.unitPrice().setScale(2, RoundingMode.HALF_UP)
                    );
                })
                .sorted(Comparator.comparing(TierRule::fromUsage))
                .toList();

        for (int i = 0; i < sorted.size() - 1; i++) {
            TierRule current = sorted.get(i);
            TierRule next = sorted.get(i + 1);
            if (current.toUsage() == null) {
                throw new BusinessException(
                        ErrorCode.INVALID_TIER_RULES,
                        "Chỉ bậc cuối cùng mới được phép không giới hạn mức kết thúc"
                );
            }
            if (next.fromUsage().compareTo(current.toUsage()) < 0) {
                throw new BusinessException(
                        ErrorCode.INVALID_TIER_RULES,
                        "Các khoảng bậc thang không được chồng lấn nhau"
                );
            }
        }

        return sorted;
    }
}

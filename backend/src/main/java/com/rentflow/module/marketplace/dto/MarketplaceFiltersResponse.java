package com.rentflow.module.marketplace.dto;

import java.util.List;
import java.util.Map;

public record MarketplaceFiltersResponse(
        List<String> cities,
        Map<String, List<String>> districtsByCity
) {}

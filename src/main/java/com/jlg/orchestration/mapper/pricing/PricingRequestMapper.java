package com.jlg.orchestration.mapper.pricing;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface PricingRequestMapper {

        @Mapping(source= "request.itemDetails", target= "itemDetails")
        @Mapping(source = "customerNumber", target= "customerNumber")
                com.jlg.orchestration.dto.outbound.pricing.PricingRequest toOleRequest(
                        com.jlg.orchestration.dto.inbound.pricing.PricingRequest request,
                                String customerNumber);
    }


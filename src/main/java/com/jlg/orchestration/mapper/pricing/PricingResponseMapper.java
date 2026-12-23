package com.jlg.orchestration.mapper.pricing;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface PricingResponseMapper {

    @Mapping(source = "itemDetails", target= "itemDetails")


    com.jlg.orchestration.dto.inbound.pricing.PricingResponse toClientResponse(

            com.jlg.orchestration.dto.outbound.pricing.PricingResponse response);

    com.jlg.orchestration.dto.inbound.pricing.PricingResponse.Item toClientItem(
            com.jlg.orchestration.dto.outbound.pricing.PricingResponse.ItemDetail itemDetail);


}

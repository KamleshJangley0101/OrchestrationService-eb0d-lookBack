package com.jlg.orchestration.mapper.tax;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface TaxRequestMapper {

    @Mapping(target = "customerNumber", source = "customerNumber")
    @Mapping(target = "listItems", source = "request.itemDetails")
    @Mapping(target = "freightQuote", source = "request.freightQuote")

    com.jlg.orchestration.dto.outbound.tax.TaxRequest toAtgRequest(
            com.jlg.orchestration.dto.inbound.tax.TaxRequest request, String customerNumber);

    @Mapping(target = "orderQuantity", source = "quantity")
    @Mapping(target = "lineSequenceNumber", source = "sequenceNumber")

    com.jlg.orchestration.dto.outbound.tax.TaxRequest.Item toAtgItem(
            com.jlg.orchestration.dto.inbound.tax.TaxRequest.Item item);

}

package com.jlg.orchestration.mapper.itemInfo;

import org.mapstruct.Mapper;

import com.jlg.orchestration.dto.outbound.itemInfo.ItemInfoResponse;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

/**
 * Maps the downstream ATG response to the client-facing APIM contract,
 * including field renaming, type conversion, and message conversion.
 */
@Mapper
public interface ItemInfoResponseMapper {

    com.jlg.orchestration.dto.inbound.itemInfo.ItemInfoResponse toClientResponse(ItemInfoResponse response);

    @Mapping(target = "serialized", source = "isSerialized")
    @Mapping(target = "itemHeight", source = "height")
    @Mapping(target = "itemWidth", source = "width")
    @Mapping(target = "itemWeight", source = "weight")
    @Mapping(target = "salesTypeRequired", source = "orderTypeRequired", qualifiedByName = "toSalesTypeRequired")

    com.jlg.orchestration.dto.inbound.itemInfo.ItemInfoResponse.ItemDetail toClientItemDetail(ItemInfoResponse.ItemDetail response);

    @Mapping(target = "url", source = "pdfUrl") com.jlg.orchestration.dto.inbound.itemInfo.ItemInfoResponse.
            ConsultFactoryAttachment toClientConsultFactoryAttachment(ItemInfoResponse.ConsultFactoryAttachment attachment);


    /** {@code messageId}, {@code messageDesc} and {@code action} map straight through by name. */
    com.jlg.orchestration.dto.inbound.itemInfo.ItemInfoResponse.Message toClientMessage(ItemInfoResponse.Message message);

    /**
     * Prepends {@code "S"} to ATG's {@code orderTypeRequired} value to form the client
     * {@code salesTypeRequired} (e.g. {@code "16"} becomes {@code "S16"}). Returns {@code null}
     * for a null/blank value so the field is omitted from the response.
     */
    @Named("toSalesTypeRequired")
    default String toSalesTypeRequired(String orderTypeRequired) {
        if (orderTypeRequired == null || orderTypeRequired.isBlank()) {
            return null;
        }
        return "S" + orderTypeRequired.trim();
    }

}


package com.jlg.orchestration.mapper.itemInfo;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.jlg.orchestration.dto.inbound.itemInfo.ItemInfoRequest;

/**
 * MapStruct mapper that translates the client-facing {@link ItemInfoRequest} into the ATG
 * itemInfo request. Fields are copied by name; {@code customerNumber} is added from the
 * inbound {@code X-Customer-Number} header.
 */
@Mapper
public interface ItemInfoRequestMapper {

        @Mapping(target = "items", source = "request.itemDetails")
        @Mapping(target = "customerNumber", source = "customerNumber")
        com.jlg.orchestration.dto.outbound.itemInfo.ItemInfoRequest toAtgRequest(
                        ItemInfoRequest request, String customerNumber);
}


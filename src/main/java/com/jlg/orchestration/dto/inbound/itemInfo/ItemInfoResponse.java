package com.jlg.orchestration.dto.inbound.itemInfo;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Client-facing response for {@code POST /api/v1/products/item-info}. Identical to the ATG
 * itemInfo response (same field names and JSON types); fields ATG omits are omitted here too.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ItemInfoResponse(
        List<ItemDetail> itemDetails,
        String customerNumber) {

        @JsonInclude(JsonInclude.Include.NON_NULL)
        public record ItemDetail(
                Boolean itemNotFound,
                ConsultFactory consultFactory,
                String itemNumber,
                Boolean orderable,
                Boolean serialized,
                String actualHeight,
                String productSubType,
                List<String> connectionType,
                Boolean hazmat,
                String commodityCode,
                String itemDescription,
                String displayItemNumber,
                Boolean netItem,
                String maximumFlow,
                String maximumPressure,
                Double itemHeight,
                Boolean existingItem,
                Boolean alternateItemsExist,
                String unitOfMeasure,
                String actualWidth,
                Boolean newItem,
                List<String> crossRefParts,
                Double itemWeight,
                Double itemLength,
                String insideDiameter,
                String sealMaterial,
                Boolean returnable,
                Boolean phantomItem,
                Boolean customerItem,
                String warehouseId,
                String operatingPressure,
                List<Message> messages,
                String actualDepth,
                String valueClass,
                Boolean serialNumRequired,
                String micronRating,
                String maximumAirFlow,
                String longDescription,
                List<PhantomItem> phantomItems,
                String specialPackaging,
                Boolean consultFactoryItem,
                String filterFuelType,
                String connectionSize,
                String hourRating,
                String outsideDiameter,
                String freightType,
                List<String> feature,
                List<String> includedComponent,
                String initialResistanceAtFPM,
                String maximumTemperature,
                String mediaMaterial,
                Double quoteWeight,
                String calloutText,
                Boolean directShipItem,
                Boolean competitiveItem,
                Boolean passThruPart,
                String salesTypeRequired,
                Boolean discontinuedItem,
                Boolean supersedeItem,
                String supersedeItemNumber,
                Boolean item289,
                Boolean coreReqItem,
                java.math.BigDecimal coreReturnAmount,
                String pleatType,
                String filterDesign,
                String finalResistanceAtFPM,
                String supersedeItemUrl,
                String erpEnvironment,
                Boolean rebuiltItem,
                List<String> material,
                String threadSize,
                String fluidType,
                String gasketMaterialThickness,
                String usedOnBrand,
                String modelNumber,
                String itemClass,
                Double itemWidth,
                Boolean salesLiterature) {}

        @JsonInclude(JsonInclude.Include.NON_NULL)
        public record Message(String messageId, String messageDesc, String action){}

        /** Component of a phantom (kit) item. */
        @JsonInclude(JsonInclude.Include.NON_NULL)
        public record PhantomItem(
                Integer quantity,
                String description,
                String componentItemNumber) {}

        @JsonInclude(JsonInclude.Include.NON_NULL)
        public record ConsultFactory(
                Boolean customerView,
                Boolean approved,
                Boolean customerOrder,
                String approvedDate,
                List<ConsultFactoryComment> comments, ConsultFactoryNote note,
                List<ConsultFactoryAttachment> attachments){}

        @JsonInclude(JsonInclude.Include.NON_NULL)
        public record ConsultFactoryComment(
                String commentType,
                String comment){}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ConsultFactoryNote(
            String noteName,
            String noteInfo){}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ConsultFactoryAttachment(
            String title,
            String url){}
}


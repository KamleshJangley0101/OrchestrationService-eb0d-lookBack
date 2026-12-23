package com.jlg.orchestration.dto.outbound.itemInfo;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * ATG itemInfo response ({@code /api/v1/products/itemInfo}). Field names and JSON types match
 * ATG exactly (some numbers/booleans are strings in ATG, e.g. {@code weight}, {@code alternateItemsExist}).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ItemInfoResponse(
        List<ItemDetail> itemDetails,
        String customerNumber) {

        @JsonIgnoreProperties(ignoreUnknown = true)
        public record ItemDetail(
                Boolean itemNotFound,
                ConsultFactory consultFactory,
                String itemNumber,
                Boolean orderable,
                @JsonProperty("isSerialized") Boolean isSerialized,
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
                Double height,
                Boolean existingItem,
                Boolean alternateItemsExist,
                String unitOfMeasure,
                String actualWidth,
                Boolean newItem,
                List<String> crossRefParts,
                String weight,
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
                Boolean noChargeItem,
                Boolean directShipItem,
                Boolean competitiveItem,
                Boolean passThruPart,
                String orderTypeRequired,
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
                Double width,
                Boolean salesLiterature) {}

        /** Informational message returned by ATG for an item. */
        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Message(String messageId, String messageDesc, String action) {}

        /** Component of a phantom (kit) item. */
        @JsonIgnoreProperties(ignoreUnknown = true)
        public record PhantomItem(
                Integer quantity,
                String description,
                String componentItemNumber) {}

     @JsonIgnoreProperties(ignoreUnknown = true)
     public record ConsultFactory(
             Boolean customerView,
             Boolean approved,
             Boolean customerOrder,
             String approvedDate,
             List<ConsultFactoryComment> comments, ConsultFactoryNote note,
             List<ConsultFactoryAttachment> attachments){}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ConsultFactoryComment(String commentType, String comment){}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ConsultFactoryNote(String noteName, String noteInfo){}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ConsultFactoryAttachment(
            String title,
            String pdfUrl){}

}


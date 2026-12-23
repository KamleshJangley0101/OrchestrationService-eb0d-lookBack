package com.jlg.orchestration.mapper.tax;

import com.jlg.orchestration.dto.inbound.tax.TaxRequest;
import com.jlg.orchestration.dto.inbound.tax.TaxResponse;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


public class TaxResponseMapper {

    private TaxResponseMapper(){}

    public static TaxResponse toClientResponse(
            com.jlg.orchestration.dto.outbound.tax.TaxResponse atgResponse, TaxRequest request) {
        if (atgResponse == null || atgResponse.listItems() == null) {throw new IllegalStateException("Incomplete ATG tax response");
        }
        Map<Integer, String> itemNumberBySequence = new HashMap<>();
        for (TaxRequest.Item item : request.itemDetails()) {
            if (itemNumberBySequence.putIfAbsent(
                    item.sequenceNumber(),
                    item.itemNumber()) != null) {
                throw new IllegalArgumentException("Duplicate sequenceNumber in request");
            }
        }
        Set<Integer> returnedSequence = new HashSet<>();
        List<TaxResponse.Item> items = atgResponse.listItems().stream().map(item -> {
            if (item == null || item.lineSequenceNumber() == null) {
                throw new IllegalStateException("ATG returned an item without a line sequence");
            }
            if(item.taxAmount() == null || item.rate() == null){ throw new IllegalStateException("ATG return an item without tax amount or tax rate");}

            Integer sequence = item.lineSequenceNumber();
            if (!returnedSequence.add(sequence) || !itemNumberBySequence.containsKey(sequence)) {
                throw new IllegalStateException("ATG returned an unexpected or duplicate line");
            }
            return new TaxResponse.Item(itemNumberBySequence.get(sequence), sequence, item.taxAmount(), item.rate(), item.coreReturnTax());
        }).toList();
        if (returnedSequence.size() != itemNumberBySequence.size()) {
            throw new IllegalStateException("ATG did not return every submitted line");
        }
        TaxResponse.FreightQuote freightQuote = null;
        if(atgResponse.freightQuote() != null && atgResponse.freightQuote().freightTaxAmount() != null )
        { freightQuote = new TaxResponse.FreightQuote(new BigDecimal(atgResponse.freightQuote().freightTaxAmount()));}
            return new TaxResponse(items, freightQuote);
    }
}

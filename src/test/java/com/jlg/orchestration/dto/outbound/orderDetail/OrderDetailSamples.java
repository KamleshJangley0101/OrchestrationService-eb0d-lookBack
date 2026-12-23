package com.jlg.orchestration.dto.outbound.orderDetail;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Shared OLE orderInfoWithReturn payloads for order-detail tests.
 */
public final class OrderDetailSamples {

	private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

	/** OLE sample from the requirement: numbers and booleans quoted, arrays empty, extra fields present. */
	public static final String OLE_SAMPLE_JSON = """
			{
			  "freight2": "P",
			  "orderNumber": "e22619760",
			  "deliveryMethod": "GROUND",
			  "freight": "P",
			  "specialCharges": [],
			  "shipWarehouseDesc": "ATL",
			  "creditHold": "false",
			  "deliveryMethod2": "BEST WAY*",
			  "coreReturnAmountTotal": 0.0,
			  "coreReturnExist": false,
			  "orderTpbs": [],
			  "freightQuote": {
			    "freightQuotedOrder": "false",
			    "totalQuotedFreightAmount": "0.0"
			  },
			  "returnEligible": false,
			  "salesTypeText": "CONVENTIONAL ORDER",
			  "shipViaCode": "01",
			  "email": "customer@example.com",
			  "freight2Desc": "PREPAID FREIGHT",
			  "salesType": "S11",
			  "orderSource": "S",
			  "renewal": false,
			  "liftIncluded": false,
			  "shippingMethod": "Primary",
			  "machineOrder": false,
			  "shipViaCodeDesc": "UPS GROUND",
			  "customerCommunications": [],
			  "shippingInstruction": "PARTIAL & B/O",
			  "customerNumber": "1001001",
			  "languageCode": "001",
			  "storeId": "2342",
			  "shipments": [],
			  "shipVia2": "28",
			  "shipWarehouse": "401",
			  "shipVia2Desc": "BEST WAY",
			  "orderDetails": [
			    {
			      "unitPrice": "846.65",
			      "itemNumber": "0060023",
			      "shipFrom": "WAREHOUSE 222, PA, 15026",
			      "noCharge": "false",
			      "deliveryMethod": "GROUND",
			      "totalPrice": "846.65",
			      "warehouseDesc": "PDC",
			      "warehouse": "222",
			      "orderQuantity": "1",
			      "taxRate": "0.0",
			      "thumbnailImageUrl": "https://images.example.com/assetstream/134495/51363.webp",
			      "lineSequenceNumber": "1",
			      "freightCode": "P",
			      "itemDescription": "ACTUATOR, ADECO",
			      "netItem": "false",
			      "productURL": "/parts/p/0060023",
			      "shipViaCode": "01",
			      "taxAmount": "0.0"
			    }
			  ],
			  "shippingAddress": {
			    "country": "US",
			    "city": "OYSTER CREEK",
			    "address1": "2410 FM 523",
			    "postalCode": "77541",
			    "state": "TX",
			    "customerName": "0042 SUNBELT RENTALS."
			  },
			  "shipToNumber": "00014097",
			  "orderDate": "2026-09-28 00:00:00.00000-05:00",
			  "poNumber": "TEST",
			  "user": "customer-user",
			  "freightDesc": "PREPAID FREIGHT"
			}""";

	/** OLE payload with the arrays that are empty in the sample populated, using the assumed source names. */
	public static final String OLE_POPULATED_ARRAYS_JSON = """
			{
			  "orderNumber": "e22619760",
			  "shipViaAccount": "HFLAS",
			  "incoTerm": "DAP",
			  "broker": "BRK1",
			  "shipViaCC2": "HDKAH",
			  "incoTerm2": "FCA",
			  "broker2": "BRK2",
			  "freightQuote": {
			    "freightQuotedOrder": "true",
			    "totalQuotedFreightAmount": "13.43"
			  },
			  "orderDetails": [
			    {
			      "lineSequenceNumber": "2",
			      "itemNumber": "ITEM-1001",
			      "orderQuantity": "3",
			      "listPrice": "150.00",
			      "unitPrice": "125.00",
			      "totalPrice": "375.00",
			      "freightCode": "C",
			      "shipViaCode": "02",
			      "shipViaAccount": "ACC-1",
			      "incoTerm": "EXW",
			      "broker": "BRK3",
			      "namedPlace": "Dallas",
			      "industryItemNumber": "IND-1",
			      "customerItemNumber": "CUS-1",
			      "equipmentSerialNumber": "SER-1"
			    }
			  ],
			  "specialCharges": [
			    {
			      "sequence": "1",
			      "chargeId": "OEP",
			      "chargeCode": "1",
			      "amount": "-3.0",
			      "itemReference": "1",
			      "description": "coupon3"
			    }
			  ],
			  "orderTpbs": [
			    {
			      "shipVia": "01",
			      "shipViaAccount": "TPB-ACC",
			      "tpbName": "Third Party Inc",
			      "tpbAddress1": "1 Main St",
			      "tpbAddress2": "Suite 2",
			      "tpbAddress3": "Floor 3",
			      "tpbCity": "Dallas",
			      "tpbState": "TX",
			      "tpbPostal": "75001",
			      "tpbCountry": "US"
			    }
			  ],
			  "shipments": [
			    {
			      "shipSeq": "1",
			      "invoiceNumber": "INV-1",
			      "invoiceSequence": "01",
			      "shipmentDate": "2026-09-29",
			      "trackingNumber": "1Z999",
			      "invoiceAmount": "846.65",
			      "freightCode": "P",
			      "broker": "BRK4",
			      "comments": "Left at dock",
			      "details": [
			        {
			          "sequenceNumber": "1",
			          "itemNumber": "0060023",
			          "unitPrice": "846.65",
			          "listPrice": "900.00",
			          "totalPrice": "846.65",
			          "quantity": "1",
			          "taxAmount": "1.5",
			          "taxRate": "0.07"
			        }
			      ],
			      "specialCharges": [
			        {
			          "sequenceNumber": "1",
			          "invoiceNumber": "INV-1",
			          "id": "FRT",
			          "amount": "12.5",
			          "description": "Freight"
			        }
			      ]
			    }
			  ]
			}""";

	private OrderDetailSamples() {}

	public static OrderDetailResponse oleSample() {
		return read(OLE_SAMPLE_JSON);
	}

	public static OrderDetailResponse olePopulatedArrays() {
		return read(OLE_POPULATED_ARRAYS_JSON);
	}

	public static OrderDetailResponse read(String json) {
		try {
			return OBJECT_MAPPER.readValue(json, OrderDetailResponse.class);
		} catch (JsonProcessingException ex) {
			throw new IllegalStateException(ex);
		}
	}
}

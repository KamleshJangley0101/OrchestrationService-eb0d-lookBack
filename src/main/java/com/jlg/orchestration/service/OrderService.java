package com.jlg.orchestration.service;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import com.jlg.orchestration.client.RestApiClient;
import com.jlg.orchestration.dto.inbound.orderSubmit.OrderSubmitRequest;
import com.jlg.orchestration.dto.outbound.orderDetail.OrderDetailResponse;
import com.jlg.orchestration.dto.outbound.orderSubmit.OrderSubmitResponse;
import com.jlg.orchestration.exception.OutboundApiException;
import com.jlg.orchestration.mapper.orderDetail.OrderDetailResponseMapper;
import com.jlg.orchestration.mapper.orderSubmit.OrderSubmitRequestMapper;
import com.jlg.orchestration.mapper.orderSubmit.OrderSubmitResponseMapper;
/**
 * Orchestrates order submission and order detail retrieval by translating client requests into the
 * OLE API format, invoking the downstream service, and mapping the response back.
 */
@Service
public class OrderService {
private static final String ORDER_SUBMIT_API = "order-submit";
private static final String ORDER_DETAIL_API = "order-detail";
static final String ORDER_NOT_FOUND = "Order not found";
private static final OrderSubmitRequestMapper ORDER_SUBMIT_REQUEST_MAPPER = Mappers.getMapper(OrderSubmitRequestMapper.class);
private static final OrderSubmitResponseMapper ORDER_SUBMIT_RESPONSE_MAPPER = Mappers.getMapper(OrderSubmitResponseMapper.class);
private static final OrderDetailResponseMapper ORDER_DETAIL_RESPONSE_MAPPER = Mappers.getMapper(OrderDetailResponseMapper.class);
private final RestApiClient apiClient;
private final String oleApisBaseUrl;
/**
 * @param apiClient      HTTP client used to invoke downstream OLE REST endpoints
 * @param oleApisBaseUrl base URL for all OLE API calls (bound from {@code ole-apis.base-url})
 */
public OrderService(RestApiClient apiClient, @Value("${ole-apis.base-url}") String oleApisBaseUrl) {
this.apiClient = apiClient;
this.oleApisBaseUrl = oleApisBaseUrl;
}
/**
 * Submits an order to the OLE back end.
 *
 * @param request        client-facing order payload
 * @param customerNumber value of the inbound {@code X-Customer-Number} header, forwarded
 *                       to OLE in the outbound request body
 * @return order confirmation returned by OLE
 * @throws OutboundApiException if the downstream call fails
 */
public com.jlg.orchestration.dto.inbound.orderSubmit.OrderSubmitResponse submitOrder(
OrderSubmitRequest request, String customerNumber) {
OrderSubmitResponse oleResponse =
apiClient.post(oleApisBaseUrl, ORDER_SUBMIT_API,
ORDER_SUBMIT_REQUEST_MAPPER.toOleRequest(request, customerNumber),
OrderSubmitResponse.class);
return ORDER_SUBMIT_RESPONSE_MAPPER.toClientResponse(oleResponse);
}
/**
 * Retrieves the details of a single order from the OLE back end.
 *
 * @param orderId        OLE order number, sent as the {@code orderNumber} query parameter
 * @param customerNumber value of the inbound {@code X-Customer-Number} header, sent as the
 *                       {@code customerNumber} query parameter
 * @return order detail in the client-facing format
 * @throws ResponseStatusException 404 with {@value #ORDER_NOT_FOUND} if OLE returns 404
 * @throws OutboundApiException if the downstream call otherwise fails
 */
public com.jlg.orchestration.dto.inbound.orderDetail.OrderDetailResponse getOrderDetail(
String orderId, String customerNumber) {
OrderDetailResponse oleResponse;
try {
oleResponse = apiClient.get(oleApisBaseUrl, ORDER_DETAIL_API, OrderDetailResponse.class, orderId, customerNumber);
} catch (OutboundApiException ex) {
// OLE's 404 body has no message the shared handler can surface, so replace it with our own
if (ex.getStatusCode() == HttpStatus.NOT_FOUND.value()) {
throw new ResponseStatusException(HttpStatus.NOT_FOUND, ORDER_NOT_FOUND, ex);
}
throw ex;
}
return ORDER_DETAIL_RESPONSE_MAPPER.toClientResponse(oleResponse);
}
}
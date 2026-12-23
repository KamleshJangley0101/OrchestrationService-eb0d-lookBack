package com.jlg.orchestration.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.jlg.orchestration.dto.inbound.orderDetail.OrderDetailResponse;
import com.jlg.orchestration.dto.inbound.orderSubmit.OrderSubmitRequest;
import com.jlg.orchestration.dto.inbound.orderSubmit.OrderSubmitResponse;
import com.jlg.orchestration.service.OrderService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController implements OrderApi {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @Override
    @PostMapping("/order-submit")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderSubmitResponse submitOrder(
            @Valid @RequestBody OrderSubmitRequest request,
            @RequestHeader("X-Customer-Number") String customerNumber) {
        return orderService.submitOrder(request, customerNumber);
    }

    @Override
    @GetMapping("/{orderId}")
    public OrderDetailResponse getOrderDetail(
            @PathVariable String orderId,
            @RequestHeader("X-Customer-Number") String customerNumber) {
        return orderService.getOrderDetail(orderId, customerNumber);
    }
}
package com.jlg.orchestration.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jlg.orchestration.dto.inbound.itemInfo.ItemInfoRequest;
import com.jlg.orchestration.dto.inbound.itemInfo.ItemInfoResponse;
import com.jlg.orchestration.service.ItemInfoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/products")
public class ItemInfoController implements ItemInfoApi {

        private final ItemInfoService itemInfoService;

        public ItemInfoController(ItemInfoService itemInfoService) {
                this.itemInfoService = itemInfoService;
        }

        @Override
        @PostMapping("/item-info")
        public ItemInfoResponse getItemInfo(
                        @Valid @RequestBody ItemInfoRequest request,
                        @RequestHeader("X-Customer-Number") String customerNumber) {
                return itemInfoService.getItemInfo(request, customerNumber);
        }
}


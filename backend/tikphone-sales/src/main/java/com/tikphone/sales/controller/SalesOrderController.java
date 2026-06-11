package com.tikphone.sales.controller;

import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.PageResult;
import com.tikphone.common.result.R;
import com.tikphone.sales.entity.SalesOrder;
import com.tikphone.sales.service.SalesOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Sales Orders", description = "Sales order management")
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class SalesOrderController extends BaseController {

    private final SalesOrderService orderService;

    @Operation(summary = "List orders")
    @GetMapping
    @PreAuthorize("hasAuthority('sales:order:view')")
    public R<PageResult<SalesOrder>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Long salesUserId) {
        return orderService.listOrders(page, size, status, customerId, salesUserId, getCurrentOrgId());
    }

    @Operation(summary = "Create order")
    @PostMapping
    @PreAuthorize("hasAuthority('sales:order:view')")
    public R<SalesOrder> create(@RequestBody SalesOrder order) {
        if (order.getSalesUserId() == null) order.setSalesUserId(getCurrentUserId());
        if (order.getOrgId() == null) order.setOrgId(getCurrentOrgId());
        return orderService.createOrder(order);
    }

    @Operation(summary = "Update order status")
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('sales:order:view')")
    public R<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        return orderService.updateStatus(id, status);
    }
}

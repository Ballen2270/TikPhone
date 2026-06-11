package com.tikphone.inventory.controller;

import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.PageResult;
import com.tikphone.common.result.R;
import com.tikphone.inventory.entity.PhoneStock;
import com.tikphone.inventory.service.PhoneStockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "Phone Inventory", description = "Phone stock management by IMEI")
@RestController
@RequestMapping("/api/v1/phone-stock")
@RequiredArgsConstructor
public class PhoneStockController extends BaseController {

    private final PhoneStockService stockService;

    @Operation(summary = "List phone stock")
    @GetMapping
    @PreAuthorize("hasAuthority('inventory:stock:view')")
    public R<PageResult<PhoneStock>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) Integer status) {
        return stockService.listStock(page, size, brand, model, status, getCurrentOrgId());
    }

    @Operation(summary = "Get phone by IMEI")
    @GetMapping("/imei/{imei}")
    @PreAuthorize("hasAuthority('inventory:stock:view')")
    public R<PhoneStock> getByImei(@PathVariable String imei) {
        return stockService.getByImei(imei);
    }

    @Operation(summary = "Add phone to inventory")
    @PostMapping
    @PreAuthorize("hasAuthority('inventory:stock:view')")
    public R<PhoneStock> add(@RequestBody PhoneStock stock) {
        if (stock.getOrgId() == null) stock.setOrgId(getCurrentOrgId());
        return stockService.addPhone(stock);
    }

    @Operation(summary = "Update phone status")
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('inventory:stock:view')")
    public R<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        return stockService.updateStatus(id, status);
    }

    @Operation(summary = "Inventory stats")
    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('inventory:stock:view')")
    public R<Map<String, Object>> stats() {
        return stockService.getStats(getCurrentOrgId());
    }
}

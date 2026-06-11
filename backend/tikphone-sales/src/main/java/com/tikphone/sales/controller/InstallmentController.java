package com.tikphone.sales.controller;

import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.PageResult;
import com.tikphone.common.result.R;
import com.tikphone.sales.entity.InstallmentContract;
import com.tikphone.sales.entity.InstallmentPayment;
import com.tikphone.sales.service.InstallmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Installment Management", description = "Installment contracts and payments")
@RestController
@RequestMapping("/api/v1/installments")
@RequiredArgsConstructor
public class InstallmentController extends BaseController {

    private final InstallmentService installmentService;

    @Operation(summary = "List installment contracts")
    @GetMapping
    @PreAuthorize("hasAuthority('sales:installment:view')")
    public R<PageResult<InstallmentContract>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long customerId) {
        return installmentService.listContracts(page, size, status, customerId);
    }

    @Operation(summary = "Get contract detail")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('sales:installment:view')")
    public R<InstallmentContract> getDetail(@PathVariable Long id) {
        return installmentService.getDetail(id);
    }

    @Operation(summary = "Create installment contract")
    @PostMapping
    @PreAuthorize("hasAuthority('sales:installment:view')")
    public R<InstallmentContract> create(@RequestBody InstallmentContract contract) {
        if (contract.getOrgId() == null) contract.setOrgId(getCurrentOrgId());
        return installmentService.createContract(contract);
    }

    @Operation(summary = "Get payment schedule")
    @GetMapping("/{id}/payments")
    @PreAuthorize("hasAuthority('sales:installment:view')")
    public R<List<InstallmentPayment>> getPayments(@PathVariable Long id) {
        return installmentService.getPayments(id);
    }

    @Operation(summary = "Record a payment")
    @PostMapping("/{id}/payments")
    @PreAuthorize("hasAuthority('sales:installment:view')")
    public R<Void> recordPayment(@PathVariable Long id, @RequestBody InstallmentPayment payment) {
        return installmentService.recordPayment(id, payment);
    }

    @Operation(summary = "Get overdue installments")
    @GetMapping("/overdue")
    @PreAuthorize("hasAuthority('sales:installment:view')")
    public R<PageResult<InstallmentContract>> overdue(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return installmentService.getOverdue(page, size);
    }
}

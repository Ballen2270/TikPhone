package com.tikphone.crm.controller;

import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.PageResult;
import com.tikphone.common.result.R;
import com.tikphone.common.utils.SecurityUtil;
import com.tikphone.crm.entity.Customer;
import com.tikphone.crm.entity.CustomerNeed;
import com.tikphone.crm.mapper.CustomerNeedMapper;
import com.tikphone.crm.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Customer Management", description = "CRM customer CRUD, status, pool, assignment")
@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
public class CustomerController extends BaseController {

    private final CustomerService customerService;
    private final CustomerNeedMapper needMapper;

    @Operation(summary = "List customers (paginated with filters)")
    @GetMapping
    @PreAuthorize("hasAuthority('crm:customer:view')")
    public R<PageResult<Customer>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) Long assignedUserId,
            @RequestParam(required = false) String sourcePlatform,
            @RequestParam(required = false) Long orgId,
            @RequestParam(required = false) Boolean inPool) {
        // Enforce org isolation: non-boss users can only see their own org's customers
        Long effectiveOrgId = SecurityUtil.isBoss() ? orgId : getCurrentOrgId();
        return customerService.listCustomers(page, size, keyword, status, level, assignedUserId, sourcePlatform, effectiveOrgId, inPool);
    }

    @Operation(summary = "Get customer detail")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('crm:customer:view')")
    public R<Customer> getDetail(@PathVariable Long id) {
        Long currentOrgId = getCurrentOrgId();
        return customerService.getDetail(id, currentOrgId);
    }

    @Operation(summary = "Create customer")
    @PostMapping
    @PreAuthorize("hasAuthority('crm:customer:add')")
    public R<Customer> create(@RequestBody Customer customer) {
        if (customer.getOrgId() == null) customer.setOrgId(getCurrentOrgId());
        return customerService.createCustomer(customer);
    }

    @Operation(summary = "Update customer")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('crm:customer:edit')")
    public R<Customer> update(@PathVariable Long id, @RequestBody Customer customer) {
        return customerService.updateCustomer(id, customer);
    }

    @Operation(summary = "Delete customer (logical)")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('crm:customer:delete')")
    public R<Void> delete(@PathVariable Long id) {
        // Use removeById which respects @TableLogic for logical delete
        customerService.removeById(id);
        return R.ok();
    }

    @Operation(summary = "Update customer status (sales funnel)")
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('crm:customer:edit')")
    public R<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        return customerService.updateStatus(id, status);
    }

    @Operation(summary = "Update customer level")
    @PutMapping("/{id}/level")
    @PreAuthorize("hasAuthority('crm:customer:assign')")
    public R<Void> updateLevel(@PathVariable Long id, @RequestParam String level) {
        return customerService.updateLevel(id, level);
    }

    @Operation(summary = "Assign customer to sales user")
    @PutMapping("/{id}/assign")
    @PreAuthorize("hasAuthority('crm:customer:assign')")
    public R<Void> assign(@PathVariable Long id, @RequestParam Long userId) {
        return customerService.assignCustomer(id, userId, "ASSIGN");
    }

    @Operation(summary = "Batch assign customers")
    @PostMapping("/batch-assign")
    @PreAuthorize("hasAuthority('crm:customer:assign')")
    public R<Void> batchAssign(@RequestBody java.util.List<Long> customerIds, @RequestParam Long userId) {
        for (Long id : customerIds) {
            customerService.assignCustomer(id, userId, "BATCH_ASSIGN");
        }
        return R.ok();
    }

    @Operation(summary = "List public pool customers")
    @GetMapping("/pool")
    @PreAuthorize("hasAuthority('crm:customer:view')")
    public R<PageResult<Customer>> pool(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return customerService.listCustomers(page, size, null, null, null, null, null, null, true);
    }

    @Operation(summary = "Reclaim customer to pool")
    @PostMapping("/{id}/reclaim")
    @PreAuthorize("hasAuthority('crm:customer:assign')")
    public R<Void> reclaim(@PathVariable Long id) {
        return customerService.reclaimToPool(id);
    }

    @Operation(summary = "Get customer needs")
    @GetMapping("/{id}/needs")
    @PreAuthorize("hasAuthority('crm:customer:view')")
    public R<CustomerNeed> getNeeds(@PathVariable Long id) {
        CustomerNeed need = needMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<CustomerNeed>()
                        .eq(CustomerNeed::getCustomerId, id));
        return R.ok(need);
    }

    @Operation(summary = "Upsert customer needs")
    @PutMapping("/{id}/needs")
    @PreAuthorize("hasAuthority('crm:customer:edit')")
    public R<CustomerNeed> upsertNeeds(@PathVariable Long id, @RequestBody CustomerNeed need) {
        return customerService.upsertNeed(id, need);
    }
}

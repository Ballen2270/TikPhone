package com.tikphone.crm.controller;

import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.PageResult;
import com.tikphone.common.result.R;
import com.tikphone.crm.entity.Customer;
import com.tikphone.crm.entity.FollowUpRecord;
import com.tikphone.crm.service.FollowUpService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Follow-up Records", description = "Customer follow-up management")
@RestController
@RequestMapping("/api/v1/follow-ups")
@RequiredArgsConstructor
public class FollowUpController extends BaseController {

    private final FollowUpService followUpService;

    @Operation(summary = "List follow-up records")
    @GetMapping
    @PreAuthorize("hasAuthority('crm:followup:view')")
    public R<PageResult<FollowUpRecord>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) Long executorId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return followUpService.listFollowUps(page, size, customerId, type, executorId, startDate, endDate);
    }

    @Operation(summary = "Add follow-up for customer")
    @PostMapping
    @PreAuthorize("hasAuthority('crm:followup:add')")
    public R<FollowUpRecord> create(@RequestBody FollowUpRecord record) {
        if (record.getExecutorId() == null) record.setExecutorId(getCurrentUserId());
        return followUpService.createFollowUp(record);
    }

    @Operation(summary = "Get today's follow-up reminders")
    @GetMapping("/reminders")
    @PreAuthorize("hasAuthority('crm:followup:view')")
    public R<PageResult<FollowUpRecord>> reminders(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return followUpService.getTodayReminders(page, size, getCurrentUserId());
    }

    @Operation(summary = "Get overdue follow-ups")
    @GetMapping("/overdue")
    @PreAuthorize("hasAuthority('crm:followup:view')")
    public R<PageResult<Customer>> overdue(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return followUpService.getOverdueFollowUps(page, size);
    }
}

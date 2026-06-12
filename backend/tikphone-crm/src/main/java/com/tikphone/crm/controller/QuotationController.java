package com.tikphone.crm.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.PageResult;
import com.tikphone.common.result.R;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.crm.entity.Quotation;
import com.tikphone.crm.mapper.QuotationMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

@Tag(name = "Quotation Management", description = "Price quotation CRUD")
@RestController
@RequestMapping("/api/v1/quotations")
@RequiredArgsConstructor
public class QuotationController extends BaseController {

    private final QuotationMapper quotationMapper;
    private final RedisUtil redisUtil;

    @Operation(summary = "List quotations")
    @GetMapping
    @PreAuthorize("hasAuthority('crm:quotation:view')")
    public R<PageResult<Quotation>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<Quotation> wrapper = new LambdaQueryWrapper<Quotation>()
                .eq(Quotation::getIsDeleted, 0)
                .eq(customerId != null, Quotation::getCustomerId, customerId)
                .eq(status != null, Quotation::getStatus, status)
                .orderByDesc(Quotation::getCreateTime);
        Page<Quotation> result = quotationMapper.selectPage(new Page<>(page, size), wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "Create quotation")
    @PostMapping
    @PreAuthorize("hasAuthority('crm:quotation:view')")
    public R<Quotation> create(@RequestBody Quotation quotation) {
        quotation.setQuotationNo(generateQuotationNo());
        quotation.setStatus(1); // Valid
        if (quotation.getExecutorId() == null) quotation.setExecutorId(getCurrentUserId());
        if (quotation.getOrgId() == null) quotation.setOrgId(getCurrentOrgId());
        quotationMapper.insert(quotation);
        return R.ok(quotation);
    }

    @Operation(summary = "Update quotation status")
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('crm:quotation:view')")
    public R<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        Quotation q = quotationMapper.selectById(id);
        if (q != null) {
            q.setStatus(status);
            quotationMapper.updateById(q);
        }
        return R.ok();
    }

    private String generateQuotationNo() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String key = RedisUtil.SEQ_PREFIX + "quotation:" + datePart;
        Long seq = redisUtil.incrementWithTtl(key, 2, TimeUnit.DAYS);
        return String.format("QT-%s-%03d", datePart, seq);
    }
}

package com.tikphone.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tikphone.common.base.BaseController;
import com.tikphone.common.exception.BizException;
import com.tikphone.common.result.PageResult;
import com.tikphone.common.result.R;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.inventory.entity.PhoneStock;
import com.tikphone.inventory.entity.StockOutRecord;
import com.tikphone.inventory.mapper.PhoneStockMapper;
import com.tikphone.inventory.mapper.StockOutRecordMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

@Tag(name = "Stock Out", description = "Outbound inventory records")
@RestController
@RequestMapping("/api/v1/stock-out")
@RequiredArgsConstructor
public class StockOutController extends BaseController {

    private final StockOutRecordMapper stockOutMapper;
    private final PhoneStockMapper phoneStockMapper;
    private final RedisUtil redisUtil;

    @Operation(summary = "List stock-out records")
    @GetMapping
    @PreAuthorize("hasAuthority('inventory:stockout:view')")
    public R<PageResult<StockOutRecord>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<StockOutRecord> result = stockOutMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<StockOutRecord>()
                        .eq(StockOutRecord::getIsDeleted, 0)
                        .orderByDesc(StockOutRecord::getCreateTime));
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "Create stock-out record")
    @PostMapping
    @PreAuthorize("hasAuthority('inventory:stockout:view')")
    @Transactional
    public R<StockOutRecord> create(@RequestBody StockOutRecord record) {
        record.setStockOutNo(generateStockOutNo());
        record.setOperatorId(getCurrentUserId());
        if (record.getOrgId() == null) record.setOrgId(getCurrentOrgId());

        // Update phone stock status with validation
        if (record.getPhoneStockId() != null) {
            PhoneStock stock = phoneStockMapper.selectById(record.getPhoneStockId());
            if (stock == null) {
                throw new BizException(3001, "Phone stock not found");
            }
            if (record.getOutType() == 1) { // Sale
                // Validate: only IN_STOCK(1) or RESERVED(2) can be sold
                if (stock.getStatus() != 1 && stock.getStatus() != 2) {
                    throw new BizException(3004, "Phone is not available for sale (current status: " + stock.getStatus() + ")");
                }
                stock.setStatus(3); // Sold
                stock.setSoldOrderId(record.getOrderId());
            } else if (record.getOutType() == 2) { // Transfer
                if (record.getTargetOrgId() == null) {
                    throw new BizException(3005, "Target org ID is required for transfer");
                }
                stock.setOrgId(record.getTargetOrgId());
            } else if (record.getOutType() == 3) { // Repair
                stock.setStatus(4); // In repair
            }
            phoneStockMapper.updateById(stock);
        }

        stockOutMapper.insert(record);
        return R.ok(record);
    }

    private String generateStockOutNo() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String key = RedisUtil.SEQ_PREFIX + "stockout:" + datePart;
        Long seq = redisUtil.incrementWithTtl(key, 2, TimeUnit.DAYS);
        return String.format("SO-%s-%03d", datePart, seq);
    }
}

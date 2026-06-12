package com.tikphone.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.PageResult;
import com.tikphone.common.result.R;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.inventory.entity.PhoneStock;
import com.tikphone.inventory.entity.StockInRecord;
import com.tikphone.inventory.mapper.PhoneStockMapper;
import com.tikphone.inventory.mapper.StockInRecordMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

@Tag(name = "Stock In", description = "Inbound inventory records")
@RestController
@RequestMapping("/api/v1/stock-in")
@RequiredArgsConstructor
public class StockInController extends BaseController {

    private final StockInRecordMapper stockInMapper;
    private final PhoneStockMapper phoneStockMapper;
    private final RedisUtil redisUtil;

    @Operation(summary = "List stock-in records")
    @GetMapping
    @PreAuthorize("hasAuthority('inventory:stockin:view')")
    public R<PageResult<StockInRecord>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<StockInRecord> result = stockInMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<StockInRecord>()
                        .eq(StockInRecord::getIsDeleted, 0)
                        .orderByDesc(StockInRecord::getCreateTime));
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "Create stock-in record (also creates phone_stock)")
    @PostMapping
    @PreAuthorize("hasAuthority('inventory:stockin:view')")
    @Transactional
    public R<StockInRecord> create(@RequestBody StockInRecord record) {
        record.setStockInNo(generateStockInNo());
        record.setOperatorId(getCurrentUserId());
        if (record.getOrgId() == null) record.setOrgId(getCurrentOrgId());

        // Create phone stock entry
        PhoneStock stock = new PhoneStock();
        stock.setImei(record.getImei());
        stock.setBrand(record.getBrand());
        stock.setModel(record.getModel());
        stock.setColor(record.getColor());
        stock.setStorage(record.getStorage());
        stock.setBatteryHealth(record.getBatteryHealth());
        stock.setPurchaseCost(record.getPurchaseCost());
        stock.setOrgId(record.getOrgId());
        stock.setStatus(1); // In stock
        stock.setStockInDate(LocalDate.now());
        phoneStockMapper.insert(stock);

        record.setPhoneStockId(stock.getId());
        stockInMapper.insert(record);
        return R.ok(record);
    }

    private String generateStockInNo() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String key = RedisUtil.SEQ_PREFIX + "stockin:" + datePart;
        Long seq = redisUtil.incrementWithTtl(key, 2, TimeUnit.DAYS);
        return String.format("SI-%s-%03d", datePart, seq);
    }
}

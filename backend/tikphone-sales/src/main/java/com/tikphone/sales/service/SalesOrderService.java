package com.tikphone.sales.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tikphone.common.exception.BizException;
import com.tikphone.common.result.PageResult;
import com.tikphone.common.result.R;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.sales.entity.SalesOrder;
import com.tikphone.sales.mapper.SalesOrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class SalesOrderService extends ServiceImpl<SalesOrderMapper, SalesOrder> {

    private final RedisUtil redisUtil;

    public R<PageResult<SalesOrder>> listOrders(int page, int size, Integer status,
                                                 Long customerId, Long salesUserId, Long orgId) {
        LambdaQueryWrapper<SalesOrder> wrapper = new LambdaQueryWrapper<SalesOrder>()
                .eq(SalesOrder::getIsDeleted, 0)
                .eq(status != null, SalesOrder::getStatus, status)
                .eq(customerId != null, SalesOrder::getCustomerId, customerId)
                .eq(salesUserId != null, SalesOrder::getSalesUserId, salesUserId)
                .eq(orgId != null, SalesOrder::getOrgId, orgId)
                .orderByDesc(SalesOrder::getCreateTime);
        Page<SalesOrder> result = this.page(new Page<>(page, size), wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Transactional
    public R<SalesOrder> createOrder(SalesOrder order) {
        order.setOrderNo(generateOrderNo());
        order.setStatus(1); // Pending
        if (order.getOrderTime() == null) order.setOrderTime(LocalDateTime.now());
        this.save(order);
        return R.ok(order);
    }

    @Transactional
    public R<Void> updateStatus(Long id, Integer status) {
        SalesOrder order = this.getById(id);
        if (order == null) throw new BizException(400, "Order not found");
        order.setStatus(status);
        this.updateById(order);
        return R.ok();
    }

    private String generateOrderNo() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String key = RedisUtil.SEQ_PREFIX + "order:" + datePart;
        Long seq = redisUtil.incrementWithTtl(key, 2, TimeUnit.DAYS);
        return String.format("ORD-%s-%03d", datePart, seq);
    }
}

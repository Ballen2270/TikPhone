package com.tikphone.sales.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tikphone.common.exception.BizException;
import com.tikphone.common.result.PageResult;
import com.tikphone.common.result.R;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.sales.entity.InstallmentContract;
import com.tikphone.sales.entity.InstallmentPayment;
import com.tikphone.sales.mapper.InstallmentContractMapper;
import com.tikphone.sales.mapper.InstallmentPaymentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class InstallmentService extends ServiceImpl<InstallmentContractMapper, InstallmentContract> {

    private final InstallmentPaymentMapper paymentMapper;
    private final RedisUtil redisUtil;

    public R<PageResult<InstallmentContract>> listContracts(int page, int size, Integer status, Long customerId) {
        LambdaQueryWrapper<InstallmentContract> wrapper = new LambdaQueryWrapper<InstallmentContract>()
                .eq(InstallmentContract::getIsDeleted, 0)
                .eq(status != null, InstallmentContract::getStatus, status)
                .eq(customerId != null, InstallmentContract::getCustomerId, customerId)
                .orderByDesc(InstallmentContract::getCreateTime);
        Page<InstallmentContract> result = this.page(new Page<>(page, size), wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    public R<InstallmentContract> getDetail(Long id) {
        InstallmentContract contract = this.getById(id);
        if (contract == null) throw new BizException(5001, "Installment contract not found");
        return R.ok(contract);
    }

    @Transactional
    public R<InstallmentContract> createContract(InstallmentContract contract) {
        contract.setContractNo(generateContractNo());
        contract.setStatus(1); // Reviewing
        contract.setPaidAmount(BigDecimal.ZERO);
        contract.setRemainingPayments(contract.getTerms());
        this.save(contract);

        // Generate payment schedule
        List<InstallmentPayment> payments = new ArrayList<>();
        for (int i = 1; i <= contract.getTerms(); i++) {
            InstallmentPayment p = new InstallmentPayment();
            p.setContractId(contract.getId());
            p.setPeriodNumber(i);
            p.setAmount(contract.getMonthlyPayment());
            p.setStatus(1); // Pending
            payments.add(p);
        }
        for (InstallmentPayment p : payments) {
            paymentMapper.insert(p);
        }

        return R.ok(contract);
    }

    @Transactional
    public R<Void> recordPayment(Long contractId, InstallmentPayment payment) {
        InstallmentContract contract = this.getById(contractId);
        if (contract == null) throw new BizException(5001, "Contract not found");

        payment.setContractId(contractId);
        payment.setPaymentDate(java.time.LocalDateTime.now());
        payment.setStatus(2); // Paid
        paymentMapper.insert(payment);

        // Update contract paid amount
        contract.setPaidAmount(contract.getPaidAmount().add(payment.getAmount()));

        // Update remaining amount
        if (contract.getRemainingAmount() != null) {
            contract.setRemainingAmount(contract.getRemainingAmount().subtract(payment.getAmount()));
        }

        contract.setRemainingPayments(contract.getRemainingPayments() - 1);
        if (contract.getRemainingPayments() <= 0) {
            contract.setStatus(3); // Settled
            contract.setNextPaymentDate(null); // No more payments
        } else {
            // Advance next_payment_date to the next pending period
            InstallmentPayment nextPending = paymentMapper.selectOne(
                    new LambdaQueryWrapper<InstallmentPayment>()
                            .eq(InstallmentPayment::getContractId, contractId)
                            .eq(InstallmentPayment::getStatus, 1) // Pending
                            .orderByAsc(InstallmentPayment::getPeriodNumber)
                            .last("LIMIT 1"));
            if (nextPending != null) {
                // Set next payment date to one month from now (standard monthly installment)
                contract.setNextPaymentDate(java.time.LocalDateTime.now().plusMonths(1));
            }

            // If contract was overdue, restore to active status after successful payment
            if (contract.getStatus() != null && contract.getStatus() == 4) {
                contract.setStatus(2); // Active (was overdue, now paid)
            }
        }
        this.updateById(contract);
        return R.ok();
    }

    public R<List<InstallmentPayment>> getPayments(Long contractId) {
        List<InstallmentPayment> payments = paymentMapper.selectList(
                new LambdaQueryWrapper<InstallmentPayment>()
                        .eq(InstallmentPayment::getContractId, contractId)
                        .orderByAsc(InstallmentPayment::getPeriodNumber));
        return R.ok(payments);
    }

    public R<PageResult<InstallmentContract>> getOverdue(int page, int size) {
        LambdaQueryWrapper<InstallmentContract> wrapper = new LambdaQueryWrapper<InstallmentContract>()
                .eq(InstallmentContract::getIsDeleted, 0)
                .in(InstallmentContract::getStatus, 2, 4) // Active or Overdue
                .lt(InstallmentContract::getNextPaymentDate, LocalDateTime.now())
                .orderByAsc(InstallmentContract::getNextPaymentDate);
        Page<InstallmentContract> result = this.page(new Page<>(page, size), wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    private String generateContractNo() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String key = RedisUtil.SEQ_PREFIX + "installment:" + datePart;
        Long seq = redisUtil.incrementWithTtl(key, 2, TimeUnit.DAYS);
        return String.format("INST-%s-%03d", datePart, seq);
    }
}

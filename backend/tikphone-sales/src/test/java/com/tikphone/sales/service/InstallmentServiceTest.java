package com.tikphone.sales.service;

import com.tikphone.common.exception.BizException;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.sales.entity.InstallmentContract;
import com.tikphone.sales.entity.InstallmentPayment;
import com.tikphone.sales.mapper.InstallmentContractMapper;
import com.tikphone.sales.mapper.InstallmentPaymentMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("InstallmentService 单元测试")
class InstallmentServiceTest {

    @Mock
    private InstallmentContractMapper installmentContractMapper;

    @Mock
    private InstallmentPaymentMapper paymentMapper;

    @Mock
    private RedisUtil redisUtil;

    @InjectMocks
    private InstallmentService installmentService;

    private InstallmentContract testContract;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(installmentService, "baseMapper", installmentContractMapper);

        testContract = new InstallmentContract();
        testContract.setId(1L);
        testContract.setContractNo("INST-20260611-001");
        testContract.setTerms(6);
        testContract.setMonthlyPayment(new BigDecimal("20000"));
        testContract.setPaidAmount(BigDecimal.ZERO);
        testContract.setRemainingPayments(6);
        testContract.setStatus(2); // Active
    }

    @Nested
    @DisplayName("创建分期合同测试")
    class CreateContractTests {

        @Test
        @DisplayName("创建合同成功 - 生成合同编号、初始状态、生成N条还款记录")
        void createContract_success() {
            InstallmentContract contract = new InstallmentContract();
            contract.setOrderId(1L);
            contract.setCustomerId(1L);
            contract.setOrgId(1L);
            contract.setModelName("iPhone 15");
            contract.setTotalAmount(new BigDecimal("150000"));
            contract.setDownPayment(new BigDecimal("30000"));
            contract.setRemainingAmount(new BigDecimal("120000"));
            contract.setTerms(6);
            contract.setMonthlyPayment(new BigDecimal("20000"));

            when(installmentContractMapper.insert(any(InstallmentContract.class))).thenAnswer(invocation -> {
                InstallmentContract c = invocation.getArgument(0);
                c.setId(1L);
                return 1;
            });
            when(redisUtil.incrementWithTtl(anyString(), eq(2L), any(TimeUnit.class))).thenReturn(1L);

            var result = installmentService.createContract(contract);

            assertThat(result).isNotNull();
            assertThat(result.getData().getContractNo()).startsWith("INST-");
            assertThat(result.getData().getStatus()).isEqualTo(1); // Reviewing
            assertThat(result.getData().getPaidAmount()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(result.getData().getRemainingPayments()).isEqualTo(6);

            // Verify 6 payment records were inserted
            verify(paymentMapper, times(6)).insert(any(InstallmentPayment.class));
        }

        @Test
        @DisplayName("创建合同 - 6期还款记录，验证每期的期号、金额和状态")
        void createContract_6Terms() {
            InstallmentContract contract = new InstallmentContract();
            contract.setTerms(6);
            contract.setMonthlyPayment(new BigDecimal("20000"));

            when(installmentContractMapper.insert(any(InstallmentContract.class))).thenAnswer(invocation -> {
                InstallmentContract c = invocation.getArgument(0);
                c.setId(1L);
                return 1;
            });
            when(redisUtil.incrementWithTtl(anyString(), eq(2L), any(TimeUnit.class))).thenReturn(1L);

            installmentService.createContract(contract);

            ArgumentCaptor<InstallmentPayment> paymentCaptor = ArgumentCaptor.forClass(InstallmentPayment.class);
            verify(paymentMapper, times(6)).insert(paymentCaptor.capture());

            java.util.List<InstallmentPayment> payments = paymentCaptor.getAllValues();
            for (int i = 0; i < 6; i++) {
                InstallmentPayment p = payments.get(i);
                assertThat(p.getPeriodNumber()).isEqualTo(i + 1);
                assertThat(p.getAmount()).isEqualByComparingTo(new BigDecimal("20000"));
                assertThat(p.getStatus()).isEqualTo(1); // Pending
                assertThat(p.getContractId()).isEqualTo(1L);
            }
        }
    }

    @Nested
    @DisplayName("记录还款测试")
    class RecordPaymentTests {

        @Test
        @DisplayName("记录还款成功 - 更新已还金额和剩余期数")
        void recordPayment_success() {
            testContract.setPaidAmount(new BigDecimal("20000"));
            testContract.setRemainingPayments(5);

            InstallmentPayment payment = new InstallmentPayment();
            payment.setAmount(new BigDecimal("20000"));
            payment.setPeriodNumber(1);

            when(installmentContractMapper.selectById(1L)).thenReturn(testContract);
            when(paymentMapper.insert(any(InstallmentPayment.class))).thenReturn(1);
            when(installmentContractMapper.updateById(any(InstallmentContract.class))).thenReturn(1);

            installmentService.recordPayment(1L, payment);

            verify(paymentMapper).insert(any(InstallmentPayment.class));
            assertThat(payment.getStatus()).isEqualTo(2); // Paid
            assertThat(payment.getContractId()).isEqualTo(1L);

            ArgumentCaptor<InstallmentContract> captor = ArgumentCaptor.forClass(InstallmentContract.class);
            verify(installmentContractMapper).updateById(captor.capture());
            InstallmentContract updated = captor.getValue();
            assertThat(updated.getPaidAmount()).isEqualByComparingTo(new BigDecimal("40000"));
            assertThat(updated.getRemainingPayments()).isEqualTo(4);
        }

        @Test
        @DisplayName("记录还款 - 最后一期还款后合同状态变为已结清(3)")
        void recordPayment_lastPayment() {
            testContract.setPaidAmount(new BigDecimal("100000"));
            testContract.setRemainingPayments(1);

            InstallmentPayment payment = new InstallmentPayment();
            payment.setAmount(new BigDecimal("20000"));
            payment.setPeriodNumber(6);

            when(installmentContractMapper.selectById(1L)).thenReturn(testContract);
            when(paymentMapper.insert(any(InstallmentPayment.class))).thenReturn(1);
            when(installmentContractMapper.updateById(any(InstallmentContract.class))).thenReturn(1);

            installmentService.recordPayment(1L, payment);

            ArgumentCaptor<InstallmentContract> captor = ArgumentCaptor.forClass(InstallmentContract.class);
            verify(installmentContractMapper).updateById(captor.capture());
            InstallmentContract updated = captor.getValue();
            assertThat(updated.getRemainingPayments()).isEqualTo(0);
            assertThat(updated.getStatus()).isEqualTo(3); // Settled
        }

        @Test
        @DisplayName("记录还款失败 - 合同不存在")
        void recordPayment_notFound() {
            when(installmentContractMapper.selectById(999L)).thenReturn(null);

            InstallmentPayment payment = new InstallmentPayment();
            assertThatThrownBy(() -> installmentService.recordPayment(999L, payment))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(5001);
                        assertThat(biz.getMessage()).contains("Contract not found");
                    });

            verify(paymentMapper, never()).insert(any(InstallmentPayment.class));
        }
    }

    @Nested
    @DisplayName("合同详情测试")
    class GetDetailTests {

        @Test
        @DisplayName("获取合同详情成功")
        void getDetail_success() {
            when(installmentContractMapper.selectById(1L)).thenReturn(testContract);

            var result = installmentService.getDetail(1L);

            assertThat(result).isNotNull();
            assertThat(result.getData()).isEqualTo(testContract);
        }

        @Test
        @DisplayName("获取合同详情失败 - 合同不存在")
        void getDetail_notFound() {
            when(installmentContractMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> installmentService.getDetail(999L))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(5001);
                    });
        }
    }
}

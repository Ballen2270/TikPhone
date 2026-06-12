package com.tikphone.crm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tikphone.common.exception.BizException;
import com.tikphone.common.result.ErrorCode;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.crm.entity.Customer;
import com.tikphone.crm.entity.CustomerAssignmentLog;
import com.tikphone.crm.entity.CustomerNeed;
import com.tikphone.crm.mapper.CustomerAssignmentLogMapper;
import com.tikphone.crm.mapper.CustomerMapper;
import com.tikphone.crm.mapper.CustomerNeedMapper;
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

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CustomerService 单元测试")
class CustomerServiceTest {

    @Mock
    private CustomerMapper customerMapper;

    @Mock
    private CustomerNeedMapper needMapper;

    @Mock
    private CustomerAssignmentLogMapper assignmentLogMapper;

    @Mock
    private RedisUtil redisUtil;

    @InjectMocks
    private CustomerService customerService;

    private Customer testCustomer;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(customerService, "baseMapper", customerMapper);

        testCustomer = new Customer();
        testCustomer.setId(1L);
        testCustomer.setCustomerName("John Doe");
        testCustomer.setPhone("+2349876543210");
        testCustomer.setCustomerStatus(1);
        testCustomer.setCustomerLevel("C");
        testCustomer.setIsInPool(0);
        testCustomer.setIsDeleted(0);
        testCustomer.setReclaimCount(0);
        testCustomer.setReminderLevel(0);
    }

    @Nested
    @DisplayName("创建客户测试")
    class CreateCustomerTests {

        @Test
        @DisplayName("创建客户成功 - 生成客户编号、设置默认值、保存需求")
        void createCustomer_success() {
            Customer customer = new Customer();
            customer.setPhone("+2349876543210");
            customer.setCustomerName("John Doe");
            CustomerNeed need = new CustomerNeed();
            need.setCustomerId(1L);
            need.setIntendedModel("iPhone 15");
            need.setIntendedBrand("Apple");
            customer.setNeed(need);

            when(customerMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
            when(customerMapper.insert(any(Customer.class))).thenAnswer(invocation -> {
                Customer c = invocation.getArgument(0);
                c.setId(1L);
                return 1;
            });
            when(redisUtil.incrementWithTtl(anyString(), eq(2L), any(TimeUnit.class))).thenReturn(1L);

            var result = customerService.createCustomer(customer);

            assertThat(result).isNotNull();
            assertThat(result.getData().getCustomerNo()).startsWith("CUS-");
            assertThat(result.getData().getCustomerStatus()).isEqualTo(1);
            assertThat(result.getData().getCustomerLevel()).isEqualTo("C");
            assertThat(result.getData().getIsInPool()).isEqualTo(0);
            assertThat(result.getData().getReminderLevel()).isEqualTo(0);
            assertThat(result.getData().getFirstContactTime()).isNotNull();
            assertThat(result.getData().getLastContactTime()).isNotNull();
            assertThat(result.getData().getReclaimCount()).isEqualTo(0);

            verify(needMapper).insert(any(CustomerNeed.class));
        }

        @Test
        @DisplayName("创建客户失败 - 手机号已存在")
        void createCustomer_duplicatePhone() {
            Customer customer = new Customer();
            customer.setPhone("+2349876543210");

            when(customerMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

            assertThatThrownBy(() -> customerService.createCustomer(customer))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(ErrorCode.CUSTOMER_PHONE_EXISTS.getCode());
                    });

            verify(customerMapper, never()).insert(any(Customer.class));
        }
    }

    @Nested
    @DisplayName("更新客户测试")
    class UpdateCustomerTests {

        @Test
        @DisplayName("更新客户成功")
        void updateCustomer_success() {
            Customer updateData = new Customer();
            updateData.setCustomerName("Updated Name");

            when(customerMapper.selectById(1L)).thenReturn(testCustomer);
            when(customerMapper.updateById(any(Customer.class))).thenReturn(1);

            var result = customerService.updateCustomer(1L, updateData);

            assertThat(result).isNotNull();
            verify(customerMapper).updateById(any(Customer.class));
        }

        @Test
        @DisplayName("更新客户失败 - 客户不存在")
        void updateCustomer_notFound() {
            when(customerMapper.selectById(999L)).thenReturn(null);

            Customer updateData = new Customer();
            assertThatThrownBy(() -> customerService.updateCustomer(999L, updateData))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(ErrorCode.CUSTOMER_NOT_FOUND.getCode());
                    });
        }
    }

    @Nested
    @DisplayName("更新客户状态测试")
    class UpdateStatusTests {

        @Test
        @DisplayName("更新状态成功 - 状态变更并设置最后联系时间")
        void updateStatus_success() {
            when(customerMapper.selectById(1L)).thenReturn(testCustomer);
            when(customerMapper.updateById(any(Customer.class))).thenReturn(1);

            customerService.updateStatus(1L, 2);

            ArgumentCaptor<Customer> captor = ArgumentCaptor.forClass(Customer.class);
            verify(customerMapper).updateById(captor.capture());
            assertThat(captor.getValue().getCustomerStatus()).isEqualTo(2);
            assertThat(captor.getValue().getLastContactTime()).isNotNull();
        }

        @Test
        @DisplayName("更新状态失败 - 客户不存在")
        void updateStatus_notFound() {
            when(customerMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> customerService.updateStatus(999L, 2))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(ErrorCode.CUSTOMER_NOT_FOUND.getCode());
                    });
        }
    }

    @Nested
    @DisplayName("更新客户等级测试")
    class UpdateLevelTests {

        @Test
        @DisplayName("更新等级成功")
        void updateLevel_success() {
            when(customerMapper.selectById(1L)).thenReturn(testCustomer);
            when(customerMapper.updateById(any(Customer.class))).thenReturn(1);

            customerService.updateLevel(1L, "A");

            ArgumentCaptor<Customer> captor = ArgumentCaptor.forClass(Customer.class);
            verify(customerMapper).updateById(captor.capture());
            assertThat(captor.getValue().getCustomerLevel()).isEqualTo("A");
        }
    }

    @Nested
    @DisplayName("分配客户测试")
    class AssignCustomerTests {

        @Test
        @DisplayName("分配客户成功 - 设置负责人、移出公池、记录日志")
        void assignCustomer_success() {
            testCustomer.setAssignedUserId(5L);

            when(customerMapper.selectById(1L)).thenReturn(testCustomer);
            when(customerMapper.updateById(any(Customer.class))).thenReturn(1);

            customerService.assignCustomer(1L, 10L, "Transfer request");

            ArgumentCaptor<Customer> customerCaptor = ArgumentCaptor.forClass(Customer.class);
            verify(customerMapper).updateById(customerCaptor.capture());
            Customer updated = customerCaptor.getValue();
            assertThat(updated.getAssignedUserId()).isEqualTo(10L);
            assertThat(updated.getIsInPool()).isEqualTo(0);
            assertThat(updated.getAssignedTime()).isNotNull();
            assertThat(updated.getPoolEnterTime()).isNull();

            ArgumentCaptor<CustomerAssignmentLog> logCaptor = ArgumentCaptor.forClass(CustomerAssignmentLog.class);
            verify(assignmentLogMapper).insert(logCaptor.capture());
            CustomerAssignmentLog log = logCaptor.getValue();
            assertThat(log.getCustomerId()).isEqualTo(1L);
            assertThat(log.getFromUserId()).isEqualTo(5L);
            assertThat(log.getToUserId()).isEqualTo(10L);
            assertThat(log.getReason()).isEqualTo("Transfer request");
        }
    }

    @Nested
    @DisplayName("回收客户到公池测试")
    class ReclaimToPoolTests {

        @Test
        @DisplayName("回收成功 - 清空负责人、设为公池、增加回收次数、记录日志")
        void reclaimToPool_success() {
            testCustomer.setAssignedUserId(10L);
            testCustomer.setReclaimCount(2);

            when(customerMapper.selectById(1L)).thenReturn(testCustomer);
            when(customerMapper.updateById(any(Customer.class))).thenReturn(1);

            customerService.reclaimToPool(1L);

            ArgumentCaptor<Customer> customerCaptor = ArgumentCaptor.forClass(Customer.class);
            verify(customerMapper).updateById(customerCaptor.capture());
            Customer updated = customerCaptor.getValue();
            assertThat(updated.getAssignedUserId()).isNull();
            assertThat(updated.getIsInPool()).isEqualTo(1);
            assertThat(updated.getReclaimCount()).isEqualTo(3);
            assertThat(updated.getPoolEnterTime()).isNotNull();

            ArgumentCaptor<CustomerAssignmentLog> logCaptor = ArgumentCaptor.forClass(CustomerAssignmentLog.class);
            verify(assignmentLogMapper).insert(logCaptor.capture());
            assertThat(logCaptor.getValue().getReason()).isEqualTo("RECLAIM");
            assertThat(logCaptor.getValue().getFromUserId()).isEqualTo(10L);
            assertThat(logCaptor.getValue().getToUserId()).isNull();
        }

        @Test
        @DisplayName("回收失败 - 客户不存在")
        void reclaimToPool_notFound() {
            when(customerMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> customerService.reclaimToPool(999L))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(ErrorCode.CUSTOMER_NOT_FOUND.getCode());
                    });
        }
    }

    @Nested
    @DisplayName("从公池认领客户测试")
    class ClaimFromPoolTests {

        @Test
        @DisplayName("认领成功 - 分配负责人、移出公池、重置提醒等级、记录日志")
        void claimFromPool_success() {
            testCustomer.setIsInPool(1);

            when(customerMapper.selectById(1L)).thenReturn(testCustomer);
            when(customerMapper.updateById(any(Customer.class))).thenReturn(1);

            customerService.claimFromPool(1L, 10L);

            ArgumentCaptor<Customer> customerCaptor = ArgumentCaptor.forClass(Customer.class);
            verify(customerMapper).updateById(customerCaptor.capture());
            Customer updated = customerCaptor.getValue();
            assertThat(updated.getAssignedUserId()).isEqualTo(10L);
            assertThat(updated.getIsInPool()).isEqualTo(0);
            assertThat(updated.getReminderLevel()).isEqualTo(0);
            assertThat(updated.getAssignedTime()).isNotNull();
            assertThat(updated.getPoolEnterTime()).isNull();

            ArgumentCaptor<CustomerAssignmentLog> logCaptor = ArgumentCaptor.forClass(CustomerAssignmentLog.class);
            verify(assignmentLogMapper).insert(logCaptor.capture());
            assertThat(logCaptor.getValue().getReason()).isEqualTo("CLAIM");
            assertThat(logCaptor.getValue().getFromUserId()).isNull();
            assertThat(logCaptor.getValue().getToUserId()).isEqualTo(10L);
        }

        @Test
        @DisplayName("认领失败 - 客户不在公池中")
        void claimFromPool_notInPool() {
            testCustomer.setIsInPool(0);

            when(customerMapper.selectById(1L)).thenReturn(testCustomer);

            assertThatThrownBy(() -> customerService.claimFromPool(1L, 10L))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(ErrorCode.CUSTOMER_NOT_IN_POOL.getCode());
                    });
        }
    }

    @Nested
    @DisplayName("客户需求Upsert测试")
    class UpsertNeedTests {

        @Test
        @DisplayName("新增需求 - 不存在则插入")
        void upsertNeed_insert() {
            CustomerNeed need = new CustomerNeed();
            need.setCustomerId(1L);
            need.setIntendedModel("iPhone 15");

            when(customerMapper.selectById(1L)).thenReturn(testCustomer);
            when(needMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

            customerService.upsertNeed(1L, need);

            verify(needMapper).insert(any(CustomerNeed.class));
            verify(needMapper, never()).updateById(any(CustomerNeed.class));
        }

        @Test
        @DisplayName("更新需求 - 已存在则更新")
        void upsertNeed_update() {
            CustomerNeed existing = new CustomerNeed();
            existing.setId(50L);
            existing.setCustomerId(1L);
            CustomerNeed need = new CustomerNeed();
            need.setIntendedModel("iPhone 16");

            when(customerMapper.selectById(1L)).thenReturn(testCustomer);
            when(needMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);

            customerService.upsertNeed(1L, need);

            verify(needMapper).updateById(any(CustomerNeed.class));
            verify(needMapper, never()).insert(any(CustomerNeed.class));
        }
    }

    @Nested
    @DisplayName("客户详情测试")
    class GetDetailTests {

        @Test
        @DisplayName("获取详情成功 - 返回客户及需求")
        void getDetail_success() {
            when(customerMapper.selectById(1L)).thenReturn(testCustomer);
            when(needMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                    new CustomerNeed());

            var result = customerService.getDetail(1L, null);

            assertThat(result).isNotNull();
            assertThat(result.getData().getCustomerName()).isEqualTo("John Doe");
            assertThat(result.getData().getNeed()).isNotNull();
        }

        @Test
        @DisplayName("获取详情失败 - 客户已删除")
        void getDetail_deleted() {
            testCustomer.setIsDeleted(1);
            when(customerMapper.selectById(1L)).thenReturn(testCustomer);

            assertThatThrownBy(() -> customerService.getDetail(1L, null))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(ErrorCode.CUSTOMER_NOT_FOUND.getCode());
                    });
        }
    }
}

package com.tikphone.crm.service;

import com.tikphone.crm.entity.Customer;
import com.tikphone.crm.entity.FollowUpRecord;
import com.tikphone.crm.mapper.CustomerMapper;
import com.tikphone.crm.mapper.FollowUpRecordMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FollowUpService 单元测试")
class FollowUpServiceTest {

    @Mock
    private FollowUpRecordMapper followUpRecordMapper;

    @Mock
    private CustomerMapper customerMapper;

    @InjectMocks
    private FollowUpService followUpService;

    private Customer testCustomer;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(followUpService, "baseMapper", followUpRecordMapper);

        testCustomer = new Customer();
        testCustomer.setId(1L);
        testCustomer.setCustomerName("John Doe");
        testCustomer.setCustomerStatus(1);
    }

    private FollowUpRecord buildFollowUpRecord(Long customerId, Integer followUpType,
                                                 String content, Long executorId,
                                                 LocalDateTime followUpTime,
                                                 LocalDateTime nextFollowUpTime) {
        FollowUpRecord record = new FollowUpRecord();
        record.setCustomerId(customerId);
        record.setFollowUpType(followUpType);
        record.setContent(content);
        record.setExecutorId(executorId);
        record.setFollowUpTime(followUpTime);
        record.setNextFollowUpTime(nextFollowUpTime);
        return record;
    }

    @Test
    @DisplayName("创建跟进记录成功 - 保存记录并更新客户最后联系时间和状态")
    void createFollowUp_success() {
        FollowUpRecord record = buildFollowUpRecord(1L, 1, "Called customer", 10L,
                LocalDateTime.now(), null);

        when(followUpRecordMapper.insert(any(FollowUpRecord.class))).thenAnswer(invocation -> {
            FollowUpRecord r = invocation.getArgument(0);
            r.setId(100L);
            return 1;
        });
        when(customerMapper.selectById(1L)).thenReturn(testCustomer);
        when(customerMapper.updateById(any(Customer.class))).thenReturn(1);

        var result = followUpService.createFollowUp(record);

        assertThat(result).isNotNull();
        assertThat(result.getData()).isNotNull();

        // Verify record was saved
        verify(followUpRecordMapper).insert(any(FollowUpRecord.class));

        // Verify customer was updated
        ArgumentCaptor<Customer> customerCaptor = ArgumentCaptor.forClass(Customer.class);
        verify(customerMapper).updateById(customerCaptor.capture());
        Customer updatedCustomer = customerCaptor.getValue();
        assertThat(updatedCustomer.getLastContactTime()).isNotNull();
        assertThat(updatedCustomer.getLastFollowUpId()).isEqualTo(100L);
        assertThat(updatedCustomer.getCustomerStatus()).isEqualTo(2); // CONTACTED
    }

    @Test
    @DisplayName("创建跟进记录 - 设置下次跟进时间和重置提醒等级")
    void createFollowUp_withNextFollowUp() {
        LocalDateTime nextFollowUp = LocalDateTime.now().plusDays(3);
        FollowUpRecord record = buildFollowUpRecord(1L, 1, "Called customer", 10L,
                LocalDateTime.now(), nextFollowUp);

        when(followUpRecordMapper.insert(any(FollowUpRecord.class))).thenAnswer(invocation -> {
            FollowUpRecord r = invocation.getArgument(0);
            r.setId(100L);
            return 1;
        });
        when(customerMapper.selectById(1L)).thenReturn(testCustomer);
        when(customerMapper.updateById(any(Customer.class))).thenReturn(1);

        followUpService.createFollowUp(record);

        ArgumentCaptor<Customer> customerCaptor = ArgumentCaptor.forClass(Customer.class);
        verify(customerMapper).updateById(customerCaptor.capture());
        Customer updatedCustomer = customerCaptor.getValue();
        assertThat(updatedCustomer.getNextFollowUpTime()).isEqualTo(nextFollowUp);
        assertThat(updatedCustomer.getReminderLevel()).isEqualTo(0);
    }

    @Test
    @DisplayName("创建跟进记录 - followUpTime为空时默认当前时间")
    void createFollowUp_nullFollowUpTime() {
        FollowUpRecord record = buildFollowUpRecord(1L, 1, "Called customer", 10L,
                null, null);

        when(followUpRecordMapper.insert(any(FollowUpRecord.class))).thenAnswer(invocation -> {
            FollowUpRecord r = invocation.getArgument(0);
            r.setId(100L);
            return 1;
        });
        when(customerMapper.selectById(1L)).thenReturn(testCustomer);
        when(customerMapper.updateById(any(Customer.class))).thenReturn(1);

        followUpService.createFollowUp(record);

        ArgumentCaptor<FollowUpRecord> recordCaptor = ArgumentCaptor.forClass(FollowUpRecord.class);
        verify(followUpRecordMapper).insert(recordCaptor.capture());
        assertThat(recordCaptor.getValue().getFollowUpTime()).isNotNull();
    }

    @Test
    @DisplayName("创建跟进记录 - 客户不存在时不抛异常，不更新客户")
    void createFollowUp_customerNotFound() {
        FollowUpRecord record = buildFollowUpRecord(999L, 1, "Called customer", 10L,
                LocalDateTime.now(), null);

        when(followUpRecordMapper.insert(any(FollowUpRecord.class))).thenReturn(1);
        when(customerMapper.selectById(999L)).thenReturn(null);

        var result = followUpService.createFollowUp(record);

        assertThat(result).isNotNull();
        verify(customerMapper, never()).updateById(any(Customer.class));
    }
}

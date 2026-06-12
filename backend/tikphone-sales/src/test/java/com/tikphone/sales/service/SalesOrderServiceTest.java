package com.tikphone.sales.service;

import com.tikphone.common.exception.BizException;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.sales.entity.SalesOrder;
import com.tikphone.sales.mapper.SalesOrderMapper;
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
@DisplayName("SalesOrderService 单元测试")
class SalesOrderServiceTest {

    @Mock
    private SalesOrderMapper salesOrderMapper;

    @Mock
    private RedisUtil redisUtil;

    @InjectMocks
    private SalesOrderService salesOrderService;

    private SalesOrder testOrder;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(salesOrderService, "baseMapper", salesOrderMapper);

        testOrder = new SalesOrder();
        testOrder.setId(1L);
        testOrder.setOrderNo("ORD-20260611-001");
        testOrder.setStatus(1);
        testOrder.setCustomerId(1L);
        testOrder.setOrgId(1L);
        testOrder.setSalesUserId(10L);
    }

    @Nested
    @DisplayName("创建订单测试")
    class CreateOrderTests {

        @Test
        @DisplayName("创建订单成功 - 生成订单编号、设置状态、默认订单时间")
        void createOrder_success() {
            SalesOrder order = new SalesOrder();
            order.setCustomerId(1L);
            order.setOrgId(1L);
            order.setSalesUserId(10L);

            when(redisUtil.incrementWithTtl(anyString(), eq(2L), any(TimeUnit.class))).thenReturn(1L);
            when(salesOrderMapper.insert(any(SalesOrder.class))).thenAnswer(invocation -> {
                SalesOrder o = invocation.getArgument(0);
                o.setId(1L);
                return 1;
            });

            var result = salesOrderService.createOrder(order);

            assertThat(result).isNotNull();
            assertThat(result.getData().getOrderNo()).startsWith("ORD-");
            assertThat(result.getData().getStatus()).isEqualTo(1);
            assertThat(result.getData().getOrderTime()).isNotNull();

            verify(salesOrderMapper).insert(any(SalesOrder.class));
        }
    }

    @Nested
    @DisplayName("更新订单状态测试")
    class UpdateStatusTests {

        @Test
        @DisplayName("更新订单状态成功")
        void updateStatus_success() {
            when(salesOrderMapper.selectById(1L)).thenReturn(testOrder);
            when(salesOrderMapper.updateById(any(SalesOrder.class))).thenReturn(1);

            salesOrderService.updateStatus(1L, 2);

            ArgumentCaptor<SalesOrder> captor = ArgumentCaptor.forClass(SalesOrder.class);
            verify(salesOrderMapper).updateById(captor.capture());
            assertThat(captor.getValue().getStatus()).isEqualTo(2);
        }

        @Test
        @DisplayName("更新订单状态失败 - 订单不存在")
        void updateStatus_notFound() {
            when(salesOrderMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> salesOrderService.updateStatus(999L, 2))
                    .isInstanceOf(BizException.class)
                    .hasMessageContaining("Order not found");

            verify(salesOrderMapper, never()).updateById(any(SalesOrder.class));
        }
    }
}

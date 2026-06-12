package com.tikphone.inventory.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tikphone.common.exception.BizException;
import com.tikphone.inventory.entity.PhoneStock;
import com.tikphone.inventory.mapper.PhoneStockMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PhoneStockService 单元测试")
class PhoneStockServiceTest {

    @Mock
    private PhoneStockMapper phoneStockMapper;

    private PhoneStockService phoneStockService;

    private PhoneStock testStock;

    @BeforeEach
    void setUp() {
        phoneStockService = spy(new PhoneStockService());
        ReflectionTestUtils.setField(phoneStockService, "baseMapper", phoneStockMapper);

        testStock = new PhoneStock();
        testStock.setId(1L);
        testStock.setImei("123456789012345");
        testStock.setBrand("Apple");
        testStock.setModel("iPhone 15");
        testStock.setStatus(1);
    }

    @Nested
    @DisplayName("添加手机测试")
    class AddPhoneTests {

        @Test
        @DisplayName("添加手机成功 - IMEI唯一，设置状态为在库(1)")
        void addPhone_success() {
            PhoneStock stock = new PhoneStock();
            stock.setImei("987654321098765");
            stock.setBrand("Samsung");
            stock.setModel("Galaxy S24");

            doReturn(0L).when(phoneStockService).count(any(LambdaQueryWrapper.class));
            doReturn(true).when(phoneStockService).save(any(PhoneStock.class));

            var result = phoneStockService.addPhone(stock);

            assertThat(result).isNotNull();
            assertThat(result.getData().getStatus()).isEqualTo(1);

            verify(phoneStockService).save(any(PhoneStock.class));
        }

        @Test
        @DisplayName("添加手机失败 - IMEI已存在")
        void addPhone_duplicateImei() {
            PhoneStock stock = new PhoneStock();
            stock.setImei("123456789012345");

            doReturn(1L).when(phoneStockService).count(any(LambdaQueryWrapper.class));

            assertThatThrownBy(() -> phoneStockService.addPhone(stock))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(3003);
                        assertThat(biz.getMessage()).contains("IMEI already exists");
                    });

            verify(phoneStockService, never()).save(any());
        }
    }

    @Nested
    @DisplayName("按IMEI查询测试")
    class GetByImeiTests {

        @Test
        @DisplayName("按IMEI查询成功 - 返回手机库存记录")
        void getByImei_found() {
            doReturn(testStock).when(phoneStockService).getOne(any(LambdaQueryWrapper.class));

            var result = phoneStockService.getByImei("123456789012345");

            assertThat(result).isNotNull();
            assertThat(result.getData().getImei()).isEqualTo("123456789012345");
            assertThat(result.getData().getBrand()).isEqualTo("Apple");
        }

        @Test
        @DisplayName("按IMEI查询失败 - 手机不存在")
        void getByImei_notFound() {
            doReturn(null).when(phoneStockService).getOne(any(LambdaQueryWrapper.class));

            assertThatThrownBy(() -> phoneStockService.getByImei("000000000000000"))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(3001);
                        assertThat(biz.getMessage()).contains("Phone not found by IMEI");
                    });
        }
    }

    @Nested
    @DisplayName("更新库存状态测试")
    class UpdateStatusTests {

        @Test
        @DisplayName("更新状态成功")
        void updateStatus_success() {
            doReturn(testStock).when(phoneStockService).getById(1L);
            doReturn(true).when(phoneStockService).updateById(any(PhoneStock.class));

            phoneStockService.updateStatus(1L, 3); // Sold

            ArgumentCaptor<PhoneStock> captor = ArgumentCaptor.forClass(PhoneStock.class);
            verify(phoneStockService).updateById(captor.capture());
            assertThat(captor.getValue().getStatus()).isEqualTo(3);
        }

        @Test
        @DisplayName("更新状态失败 - 库存记录不存在")
        void updateStatus_notFound() {
            doReturn(null).when(phoneStockService).getById(999L);

            assertThatThrownBy(() -> phoneStockService.updateStatus(999L, 2))
                    .isInstanceOf(BizException.class)
                    .satisfies(ex -> {
                        BizException biz = (BizException) ex;
                        assertThat(biz.getCode()).isEqualTo(3001);
                        assertThat(biz.getMessage()).contains("Phone stock not found");
                    });

            verify(phoneStockService, never()).updateById(any());
        }
    }
}

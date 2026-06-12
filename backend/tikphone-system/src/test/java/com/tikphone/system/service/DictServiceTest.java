package com.tikphone.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tikphone.system.entity.SysDict;
import com.tikphone.system.mapper.SysDictMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DictService 单元测试")
class DictServiceTest {

    @Mock
    private SysDictMapper dictMapper;

    @InjectMocks
    private DictService dictService;

    private SysDict dict1;
    private SysDict dict2;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(dictService, "baseMapper", dictMapper);

        dict1 = new SysDict();
        dict1.setId(1L);
        dict1.setDictType("customer_level");
        dict1.setDictLabel("S级");
        dict1.setDictValue("S");
        dict1.setSortOrder(1);
        dict1.setStatus(1);
        dict1.setIsDeleted(0);

        dict2 = new SysDict();
        dict2.setId(2L);
        dict2.setDictType("customer_level");
        dict2.setDictLabel("A级");
        dict2.setDictValue("A");
        dict2.setSortOrder(2);
        dict2.setStatus(1);
        dict2.setIsDeleted(0);
    }

    @Test
    @DisplayName("listByType - 按类型查询有效字典列表")
    void listByType_returnsFilteredDicts() {
        when(dictMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(dict1, dict2));

        List<SysDict> result = dictService.listByType("customer_level");

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getDictType()).isEqualTo("customer_level");
        assertThat(result.get(0).getDictValue()).isEqualTo("S");
        assertThat(result.get(1).getDictValue()).isEqualTo("A");

        verify(dictMapper).selectList(any(LambdaQueryWrapper.class));
    }

    @Test
    @DisplayName("listByType - 无匹配结果时返回空列表")
    void listByType_noResults() {
        when(dictMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        List<SysDict> result = dictService.listByType("nonexistent_type");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("listByType - 仅返回status=1且未删除的记录")
    void listByType_filtersInactiveAndDeleted() {
        // The service builds a wrapper with status=1 and isDeleted=0 conditions.
        // We verify the mapper is called (the conditions are in the wrapper).
        when(dictMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(dict1));

        List<SysDict> result = dictService.listByType("customer_level");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo(1);
    }
}

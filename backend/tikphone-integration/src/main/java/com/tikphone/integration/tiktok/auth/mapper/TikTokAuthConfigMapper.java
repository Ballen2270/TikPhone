package com.tikphone.integration.tiktok.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tikphone.integration.tiktok.auth.entity.TikTokAuthConfig;
import org.apache.ibatis.annotations.Mapper;

/**
 * TikTok authorization config mapper
 */
@Mapper
public interface TikTokAuthConfigMapper extends BaseMapper<TikTokAuthConfig> {
}

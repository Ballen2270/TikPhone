package com.tikphone.system.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class LoginVO {

    private String accessToken;
    private String refreshToken;
    private Long expiresIn;  // seconds
    private CurrentUserVO user;
}

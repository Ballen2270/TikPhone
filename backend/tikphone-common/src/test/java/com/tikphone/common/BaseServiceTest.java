package com.tikphone.common;

import com.tikphone.common.util.SecurityContextTestHelper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

/**
 * Base class for service unit tests.
 * Sets up a default SALES security context for MybatisPlus auto-fill handlers.
 */
public abstract class BaseServiceTest {

    @BeforeEach
    void setUpSecurity() {
        SecurityContextTestHelper.setupAsSales(1L, 1L);
    }

    @AfterEach
    void tearDownSecurity() {
        SecurityContextTestHelper.clearSecurityContext();
    }
}

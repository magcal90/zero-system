package com.zero.tests.unit.architecture;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class CommonModuleStructureTest {

    @Test
    void sharedDomainModuleStructureVerifies() {
        ApplicationModules.of("com.zero.common.domain.shared").verify();
    }
}

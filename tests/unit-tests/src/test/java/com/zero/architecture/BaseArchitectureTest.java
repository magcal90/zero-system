package com.zero.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

abstract class BaseArchitectureTest {

    protected static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(
                    "com.zero.pool",
                    "com.zero.wagering",
                    "com.zero.wallet",
                    "com.zero.event",
                    "com.zero.eventinfo",
                    "com.zero.settlement",
                    "com.zero.dividend",
                    "com.zero.orchestrator",
                    "com.zero.notification",
                    "com.zero.onlinesale"
            );
}

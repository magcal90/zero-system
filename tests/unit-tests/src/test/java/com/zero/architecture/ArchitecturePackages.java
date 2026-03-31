package com.zero.architecture;

final class ArchitecturePackages {

    static final String POOL_DOMAIN_CORE = "com.zero.pool.domain.core..";
    static final String POOL_APPLICATION_SERVICE = "com.zero.pool.domain.application.service..";
    static final String POOL_APPLICATION = "com.zero.pool.application..";
    static final String POOL_DATAACCESS = "com.zero.pool.dataaccess..";
    static final String POOL_MESSAGING = "com.zero.pool.messaging..";
    static final String POOL_BOOT = "com.zero.pool.boot..";

    static final String WAGERING_DOMAIN_CORE = "com.zero.wagering.domain.core..";
    static final String WAGERING_APPLICATION_SERVICE = "com.zero.wagering.domain.application.service..";
    static final String WAGERING_APPLICATION = "com.zero.wagering.application..";
    static final String WAGERING_DATAACCESS = "com.zero.wagering.dataaccess..";
    static final String WAGERING_MESSAGING = "com.zero.wagering.messaging..";
    static final String WAGERING_BOOT = "com.zero.wagering.boot..";

    static final String WALLET_DOMAIN_CORE = "com.zero.wallet.domain.core..";
    static final String WALLET_APPLICATION_SERVICE = "com.zero.wallet.domain.application.service..";
    static final String WALLET_APPLICATION = "com.zero.wallet.application..";
    static final String WALLET_DATAACCESS = "com.zero.wallet.dataaccess..";
    static final String WALLET_MESSAGING = "com.zero.wallet.messaging..";
    static final String WALLET_BOOT = "com.zero.wallet.boot..";

    static final String EVENT_DOMAIN_CORE = "com.zero.event.domain.core..";
    static final String EVENT_APPLICATION_SERVICE = "com.zero.event.application.service..";
    static final String EVENT_APPLICATION = "com.zero.event.application..";
    static final String EVENT_DATAACCESS = "com.zero.event.dataaccess..";
    static final String EVENT_MESSAGING = "com.zero.event.messaging..";
    static final String EVENT_BOOT = "com.zero.event.boot..";

    static final String EVENT_INFO_DOMAIN_CORE = "com.zero.eventinfo.domain.core..";
    static final String EVENT_INFO_APPLICATION_SERVICE = "com.zero.eventinfo.application.service..";
    static final String EVENT_INFO_APPLICATION = "com.zero.eventinfo.application..";
    static final String EVENT_INFO_DATAACCESS = "com.zero.eventinfo.dataaccess..";
    static final String EVENT_INFO_MESSAGING = "com.zero.eventinfo.messaging..";
    static final String EVENT_INFO_BOOT = "com.zero.eventinfo.boot..";

    static final String SETTLEMENT_DOMAIN_CORE = "com.zero.settlement.domain.core..";
    static final String SETTLEMENT_APPLICATION_SERVICE = "com.zero.settlement.domain.application.service..";
    static final String SETTLEMENT_QUERY_APPLICATION_SERVICE = "com.zero.settlement.application.query..";
    static final String SETTLEMENT_APPLICATION = "com.zero.settlement.application..";
    static final String SETTLEMENT_DATAACCESS = "com.zero.settlement.dataaccess..";
    static final String SETTLEMENT_MESSAGING = "com.zero.settlement.messaging..";
    static final String SETTLEMENT_BOOT = "com.zero.settlement.boot..";

    static final String DIVIDEND_DOMAIN_CORE = "com.zero.dividend.domain.core..";
    static final String DIVIDEND_APPLICATION_SERVICE = "com.zero.dividend.domain.application.service..";
    static final String DIVIDEND_APPLICATION = "com.zero.dividend.application..";
    static final String DIVIDEND_DATAACCESS = "com.zero.dividend.dataaccess..";
    static final String DIVIDEND_MESSAGING = "com.zero.dividend.messaging..";
    static final String DIVIDEND_BOOT = "com.zero.dividend.boot..";

    static final String ORCHESTRATOR_DOMAIN_CORE = "com.zero.orchestrator.domain.core..";
    static final String ORCHESTRATOR_APPLICATION_SERVICE = "com.zero.orchestrator.application.service..";
    static final String ORCHESTRATOR_APPLICATION = "com.zero.orchestrator.application..";
    static final String ORCHESTRATOR_DATAACCESS = "com.zero.orchestrator.dataaccess..";
    static final String ORCHESTRATOR_MESSAGING = "com.zero.orchestrator.messaging..";
    static final String ORCHESTRATOR_BOOT = "com.zero.orchestrator.boot..";

    static final String NOTIFICATION_DOMAIN_CORE = "com.zero.notification.domain.core..";
    static final String NOTIFICATION_APPLICATION_SERVICE = "com.zero.notification.application.service..";
    static final String NOTIFICATION_APPLICATION = "com.zero.notification.application..";
    static final String NOTIFICATION_DATAACCESS = "com.zero.notification.dataaccess..";
    static final String NOTIFICATION_MESSAGING = "com.zero.notification.messaging..";
    static final String NOTIFICATION_BOOT = "com.zero.notification.boot..";

    static final String[] DOMAIN_CORE_PACKAGES = {
            POOL_DOMAIN_CORE,
            WAGERING_DOMAIN_CORE,
            WALLET_DOMAIN_CORE,
            EVENT_DOMAIN_CORE,
            EVENT_INFO_DOMAIN_CORE,
            SETTLEMENT_DOMAIN_CORE,
            DIVIDEND_DOMAIN_CORE,
            ORCHESTRATOR_DOMAIN_CORE,
            NOTIFICATION_DOMAIN_CORE
    };

    static final String[] APPLICATION_SERVICE_PACKAGES = {
            POOL_APPLICATION_SERVICE,
            WAGERING_APPLICATION_SERVICE,
            WALLET_APPLICATION_SERVICE,
            EVENT_APPLICATION_SERVICE,
            EVENT_INFO_APPLICATION_SERVICE,
            SETTLEMENT_APPLICATION_SERVICE,
            SETTLEMENT_QUERY_APPLICATION_SERVICE,
            DIVIDEND_APPLICATION_SERVICE,
            ORCHESTRATOR_APPLICATION_SERVICE,
            NOTIFICATION_APPLICATION_SERVICE
    };

    static final String[] APPLICATION_PACKAGES = {
            POOL_APPLICATION,
            WAGERING_APPLICATION,
            WALLET_APPLICATION,
            EVENT_APPLICATION,
            EVENT_INFO_APPLICATION,
            SETTLEMENT_APPLICATION,
            DIVIDEND_APPLICATION,
            ORCHESTRATOR_APPLICATION,
            NOTIFICATION_APPLICATION
    };

    static final String[] DATAACCESS_PACKAGES = {
            POOL_DATAACCESS,
            WAGERING_DATAACCESS,
            WALLET_DATAACCESS,
            EVENT_DATAACCESS,
            EVENT_INFO_DATAACCESS,
            SETTLEMENT_DATAACCESS,
            DIVIDEND_DATAACCESS,
            ORCHESTRATOR_DATAACCESS,
            NOTIFICATION_DATAACCESS
    };

    static final String[] MESSAGING_PACKAGES = {
            POOL_MESSAGING,
            WAGERING_MESSAGING,
            WALLET_MESSAGING,
            EVENT_MESSAGING,
            EVENT_INFO_MESSAGING,
            SETTLEMENT_MESSAGING,
            DIVIDEND_MESSAGING,
            ORCHESTRATOR_MESSAGING,
            NOTIFICATION_MESSAGING
    };

    static final String[] BOOT_PACKAGES = {
            POOL_BOOT,
            WAGERING_BOOT,
            WALLET_BOOT,
            EVENT_BOOT,
            EVENT_INFO_BOOT,
            SETTLEMENT_BOOT,
            DIVIDEND_BOOT,
            ORCHESTRATOR_BOOT,
            NOTIFICATION_BOOT
    };

    static final String[] NO_FIELD_INJECTION_PACKAGES = {
            POOL_DOMAIN_CORE,
            WAGERING_DOMAIN_CORE,
            WALLET_DOMAIN_CORE,
            EVENT_DOMAIN_CORE,
            EVENT_INFO_DOMAIN_CORE,
            SETTLEMENT_DOMAIN_CORE,
            DIVIDEND_DOMAIN_CORE,
            ORCHESTRATOR_DOMAIN_CORE,
            NOTIFICATION_DOMAIN_CORE,
            POOL_APPLICATION_SERVICE,
            WAGERING_APPLICATION_SERVICE,
            WALLET_APPLICATION_SERVICE,
            EVENT_APPLICATION_SERVICE,
            EVENT_INFO_APPLICATION_SERVICE,
            SETTLEMENT_APPLICATION_SERVICE,
            SETTLEMENT_QUERY_APPLICATION_SERVICE,
            DIVIDEND_APPLICATION_SERVICE,
            ORCHESTRATOR_APPLICATION_SERVICE,
            NOTIFICATION_APPLICATION_SERVICE
    };

    private ArchitecturePackages() {
    }
}

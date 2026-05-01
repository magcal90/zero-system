package com.zero.architecture;

final class ArchitecturePackages {

    static final String POOL_DOMAIN_CORE = "com.zero.pool.domain.core..";
    static final String POOL_USECASE = "com.zero.pool.domain.application.service..";
    static final String POOL_API = "com.zero.pool.application..";
    static final String POOL_PERSISTENCE_ADAPTER = "com.zero.pool.dataaccess..";
    static final String POOL_MESSAGING_ADAPTER = "com.zero.pool.messaging..";
    static final String POOL_BOOT = "com.zero.pool.boot..";

    static final String WAGERING_DOMAIN_CORE = "com.zero.wagering.domain.core..";
    static final String WAGERING_USECASE = "com.zero.wagering.domain.application.service..";
    static final String WAGERING_API = "com.zero.wagering.application..";
    static final String WAGERING_PERSISTENCE_ADAPTER = "com.zero.wagering.dataaccess..";
    static final String WAGERING_MESSAGING_ADAPTER = "com.zero.wagering.messaging..";
    static final String WAGERING_BOOT = "com.zero.wagering.boot..";

    static final String WALLET_DOMAIN_CORE = "com.zero.wallet.domain.core..";
    static final String WALLET_USECASE = "com.zero.wallet.domain.application.service..";
    static final String WALLET_API = "com.zero.wallet.application..";
    static final String WALLET_PERSISTENCE_ADAPTER = "com.zero.wallet.dataaccess..";
    static final String WALLET_MESSAGING_ADAPTER = "com.zero.wallet.messaging..";
    static final String WALLET_BOOT = "com.zero.wallet.boot..";

    static final String EVENT_DOMAIN_CORE = "com.zero.event.domain.core..";
    static final String EVENT_USECASE = "com.zero.event.application.service..";
    static final String EVENT_API = "com.zero.event.application..";
    static final String EVENT_PERSISTENCE_ADAPTER = "com.zero.event.dataaccess..";
    static final String EVENT_MESSAGING_ADAPTER = "com.zero.event.messaging..";
    static final String EVENT_BOOT = "com.zero.event.boot..";

    static final String EVENT_INFO_DOMAIN_CORE = "com.zero.eventinfo.domain.core..";
    static final String EVENT_INFO_USECASE = "com.zero.eventinfo.application.service..";
    static final String EVENT_INFO_API = "com.zero.eventinfo.application..";
    static final String EVENT_INFO_PERSISTENCE_ADAPTER = "com.zero.eventinfo.dataaccess..";
    static final String EVENT_INFO_MESSAGING_ADAPTER = "com.zero.eventinfo.messaging..";
    static final String EVENT_INFO_BOOT = "com.zero.eventinfo.boot..";

    static final String SETTLEMENT_DOMAIN_CORE = "com.zero.settlement.domain.core..";
    static final String SETTLEMENT_USECASE = "com.zero.settlement.domain.application.service..";
    static final String SETTLEMENT_QUERY_USECASE = "com.zero.settlement.application.query..";
    static final String SETTLEMENT_API = "com.zero.settlement.application..";
    static final String SETTLEMENT_PERSISTENCE_ADAPTER = "com.zero.settlement.dataaccess..";
    static final String SETTLEMENT_MESSAGING_ADAPTER = "com.zero.settlement.messaging..";
    static final String SETTLEMENT_BOOT = "com.zero.settlement.boot..";

    static final String DIVIDEND_DOMAIN_CORE = "com.zero.dividend.domain.core..";
    static final String DIVIDEND_USECASE = "com.zero.dividend.domain.application.service..";
    static final String DIVIDEND_API = "com.zero.dividend.application..";
    static final String DIVIDEND_PERSISTENCE_ADAPTER = "com.zero.dividend.dataaccess..";
    static final String DIVIDEND_MESSAGING_ADAPTER = "com.zero.dividend.messaging..";
    static final String DIVIDEND_BOOT = "com.zero.dividend.boot..";

    static final String ORCHESTRATOR_DOMAIN_CORE = "com.zero.orchestrator.domain.core..";
    static final String ORCHESTRATOR_USECASE = "com.zero.orchestrator.application.service..";
    static final String ORCHESTRATOR_API = "com.zero.orchestrator.application..";
    static final String ORCHESTRATOR_PERSISTENCE_ADAPTER = "com.zero.orchestrator.dataaccess..";
    static final String ORCHESTRATOR_MESSAGING_ADAPTER = "com.zero.orchestrator.messaging..";
    static final String ORCHESTRATOR_BOOT = "com.zero.orchestrator.boot..";

    static final String NOTIFICATION_DOMAIN_CORE = "com.zero.notification.domain.core..";
    static final String NOTIFICATION_USECASE = "com.zero.notification.application.service..";
    static final String NOTIFICATION_API = "com.zero.notification.application..";
    static final String NOTIFICATION_PERSISTENCE_ADAPTER = "com.zero.notification.dataaccess..";
    static final String NOTIFICATION_MESSAGING_ADAPTER = "com.zero.notification.messaging..";
    static final String NOTIFICATION_BOOT = "com.zero.notification.boot..";

    static final String ONLINE_SALE_DOMAIN_CORE = "com.zero.onlinesale.domain.core..";
    static final String ONLINE_SALE_USECASE = "com.zero.onlinesale.application.service..";
    static final String ONLINE_SALE_API = "com.zero.onlinesale.application..";
    static final String ONLINE_SALE_PERSISTENCE_ADAPTER = "com.zero.onlinesale.dataaccess..";
    static final String ONLINE_SALE_MESSAGING_ADAPTER = "com.zero.onlinesale.messaging..";
    static final String ONLINE_SALE_BOOT = "com.zero.onlinesale.boot..";

    static final String[] DOMAIN_CORE_PACKAGES = {
            POOL_DOMAIN_CORE,
            WAGERING_DOMAIN_CORE,
            WALLET_DOMAIN_CORE,
            EVENT_DOMAIN_CORE,
            EVENT_INFO_DOMAIN_CORE,
            SETTLEMENT_DOMAIN_CORE,
            DIVIDEND_DOMAIN_CORE,
            ORCHESTRATOR_DOMAIN_CORE,
            NOTIFICATION_DOMAIN_CORE,
            ONLINE_SALE_DOMAIN_CORE
    };

    static final String[] USECASE_PACKAGES = {
            POOL_USECASE,
            WAGERING_USECASE,
            WALLET_USECASE,
            EVENT_USECASE,
            EVENT_INFO_USECASE,
            SETTLEMENT_USECASE,
            SETTLEMENT_QUERY_USECASE,
            DIVIDEND_USECASE,
            ORCHESTRATOR_USECASE,
            NOTIFICATION_USECASE,
            ONLINE_SALE_USECASE
    };

    static final String[] API_PACKAGES = {
            POOL_API,
            WAGERING_API,
            WALLET_API,
            EVENT_API,
            EVENT_INFO_API,
            SETTLEMENT_API,
            DIVIDEND_API,
            ORCHESTRATOR_API,
            NOTIFICATION_API,
            ONLINE_SALE_API
    };

    static final String[] PERSISTENCE_ADAPTER_PACKAGES = {
            POOL_PERSISTENCE_ADAPTER,
            WAGERING_PERSISTENCE_ADAPTER,
            WALLET_PERSISTENCE_ADAPTER,
            EVENT_PERSISTENCE_ADAPTER,
            EVENT_INFO_PERSISTENCE_ADAPTER,
            SETTLEMENT_PERSISTENCE_ADAPTER,
            DIVIDEND_PERSISTENCE_ADAPTER,
            ORCHESTRATOR_PERSISTENCE_ADAPTER,
            NOTIFICATION_PERSISTENCE_ADAPTER,
            ONLINE_SALE_PERSISTENCE_ADAPTER
    };

    static final String[] MESSAGING_ADAPTER_PACKAGES = {
            POOL_MESSAGING_ADAPTER,
            WAGERING_MESSAGING_ADAPTER,
            WALLET_MESSAGING_ADAPTER,
            EVENT_MESSAGING_ADAPTER,
            EVENT_INFO_MESSAGING_ADAPTER,
            SETTLEMENT_MESSAGING_ADAPTER,
            DIVIDEND_MESSAGING_ADAPTER,
            ORCHESTRATOR_MESSAGING_ADAPTER,
            NOTIFICATION_MESSAGING_ADAPTER,
            ONLINE_SALE_MESSAGING_ADAPTER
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
            NOTIFICATION_BOOT,
            ONLINE_SALE_BOOT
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
            POOL_USECASE,
            WAGERING_USECASE,
            WALLET_USECASE,
            EVENT_USECASE,
            EVENT_INFO_USECASE,
            SETTLEMENT_USECASE,
            SETTLEMENT_QUERY_USECASE,
            DIVIDEND_USECASE,
            ORCHESTRATOR_USECASE,
            NOTIFICATION_USECASE,
            ONLINE_SALE_USECASE
    };

    private ArchitecturePackages() {
    }
}

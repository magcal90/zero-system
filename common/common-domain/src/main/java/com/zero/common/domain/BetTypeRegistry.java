package com.zero.common.domain;

import java.util.Optional;

/**
 * Shared lookup registry for bet type specifications referenced across services.
 */
public interface BetTypeRegistry {

    Optional<BetTypeSpec> findByCode(String code);

    default Optional<BetTypeRules> findRulesByCode(String code) {
        return findByCode(code).map(BetTypeRules::from);
    }
}

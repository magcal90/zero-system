package com.zero.wagering.messaging.command;

import com.zero.wagering.domain.application.service.PlaceBetCommand;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlaceBetCommandMessageMapperTest {

    @Test
    void mapsPayloadToDomainCommand() {
        PlaceBetCommandMessage.BetSelectionMessage selection = new PlaceBetCommandMessage.BetSelectionMessage(
                com.zero.common.domain.bets.BetPoolType.WIN,
                com.zero.common.domain.bets.SelectionFormat.SIMPLE,
                List.of(1L),
                1,
                Map.of("runner", "1")
        );
        PlaceBetCommandMessage.BetEntryMessage betEntry = new PlaceBetCommandMessage.BetEntryMessage(
                "bet-1",
                "pool-1",
                BigDecimal.ONE,
                BigDecimal.TEN,
                1,
                BigDecimal.TEN,
                selection
        );
        PlaceBetCommandMessage message = new PlaceBetCommandMessage(
                "ticket-1",
                "request-1",
                "corr-1",
                "acct-1",
                "ONLINE",
                "HKD",
                List.of(betEntry)
        );

        PlaceBetCommand command = PlaceBetCommandMessageMapper.toDomain(message);

        assertThat(command.accountId()).isEqualTo("acct-1");
        assertThat(command.channel()).isEqualTo("ONLINE");
        assertThat(command.currency()).isEqualTo("HKD");
        assertThat(command.bets()).hasSize(1);
        assertThat(command.bets().getFirst().betId()).isEqualTo("bet-1");
        assertThat(command.bets().getFirst().selection().poolType()).isEqualTo(com.zero.common.domain.bets.BetPoolType.WIN);
    }

    @Test
    void rejectsBlankRequiredTextFields() {
        PlaceBetCommandMessage.BetSelectionMessage selection = new PlaceBetCommandMessage.BetSelectionMessage(
                com.zero.common.domain.bets.BetPoolType.WIN,
                com.zero.common.domain.bets.SelectionFormat.SIMPLE,
                List.of(1L),
                1,
                Map.of("runner", "1")
        );
        PlaceBetCommandMessage.BetEntryMessage betEntry = new PlaceBetCommandMessage.BetEntryMessage(
                "bet-1",
                "pool-1",
                BigDecimal.ONE,
                BigDecimal.TEN,
                1,
                BigDecimal.TEN,
                selection
        );
        PlaceBetCommandMessage message = new PlaceBetCommandMessage(
                "ticket-1",
                "request-1",
                "corr-1",
                "   ",
                "ONLINE",
                "HKD",
                List.of(betEntry)
        );

        assertThatThrownBy(() -> PlaceBetCommandMessageMapper.toDomain(message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("accountId must not be blank");
    }
}

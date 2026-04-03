package com.zero.wagering.dataaccess;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.Bet;
import com.zero.common.domain.bets.BetStatus;
import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.TicketStatus;
import com.zero.wagering.domain.application.service.WageringTicket;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class JpaTicketRepository implements TicketRepository {

    private final TicketJpaRepository ticketJpaRepository;

    JpaTicketRepository(TicketJpaRepository ticketJpaRepository) {
        this.ticketJpaRepository = ticketJpaRepository;
    }

    @Override
    public void save(WageringTicket ticket) {
        TicketEntity entity = new TicketEntity(
                ticket.ticketId(),
                ticket.requestId(),
                ticket.correlationId(),
                ticket.accountId(),
                ticket.channel(),
                ticket.currency(),
                ticket.createdAt(),
                ticket.status().name(),
                ticket.acceptedCount(),
                ticket.rejectedCount(),
                ticket.acceptedBets().stream().map(this::toPersistedBet).toList()
        );
        ticketJpaRepository.save(entity);
    }

    @Override
    public Optional<WageringTicket> findByTicketId(String ticketId) {
        return ticketJpaRepository.findById(ticketId).map(this::toDomain);
    }

    @Override
    public Optional<WageringTicket> findByRequestId(String requestId) {
        if (requestId == null || requestId.isBlank()) {
            return Optional.empty();
        }
        return ticketJpaRepository.findByRequestId(requestId).map(this::toDomain);
    }

    @Override
    public Optional<WageringTicket> findByCorrelationId(String correlationId) {
        if (correlationId == null || correlationId.isBlank()) {
            return Optional.empty();
        }
        return ticketJpaRepository.findByCorrelationId(correlationId).map(this::toDomain);
    }

    @Override
    public Optional<WageringTicket> findByBetId(String betId) {
        if (betId == null || betId.isBlank()) {
            return Optional.empty();
        }
        return ticketJpaRepository.findFirstByAcceptedBetId(betId).map(this::toDomain);
    }

    @Override
    public List<WageringTicket> findByAccountId(String accountId, int page, int size) {
        if (accountId == null || accountId.isBlank()) {
            return List.of();
        }
        return ticketJpaRepository.findByAccountIdOrderByCreatedAtDesc(accountId, PageRequest.of(page, size))
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public long countByAccountId(String accountId) {
        if (accountId == null || accountId.isBlank()) {
            return 0;
        }
        return ticketJpaRepository.countByAccountId(accountId);
    }

    private PersistedBet toPersistedBet(Bet bet) {
        BetSelection selection = bet.selections().get(0);
        return new PersistedBet(
                bet.betId(),
                bet.accountId(),
                bet.poolId(),
                bet.betUnit(),
                bet.baseStake(),
                bet.combinationsCount(),
                bet.totalStake(),
                bet.status().name(),
                bet.createdAt(),
                selection.poolType(),
                selection.selectionFormat(),
                selection.placeMasks(),
                selection.lineCount(),
                selection.metadata()
        );
    }

    private WageringTicket toDomain(TicketEntity entity) {
        List<Bet> bets = entity.getAcceptedBets().stream()
                .map(this::toBet)
                .collect(Collectors.toList());
        return new WageringTicket(
                entity.getTicketId(),
                entity.getRequestId(),
                entity.getCorrelationId(),
                entity.getAccountId(),
                entity.getChannel(),
                entity.getCurrency(),
                entity.getCreatedAt(),
                TicketStatus.valueOf(entity.getStatus()),
                entity.getAcceptedCount(),
                entity.getRejectedCount(),
                bets
        );
    }

    private Bet toBet(PersistedBet persisted) {
        BetSelection selection = new BetSelection(
                persisted.poolType(),
                persisted.selectionFormat(),
                persisted.placeMasks(),
                persisted.lineCount(),
                persisted.metadata() == null ? Map.of() : persisted.metadata()
        );
        return new Bet(
                persisted.betId(),
                persisted.accountId(),
                persisted.poolId(),
                List.of(selection),
                persisted.betUnit(),
                persisted.baseStake(),
                persisted.combinationsCount(),
                persisted.totalStake(),
                BetStatus.valueOf(persisted.status()),
                persisted.createdAt()
        );
    }
}

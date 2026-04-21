package com.zero.infrastructure.outbox;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import com.zero.common.dataaccess.outbox.OutboxMessageEntity;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import com.zero.common.dataaccess.outbox.OutboxMessageStatus;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;

/**
 * Minimal in-memory stub for {@link OutboxMessageRepository} used in unit tests
 * to avoid mocking frameworks that require JVM instrumentation.
 */
final class InMemoryOutboxRepository implements OutboxMessageRepository {

    private Optional<OutboxMessageEntity> saved = Optional.empty();

    OutboxMessageEntity getSaved() {
        return saved.orElse(null);
    }

    @Override
    public <S extends OutboxMessageEntity> S save(S entity) {
        this.saved = Optional.of(entity);
        return entity;
    }

    @Override
    public <S extends OutboxMessageEntity> List<S> saveAll(Iterable<S> entities) {
        List<S> list = new ArrayList<>();
        for (S entity : entities) {
            save(entity);
            list.add(entity);
        }
        return list;
    }

    @Override
    public Optional<OutboxMessageEntity> findById(UUID uuid) {
        return saved;
    }

    @Override
    public boolean existsById(UUID uuid) {
        return saved.isPresent();
    }

    @Override
    public List<OutboxMessageEntity> findAll() {
        return saved.map(List::of).orElseGet(Collections::emptyList);
    }

    @Override
    public List<OutboxMessageEntity> findAll(Sort sort) {
        return findAll();
    }

    @Override
    public Page<OutboxMessageEntity> findAll(Pageable pageable) {
        return new PageImpl<>(findAll(), pageable, count());
    }

    @Override
    public List<OutboxMessageEntity> findAllById(Iterable<UUID> uuids) {
        return findAll();
    }

    @Override
    public long count() {
        return saved.isPresent() ? 1 : 0;
    }

    @Override
    public void deleteById(UUID uuid) {
        saved = Optional.empty();
    }

    @Override
    public void delete(OutboxMessageEntity entity) {
        saved = Optional.empty();
    }

    @Override
    public void deleteAllById(Iterable<? extends UUID> uuids) {
        saved = Optional.empty();
    }

    @Override
    public void deleteAll(Iterable<? extends OutboxMessageEntity> entities) {
        saved = Optional.empty();
    }

    @Override
    public void deleteAll() {
        saved = Optional.empty();
    }

    @Override
    public List<OutboxMessageEntity> findTop100ByStatusOrderByCreatedAtAsc(OutboxMessageStatus status) {
        return Collections.emptyList();
    }

    @Override
    public int updateStatus(UUID id, OutboxMessageStatus status, Instant updatedAt) {
        if (saved.isEmpty()) {
            return 0;
        }
        OutboxMessageEntity entity = saved.orElseThrow();
        entity.setStatus(status);
        entity.setUpdatedAt(updatedAt);
        return 1;
    }

    @Override
    public void flush() {
        // no-op
    }

    @Override
    public <S extends OutboxMessageEntity> S saveAndFlush(S entity) {
        return save(entity);
    }

    @Override
    public <S extends OutboxMessageEntity> List<S> saveAllAndFlush(Iterable<S> entities) {
        return saveAll(entities);
    }

    @Override
    public void deleteAllInBatch(Iterable<OutboxMessageEntity> entities) {
        saved = Optional.empty();
    }

    @Override
    public void deleteAllByIdInBatch(Iterable<UUID> uuids) {
        saved = Optional.empty();
    }

    @Override
    public void deleteAllInBatch() {
        saved = Optional.empty();
    }

    @Override
    @SuppressWarnings("deprecation")
    // Compatibility overrides required by JpaRepository on the current Spring Data line.
    public OutboxMessageEntity getOne(UUID uuid) {
        return saved.orElse(null);
    }

    @Override
    @SuppressWarnings("deprecation")
    // Compatibility overrides required by JpaRepository on the current Spring Data line.
    public OutboxMessageEntity getById(UUID uuid) {
        return saved.orElse(null);
    }

    @Override
    public OutboxMessageEntity getReferenceById(UUID uuid) {
        return saved.orElse(null);
    }

    @Override
    public <S extends OutboxMessageEntity> Optional<S> findOne(Example<S> example) {
        return getMatches(example).stream().findFirst();
    }

    @Override
    public <S extends OutboxMessageEntity> List<S> findAll(Example<S> example) {
        return getMatches(example);
    }

    @Override
    public <S extends OutboxMessageEntity> List<S> findAll(Example<S> example, Sort sort) {
        return getMatches(example);
    }

    @Override
    public <S extends OutboxMessageEntity> Page<S> findAll(Example<S> example, Pageable pageable) {
        List<S> matches = getMatches(example);
        return new PageImpl<>(matches, pageable, matches.size());
    }

    @Override
    public <S extends OutboxMessageEntity> long count(Example<S> example) {
        return getMatches(example).size();
    }

    @Override
    public <S extends OutboxMessageEntity> boolean exists(Example<S> example) {
        return !getMatches(example).isEmpty();
    }

    @Override
    public <S extends OutboxMessageEntity, R> R findBy(Example<S> example,
                                                       Function<FluentQuery.FetchableFluentQuery<S>, R> queryFunction) {
        throw new UnsupportedOperationException("findBy not supported in InMemoryOutboxRepository");
    }

    private <S extends OutboxMessageEntity> List<S> getMatches(Example<S> example) {
        return matchExample(example);
    }

    private <S extends OutboxMessageEntity> List<S> matchExample(Example<S> example) {
        if (saved.isEmpty() || !example.getProbeType().isInstance(saved.orElse(null))) {
            return Collections.emptyList();
        }
        return List.of(example.getProbeType().cast(saved.orElseThrow()));
    }
}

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
final class TestOutboxRepository implements OutboxMessageRepository {

    private OutboxMessageEntity saved;

    OutboxMessageEntity getSaved() {
        return saved;
    }

    @Override
    public <S extends OutboxMessageEntity> S save(S entity) {
        this.saved = entity;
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
        return Optional.ofNullable(saved);
    }

    @Override
    public boolean existsById(UUID uuid) {
        return saved != null;
    }

    @Override
    public List<OutboxMessageEntity> findAll() {
        return saved == null ? Collections.emptyList() : List.of(saved);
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
        return saved == null ? 0 : 1;
    }

    @Override
    public void deleteById(UUID uuid) {
        saved = null;
    }

    @Override
    public void delete(OutboxMessageEntity entity) {
        saved = null;
    }

    @Override
    public void deleteAllById(Iterable<? extends UUID> uuids) {
        saved = null;
    }

    @Override
    public void deleteAll(Iterable<? extends OutboxMessageEntity> entities) {
        saved = null;
    }

    @Override
    public void deleteAll() {
        saved = null;
    }

    @Override
    public List<OutboxMessageEntity> findTop100ByStatusOrderByCreatedAtAsc(OutboxMessageStatus status) {
        return Collections.emptyList();
    }

    @Override
    public int updateStatus(UUID id, OutboxMessageStatus status, Instant updatedAt) {
        if (saved == null) {
            return 0;
        }
        saved.setStatus(status);
        saved.setUpdatedAt(updatedAt);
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
        saved = null;
    }

    @Override
    public void deleteAllByIdInBatch(Iterable<UUID> uuids) {
        saved = null;
    }

    @Override
    public void deleteAllInBatch() {
        saved = null;
    }

    @Override
    public OutboxMessageEntity getOne(UUID uuid) {
        return saved;
    }

    @Override
    public OutboxMessageEntity getById(UUID uuid) {
        return saved;
    }

    @Override
    public OutboxMessageEntity getReferenceById(UUID uuid) {
        return saved;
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
        throw new UnsupportedOperationException("findBy not supported in TestOutboxRepository");
    }

    private <S extends OutboxMessageEntity> List<S> getMatches(Example<S> example) {
        return matchExample(example);
    }

    private <S extends OutboxMessageEntity> List<S> matchExample(Example<S> example) {
        if (saved == null || !example.getProbeType().isInstance(saved)) {
            return Collections.emptyList();
        }
        return List.of(example.getProbeType().cast(saved));
    }
}

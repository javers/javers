package org.javers.repository.api;

import org.javers.common.collections.Lists;
import org.javers.common.collections.Pair;
import org.javers.core.Changes;
import org.javers.core.CoreConfiguration;
import org.javers.core.commit.Commit;
import org.javers.core.commit.CommitId;
import org.javers.core.diff.Change;
import org.javers.core.diff.changetype.PropertyChange;
import org.javers.core.json.JsonConverter;
import org.javers.core.metamodel.object.CdoSnapshot;
import org.javers.core.metamodel.object.GlobalId;
import org.javers.core.metamodel.object.InstanceId;
import org.javers.core.metamodel.type.EntityType;
import org.javers.core.metamodel.type.ManagedType;
import org.javers.core.snapshot.SnapshotDiffer;

import java.time.LocalDateTime;
import java.util.*;

import static org.javers.common.validation.Validate.argumentIsNotNull;
import static org.javers.common.validation.Validate.argumentsAreNotNull;

/**
 * @author bartosz walacik
 */
public class JaversExtendedRepository implements JaversRepository {
    private final JaversRepository delegate;
    private final SnapshotDiffer snapshotDiffer;
    private final PreviousSnapshotsCalculator previousSnapshotsCalculator;
    private final CoreConfiguration javersCoreConfiguration;

    public JaversExtendedRepository(JaversRepository delegate, SnapshotDiffer snapshotDiffer, CoreConfiguration javersCoreConfiguration) {
        this.delegate = delegate;
        this.snapshotDiffer = snapshotDiffer;
        this.javersCoreConfiguration = javersCoreConfiguration;
        previousSnapshotsCalculator = new PreviousSnapshotsCalculator(input -> getSnapshots(input));
    }

    public Changes getChangeHistory(GlobalId globalId, QueryParams queryParams) {
        argumentsAreNotNull(globalId, queryParams);

        // not this.getStateHistory(), it can add the master Entity snapshot over the limit
        Pair<List<CdoSnapshot>, CdoSnapshot> snapshots = cutToLimit(delegate.getStateHistory(globalId, limitPlusOne(queryParams)), queryParams);
        List<CdoSnapshot> withMasterEntity = loadMasterEntitySnapshotIfNecessary(globalId, queryParams, snapshots.left());

        return filteredChanges(withMasterEntity, snapshots.right(), queryParams);
    }

    public Changes getChangeHistory(Set<ManagedType> givenClasses, QueryParams queryParams) {
        argumentsAreNotNull(givenClasses, queryParams);

        Pair<List<CdoSnapshot>, CdoSnapshot> snapshots = cutToLimit(getStateHistory(givenClasses, limitPlusOne(queryParams)), queryParams);

        return filteredChanges(snapshots.left(), snapshots.right(), queryParams);
    }

    public Changes getValueObjectChangeHistory(EntityType ownerEntity, String path, QueryParams queryParams) {
        argumentsAreNotNull(ownerEntity, path, queryParams);

        Pair<List<CdoSnapshot>, CdoSnapshot> snapshots = cutToLimit(getValueObjectStateHistory(ownerEntity, path, limitPlusOne(queryParams)), queryParams);
        List<Change> changes = getChangesIntroducedBySnapshots(snapshots.left());

        return new Changes(changes, javersCoreConfiguration.getPrettyValuePrinter(), snapshots.right());
    }

    public Changes getChanges(QueryParams queryParams) {
        argumentsAreNotNull(queryParams);

        Pair<List<CdoSnapshot>, CdoSnapshot> snapshots = cutToLimit(getSnapshots(limitPlusOne(queryParams)), queryParams);
        List<Change> changes = getChangesIntroducedBySnapshots(snapshots.left());

        return new Changes(changes, javersCoreConfiguration.getPrettyValuePrinter(), snapshots.right());
    }

    @Override
    public List<CdoSnapshot> getStateHistory(GlobalId globalId, QueryParams queryParams) {
        argumentsAreNotNull(globalId, queryParams);

        List<CdoSnapshot> snapshots = delegate.getStateHistory(globalId, queryParams);

        return loadMasterEntitySnapshotIfNecessary(globalId, queryParams, snapshots);
    }

    @Override
    public List<CdoSnapshot> getValueObjectStateHistory(EntityType ownerEntity, String path, QueryParams queryParams) {
        argumentsAreNotNull(ownerEntity, path, queryParams);

        return delegate.getValueObjectStateHistory(ownerEntity, path, queryParams);
    }

    @Override
    public Optional<CdoSnapshot> getLatest(GlobalId globalId) {
        argumentIsNotNull(globalId);

        return delegate.getLatest(globalId);
    }

    @Override
    public List<CdoSnapshot> getLatest(Collection<GlobalId> globalIds) {
        argumentIsNotNull(globalIds);

        return delegate.getLatest(globalIds);
    }

    /**
     * last snapshot with commitId &lt;= given timePoint
     */
    public List<CdoSnapshot> getHistoricals(GlobalId globalId, CommitId timePoint, boolean withChildValueObjects, int limit) {
        argumentsAreNotNull(globalId, timePoint);

        return delegate.getStateHistory(globalId, QueryParamsBuilder
                        .withLimit(limit)
                        .withChildValueObjects(withChildValueObjects)
                        .toCommitId(timePoint).build());
    }

    /**
     * last snapshot with commitId &lt;= given date
     */
    public Optional<CdoSnapshot> getHistorical(GlobalId globalId, LocalDateTime timePoint) {
        argumentsAreNotNull(globalId, timePoint);

        return delegate.getStateHistory(globalId, QueryParamsBuilder.withLimit(1).to(timePoint).build())
                .stream().findFirst();
    }

    public List<CdoSnapshot> getHistoricals(GlobalId globalId, LocalDateTime timePoint, boolean withChildValueObjects, int limit) {
        argumentsAreNotNull(globalId, timePoint);

        return delegate.getStateHistory(globalId, QueryParamsBuilder
                        .withLimit(limit)
                        .withChildValueObjects(withChildValueObjects)
                        .to(timePoint).build());

    }

    @Override
    public List<CdoSnapshot> getSnapshots(QueryParams queryParams) {
        argumentsAreNotNull(queryParams);

        return delegate.getSnapshots(queryParams);
    }

    @Override
    public List<CdoSnapshot> getSnapshots(Collection<SnapshotIdentifier> snapshotIdentifiers) {
        argumentIsNotNull(snapshotIdentifiers);

        return delegate.getSnapshots(snapshotIdentifiers);
    }

    @Override
    public List<CdoSnapshot> getStateHistory(Set<ManagedType> givenClasses, QueryParams queryParams) {
        return delegate.getStateHistory(givenClasses, queryParams);
    }

    @Override
    public void persist(Commit commit) {
        delegate.persist(commit);
    }

    @Override
    public CommitId getHeadId() {
        return delegate.getHeadId();
    }

    @Override
    public void setJsonConverter(JsonConverter jsonConverter) {
    }

    @Override
    public void ensureSchema() {
        delegate.ensureSchema();
    }

    /**
     * One more snapshot than the user asked for, to know if there is something more to load,
     * see {@link Changes#getNextSnapshot()}
     */
    private QueryParams limitPlusOne(QueryParams queryParams) {
        boolean overflow = (long) queryParams.skip() + queryParams.limit() >= Integer.MAX_VALUE;
        if (overflow) {
            return queryParams;
        }
        return QueryParamsBuilder.copy(queryParams).limit(queryParams.limit() + 1).build();
    }

    private Changes filteredChanges(List<CdoSnapshot> snapshots, CdoSnapshot nextSnapshot, QueryParams queryParams) {
        List<Change> changes = getChangesIntroducedBySnapshots(snapshots);
        return new Changes(filterChangesByPropertyNames(changes, queryParams), javersCoreConfiguration.getPrettyValuePrinter(), nextSnapshot);
    }

    /**
     * @return snapshots cut to the limit, and the next snapshot or null if there is nothing more to load
     */
    private Pair<List<CdoSnapshot>, CdoSnapshot> cutToLimit(List<CdoSnapshot> snapshots, QueryParams queryParams) {
        int limit = queryParams.limit();
        if (snapshots.size() <= limit) {
            return new Pair<>(snapshots, null);
        }
        return new Pair<>(snapshots.subList(0, limit), snapshots.get(limit));
    }

    private List<Change> filterChangesByPropertyNames(List<Change> changes, final QueryParams queryParams) {
        if (queryParams.changedProperties().size() == 0){
            return changes;
        }

        return Lists.positiveFilter(changes, input -> input instanceof PropertyChange &&
                queryParams.changedProperties().contains(((PropertyChange) input).getPropertyName()));
    }

    private List<Change> getChangesIntroducedBySnapshots(List<CdoSnapshot> snapshots) {
        return snapshotDiffer.calculateDiffs(snapshots, previousSnapshotsCalculator.calculate(snapshots));
    }

    private List<CdoSnapshot> loadMasterEntitySnapshotIfNecessary(GlobalId globalId, QueryParams queryParams, List<CdoSnapshot> alreadyLoaded) {
        if (globalId instanceof InstanceId && queryParams.isAggregate()) {
            return loadMasterEntitySnapshotIfNecessary((InstanceId) globalId, alreadyLoaded);
        }
        return alreadyLoaded;
    }

    //required for the corner case, when valueObject snapshots consume all the limit
    private List<CdoSnapshot> loadMasterEntitySnapshotIfNecessary(InstanceId instanceId, List<CdoSnapshot> alreadyLoaded) {
        if (alreadyLoaded.isEmpty()) {
            return alreadyLoaded;
        }

        if (alreadyLoaded.stream().filter(s -> s.getGlobalId().equals(instanceId)).findFirst().isPresent()) {
            return alreadyLoaded;
        }

        return getLatest(instanceId).map(it -> {
            List<CdoSnapshot> enhanced = new ArrayList(alreadyLoaded);
            enhanced.add(it);
            return java.util.Collections.unmodifiableList(enhanced);
        }).orElse(alreadyLoaded);
    }
}

package org.javers.repository.jql;

import org.javers.core.commit.CommitMetadata;
import org.javers.core.metamodel.object.CdoSnapshot;
import org.javers.core.metamodel.object.GlobalId;
import org.javers.repository.api.JaversExtendedRepository;
import org.javers.repository.api.SnapshotIdentifier;
import org.javers.repository.jql.ShadowQueryRunner.ShadowStats;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Supplier;

import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toSet;

/**
 * Snapshots skipped by query filters, for example by {@link QueryBuilder#byAuthor(String)}.
 * <br/><br/>
 *
 * Without them, a Shadow could be created from an outdated snapshot
 * of an object changed later in a commit which doesn't match the filters.
 */
class SkippedSnapshots {
    //SQL Server allows for 2100 parameters in a query, each identifier takes two
    private static final int IDENTIFIERS_IN_QUERY = 1000;

    private final JaversExtendedRepository repository;
    private final BiFunction<GlobalId, CommitMetadata, List<CdoSnapshot>> historyLoader;
    private final Comparator<CommitMetadata> commitComparator;
    private final ShadowStats queryStats;
    private final Supplier<Collection<CdoSnapshot>> selectedSnapshots;

    private Map<SnapshotIdentifier, CdoSnapshot> successors;
    private final Map<GlobalId, History> histories = new HashMap<>();

    /**
     * @param selectedSnapshots snapshots of objects selected by a query, evaluated only when needed
     * @param historyLoader loads the latest snapshots of a given object, up to a given commit
     */
    SkippedSnapshots(JaversExtendedRepository repository,
                     Supplier<Collection<CdoSnapshot>> selectedSnapshots,
                     BiFunction<GlobalId, CommitMetadata, List<CdoSnapshot>> historyLoader,
                     Comparator<CommitMetadata> commitComparator,
                     ShadowStats queryStats) {
        this.repository = repository;
        this.selectedSnapshots = selectedSnapshots;
        this.historyLoader = historyLoader;
        this.commitComparator = commitComparator;
        this.queryStats = queryStats;
    }

    /**
     * Returns a given snapshot or its skipped successor, if there is any at the given timepoint
     */
    CdoSnapshot upToDate(CdoSnapshot snapshot, CommitMetadata timepoint) {
        if (isOutdated(snapshot, timepoint)) {
            return findInHistory(snapshot.getGlobalId(), timepoint).orElse(snapshot);
        }
        return snapshot;
    }

    private boolean isOutdated(CdoSnapshot snapshot, CommitMetadata timepoint) {
        if (snapshot.getCommitMetadata().equals(timepoint)) {
            return false;
        }

        CdoSnapshot successor = successors().get(SnapshotIdentifier.from(snapshot).next());
        return successor != null && isCommittedUntil(successor, timepoint);
    }

    private Map<SnapshotIdentifier, CdoSnapshot> successors() {
        if (successors == null) {
            successors = loadSuccessors();
        }
        return successors;
    }

    /**
     * One query is enough to check all selected snapshots
     */
    private Map<SnapshotIdentifier, CdoSnapshot> loadSuccessors() {
        Collection<CdoSnapshot> selected = selectedSnapshots.get();
        Collection<SnapshotIdentifier> selectedIds = selected.stream().map(SnapshotIdentifier::from).collect(toSet());

        List<SnapshotIdentifier> missingIds = selectedIds.stream()
                .map(SnapshotIdentifier::next)
                .filter(id -> !selectedIds.contains(id))
                .collect(toList());

        Map<SnapshotIdentifier, CdoSnapshot> loaded = new HashMap<>();
        for (int from = 0; from < missingIds.size(); from += IDENTIFIERS_IN_QUERY) {
            int to = Math.min(from + IDENTIFIERS_IN_QUERY, missingIds.size());
            List<CdoSnapshot> snapshots = repository.getSnapshots(new ArrayList<>(missingIds.subList(from, to)));
            queryStats.logSkippedSnapshotsQuery(snapshots);
            snapshots.forEach(it -> loaded.put(SnapshotIdentifier.from(it), it));
        }
        return loaded;
    }

    private Optional<CdoSnapshot> findInHistory(GlobalId globalId, CommitMetadata timepoint) {
        Optional<CdoSnapshot> alreadyLoaded = Optional.ofNullable(histories.get(globalId))
                .flatMap(it -> it.findLatest(timepoint));

        return alreadyLoaded.isPresent() ? alreadyLoaded : loadHistory(globalId, timepoint).findLatest(timepoint);
    }

    private History loadHistory(GlobalId globalId, CommitMetadata timepoint) {
        List<CdoSnapshot> snapshots = historyLoader.apply(globalId, timepoint);
        queryStats.logSkippedSnapshotsQuery(snapshots);

        History history = new History(snapshots, timepoint);
        histories.put(globalId, history);
        return history;
    }

    private boolean isCommittedUntil(CdoSnapshot snapshot, CommitMetadata timepoint) {
        return commitComparator.compare(snapshot.getCommitMetadata(), timepoint) <= 0;
    }

    /**
     * Subsequent snapshots of one object, without gaps, up to the given commit
     */
    private class History {
        private final List<CdoSnapshot> snapshots;
        private final CommitMetadata loadedUntil;

        History(List<CdoSnapshot> snapshots, CommitMetadata loadedUntil) {
            this.snapshots = snapshots;
            this.loadedUntil = loadedUntil;
        }

        Optional<CdoSnapshot> findLatest(CommitMetadata timepoint) {
            if (commitComparator.compare(timepoint, loadedUntil) > 0) {
                return Optional.empty();
            }
            return snapshots.stream()
                    .filter(it -> isCommittedUntil(it, timepoint))
                    .max(Comparator.comparing(CdoSnapshot::getCommitMetadata, commitComparator));
        }
    }
}

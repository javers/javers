package org.javers.core;

import org.javers.common.collections.Lists;
import org.javers.common.string.PrettyValuePrinter;
import org.javers.common.validation.Validate;
import org.javers.core.commit.CommitMetadata;
import org.javers.core.diff.Change;
import org.javers.core.diff.changetype.PropertyChange;
import org.javers.core.metamodel.object.CdoSnapshot;
import org.javers.core.metamodel.object.GlobalId;
import org.javers.repository.jql.JqlQuery;
import org.javers.repository.jql.QueryBuilder;

import java.io.Serializable;
import java.util.*;
import java.util.stream.Collectors;

import static java.util.Collections.unmodifiableList;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toList;
import static org.javers.common.validation.Validate.argumentIsNotNull;

/**
 * Convenient wrapper for the list of Changes returned by {@link Javers#findChanges(JqlQuery)}.
 * <br/><br/>
 * Can be used as <code>List&lt;Change&gt;</code>,
 * but also provides additional methods:
 * <br/><br/>
 *
 * <ul>
 *     <li>{@link #groupByCommit()}, {@link #groupByObject()} &mdash;
 *     allow traversing over the list of Changes grouped by commits
 *     and grouped by objects</li>
 *     <li>{@link #getChangesByType(Class)}  &mdash; a subset of Changes with a given type
 *     <li>{@link #prettyPrint()}  &mdash; prints Changes to a String, nicely formatted, user-readable style
 *     <li>{@link #devPrint()}  &mdash; prints Changes to a String, simple and technical style
 * </ul>
 *
 * @see <a href="https://javers.org/documentation/repository-examples/#change-log">http://javers.org/documentation/repository-examples/#change-log</a>
 * @since 3.9
 */
public class Changes extends AbstractList<Change> implements Serializable {
    private final List<Change> changes;
    private final transient PrettyValuePrinter valuePrinter;
    private final transient CdoSnapshot nextSnapshot;

    public Changes(List<Change> changes, PrettyValuePrinter valuePrinter) {
        this(changes, valuePrinter, null);
    }

    /**
     * @param nextSnapshot nullable, see {@link #getNextSnapshot()}
     */
    public Changes(List<Change> changes, PrettyValuePrinter valuePrinter, CdoSnapshot nextSnapshot) {
        Validate.argumentsAreNotNull(changes, valuePrinter);
        this.changes = Collections.unmodifiableList(changes);
        this.valuePrinter = valuePrinter;
        this.nextSnapshot = nextSnapshot;
    }

    /**
     * Tells if there are more Changes to load.
     * <br/><br/>
     *
     * <ul>
     *     <li>Empty &mdash; there are no more Changes matching the query.</li>
     *     <li>Non-empty &mdash; there are more Changes matching the query,
     *     but they were cut off by {@link QueryBuilder#limit(int)}.
     *     Use {@link QueryBuilder#skip(int)} to load them.</li>
     * </ul>
     *
     * Works only for Changes returned by {@link Javers#findChanges(JqlQuery)}.
     *
     * @return the first Snapshot cut off by the limit
     * @since 8.0
     */
    public Optional<CdoSnapshot> getNextSnapshot() {
        return Optional.ofNullable(nextSnapshot);
    }

    /**
     * Returns changes grouped by commits.
     * <br/>
     *
     * When formatting a changelog,
     * usually you need to group changes by commits and then by objects.
     * <br/><br/>
     *
     * A simple changelog, like {@link #devPrint()}, can be printed by this code:
     *<br/><br/>
     *
     * <pre>
     * changes.groupByCommit().forEach(byCommit -&gt; {
     *   System.out.println("commit " + byCommit.getCommit().getId());
     *   byCommit.groupByObject().forEach(byObject -&gt; {
     *     System.out.println("  changes on " + byObject.getGlobalId().value() + ":");
     *     byObject.get().forEach(change -&gt; System.out.println("  - " + change));
     *   });
     * });
     * </pre>
     *
     * @since 3.9
     */
    public List<ChangesByCommit> groupByCommit() {
        if (changes.size() == 0) {
            return Collections.emptyList();
        }

        if (!changes.get(0).getCommitMetadata().isPresent()) {
            return Lists.immutableListOf(
                    new ChangesByCommit(CommitMetadata.nullObject(), changes, valuePrinter)
            );
        }

        Map<CommitMetadata, List<Change>> changesByCommit = changes.stream().collect(
                groupingBy(c -> c.getCommitMetadata().orElseThrow( () -> new IllegalStateException("No CommitMetadata in this Change")),
                           () -> new LinkedHashMap<>(), toList()));

        List<ChangesByCommit> result = new ArrayList<>();
        changesByCommit.forEach((k,v) -> {
            result.add(new ChangesByCommit(k, v, valuePrinter));
        });

        return unmodifiableList(result);
    }

    public List<PropertyChange> getPropertyChanges(String propertyName) {
        return (List)changes.stream()
                .filter(it -> it instanceof PropertyChange
                        && ((PropertyChange) it).getPropertyName().equals(propertyName))
                .collect(Collectors.toList());
    }

    /**
     * Changes grouped by entities.
     * <br/>
     *
     * See example in {@link #groupByCommit()}
     *
     * @since 3.9
     */
    public List<ChangesByObject> groupByObject() {
        Map<GlobalId, List<Change>> changesByObject = changes.stream().collect(
                groupingBy(c -> c.getAffectedGlobalId().masterObjectId()));

        List<ChangesByObject> result = new ArrayList<>();
        changesByObject.forEach((k, v) -> {
            result.add(new ChangesByObject(k, v, valuePrinter));
        });

        return unmodifiableList(result);
    }

    @Override
    public Change get(int index) {
        return changes.get(index);
    }

    @Override
    public int size() {
        return changes.size();
    }

    /**
     * Returns a subset of Changes with a given type
     */
    public <C extends Change> List<C> getChangesByType(final Class<C> type) {
        argumentIsNotNull(type);
        return (List) unmodifiableList(
                changes.stream().filter(input -> type.isAssignableFrom(input.getClass())).collect(Collectors.toList()));
    }

    /**
     * Delegates to {@link #devPrint()}.<br/>
     * See {@link #prettyPrint()}
     */
    @Override
    public String toString() {
        return devPrint();
    }

    /**
     * Alias of {@code prettyPrint(Order.DESC_BY_DATE)}
     * @see #prettyPrint(Order)
     */
    public final String prettyPrint() {
        return prettyPrint(Order.DESC_BY_DATE);
    }

    /**
     * Prints the list of Changes to a nicely formatted String.<br/>
     * Can be used on GUI to show Changes to your users.
     * <br/><br/>
     * Example:
     * <br/><br/>
     *
     * <pre>
     * Changes:
     * Commit 2.00 done by author at 14 Mar 2021, 12:37:37 :
     * * changes on Employee/Frodo :
     *   - 'lastPromotionDate' = '14.37.2021 12:37'
     *   - 'performance' map changes :
     *      · entry ['1' : 'bb'] -&gt; ['1' : 'aa']
     *      · entry ['2' : 'bb'] added
     *      · entry ['3' : 'aa'] removed
     *   - 'position' = 'Hero'
     *   - 'postalAddress.city' = 'Shire'
     *   - 'primaryAddress.city' changed: 'Shire' -&gt; 'Mordor'
     *   - 'primaryAddress.street' = 'Some Street'
     *   - 'salary' changed: '10000' -&gt; '12000'
     *   - 'skills' collection changes :
     *      · 'agile coaching' added
     *   - 'subordinates' collection changes :
     *      0. 'Employee/Sam' added
     * * new object: Employee/Sam
     *   - 'name' = 'Sam'
     *   - 'salary' = '10000'
     * Commit 1.00 done by author at 14 Mar 2021, 12:37:37 :
     * * new object: Employee/Frodo
     *   - 'name' = 'Frodo'
     *   - 'performance' map changes :
     *      · entry ['1' : 'bb'] added
     *      · entry ['3' : 'aa'] added
     *   - 'primaryAddress.city' = 'Shire'
     *   - 'salary' = '10000'
     *   - 'skills' collection changes :
     *      · 'management' added
     * </pre>
     * @param order the order in which commits are printed.<br/>({@code DESC_BY_DATE} or {@code ASC_BY_DATE})
     */
    public final String prettyPrint(final Order order) {
        List<ChangesByCommit> changedByCommits = new LinkedList<>(groupByCommit());
        if (order == Order.ASC_BY_DATE) {
            Collections.reverse(changedByCommits);
        }

        StringBuilder b = new StringBuilder();
        b.append("Changes:\n");
        for (ChangesByCommit c : changedByCommits){
            b.append(c.prettyPrint());
        }
        return b.toString();
    }

    /**
     * Prints the Changes in a technical style. <br/>
     * Useful for development and debugging. <br/>
     *  <br/>
     * You can use the implementation of this method as a template to create your own changelog<br/>
     * (if {@link #prettyPrint()} is not ok for you).
     * <br/><br/>
     *
     * Example:
     * <br/><br/>
     * <pre>
     * Changes (18):
     * commit 2.00
     *   changes on Employee/Frodo :
     *   - ValueChange{ property: 'city', left:'Shire',  right:'Mordor' }
     *   - ValueChange{ property: 'street', left:'',  right:'Some Street' }
     *   - ValueChange{ property: 'position', left:'',  right:'Hero' }
     *   - ValueChange{ property: 'salary', left:'10000',  right:'12000' }
     *   - ListChange{ property: 'subordinates', elementChanges:1 }
     *   - SetChange{ property: 'skills', elementChanges:1 }
     *   - MapChange{ property: 'performance', entryChanges:3 }
     *   - ValueChange{ property: 'lastPromotionDate', left:'',  right:'14 Mar 2021, 12:58:06+0100' }
     *   - InitialValueChange{ property: 'city', left:'',  right:'Shire' }
     *   changes on Employee/Sam :
     *   - NewObject{ new object: Employee/Sam }
     *   - InitialValueChange{ property: 'name', left:'',  right:'Sam' }
     *   - InitialValueChange{ property: 'salary', left:'',  right:'10000' }
     * commit 1.00
     *   changes on Employee/Frodo :
     *   - InitialValueChange{ property: 'city', left:'',  right:'Shire' }
     *   - NewObject{ new object: Employee/Frodo }
     *   - InitialValueChange{ property: 'name', left:'',  right:'Frodo' }
     *   - InitialValueChange{ property: 'salary', left:'',  right:'10000' }
     *   - SetChange{ property: 'skills', elementChanges:1 }
     *   - MapChange{ property: 'performance', entryChanges:2 }
     * <pre>
     */
    public String devPrint() {
        StringBuilder b = new StringBuilder();
        b.append("Changes ("+size()+"):\n");

        groupByCommit().forEach(byCommit -> {
            b.append("commit " + byCommit.getCommit().getId() + " \n");
            byCommit.groupByObject().forEach(byObject -> {
                b.append("* changes on " + byObject.getGlobalId().value() + " :\n");
                byObject.get().forEach(change -> b.append("  - " + change + " \n"));
            });
        });

        return b.toString();
    }

    public enum Order {
        /**
         * Order in which commits were created. (The oldest commit first.)
         */
        ASC_BY_DATE,
        /**
         * Reverse chronological order. The newest commit first, the oldest last.
         */
        DESC_BY_DATE
    }
}

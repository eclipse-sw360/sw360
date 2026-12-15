/*
 * Copyright Pratyay Patel, 2026.
 * Part of the SW360 Portal Project.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.eclipse.sw360.datahandler.db;

import org.eclipse.sw360.datahandler.TestUtils;
import org.eclipse.sw360.datahandler.cloudantclient.DatabaseConnectorCloudant;
import org.eclipse.sw360.datahandler.common.DatabaseSettingsTest;
import org.eclipse.sw360.datahandler.thrift.SW360Exception;
import org.eclipse.sw360.datahandler.thrift.components.Component;
import org.eclipse.sw360.datahandler.thrift.components.Release;
import org.eclipse.sw360.datahandler.thrift.users.User;
import org.eclipse.sw360.datahandler.thrift.users.UserGroup;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import static org.eclipse.sw360.datahandler.TestUtils.assumeCanConnectTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComponentRepositoryTest {

    private static final String dbName = DatabaseSettingsTest.COUCH_DB_DATABASE;
    private static final String PICOCLI_ID = "picocli-component-id";
    private static final String JACKSON_ID = "jackson-core-component-id";

    private static ComponentRepository repository;

    static synchronized void setUpDatabase() throws Exception {
        if (repository != null) return;
        assumeCanConnectTo(DatabaseSettingsTest.getCouchDbUrl());
        TestUtils.createDatabase(DatabaseSettingsTest.getConfiguredClient(), dbName);
        DatabaseConnectorCloudant db = new DatabaseConnectorCloudant(DatabaseSettingsTest.getConfiguredClient(), dbName);
        VendorRepository vendorRepository = new VendorRepository(db);
        repository = new ComponentRepository(db, new ReleaseRepository(db, vendorRepository), vendorRepository);

        db.add(new Component().setId(PICOCLI_ID).setName("picocli"));
        db.add(new Component().setId(JACKSON_ID).setName("Jackson-Core"));
    }

    @AfterAll
    static void tearDownDatabase() throws Exception {
        if (repository != null) TestUtils.deleteDatabase(DatabaseSettingsTest.getConfiguredClient(), dbName);
    }

    @Test
    void shouldReturnComponentId_whenNameMatchesCaseInsensitively() throws Exception {
        setUpDatabase();
        assertEquals(Set.of(PICOCLI_ID), repository.getComponentIdsByName("picocli", true));
    }

    @Test
    void shouldReturnComponentId_whenNameDiffersOnlyInCase() throws Exception {
        setUpDatabase();
        assertEquals(Set.of(JACKSON_ID), repository.getComponentIdsByName("JACKSON-core", true));
    }

    @Test
    void shouldReturnEmptySet_whenNoComponentHasTheName() throws Exception {
        setUpDatabase();
        assertTrue(repository.getComponentIdsByName("does-not-exist", true).isEmpty());
    }

    @Test
    void shouldReturnComponentId_whenNameMatchesCaseSensitively() throws Exception {
        setUpDatabase();
        assertEquals(Set.of(JACKSON_ID), repository.getComponentIdsByName("Jackson-Core", false));
        assertTrue(repository.getComponentIdsByName("jackson-core", false).isEmpty());
    }

    @Test
    void normalizesFromOneBatchedReadAndPreservesLegacyDefaultsAndStoredValues() throws Exception {
        List<Release> updates = List.of(
                new Release().setId("marked-release"),
                new Release().setId("legacy-release"));
        List<Release> storedReleases = List.of(new Release().setId("marked-release").setNeedsCleanup(true));
        AtomicInteger batchReadCount = new AtomicInteger();

        ComponentDatabaseHandler.normalizeNeedsCleanupFields(
                updates, new User().setUserGroup(UserGroup.USER), releaseIds -> {
                    batchReadCount.incrementAndGet();
                    assertEquals(Set.of("marked-release", "legacy-release"), Set.copyOf(releaseIds));
                    return storedReleases;
                });

        assertEquals(1, batchReadCount.get());
        assertTrue(updates.getFirst().isNeedsCleanup());
        assertTrue(updates.getFirst().isSetNeedsCleanup());
        assertFalse(updates.getLast().isNeedsCleanup());
        assertTrue(updates.getLast().isSetNeedsCleanup());
    }

    @Test
    void rejectsSetAndUnsetByNonClearingAdmin() {
        User admin = new User().setUserGroup(UserGroup.ADMIN);
        User clearingExpert = new User().setUserGroup(UserGroup.CLEARING_EXPERT);
        List<Release> falseToTrue = List.of(new Release().setId("release").setNeedsCleanup(true));
        List<Release> trueToFalse = List.of(new Release().setId("release").setNeedsCleanup(false));

        assertThrows(SW360Exception.class, () -> ComponentDatabaseHandler.normalizeNeedsCleanupFields(
                falseToTrue, admin, storedReleases(false)));
        assertThrows(SW360Exception.class, () -> ComponentDatabaseHandler.normalizeNeedsCleanupFields(
                trueToFalse, clearingExpert, storedReleases(true)));
    }

    @Test
    void allowsExactClearingAdminToUnsetNeedsCleanup() throws Exception {
        List<Release> updates = List.of(new Release().setId("release").setNeedsCleanup(false));
        ComponentDatabaseHandler.normalizeNeedsCleanupFields(
                updates, new User().setUserGroup(UserGroup.CLEARING_ADMIN), storedReleases(true));
        assertFalse(updates.getFirst().isNeedsCleanup());
    }

    private static Function<Collection<String>, List<Release>> storedReleases(boolean needsCleanup) {
        return releaseIds -> List.of(new Release().setId("release").setNeedsCleanup(needsCleanup));
    }

    @Test
    void defaultsLegacyComponentsToNotDeprecated() {
        Component component = new Component().setId("component");
        assertTrue(ComponentDatabaseHandler.validateComponentDeprecation(
                component, null, false, ignored -> null, ignored -> true));
        assertFalse(component.isDeprecated());
        assertTrue(component.isSetDeprecated());
    }

    @Test
    void clearsSuccessorWhenDeprecationIsDisabled() {
        Component current = new Component().setId("component").setDeprecated(true).setSuccessorComponentId("next");
        Component update = new Component().setId("component").setDeprecated(false);
        assertTrue(ComponentDatabaseHandler.validateComponentDeprecation(
                update, current, true, ignored -> null, ignored -> true));
        assertFalse(update.isDeprecated());
        assertFalse(update.isSetSuccessorComponentId());
    }

    @Test
    void rejectsSuccessorForNonDeprecatedComponentWhenDeprecationWasNotRequested() {
        Component current = new Component().setId("component");
        Component update = new Component().setId("component").setSuccessorComponentId("next");
        assertFalse(ComponentDatabaseHandler.validateComponentDeprecation(
                update, current, false, ignored -> new Component().setId("next"), ignored -> true));
    }

    @Test
    void rejectsMissingOrInvisibleSuccessor() {
        Component current = new Component().setId("component");
        Component missing = new Component().setId("component").setDeprecated(true).setSuccessorComponentId("missing");
        assertFalse(ComponentDatabaseHandler.validateComponentDeprecation(
                missing, current, true, ignored -> null, ignored -> true));
        Component invisible = new Component().setId("component").setDeprecated(true).setSuccessorComponentId("hidden");
        assertFalse(ComponentDatabaseHandler.validateComponentDeprecation(
                invisible, current, true, ignored -> new Component().setId("hidden"),
                successor -> !successor.getId().equals("hidden")));
    }

    @Test
    void requiresSuccessorWhenCreatingOrEnablingDeprecation() {
        Component current = new Component().setId("component").setDeprecated(false);
        Component withoutSuccessor = new Component().setId("component").setDeprecated(true);
        Component blankSuccessor = new Component().setId("component").setDeprecated(true).setSuccessorComponentId("  ");
        assertFalse(ComponentDatabaseHandler.validateComponentDeprecation(
                withoutSuccessor, null, true, ignored -> null, ignored -> true));
        assertFalse(ComponentDatabaseHandler.validateComponentDeprecation(
                withoutSuccessor, current, true, ignored -> null, ignored -> true));
        assertFalse(ComponentDatabaseHandler.validateComponentDeprecation(
                blankSuccessor, current, true, ignored -> null, ignored -> true));
    }

    @Test
    void permitsUnchangedLegacyDeprecationWithoutSuccessor() {
        Component current = new Component().setId("component").setDeprecated(true);
        Component update = new Component(current).setName("Updated name");
        assertTrue(ComponentDatabaseHandler.validateComponentDeprecation(
                update, current, true, ignored -> null, ignored -> true));
    }

    @Test
    void rejectsSelfLinksAndCyclesInTheSuccessorChain() {
        Component current = new Component().setId("component");
        Component selfLink = new Component().setId("component").setDeprecated(true).setSuccessorComponentId("component");
        assertFalse(ComponentDatabaseHandler.validateComponentDeprecation(
                selfLink, current, true, ignored -> current, ignored -> true));
        Component update = new Component().setId("source").setDeprecated(true).setSuccessorComponentId("first");
        Map<String, Component> chain = new HashMap<>();
        chain.put("first", new Component().setId("first").setSuccessorComponentId("second"));
        chain.put("second", new Component().setId("second").setSuccessorComponentId("source"));
        assertFalse(ComponentDatabaseHandler.validateComponentDeprecation(
                update, new Component().setId("source"), true, chain::get, ignored -> true));
    }

    @Test
    void loadsEachSuccessorOnceAndAcceptsVisibleAcyclicChain() {
        Component current = new Component().setId("source");
        Component update = new Component().setId("source").setDeprecated(true).setSuccessorComponentId("first");
        Map<String, Component> chain = Map.of(
                "first", new Component().setId("first").setSuccessorComponentId("second"),
                "second", new Component().setId("second"));
        AtomicInteger reads = new AtomicInteger();
        assertTrue(ComponentDatabaseHandler.validateComponentDeprecation(
                update, current, true, id -> {
                    reads.incrementAndGet();
                    return chain.get(id);
                }, ignored -> true));
        assertEquals(2, reads.get());
    }
}

package com.mastercard.fdx.mock.utilities;

import com.mastercard.fdx.mock.exception.InvalidFdxQueryException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FdxPaginationTest {

    @Test
    void createsOpaquePageKeyAndPreservesFiltersInNextLink() {
        FdxPagination.Result<String> firstPage = FdxPagination.from(null, null, 2)
                .apply(List.of("one", "two", "three"), "/fdx/v6/accounts",
                        Map.of("accountIds", "10001,20001", "resultType", "lightweight"));

        assertEquals(List.of("one", "two"), firstPage.items());
        assertEquals("2", firstPage.page().getNextOffset());
        assertEquals("Mg", firstPage.page().getNextPageKey());
        String nextHref = firstPage.links().getNext().getHref();
        assertTrue(nextHref.startsWith("/fdx/v6/accounts?"));
        assertTrue(nextHref.contains("accountIds=10001%2C20001"));
        assertTrue(nextHref.contains("resultType=lightweight"));
        assertTrue(nextHref.contains("pageKey=Mg"));
        assertTrue(nextHref.endsWith("limit=2"));

        FdxPagination.Result<String> secondPage = FdxPagination.from(
                        firstPage.page().getNextPageKey(), null, 2)
                .apply(List.of("one", "two", "three"), "/fdx/v6/accounts", Map.of());
        assertEquals(List.of("three"), secondPage.items());
        assertEquals(null, secondPage.page().getNextPageKey());
    }

    @Test
    void rejectsInvalidPaginationParameters() {
        assertThrows(InvalidFdxQueryException.class,
                () -> FdxPagination.from("bad-page-key", null, 10));
        assertThrows(InvalidFdxQueryException.class,
                () -> FdxPagination.from(null, "-1", 10));
        assertThrows(InvalidFdxQueryException.class,
                () -> FdxPagination.from(null, null, 0));
        assertThrows(InvalidFdxQueryException.class,
                () -> FdxPagination.from("Mg", "2", 10));
        assertThrows(InvalidFdxQueryException.class,
                () -> FdxPagination.from("", null, 10));
        assertThrows(InvalidFdxQueryException.class,
                () -> FdxPagination.from(null, "+1", 10));
    }

    @Test
    void defaultsCapsLimitsAndHandlesExhaustedCursors() {
        List<Integer> items = java.util.stream.IntStream.range(0, 120).boxed().toList();
        assertEquals(10, FdxPagination.from(null, null, null).apply(items, "/accounts", Map.of()).items().size());
        assertEquals(100, FdxPagination.from(null, null, 999).apply(items, "/accounts", Map.of()).items().size());
        FdxPagination.Result<Integer> exhausted = FdxPagination.from(null, "120", 10)
                .apply(items, "/accounts", Map.of());
        assertTrue(exhausted.items().isEmpty());
        assertEquals(120, exhausted.page().getTotal());
        assertEquals(null, exhausted.links());
    }

    @Test
    void deprecatedNetworkPaginationUsesIntegerKeysAndAcceptsOldKeys() {
        FdxPagination.Result<String> first = FdxPagination.forPaymentNetworks(null, null, 1)
                .apply(List.of("ach", "rtp"), "/payment-networks", Map.of("bankIdType", "US_ABA_NUMBER"));
        assertEquals("1", first.page().getNextPageKey());
        assertTrue(first.links().getNext().getHref().contains("bankIdType=US_ABA_NUMBER"));
        assertEquals(List.of("rtp"), FdxPagination.forPaymentNetworks("1", null, 1)
                .apply(List.of("ach", "rtp"), "/payment-networks", Map.of()).items());
        assertEquals(List.of("rtp"), FdxPagination.forPaymentNetworks("MQ", null, 1)
                .apply(List.of("ach", "rtp"), "/payment-networks", Map.of()).items());
    }
}

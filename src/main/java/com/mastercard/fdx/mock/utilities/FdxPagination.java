package com.mastercard.fdx.mock.utilities;

import com.mastercard.fdx.mock.dto.Links;
import com.mastercard.fdx.mock.dto.Next;
import com.mastercard.fdx.mock.dto.Page;
import com.mastercard.fdx.mock.exception.InvalidFdxQueryException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class FdxPagination {

    public static final int DEFAULT_LIMIT = 10;
    public static final int MAX_LIMIT = 100;
    private static final String INVALID_QUERY_CODE = "400";

    private final int offset;
    private final int limit;
    private boolean numericPageKeys;

    private FdxPagination(int offset, int limit) {
        this.offset = offset;
        this.limit = limit;
    }

    public static FdxPagination from(String pageKey, String offset, Integer limit) {
        if (pageKey != null && offset != null) {
            throw invalidQuery("Specify either pageKey or offset, not both");
        }

        if ((pageKey != null && pageKey.isBlank()) || (offset != null && offset.isBlank())) {
            throw invalidQuery("Pagination cursors must not be empty");
        }
        int parsedOffset = hasText(pageKey) ? decodePageKey(pageKey)
                : hasText(offset) ? parseOffset(offset) : 0;
        int parsedLimit = limit == null ? DEFAULT_LIMIT : limit;
        if (parsedLimit <= 0) {
            throw invalidQuery("limit must be greater than zero");
        }
        return new FdxPagination(parsedOffset, Math.min(parsedLimit, MAX_LIMIT));
    }

    public static FdxPagination forPaymentNetworks(String pageKey, String offset, Integer limit) {
        // v6.5 retains an integer pageKey on this deprecated pagination contract.
        // Continue accepting previously issued mock base64 cursors as well.
        String key = pageKey != null && pageKey.matches("[0-9]+")
                ? encodePageKey(parseOffset(pageKey)) : pageKey;
        FdxPagination pagination = from(key, offset, limit);
        pagination.numericPageKeys = true;
        return pagination;
    }

    public <T> Result<T> apply(List<T> allItems, String path, Map<String, String> queryParameters) {
        int total = allItems.size();
        int fromIndex = Math.min(offset, total);
        int toIndex = (int) Math.min((long) fromIndex + limit, total);
        List<T> items = new ArrayList<>(allItems.subList(fromIndex, toIndex));

        Page page = new Page();
        page.setTotal(total);
        Links links = null;
        if (toIndex < total) {
            int nextOffset = toIndex;
            String nextPageKey = numericPageKeys ? Integer.toString(nextOffset) : encodePageKey(nextOffset);
            page.setNextOffset(Integer.toString(nextOffset));
            page.setNextPageKey(nextPageKey);
            links = new Links();
            Next next = new Next();
            next.setHref(buildNextHref(path, queryParameters, nextPageKey, limit));
            links.setNext(next);
        }
        return new Result<>(items, page, links);
    }

    private static String buildNextHref(String path, Map<String, String> queryParameters,
                                        String pageKey, int limit) {
        Map<String, String> parameters = new LinkedHashMap<>(queryParameters);
        parameters.remove("offset");
        parameters.remove("pageKey");
        parameters.remove("limit");
        parameters.put("pageKey", pageKey);
        parameters.put("limit", Integer.toString(limit));
        StringBuilder href = new StringBuilder(path).append('?');
        boolean first = true;
        for (Map.Entry<String, String> parameter : parameters.entrySet()) {
            if (!first) {
                href.append('&');
            }
            href.append(URLEncoder.encode(parameter.getKey(), StandardCharsets.UTF_8))
                    .append('=')
                    .append(URLEncoder.encode(parameter.getValue(), StandardCharsets.UTF_8));
            first = false;
        }
        return href.toString();
    }

    private static String encodePageKey(int offset) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(Integer.toString(offset).getBytes(StandardCharsets.UTF_8));
    }

    private static int decodePageKey(String pageKey) {
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(pageKey), StandardCharsets.UTF_8);
            int offset = parseOffset(decoded);
            if (!encodePageKey(offset).equals(pageKey)) {
                throw invalidQuery("pageKey is invalid");
            }
            return offset;
        } catch (IllegalArgumentException ex) {
            throw invalidQuery("pageKey is invalid");
        }
    }

    private static int parseOffset(String value) {
        try {
            if (!value.matches("[0-9]+")) {
                throw invalidQuery("offset must be a non-negative integer");
            }
            int offset = Integer.parseInt(value);
            if (offset < 0) {
                throw invalidQuery("offset must not be negative");
            }
            return offset;
        } catch (NumberFormatException ex) {
            throw invalidQuery("offset must be a non-negative integer");
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static InvalidFdxQueryException invalidQuery(String message) {
        return new InvalidFdxQueryException(INVALID_QUERY_CODE, message);
    }

    public record Result<T>(List<T> items, Page page, Links links) {
    }
}

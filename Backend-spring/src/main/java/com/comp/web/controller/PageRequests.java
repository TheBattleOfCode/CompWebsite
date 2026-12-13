package com.comp.web.controller;

import com.comp.web.exception.BadRequestException;
import com.comp.web.model.dto.response.PageDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Map;

/** Builds safe page requests from query parameters, and page responses from results. */
final class PageRequests {

    static final int MAX_PAGE_SIZE = 100;

    private PageRequests() {
    }

    /**
     * @param sortable API sort key to entity property; any other key is rejected with 400
     */
    static Pageable of(int page, int size, String sortBy, String sortDir, Map<String, String> sortable) {
        String property = sortable.get(sortBy);
        if (property == null) {
            throw new BadRequestException("Cannot sort by '" + sortBy + "'. Allowed: " + sortable.keySet());
        }
        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Sort sort = Sort.by(direction, property);
        if (!"id".equals(property)) {
            sort = sort.and(Sort.by(Sort.Direction.ASC, "id"));
        }
        return PageRequest.of(page(page), size(size), sort);
    }

    static Pageable of(int page, int size) {
        return PageRequest.of(page(page), size(size));
    }

    static Pageable of(int page, int size, Sort sort) {
        return PageRequest.of(page(page), size(size), sort);
    }

    static <T extends com.comp.web.model.dto.response.Pageable> PageDto<T> toDto(Page<T> page) {
        return PageDto.<T>builder()
                .data(page.getContent())
                .totalCount(page.getTotalElements())
                .meta(Map.of("page", page.getNumber(), "size", page.getSize(), "total_pages", page.getTotalPages()))
                .build();
    }

    private static int page(int page) {
        if (page < 0) {
            throw new BadRequestException("page must be 0 or more");
        }
        return page;
    }

    private static int size(int size) {
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException("size must be between 1 and " + MAX_PAGE_SIZE);
        }
        return size;
    }
}

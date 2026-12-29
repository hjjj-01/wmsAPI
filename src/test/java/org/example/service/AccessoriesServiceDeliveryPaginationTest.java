package org.example.service;

import org.example.model.OriginOrder;
import org.example.repository.AccessoriesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccessoriesServiceDeliveryPaginationTest {
    private AccessoriesService service;
    private AccessoriesRepository repository;

    @BeforeEach
    void setUp() {
        service = new AccessoriesService();
        repository = mock(AccessoriesRepository.class);
        ReflectionTestUtils.setField(service, "accessoriesRepository", repository);
    }

    @Test
    void usesDefaultPaginationWhenParametersAreMissing() {
        OriginOrder query = new OriginOrder();
        when(repository.getDeliveryOrderList(query, 0)).thenReturn(emptyPage());

        service.getDeliveryOrderList(query);

        assertEquals(1, query.getPageNum());
        assertEquals(20, query.getPageSize());
        verify(repository).getDeliveryOrderList(query, 0);
    }

    @Test
    void capsPageSizeAndCalculatesOffset() {
        OriginOrder query = new OriginOrder();
        query.setPageNum(3);
        query.setPageSize(500);
        when(repository.getDeliveryOrderList(query, 200)).thenReturn(emptyPage());

        service.getDeliveryOrderList(query);

        assertEquals(3, query.getPageNum());
        assertEquals(100, query.getPageSize());
        verify(repository).getDeliveryOrderList(query, 200);
    }

    private Map<String, Object> emptyPage() {
        Map<String, Object> page = new HashMap<>();
        page.put("total", 0);
        page.put("data", Collections.emptyList());
        return page;
    }
}

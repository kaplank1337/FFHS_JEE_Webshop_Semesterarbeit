package com.jee.shop.order.adapter.in.rest;

import com.jee.shop.order.application.dto.ProductDto;
import com.jee.shop.order.application.port.in.ProductCatalogUseCases;
import com.jee.shop.order.application.port.out.CurrentUserPort;
import com.jee.shop.order.domain.model.ProductCategory;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Verifies that product write operations are only reachable for administrators. */
@DisplayName("ProductResource admin protection")
@ExtendWith(MockitoExtension.class)
class ProductResourceTest {

    private static final String AUTH = "Bearer some-jwt";

    @Mock
    private ProductCatalogUseCases productService;

    @Mock
    private CurrentUserPort currentUserService;

    @Mock
    private HttpHeaders headers;

    @InjectMocks
    private ProductResource resource;

    private ProductDto dto;

    @BeforeEach
    void setUp() {
        when(headers.getHeaderString(HttpHeaders.AUTHORIZATION)).thenReturn(AUTH);
        dto = new ProductDto(null, "Cola", "Soft drink", ProductCategory.SOFT_DRINKS,
                new BigDecimal("2.50"), 10, true, null, null);
    }

    private void denyAdmin() {
        when(currentUserService.requireAdminId(AUTH)).thenThrow(new IllegalStateException("forbidden"));
    }

    @Test
    @DisplayName("POST /products is rejected for non-admins without touching the catalog")
    void createRequiresAdmin() {
        denyAdmin();

        assertThrows(IllegalStateException.class, () -> resource.createProduct(dto, headers));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("PUT /products/{id} is rejected for non-admins without touching the catalog")
    void updateRequiresAdmin() {
        denyAdmin();

        assertThrows(IllegalStateException.class, () -> resource.updateProduct(UUID.randomUUID(), dto, headers));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("DELETE /products/{id} is rejected for non-admins without touching the catalog")
    void deleteRequiresAdmin() {
        denyAdmin();

        assertThrows(IllegalStateException.class, () -> resource.deleteProduct(UUID.randomUUID(), headers));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("DELETE /products/{id} is executed for admins")
    void deleteAllowedForAdmin() {
        UUID id = UUID.randomUUID();
        when(currentUserService.requireAdminId(AUTH)).thenReturn(UUID.randomUUID());

        try (MockedStatic<Response> response = mockStatic(Response.class)) {
            Response.ResponseBuilder builder = mock(Response.ResponseBuilder.class);
            response.when(Response::noContent).thenReturn(builder);
            when(builder.build()).thenReturn(mock(Response.class));

            resource.deleteProduct(id, headers);
        }

        verify(productService).deleteProduct(id);
    }
}

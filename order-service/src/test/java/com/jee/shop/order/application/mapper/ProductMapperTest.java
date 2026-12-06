package com.jee.shop.order.application.mapper;

import com.jee.shop.order.application.dto.ProductDto;
import com.jee.shop.order.domain.model.ProductCategory;
import com.jee.shop.order.domain.model.ProductEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ProductMapper")
class ProductMapperTest {

    @Test
    @DisplayName("A new product DTO without id and timestamps keeps the generated id and createdAt")
    void newProductKeepsGeneratedDefaults() {
        ProductDto dto = new ProductDto(null, "Cola", "Soft drink", ProductCategory.SOFT_DRINKS,
                new BigDecimal("2.50"), 10, true, null, null);

        ProductEntity entity = ProductMapper.toEntity(dto);

        assertNotNull(entity.getId());
        assertNotNull(entity.getCreatedAt());
    }

    @Test
    @DisplayName("Id and timestamps from the DTO are taken over when present")
    void explicitValuesAreCopied() {
        UUID id = UUID.randomUUID();
        LocalDateTime created = LocalDateTime.of(2026, 1, 2, 3, 4);
        ProductDto dto = new ProductDto(id, "Cola", "Soft drink", ProductCategory.SOFT_DRINKS,
                new BigDecimal("2.50"), 10, false, created, null);

        ProductEntity entity = ProductMapper.toEntity(dto);

        assertEquals(id, entity.getId());
        assertEquals(created, entity.getCreatedAt());
        assertFalse(entity.isActive());
    }
}

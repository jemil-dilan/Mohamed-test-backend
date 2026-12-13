package com.mohamed.ordermanagement.mapper;

import com.mohamed.ordermanagement.common.response.PageResponse;
import com.mohamed.ordermanagement.domain.pagination.Pagination;
import com.mohamed.ordermanagement.domain.product.Product;
import com.mohamed.ordermanagement.dto.response.ProductDTO;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProductMapperTest {

    private final ProductMapper productMapper = Mappers.getMapper(ProductMapper.class);

    @Test
    void shouldMapPaginationToPageResponse() {
        Product product = Product.create(
                "Phone",
                "Smartphone",
                new BigDecimal("499.99"),
                10
        );

        Pagination<Product> pagination = new Pagination<>(
                List.of(product),
                1,
                5,
                6,
                2,
                true,
                false
        );

        PageResponse<ProductDTO> response = productMapper.toPageResponse(pagination);

        assertThat(response.content()).hasSize(1);
        assertThat(response.content().getFirst().name()).isEqualTo("Phone");
        assertThat(response.content().getFirst().price()).isEqualByComparingTo("499.99");
        assertThat(response.page()).isEqualTo(1);
        assertThat(response.size()).isEqualTo(5);
        assertThat(response.totalElements()).isEqualTo(6);
        assertThat(response.totalPages()).isEqualTo(2);
        assertThat(response.first()).isTrue();
        assertThat(response.last()).isFalse();
    }
}

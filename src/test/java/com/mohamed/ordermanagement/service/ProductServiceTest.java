package com.mohamed.ordermanagement.service;

import com.mohamed.ordermanagement.common.exception.BusinessException;
import com.mohamed.ordermanagement.common.exception.ResourceNotFoundException;
import com.mohamed.ordermanagement.common.response.PageResponse;
import com.mohamed.ordermanagement.domain.Product;
import com.mohamed.ordermanagement.dto.request.ProductRequest;
import com.mohamed.ordermanagement.dto.response.ProductResponse;
import com.mohamed.ordermanagement.mapper.ProductMapper;
import com.mohamed.ordermanagement.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        ProductMapper productMapper = Mappers.getMapper(ProductMapper.class);
        productService = new ProductService(productRepository, productMapper);
    }

    @Test
    void shouldCreateProduct() {
        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = productService.create(
                new ProductRequest(
                        "  Phone  ",
                        "  Smartphone  ",
                        new BigDecimal("499.99"),
                        10
                )
        );

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        Product savedProduct = captor.getValue();

        assertThat(savedProduct.getName()).isEqualTo("Phone");
        assertThat(savedProduct.getDescription()).isEqualTo("Smartphone");
        assertThat(savedProduct.getPrice()).isEqualByComparingTo("499.99");
        assertThat(savedProduct.getStock()).isEqualTo(10);

        assertThat(response.name()).isEqualTo("Phone");
        assertThat(response.description()).isEqualTo("Smartphone");
        assertThat(response.price()).isEqualByComparingTo("499.99");
        assertThat(response.stock()).isEqualTo(10);
        assertThat(response.createdAt()).isNotNull();
        assertThat(response.updatedAt()).isNotNull();
    }

    @Test
    void shouldUpdateProduct() {
        Product product = Product.create(
                "Old name",
                "Old description",
                new BigDecimal("10.00"),
                1
        );

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        ProductResponse response = productService.update(
                1L,
                new ProductRequest(
                        "New name",
                        "New description",
                        new BigDecimal("20.00"),
                        5
                )
        );

        assertThat(response.name()).isEqualTo("New name");
        assertThat(response.description()).isEqualTo("New description");
        assertThat(response.price()).isEqualByComparingTo("20.00");
        assertThat(response.stock()).isEqualTo(5);
        assertThat(response.updatedAt()).isAfterOrEqualTo(response.createdAt());
    }

    @Test
    void shouldDeleteProduct() {
        Product product = Product.create(
                "Phone",
                "Smartphone",
                new BigDecimal("499.99"),
                10
        );

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        productService.delete(1L);

        verify(productRepository).delete(product);
    }

    @Test
    void shouldRejectUnknownProduct() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product")
                .hasMessageContaining("99");
    }

    @Test
    void shouldRejectInvertedPriceRange() {
        assertThatThrownBy(() -> productService.findAll(
                null,
                new BigDecimal("100.00"),
                new BigDecimal("10.00"),
                PageRequest.of(0, 10)
        )).isInstanceOf(BusinessException.class);

        verifyNoInteractions(productRepository);
    }

    @Test
    void shouldRejectExcessivePageSize() {
        assertThatThrownBy(() -> productService.findAll(
                null,
                null,
                null,
                PageRequest.of(0, 101)
        )).isInstanceOf(BusinessException.class);

        verifyNoInteractions(productRepository);
    }

    @Test
    void shouldReturnPagedCatalogue() {
        Product product = Product.create(
                "Phone",
                "Smartphone",
                new BigDecimal("499.99"),
                10
        );

        Page<Product> page = new PageImpl<>(
                List.of(product),
                PageRequest.of(0, 10),
                1
        );

        when(productRepository.findAll(
                ArgumentMatchers.<Specification<Product>>any(),
                any(Pageable.class)
        )).thenReturn(page);

        PageResponse<ProductResponse> response = productService.findAll(
                "phone",
                new BigDecimal("100.00"),
                new BigDecimal("1000.00"),
                PageRequest.of(0, 10)
        );

        assertThat(response.content()).hasSize(1);
        assertThat(response.content().getFirst().name()).isEqualTo("Phone");
        assertThat(response.page()).isZero();
        assertThat(response.size()).isEqualTo(10);
        assertThat(response.totalElements()).isEqualTo(1);
        assertThat(response.totalPages()).isEqualTo(1);
        assertThat(response.first()).isTrue();
        assertThat(response.last()).isTrue();
    }
}

package com.mohamed.ordermanagement.service;

import com.mohamed.ordermanagement.common.exception.BusinessException;
import com.mohamed.ordermanagement.common.exception.ResourceNotFoundException;
import com.mohamed.ordermanagement.domain.pagination.Pagination;
import com.mohamed.ordermanagement.domain.product.Product;
import com.mohamed.ordermanagement.dto.request.CreateProductDTO;
import com.mohamed.ordermanagement.dto.response.ProductDTO;
import com.mohamed.ordermanagement.mapper.ProductMapper;
import com.mohamed.ordermanagement.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    private static final UUID PRODUCT_ID = UUID.randomUUID();
    private static final UUID UNKNOWN_PRODUCT_ID = UUID.randomUUID();

    @Mock
    private ProductRepository productRepository;

    @Spy
    private ProductMapper productMapper = Mappers.getMapper(ProductMapper.class);

    @InjectMocks private ProductService productService;

    @Test
    void shouldCreateProduct() {
        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = productService.create(
                new CreateProductDTO(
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
    }

    @Test
    void shouldUpdateProduct() {
        Product product = Product.create(
                "Old name",
                "Old description",
                new BigDecimal("10.00"),
                1
        );

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));

        ProductDTO response = productService.update(
                PRODUCT_ID,
                new CreateProductDTO(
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

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));

        productService.delete(PRODUCT_ID);

        verify(productRepository).delete(product);
    }

    @Test
    void shouldRejectUnknownProduct() {
        when(productRepository.findById(UNKNOWN_PRODUCT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(UNKNOWN_PRODUCT_ID))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product not found with id " + UNKNOWN_PRODUCT_ID);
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

        Pagination<Product> response = productService.findAll(
                "phone",
                new BigDecimal("100.00"),
                new BigDecimal("1000.00"),
                PageRequest.of(0, 10)
        );

        assertThat(response.content()).hasSize(1);
        assertThat(response.content().getFirst().getName()).isEqualTo("Phone");
        assertThat(response.page()).isZero();
        assertThat(response.size()).isEqualTo(10);
        assertThat(response.totalElements()).isEqualTo(1);
        assertThat(response.totalPages()).isEqualTo(1);
    }
}

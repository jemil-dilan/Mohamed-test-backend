package com.mohamed.ordermanagement.service;

import com.mohamed.ordermanagement.common.exception.BusinessException;
import com.mohamed.ordermanagement.common.exception.ResourceNotFoundException;
import com.mohamed.ordermanagement.domain.pagination.Pagination;
import com.mohamed.ordermanagement.domain.product.Product;
import com.mohamed.ordermanagement.dto.request.CreateProductDTO;
import com.mohamed.ordermanagement.dto.response.ProductDTO;
import com.mohamed.ordermanagement.mapper.ProductMapper;
import com.mohamed.ordermanagement.repository.ProductRepository;
import com.mohamed.ordermanagement.repository.ProductSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    @Transactional
    public UUID create(CreateProductDTO request) {
        Product product = Product.create(
                normalizeName(request.name()),
                normalizeDescription(request.description()),
                request.price(),
                request.stock()
        );

        productRepository.save(product);
        return product.getId();
    }

    @Transactional(readOnly = true)
    public Pagination<Product> findAll(
            String search,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Pageable pageable
    ) {
        validatePriceRange(minPrice, maxPrice);

        Specification<Product> specification =
                ProductSpecifications.matchingCatalogue(search, minPrice, maxPrice);

        return Pagination.from(productRepository.findAll(specification, pageable));
    }

    @Transactional(readOnly = true)
    public ProductDTO findById(UUID id) {
        return productMapper.toResponse(getProduct(id));
    }

    @Transactional
    public ProductDTO update(UUID id, CreateProductDTO request) {
        Product product = getProduct(id);

        product.update(
                normalizeName(request.name()),
                normalizeDescription(request.description()),
                request.price(),
                request.stock()
        );

        return productMapper.toResponse(product);
    }

    @Transactional
    public void delete(UUID id) {
        productRepository.delete(getProduct(id));
    }

    private Product getProduct(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product"));
    }

    private void validatePriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        if (minPrice != null && minPrice.signum() < 0) {
            throw new BusinessException("minPrice must be non-negative", HttpStatus.BAD_REQUEST);
        }

        if (maxPrice != null && maxPrice.signum() < 0) {
            throw new BusinessException("maxPrice must be non-negative", HttpStatus.BAD_REQUEST);
        }

        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BusinessException(
                    "minPrice must not be greater than maxPrice",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private String normalizeName(String name) {
        return name.trim();
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }

        return description.trim();
    }
}

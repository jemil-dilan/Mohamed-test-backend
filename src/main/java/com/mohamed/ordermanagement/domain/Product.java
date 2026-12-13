package com.mohamed.ordermanagement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "t_products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "c_id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "c_name", nullable = false, length = 255)
    private String name;

    @Column(name = "c_description", length = 2000)
    private String description;

    @Column(name = "c_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "c_stock", nullable = false)
    private Integer stock;

    @Column(name = "c_created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "c_updated_at", nullable = false)
    private LocalDateTime updatedAt;

    private Product(
            Long id,
            String name,
            String description,
            BigDecimal price,
            Integer stock,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.stock = stock;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Product create(
            String name,
            String description,
            BigDecimal price,
            Integer stock
    ) {
        LocalDateTime now = LocalDateTime.now();

        return new Product(
                null,
                name,
                description,
                price,
                stock,
                now,
                now
        );
    }

    public void update(
            String name,
            String description,
            BigDecimal price,
            Integer stock
    ) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.stock = stock;
        this.updatedAt = LocalDateTime.now();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Product product)) return false;
        return id != null && Objects.equals(id, product.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}

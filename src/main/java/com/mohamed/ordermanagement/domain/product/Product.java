package com.mohamed.ordermanagement.domain.product;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "t_products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {

    @Id
    @Column(name = "c_id", nullable = false, updatable = false)
    private UUID id;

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
            UUID id,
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
                UUID.randomUUID(),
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

    public void decreaseStock(int quantity) {
        if (quantity <= 0 || stock < quantity) {
            throw new IllegalStateException("Invalid stock decrease");
        }

        this.stock -= quantity;
        this.updatedAt = LocalDateTime.now();
    }

    public void increaseStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalStateException("Invalid stock increase");
        }

        this.stock += quantity;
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

package com.mohamed.ordermanagement.domain.order;

import com.mohamed.ordermanagement.domain.user.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "t_orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order {

    @Id
    @Column(name = "c_id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "c_user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "c_status", nullable = false, length = 20)
    private OrderStatus status;

    @Column(name = "c_total_amount", nullable = false, precision = 21, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "c_created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Getter(AccessLevel.NONE)
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    public static Order create(User user) {
        Order order = new Order();
        order.id = UUID.randomUUID();
        order.user = user;
        order.status = OrderStatus.EN_ATTENTE;
        order.totalAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        order.createdAt = LocalDateTime.now();
        return order;
    }

    public void addItem(OrderItem item) {
        items.add(item);
        item.attachTo(this);
        totalAmount = totalAmount.add(item.getSubtotal());
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public void cancel() {
        this.status = OrderStatus.ANNULEE;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Order order)) return false;
        return id != null && Objects.equals(id, order.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}

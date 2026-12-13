package com.mohamed.ordermanagement.service;

import com.mohamed.ordermanagement.common.exception.BusinessException;
import com.mohamed.ordermanagement.common.exception.InsufficientStockException;
import com.mohamed.ordermanagement.common.exception.ResourceNotFoundException;
import com.mohamed.ordermanagement.domain.order.Order;
import com.mohamed.ordermanagement.domain.order.OrderStatus;
import com.mohamed.ordermanagement.domain.product.Product;
import com.mohamed.ordermanagement.domain.user.User;
import com.mohamed.ordermanagement.dto.request.CreateOrderDTO;
import com.mohamed.ordermanagement.dto.request.OrderItemDTO;
import com.mohamed.ordermanagement.repository.OrderRepository;
import com.mohamed.ordermanagement.repository.ProductRepository;
import com.mohamed.ordermanagement.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(
                orderRepository,
                productRepository,
                userRepository
        );
    }

    @Test
    void shouldCreateOrderAndDecreaseStock() {
        User user = User.create("buyer@example.com", "hashed-password");
        Product phone = Product.create(
                "Phone",
                "Smart phone",
                new BigDecimal("499.99"),
                10
        );
        Product laptop = Product.create(
                "Laptop",
                "Powerful laptop",
                new BigDecimal("1200.00"),
                5
        );

        when(userRepository.findByEmail("buyer@example.com"))
                .thenReturn(Optional.of(user));
        when(productRepository.findByIdForUpdate(phone.getId()))
                .thenReturn(Optional.of(phone));
        when(productRepository.findByIdForUpdate(laptop.getId()))
                .thenReturn(Optional.of(laptop));
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Order order = orderService.create(
                "buyer@example.com",
                new CreateOrderDTO(List.of(
                        new OrderItemDTO(phone.getId(), 2),
                        new OrderItemDTO(laptop.getId(), 1)
                ))
        );

        assertThat(order.getStatus()).isEqualTo(OrderStatus.EN_ATTENTE);
        assertThat(order.getTotalAmount()).isEqualByComparingTo("2199.98");
        assertThat(order.getCreatedAt()).isNotNull();
        assertThat(order.getItems()).hasSize(2);

        assertThat(order.getItems().getFirst().getProduct().getId()).isEqualTo(phone.getId());
        assertThat(order.getItems().getFirst().getProduct().getName()).isEqualTo("Phone");
        assertThat(order.getItems().getFirst().getQuantity()).isEqualTo(2);
        assertThat(order.getItems().getFirst().getUnitPrice()).isEqualByComparingTo("499.99");
        assertThat(order.getItems().getFirst().getSubtotal()).isEqualByComparingTo("999.98");

        assertThat(phone.getStock()).isEqualTo(8);
        assertThat(laptop.getStock()).isEqualTo(4);

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());

        phone.update("Phone", "Smart phone", new BigDecimal("999.99"), phone.getStock());

        assertThat(captor.getValue().getItems().getFirst().getUnitPrice())
                .isEqualByComparingTo("499.99");
    }

    @Test
    void shouldAggregateDuplicateProductLines() {
        User user = User.create("buyer@example.com", "hashed-password");
        Product phone = Product.create(
                "Phone",
                "Smart phone",
                new BigDecimal("100.00"),
                10
        );

        when(userRepository.findByEmail("buyer@example.com"))
                .thenReturn(Optional.of(user));
        when(productRepository.findByIdForUpdate(phone.getId()))
                .thenReturn(Optional.of(phone));
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Order order = orderService.create(
                "buyer@example.com",
                new CreateOrderDTO(List.of(
                        new OrderItemDTO(phone.getId(), 2),
                        new OrderItemDTO(phone.getId(), 3)
                ))
        );

        assertThat(order.getItems()).hasSize(1);
        assertThat(order.getItems().getFirst().getQuantity()).isEqualTo(5);
        assertThat(order.getItems().getFirst().getSubtotal())
                .isEqualByComparingTo("500.00");
        assertThat(order.getTotalAmount()).isEqualByComparingTo("500.00");
        assertThat(phone.getStock()).isEqualTo(5);

        verify(productRepository, times(1)).findByIdForUpdate(phone.getId());
    }

    @Test
    void shouldRejectOrderWhenAnyProductLacksStock() {
        User user = User.create("buyer@example.com", "hashed-password");
        Product phone = Product.create(
                "Phone",
                "Smart phone",
                new BigDecimal("100.00"),
                1
        );

        when(userRepository.findByEmail("buyer@example.com"))
                .thenReturn(Optional.of(user));
        when(productRepository.findByIdForUpdate(phone.getId()))
                .thenReturn(Optional.of(phone));

        assertThatThrownBy(() -> orderService.create(
                "buyer@example.com",
                new CreateOrderDTO(List.of(new OrderItemDTO(phone.getId(), 2)))
        ))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Phone");

        assertThat(phone.getStock()).isEqualTo(1);
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void shouldRejectOrderForUnknownProduct() {
        User user = User.create("buyer@example.com", "hashed-password");
        UUID unknownProductId = UUID.randomUUID();

        when(userRepository.findByEmail("buyer@example.com"))
                .thenReturn(Optional.of(user));
        when(productRepository.findByIdForUpdate(unknownProductId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.create(
                "buyer@example.com",
                new CreateOrderDTO(List.of(new OrderItemDTO(unknownProductId, 1)))
        ))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product not found");

        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void shouldRejectEmptyOrder() {
        assertThatThrownBy(() -> orderService.create(
                "buyer@example.com",
                new CreateOrderDTO(List.of())
        )).isInstanceOf(BusinessException.class);

        verifyNoInteractions(userRepository, productRepository, orderRepository);
    }

    @Test
    void shouldRejectOrderForUnknownAuthenticatedUser() {
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.create(
                "missing@example.com",
                new CreateOrderDTO(List.of(new OrderItemDTO(UUID.randomUUID(), 1)))
        )).isInstanceOf(UsernameNotFoundException.class);

        verifyNoInteractions(productRepository, orderRepository);
    }
}

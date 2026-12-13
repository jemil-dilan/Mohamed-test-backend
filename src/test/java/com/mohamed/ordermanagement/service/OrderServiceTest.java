package com.mohamed.ordermanagement.service;

import com.mohamed.ordermanagement.common.exception.BusinessException;
import com.mohamed.ordermanagement.common.exception.InsufficientStockException;
import com.mohamed.ordermanagement.common.exception.ResourceNotFoundException;
import com.mohamed.ordermanagement.domain.order.Order;
import com.mohamed.ordermanagement.domain.order.OrderItem;
import com.mohamed.ordermanagement.domain.order.OrderStatus;
import com.mohamed.ordermanagement.domain.pagination.Pagination;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.util.ReflectionTestUtils;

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
                .hasMessage("Product not found with id " + unknownProductId);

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

    @Test
    void shouldReturnAuthenticatedUserOrderHistory() {
        User user = User.create("buyer@example.com", "hashed-password");
        Product phone = Product.create("Phone", "Phone description", new BigDecimal("100.00"), 8);
        UUID orderId = UUID.randomUUID();
        Order order = persistedOrder(user, phone, 2, orderId);

        when(userRepository.findByEmail("buyer@example.com"))
                .thenReturn(Optional.of(user));
        when(orderRepository.findAllByUser_Id(user.getId(), PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(
                        List.of(order),
                        PageRequest.of(0, 10),
                        1
                ));

        Pagination<Order> page = orderService.findMyOrders(
                "buyer@example.com",
                PageRequest.of(0, 10)
        );

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().getFirst().getId()).isEqualTo(orderId);
        assertThat(page.content().getFirst().getStatus()).isEqualTo(OrderStatus.EN_ATTENTE);
        assertThat(page.content().getFirst().getTotalAmount())
                .isEqualByComparingTo("200.00");
        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.totalPages()).isEqualTo(1);
    }

    @Test
    void shouldAllowAdminToReadAnyOrder() {
        User user = User.create("buyer@example.com", "hashed-password");
        Product phone = Product.create("Phone", "Phone description", new BigDecimal("100.00"), 8);
        UUID orderId = UUID.randomUUID();
        Order order = persistedOrder(user, phone, 2, orderId);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        Order found = orderService.findById("admin@example.com", true, orderId);

        assertThat(found.getId()).isEqualTo(orderId);
        assertThat(found.getItems()).hasSize(1);
    }

    @Test
    void shouldRejectReadingAnotherUsersOrder() {
        User owner = User.create("rival@example.com", "hashed-password");
        Product phone = Product.create("Phone", "Phone description", new BigDecimal("100.00"), 8);
        UUID orderId = UUID.randomUUID();
        Order order = persistedOrder(owner, phone, 2, orderId);

        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.findById("buyer@example.com", false, orderId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("not allowed");
    }

    @Test
    void shouldCancelPendingOrderAndRestoreStock() {
        User user = User.create("buyer@example.com", "hashed-password");
        Product phone = Product.create("Phone", "Phone description", new BigDecimal("100.00"), 8);
        UUID orderId = UUID.randomUUID();
        Order order = persistedOrder(user, phone, 2, orderId);

        when(orderRepository.findByIdForUpdate(orderId)).thenReturn(Optional.of(order));
        when(productRepository.findByIdForUpdate(phone.getId())).thenReturn(Optional.of(phone));

        Order cancelled = orderService.cancel("buyer@example.com", false, orderId);

        assertThat(cancelled.getStatus()).isEqualTo(OrderStatus.ANNULEE);
        assertThat(phone.getStock()).isEqualTo(10);
    }

    @Test
    void shouldRejectCancellingNonPendingOrder() {
        User user = User.create("buyer@example.com", "hashed-password");
        Product phone = Product.create("Phone", "Phone description", new BigDecimal("100.00"), 8);
        UUID orderId = UUID.randomUUID();
        Order order = persistedOrder(user, phone, 2, orderId);
        ReflectionTestUtils.setField(order, "status", OrderStatus.PAYEE);

        when(orderRepository.findByIdForUpdate(orderId)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.cancel("buyer@example.com", false, orderId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("EN_ATTENTE");

        assertThat(phone.getStock()).isEqualTo(8);
        verifyNoInteractions(productRepository);
    }

    @Test
    void shouldRejectCancellingAnotherUsersOrder() {
        User owner = User.create("rival@example.com", "hashed-password");
        Product phone = Product.create("Phone", "Phone description", new BigDecimal("100.00"), 8);
        UUID orderId = UUID.randomUUID();
        Order order = persistedOrder(owner, phone, 2, orderId);

        when(orderRepository.findByIdForUpdate(orderId)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.cancel("buyer@example.com", false, orderId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("not allowed");

        assertThat(phone.getStock()).isEqualTo(8);
        verifyNoInteractions(productRepository);
    }

    @Test
    void shouldRejectCancellingUnknownOrder() {
        UUID unknownOrderId = UUID.randomUUID();

        when(orderRepository.findByIdForUpdate(unknownOrderId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.cancel(
                "buyer@example.com",
                false,
                unknownOrderId
        )).isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(productRepository);
    }

    private Order persistedOrder(
            User user,
            Product product,
            int quantity,
            UUID orderId
    ) {
        Order order = Order.create(user);
        order.addItem(OrderItem.create(product, quantity));
        ReflectionTestUtils.setField(order, "id", orderId);
        return order;
    }
}

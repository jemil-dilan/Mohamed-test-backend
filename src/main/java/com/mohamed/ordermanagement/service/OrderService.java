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
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final int MAX_PAGE_SIZE = 100;

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Transactional
    public Order create(String authenticatedEmail, CreateOrderDTO request) {
        if (request.items() == null || request.items().isEmpty()) {
            throw new BusinessException(
                    "Order must contain at least one item",
                    HttpStatus.BAD_REQUEST
            );
        }

        User user = getAuthenticatedUser(authenticatedEmail);

        Map<UUID, Integer> quantities = aggregateQuantities(request.items());
        Map<UUID, Product> products = lockProducts(quantities.keySet());

        validateStock(quantities, products);

        Order order = Order.create(user);

        quantities.forEach((productId, quantity) -> {
            Product product = products.get(productId);
            order.addItem(OrderItem.create(product, quantity));
            product.decreaseStock(quantity);
        });

        orderRepository.save(order);

        return order;
    }

    @Transactional(readOnly = true)
    public Pagination<Order> findMyOrders(String authenticatedEmail, Pageable pageable) {
        validatePageable(pageable);

        User user = getAuthenticatedUser(authenticatedEmail);

        return Pagination.from(
                orderRepository.findAllByUser_Id(user.getId(), pageable)
        );
    }

    @Transactional(readOnly = true)
    public Order findById(String authenticatedEmail, boolean admin, UUID id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", id));

        assertCanAccess(order, authenticatedEmail, admin);

        return order;
    }

    @Transactional
    public Order cancel(String authenticatedEmail, boolean admin, UUID id) {
        Order order = orderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", id));

        assertCanAccess(order, authenticatedEmail, admin);

        if (order.getStatus() != OrderStatus.EN_ATTENTE) {
            throw new BusinessException(
                    "Only orders in EN_ATTENTE status can be cancelled",
                    HttpStatus.CONFLICT
            );
        }

        restoreStock(order);
        order.cancel();

        return order;
    }

    private void restoreStock(Order order) {
        Map<UUID, Integer> quantities = new TreeMap<>();

        for (OrderItem item : order.getItems()) {
            quantities.merge(
                    item.getProduct().getId(),
                    item.getQuantity(),
                    Integer::sum
            );
        }

        quantities.forEach((productId, quantity) -> {
            Product product = productRepository.findByIdForUpdate(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product", productId));

            product.increaseStock(quantity);
        });
    }

    private void assertCanAccess(Order order, String authenticatedEmail, boolean admin) {
        if (admin) {
            return;
        }

        String ownerEmail = order.getUser().getEmail();

        if (!ownerEmail.equals(normalizeEmail(authenticatedEmail))) {
            throw new BusinessException(
                    "You are not allowed to access this order",
                    HttpStatus.FORBIDDEN
            );
        }
    }

    private void validatePageable(Pageable pageable) {
        if (pageable.getPageNumber() < 0) {
            throw new BusinessException("Page number must be non-negative", HttpStatus.BAD_REQUEST);
        }

        if (pageable.getPageSize() < 1 || pageable.getPageSize() > MAX_PAGE_SIZE) {
            throw new BusinessException(
                    "Page size must be between 1 and " + MAX_PAGE_SIZE,
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private User getAuthenticatedUser(String authenticatedEmail) {
        return userRepository.findByEmail(normalizeEmail(authenticatedEmail))
                .orElseThrow(() -> new UsernameNotFoundException("Authenticated user not found"));
    }

    private Map<UUID, Integer> aggregateQuantities(List<OrderItemDTO> items) {
        Map<UUID, Integer> quantities = new LinkedHashMap<>();

        for (OrderItemDTO item : items) {
            quantities.merge(item.productId(), item.quantity(), Integer::sum);
        }

        return quantities;
    }

    /**
     * Locks products in ascending id order to reduce the chance of deadlocks
     * between concurrent orders that contain the same products.
     */
    private Map<UUID, Product> lockProducts(Set<UUID> productIds) {
        Map<UUID, Product> products = new LinkedHashMap<>();

        productIds.stream()
                .sorted()
                .forEach(productId -> {
                    Product product = productRepository.findByIdForUpdate(productId)
                            .orElseThrow(() -> new ResourceNotFoundException("Product", productId));

                    products.put(productId, product);
                });

        return products;
    }

    private void validateStock(
            Map<UUID, Integer> quantities,
            Map<UUID, Product> products
    ) {
        quantities.forEach((productId, quantity) -> {
            Product product = products.get(productId);

            if (product.getStock() < quantity) {
                throw new InsufficientStockException(
                        product.getName(),
                        product.getStock(),
                        quantity
                );
            }
        });
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}

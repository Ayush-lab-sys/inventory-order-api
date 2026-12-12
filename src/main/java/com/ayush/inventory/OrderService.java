package com.ayush.inventory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class OrderService {

    private final OrderRepository orderRepo;
    private final ProductRepository productRepo;

    public OrderService(OrderRepository orderRepo, ProductRepository productRepo) {
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
    }

    @Transactional
    public OrderResponse placeOrder(OrderRequest request) {
        // merge duplicate products and sort by productId
        Map<Long, Integer> wanted = new TreeMap<>();
        for (OrderItemRequest item : request.items()) {
            wanted.merge(item.productId(), item.quantity(), Integer::sum);
        }

        Order order = new Order();
        order.setCustomerName(request.customerName());
        order.setStatus(OrderStatus.PLACED);
        order.setCreatedAt(Instant.now());

        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<Long, Integer> entry : wanted.entrySet()) {
            Long productId = entry.getKey();
            int qty = entry.getValue();

            Product product = productRepo.findByIdForUpdate(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found with id " + productId));

            if (product.getQuantity() < qty) {
                throw new InsufficientStockException("Not enough stock for " + product.getSku()
                        + ": requested " + qty + ", available " + product.getQuantity());
            }

            product.setQuantity(product.getQuantity() - qty);

            OrderItem line = new OrderItem();
            line.setOrder(order);
            line.setProduct(product);
            line.setQuantity(qty);
            line.setUnitPrice(product.getPrice());
            order.getItems().add(line);

            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(qty)));
        }

        order.setTotalAmount(total);
        return toResponse(orderRepo.save(order));
    }

    @Transactional
    public OrderResponse cancelOrder(Long id) {
        Order order = orderRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id " + id));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidOrderStateException("Order " + id + " is already cancelled");
        }

        for (OrderItem line : order.getItems()) {
            Product product = productRepo.findByIdForUpdate(line.getProduct().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product no longer exists"));
            product.setQuantity(product.getQuantity() + line.getQuantity());
        }

        order.setStatus(OrderStatus.CANCELLED);
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getById(Long id) {
        return toResponse(orderRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id " + id)));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAll() {
        return orderRepo.findAll().stream().map(this::toResponse).toList();
    }

    private OrderResponse toResponse(Order o) {
        List<OrderItemResponse> items = o.getItems().stream()
                .map(i -> new OrderItemResponse(i.getProduct().getId(), i.getProduct().getName(),
                        i.getQuantity(), i.getUnitPrice()))
                .toList();
        return new OrderResponse(o.getId(), o.getCustomerName(), o.getStatus(),
                o.getTotalAmount(), o.getCreatedAt(), items);
    }
}
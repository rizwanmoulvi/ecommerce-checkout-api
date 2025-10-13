package com.ecommerce.checkout.service;

import com.ecommerce.checkout.dto.*;
import com.ecommerce.checkout.model.*;
import com.ecommerce.checkout.repository.OrderRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CheckoutService {

    private final OrderRepository orderRepository;
    private final PaymentGatewayClient paymentGatewayClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final MeterRegistry meterRegistry;

    @Transactional
    public CheckoutResponse processCheckout(CheckoutRequest request) {
        Timer.Sample sample = Timer.start(meterRegistry);
        
        try {
            // Create order
            Order order = createOrder(request);
            order = orderRepository.save(order);
            
            log.info("Created order {} for user {}", order.getId(), request.getUserId());
            
            // Process payment
            PaymentRequest paymentRequest = PaymentRequest.builder()
                    .orderId(order.getId())
                    .amount(order.getTotalAmount())
                    .currency(order.getCurrency())
                    .paymentMethod(request.getPaymentMethod())
                    .customerId(request.getUserId())
                    .description("Order " + order.getId())
                    .build();
            
            PaymentResponse paymentResponse = paymentGatewayClient.processPayment(paymentRequest);
            
            // Update order with payment info
            order.setPaymentIntentId(paymentResponse.getPaymentIntentId());
            order.setStatus(paymentResponse.isSuccess() ? 
                    OrderStatus.PAYMENT_PROCESSING : OrderStatus.PAYMENT_FAILED);
            orderRepository.save(order);
            
            // Publish event
            kafkaTemplate.send("order-events", order.getId(), order);
            
            meterRegistry.counter("checkout.processed", "status", order.getStatus().name()).increment();
            
            return CheckoutResponse.builder()
                    .orderId(order.getId())
                    .sessionId(order.getSessionId())
                    .status(order.getStatus())
                    .totalAmount(order.getTotalAmount())
                    .currency(order.getCurrency())
                    .paymentIntentId(paymentResponse.getPaymentIntentId())
                    .clientSecret(paymentResponse.getClientSecret())
                    .createdAt(order.getCreatedAt())
                    .build();
                    
        } finally {
            sample.stop(Timer.builder("checkout.duration").register(meterRegistry));
        }
    }

    private Order createOrder(CheckoutRequest request) {
        BigDecimal subtotal = request.getItems().stream()
                .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal tax = subtotal.multiply(BigDecimal.valueOf(0.08)); // 8% tax
        BigDecimal shipping = BigDecimal.valueOf(9.99);
        BigDecimal total = subtotal.add(tax).add(shipping);
        
        Order order = Order.builder()
                .sessionId(UUID.randomUUID().toString())
                .userId(request.getUserId())
                .status(OrderStatus.PENDING)
                .totalAmount(total)
                .taxAmount(tax)
                .shippingAmount(shipping)
                .discountAmount(BigDecimal.ZERO)
                .currency("USD")
                .paymentMethod(request.getPaymentMethod())
                .notes(request.getNotes())
                .build();
        
        // Add items
        request.getItems().forEach(itemReq -> {
            OrderItem item = OrderItem.builder()
                    .productId(itemReq.getProductId())
                    .productName(itemReq.getProductName())
                    .quantity(itemReq.getQuantity())
                    .unitPrice(itemReq.getUnitPrice())
                    .totalPrice(itemReq.getUnitPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity())))
                    .sku(itemReq.getSku())
                    .build();
            order.addItem(item);
        });
        
        // Set shipping address
        CheckoutRequest.ShippingAddressRequest addrReq = request.getShippingAddress();
        order.setShippingAddress(ShippingAddress.builder()
                .fullName(addrReq.getFullName())
                .addressLine1(addrReq.getAddressLine1())
                .addressLine2(addrReq.getAddressLine2())
                .city(addrReq.getCity())
                .state(addrReq.getState())
                .postalCode(addrReq.getPostalCode())
                .country(addrReq.getCountry())
                .phone(addrReq.getPhone())
                .build());
        
        return order;
    }

    public Order getOrder(String orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
    }

    public List<Order> getUserOrders(String userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public void confirmOrder(String orderId) {
        Order order = getOrder(orderId);
        order.setStatus(OrderStatus.CONFIRMED);
        order.setCompletedAt(LocalDateTime.now());
        orderRepository.save(order);
        
        kafkaTemplate.send("order-events", orderId, order);
        meterRegistry.counter("orders.confirmed").increment();
    }
}

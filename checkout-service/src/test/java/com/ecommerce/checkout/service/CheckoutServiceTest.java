package com.ecommerce.checkout.service;

import com.ecommerce.checkout.dto.CheckoutRequest;
import com.ecommerce.checkout.dto.CheckoutResponse;
import com.ecommerce.checkout.dto.PaymentResponse;
import com.ecommerce.checkout.model.Order;
import com.ecommerce.checkout.model.OrderStatus;
import com.ecommerce.checkout.repository.OrderRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CheckoutServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private PaymentGatewayClient paymentGatewayClient;

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    private MeterRegistry meterRegistry;

    @InjectMocks
    private CheckoutService checkoutService;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        checkoutService = new CheckoutService(orderRepository, paymentGatewayClient, 
                kafkaTemplate, meterRegistry);
    }

    @Test
    void testProcessCheckout_Success() {
        // Given
        CheckoutRequest request = createCheckoutRequest();
        Order savedOrder = createOrder();
        PaymentResponse paymentResponse = PaymentResponse.builder()
                .paymentIntentId("pi_123")
                .clientSecret("secret_123")
                .success(true)
                .status("processing")
                .build();

        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);
        when(paymentGatewayClient.processPayment(any())).thenReturn(paymentResponse);

        // When
        CheckoutResponse response = checkoutService.processCheckout(request);

        // Then
        assertNotNull(response);
        assertEquals(savedOrder.getId(), response.getOrderId());
        assertEquals(paymentResponse.getPaymentIntentId(), response.getPaymentIntentId());
        assertTrue(response.getTotalAmount().compareTo(BigDecimal.ZERO) > 0);
        
        verify(orderRepository, times(2)).save(any(Order.class));
        verify(paymentGatewayClient, times(1)).processPayment(any());
        verify(kafkaTemplate, times(1)).send(anyString(), anyString(), any());
    }

    @Test
    void testProcessCheckout_PaymentFailed() {
        // Given
        CheckoutRequest request = createCheckoutRequest();
        Order savedOrder = createOrder();
        PaymentResponse paymentResponse = PaymentResponse.builder()
                .success(false)
                .message("Insufficient funds")
                .build();

        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);
        when(paymentGatewayClient.processPayment(any())).thenReturn(paymentResponse);

        // When
        CheckoutResponse response = checkoutService.processCheckout(request);

        // Then
        assertNotNull(response);
        assertEquals(OrderStatus.PAYMENT_FAILED, response.getStatus());
        
        verify(orderRepository, times(2)).save(any(Order.class));
    }

    private CheckoutRequest createCheckoutRequest() {
        List<CheckoutRequest.CheckoutItemRequest> items = new ArrayList<>();
        items.add(CheckoutRequest.CheckoutItemRequest.builder()
                .productId("prod_1")
                .productName("Test Product")
                .quantity(2)
                .unitPrice(new BigDecimal("29.99"))
                .sku("SKU-001")
                .build());

        CheckoutRequest.ShippingAddressRequest address = CheckoutRequest.ShippingAddressRequest.builder()
                .fullName("John Doe")
                .addressLine1("123 Main St")
                .city("San Francisco")
                .state("CA")
                .postalCode("94105")
                .country("US")
                .phone("+14155551234")
                .build();

        return CheckoutRequest.builder()
                .userId("user_123")
                .items(items)
                .shippingAddress(address)
                .paymentMethod("card")
                .build();
    }

    private Order createOrder() {
        return Order.builder()
                .id("order_123")
                .userId("user_123")
                .sessionId("session_123")
                .status(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("69.97"))
                .currency("USD")
                .build();
    }
}

package com.ecommerce.checkout.dto;

import com.ecommerce.checkout.model.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckoutResponse {
    private String orderId;
    private String sessionId;
    private OrderStatus status;
    private BigDecimal totalAmount;
    private String currency;
    private String paymentIntentId;
    private String clientSecret;
    private LocalDateTime createdAt;
}

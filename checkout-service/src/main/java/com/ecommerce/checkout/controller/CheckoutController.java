package com.ecommerce.checkout.controller;

import com.ecommerce.checkout.dto.CheckoutRequest;
import com.ecommerce.checkout.dto.CheckoutResponse;
import com.ecommerce.checkout.model.Order;
import com.ecommerce.checkout.service.CheckoutService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/checkout")
@RequiredArgsConstructor
@Tag(name = "Checkout", description = "Checkout management APIs")
public class CheckoutController {

    private final CheckoutService checkoutService;

    @PostMapping("/process")
    @Operation(summary = "Process checkout", description = "Create order and initiate payment")
    public ResponseEntity<CheckoutResponse> processCheckout(@Valid @RequestBody CheckoutRequest request) {
        CheckoutResponse response = checkoutService.processCheckout(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/orders/{orderId}")
    @Operation(summary = "Get order", description = "Retrieve order by ID")
    public ResponseEntity<Order> getOrder(@PathVariable String orderId) {
        Order order = checkoutService.getOrder(orderId);
        return ResponseEntity.ok(order);
    }

    @GetMapping("/orders/user/{userId}")
    @Operation(summary = "Get user orders", description = "Retrieve all orders for a user")
    public ResponseEntity<List<Order>> getUserOrders(@PathVariable String userId) {
        List<Order> orders = checkoutService.getUserOrders(userId);
        return ResponseEntity.ok(orders);
    }

    @PostMapping("/orders/{orderId}/confirm")
    @Operation(summary = "Confirm order", description = "Confirm payment received for order")
    public ResponseEntity<Void> confirmOrder(@PathVariable String orderId) {
        checkoutService.confirmOrder(orderId);
        return ResponseEntity.ok().build();
    }
}

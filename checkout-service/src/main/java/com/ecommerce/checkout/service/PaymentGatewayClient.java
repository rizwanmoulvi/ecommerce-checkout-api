package com.ecommerce.checkout.service;

import com.ecommerce.checkout.dto.PaymentRequest;
import com.ecommerce.checkout.dto.PaymentResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentGatewayClient {

    private final WebClient.Builder webClientBuilder;

    @Value("${payment.gateway.url}")
    private String paymentGatewayUrl;

    @Value("${payment.gateway.timeout}")
    private int timeout;

    @Value("${payment.gateway.max-retries}")
    private int maxRetries;

    public PaymentResponse processPayment(PaymentRequest request) {
        WebClient client = webClientBuilder.baseUrl(paymentGatewayUrl).build();
        
        return client.post()
                .uri("/api/payments/process")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(PaymentResponse.class)
                .timeout(Duration.ofMillis(timeout))
                .retryWhen(Retry.backoff(maxRetries, Duration.ofMillis(500))
                        .maxBackoff(Duration.ofSeconds(2))
                        .jitter(0.5)
                        .doBeforeRetry(signal -> 
                                log.warn("Retrying payment request, attempt: {}", signal.totalRetries() + 1)))
                .onErrorResume(e -> {
                    log.error("Payment processing failed: {}", e.getMessage());
                    return Mono.just(PaymentResponse.builder()
                            .success(false)
                            .message("Payment processing failed: " + e.getMessage())
                            .build());
                })
                .block();
    }
}

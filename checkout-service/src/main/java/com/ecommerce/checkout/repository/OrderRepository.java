package com.ecommerce.checkout.repository;

import com.ecommerce.checkout.model.Order;
import com.ecommerce.checkout.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, String> {

    List<Order> findByUserIdOrderByCreatedAtDesc(String userId);

    List<Order> findByStatus(OrderStatus status);

    Optional<Order> findBySessionId(String sessionId);

    @Query("SELECT o FROM Order o WHERE o.userId = :userId AND o.status = :status")
    List<Order> findUserOrdersByStatus(@Param("userId") String userId, @Param("status") OrderStatus status);

    @Query("SELECT o FROM Order o WHERE o.createdAt BETWEEN :start AND :end")
    List<Order> findOrdersInDateRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(o) FROM Order o WHERE o.userId = :userId AND o.status = 'CONFIRMED'")
    long countCompletedOrdersByUser(@Param("userId") String userId);

    @Query("SELECT SUM(o.totalAmount) FROM Order o WHERE o.status = 'CONFIRMED' AND o.createdAt >= :since")
    Double getTotalRevenueSince(@Param("since") LocalDateTime since);
}

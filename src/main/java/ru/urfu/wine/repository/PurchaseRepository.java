package ru.urfu.wine.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.urfu.wine.domain.Purchase;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {
    @Query("""
            SELECT p FROM Purchase p
            JOIN FETCH p.collector
            JOIN FETCH p.winery
            JOIN FETCH p.bottle
            WHERE p.purchasedOn BETWEEN :from AND :to
            ORDER BY p.purchasedOn, p.id
            """)
    List<Purchase> findInPeriod(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query(value = """
            SELECT COUNT(*) AS "purchaseCount", COALESCE(SUM(price), 0.00) AS "totalPrice"
            FROM purchase
            WHERE collector_id = :collectorId
            """, nativeQuery = true)
    PurchaseTotals summarize(@Param("collectorId") Long collectorId);

    interface PurchaseTotals {
        long getPurchaseCount();
        BigDecimal getTotalPrice();
    }
}

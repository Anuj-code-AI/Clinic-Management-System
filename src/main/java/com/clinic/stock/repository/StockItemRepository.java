package com.clinic.stock.repository;

import com.clinic.stock.entity.StockItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StockItemRepository extends JpaRepository<StockItem, UUID> {

    List<StockItem> findByActiveTrueOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    Optional<StockItem> findByIdAndActiveTrue(UUID id);

    @Query(value = "SELECT * FROM stock_items WHERE active = TRUE AND quantity_on_hand <= reorder_level ORDER BY name",
            nativeQuery = true)
    List<StockItem> findLowStock();

    /** Atomic: a concurrent request can never push stock below zero. Returns rows updated (0 = rejected). */
    @Modifying(flushAutomatically = true)
    @Query(value = "UPDATE stock_items SET quantity_on_hand = quantity_on_hand + :delta, updated_at = :now "
            + "WHERE id = :id AND active = TRUE AND quantity_on_hand + :delta >= 0", nativeQuery = true)
    int applyDelta(@Param("id") UUID id, @Param("delta") int delta, @Param("now") Instant now);

    /** Restores stock for a reversal even if the catalogue item has since been deactivated. */
    @Modifying(flushAutomatically = true)
    @Query(value = "UPDATE stock_items SET quantity_on_hand = quantity_on_hand + :delta, updated_at = :now "
            + "WHERE id = :id AND quantity_on_hand + :delta >= 0", nativeQuery = true)
    int applyReversalDelta(@Param("id") UUID id, @Param("delta") int delta, @Param("now") Instant now);

    @Query(value = "SELECT quantity_on_hand FROM stock_items WHERE id = :id", nativeQuery = true)
    Integer currentQuantity(@Param("id") UUID id);
}

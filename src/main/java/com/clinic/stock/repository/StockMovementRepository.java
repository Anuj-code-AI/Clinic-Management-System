package com.clinic.stock.repository;

import com.clinic.stock.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {
    List<StockMovement> findTop100ByItemIdOrderByCreatedAtDesc(UUID itemId);
}

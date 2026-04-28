package com.reactivestore.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("inventory_log")
public class InventoryLog {

    @Id
    private Long id;

    @Column("product_id")
    private Long productId;

    @Column("change_qty")
    private Integer changeQty;

    private String reason;

    @CreatedDate
    @Column("created_at")
    private LocalDateTime createdAt;
}

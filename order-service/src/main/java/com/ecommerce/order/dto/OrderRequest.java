package com.ecommerce.order.dto;

import lombok.Data;

@Data
public class OrderRequest {
    private Long productId;
    private String customerName;
    private String customerEmail;
    private Integer quantity;
}
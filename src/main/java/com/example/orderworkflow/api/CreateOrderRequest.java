package com.example.orderworkflow.api;

import java.math.BigDecimal;

public record CreateOrderRequest(String customerId, BigDecimal totalAmount) { }

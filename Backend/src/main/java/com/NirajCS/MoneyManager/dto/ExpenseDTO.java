package com.NirajCS.MoneyManager.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@AllArgsConstructor
@Builder
public class ExpenseDTO {

    private Long id;
    private String name;
    private String icon;
    private String categoryName;
    private Long categoryId;
    private BigDecimal amount;
    private LocalDate date;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Expense classification and tracking fields
    private String expenseType;
    private String paymentMethod;
    private String merchant;
    private String location;
    private Boolean isRecurring;
    private String frequency;
    private LocalDate nextDueDate;
    private String tags;
    private String description;
}

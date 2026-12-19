package com.roshan798.rupee_copilot.entity;

public enum BudgetStatus {
    SAFE,      // <= 80%
    WARNING,   // > 80% and <= 100%
    EXCEEDED   // > 100%
}
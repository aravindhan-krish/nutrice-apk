package com.nutrice.pos.domain

enum class ExpenseCategory(val label: String) {
    SELAVU("Selavu"),
    SALARY("Salary"),
    REPAIR("Repair"),
    SUPPLIER("Supplier"),
    OTHER("Other"),
}

enum class FixedCostKind(val label: String) { RENT("Rent"), EB("Electricity") }

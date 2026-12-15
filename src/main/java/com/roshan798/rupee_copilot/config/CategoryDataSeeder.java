package com.roshan798.rupee_copilot.config;

import com.roshan798.rupee_copilot.entity.Category;
import com.roshan798.rupee_copilot.entity.CategoryType;
import com.roshan798.rupee_copilot.repository.CategoryRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class CategoryDataSeeder implements ApplicationRunner {

    private final CategoryRepo categoryRepo;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (categoryRepo.count() > 0) {
            log.debug("Categories table already populated; skipping default category seeding.");
            return;
        }

        List<Category> defaults = List.of(
                // EXPENSE Categories (Indian personal finance defaults)
                systemCategory("Food & Dining", CategoryType.EXPENSE),
                systemCategory("Groceries", CategoryType.EXPENSE),
                systemCategory("Rent & Housing", CategoryType.EXPENSE),
                systemCategory("Utilities & Bills", CategoryType.EXPENSE),
                systemCategory("Mobile & Internet", CategoryType.EXPENSE),
                systemCategory("Transport & Fuel", CategoryType.EXPENSE),
                systemCategory("Shopping", CategoryType.EXPENSE),
                systemCategory("Healthcare & Pharmacy", CategoryType.EXPENSE),
                systemCategory("Insurance", CategoryType.EXPENSE),
                systemCategory("EMI & Loans", CategoryType.EXPENSE),
                systemCategory("Education & Upskilling", CategoryType.EXPENSE),
                systemCategory("Entertainment & Subscriptions", CategoryType.EXPENSE),
                systemCategory("Travel", CategoryType.EXPENSE),
                systemCategory("Family & Transfers", CategoryType.EXPENSE),
                systemCategory("Taxes", CategoryType.EXPENSE),
                systemCategory("Other Expense", CategoryType.EXPENSE),

                // INCOME Categories
                systemCategory("Salary", CategoryType.INCOME),
                systemCategory("Freelance & Consulting", CategoryType.INCOME),
                systemCategory("Business Income", CategoryType.INCOME),
                systemCategory("Investments & Dividends", CategoryType.INCOME),
                systemCategory("Interest", CategoryType.INCOME),
                systemCategory("Rental Income", CategoryType.INCOME),
                systemCategory("Cashback & Refunds", CategoryType.INCOME),
                systemCategory("Gifts & Bonus", CategoryType.INCOME),
                systemCategory("Other Income", CategoryType.INCOME)
        );

        categoryRepo.saveAll(defaults);
        log.info("Seeded {} default Indian personal-finance categories.", defaults.size());
    }

    private Category systemCategory(String name, CategoryType type) {
        return Category.builder()
                .name(name)
                .type(type)
                .isSystemDefault(true)
                .user(null)
                .build();
    }
}
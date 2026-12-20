package com.roshan798.rupee_copilot.rag;

import com.roshan798.rupee_copilot.repository.UserRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserProfileTool {

    private final UserRepo userRepo;

    /**
     * Safe read-only snapshot returned to the LLM.
     * Excludes passwordHash, internal userId, role, and accountStatus.
     */
    public record UserProfileInfo(
            String fullName,
            String email,
            LocalDate dob,
            Integer age,
            String preferredCurrency,
            BigDecimal monthlyIncome,
            String financialGoalSummary,
            String memberSince
    ) {
    }

    @Tool(description = "Get the currently logged-in user's profile information (fullName, email, dob, age, preferredCurrency, monthlyIncome, financialGoalSummary, memberSince). Use this when the user asks about themselves, their income, their goals, or when giving personalized financial advice.")
    public UserProfileInfo getCurrentUserProfile(ToolContext toolContext) {
        Object val = toolContext.getContext().get("userId");
        if (val == null) {
            throw new IllegalStateException("Missing authenticated userId in ToolContext");
        }
        Long userId = Long.parseLong(val.toString());
        log.debug("Tool getCurrentUserProfile called for userId={}", userId);

        return userRepo.findById(userId)
                .map(user -> {
                    Integer age = user.getDob() != null
                            ? Period.between(user.getDob(), LocalDate.now()).getYears()
                            : null;
                    return new UserProfileInfo(
                            user.getFullName(),
                            user.getEmail(),
                            user.getDob(),
                            age,
                            user.getPreferredCurrency(),
                            user.getMonthlyIncome(),
                            user.getFinancialGoalSummary(),
                            user.getCreatedAt() != null ? user.getCreatedAt().toString() : null
                    );
                })
                .orElse(new UserProfileInfo(null, null, null, null, "INR", null, null, null));
    }
}
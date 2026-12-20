package com.roshan798.rupee_copilot.rag;

import com.roshan798.rupee_copilot.repository.CategoryRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class CategoryLookupTool {

    private final CategoryRepo categoryRepo;

    @Tool(description = "List all available categories (id, name, type) for the authenticated user so you can map a user's requested category to its exact categoryId.")
    public String listCategories(ToolContext toolContext) {
        Object val = toolContext.getContext().get("userId");
        if (val == null) {
            throw new IllegalStateException("Missing authenticated userId in ToolContext");
        }
        Long userId = Long.parseLong(val.toString());

        log.debug("Tool listCategories called for userId={}", userId);

        // Adjust method name if your CategoryRepo uses findByUser_UserId(userId)
        var categories = categoryRepo.findAllAvailableForUser(userId);
        if (categories.isEmpty()) {
            return "No categories found for this user.";
        }
        return categories.stream()
                .map(c -> String.format("id=%d, name=%s, type=%s", c.getId(), c.getName(), c.getType()))
                .collect(Collectors.joining(" | "));
    }
}
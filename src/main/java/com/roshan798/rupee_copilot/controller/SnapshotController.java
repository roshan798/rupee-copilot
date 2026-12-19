package com.roshan798.rupee_copilot.controller;

import com.roshan798.rupee_copilot.dto.ApiResponse;
import com.roshan798.rupee_copilot.dto.MonthlySnapshotResponse;
import com.roshan798.rupee_copilot.scheduler.MonthlySnapshotScheduler;
import com.roshan798.rupee_copilot.service.MonthlySnapshotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/snapshots")
@RequiredArgsConstructor
@Tag(name = "Monthly Snapshots", description = "Historical monthly financial summaries")
public class SnapshotController {

    private final MonthlySnapshotService snapshotService;
    private final MonthlySnapshotScheduler monthlySnapshotScheduler;

    @GetMapping
    @Operation(summary = "Get all monthly snapshots for the authenticated user")
    public ResponseEntity<ApiResponse<List<MonthlySnapshotResponse>>> getMySnapshots() {
        return ResponseEntity.ok(ApiResponse.ok(snapshotService.getMySnapshots()));
    }

    @GetMapping("/{year}/{month}")
    @Operation(summary = "Get a specific month's financial snapshot")
    public ResponseEntity<ApiResponse<MonthlySnapshotResponse>> getSnapshot(
            @PathVariable int year,
            @PathVariable int month
    ) {
        return ResponseEntity.ok(ApiResponse.ok(snapshotService.getSnapshot(year, month)));
    }

    @PostMapping("/generate")
    @Operation(summary = "Manually trigger monthly snapshot generation (dev only)")
    public ResponseEntity<ApiResponse<Void>> generateNow() {
        monthlySnapshotScheduler.generatePreviousMonthSnapshots();
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
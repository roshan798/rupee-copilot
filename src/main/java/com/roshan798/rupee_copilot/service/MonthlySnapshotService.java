package com.roshan798.rupee_copilot.service;

import com.roshan798.rupee_copilot.dto.MonthlySnapshotResponse;

import java.util.List;

public interface MonthlySnapshotService {
    List<MonthlySnapshotResponse> getMySnapshots();

    MonthlySnapshotResponse getSnapshot(int year, int month);
}
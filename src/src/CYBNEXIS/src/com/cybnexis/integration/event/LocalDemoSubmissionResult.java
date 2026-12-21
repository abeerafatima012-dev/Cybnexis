package com.cybnexis.integration.event;

public record LocalDemoSubmissionResult(
        int acceptedCount,
        int duplicateCount,
        int rejectedCount,
        boolean queueSaturated) {

    public int submittedOrAlreadyPresentCount() {
        return acceptedCount + duplicateCount;
    }
}

package com.cybnexis.integration.event;

import com.cybnexis.integration.CentralApiClient;
import com.cybnexis.integration.CentralApiException;
import com.cybnexis.integration.CentralApiResponse;
import com.cybnexis.integration.json.JsonObject;
import com.cybnexis.integration.json.JsonParser;

import java.time.Instant;
import java.util.function.Supplier;

public final class CentralDemoDataService {

    private final CentralApiClient apiClient;
    private final Supplier<String> accessTokenSupplier;

    public CentralDemoDataService(CentralApiClient apiClient,
                                  Supplier<String> accessTokenSupplier) {
        if (apiClient == null || accessTokenSupplier == null) {
            throw new IllegalArgumentException(
                    "Central API client and access-token supplier are required.");
        }
        this.apiClient = apiClient;
        this.accessTokenSupplier = accessTokenSupplier;
    }

    public LocalDemoSubmissionResult seedFindings() throws CentralApiException {
        String accessToken = accessTokenSupplier.get();
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalStateException(
                    "A signed-in Central session is required to generate local demo findings.");
        }

        CentralApiResponse response = apiClient.authenticatedPost(
                "/api/v1/events",
                LocalDemoEventBatch.toJson(Instant.now()),
                accessToken);
        JsonObject result;
        try {
            result = JsonParser.parseObject(response.body());
        } catch (RuntimeException ex) {
            throw new CentralApiException("MALFORMED_JSON",
                    "The central service returned an invalid demo-ingestion response.",
                    response.status(), ex);
        }

        Integer acceptedCount = result.getInteger("acceptedCount");
        Integer duplicateCount = result.getInteger("duplicateCount");
        Integer rejectedCount = result.getInteger("rejectedCount");
        Boolean queueSaturated = result.getBoolean("queueSaturated");
        if (acceptedCount == null || duplicateCount == null || rejectedCount == null
                || queueSaturated == null) {
            throw new CentralApiException("INVALID_RESPONSE",
                    "The central service returned an incomplete demo-ingestion response.",
                    response.status());
        }

        return new LocalDemoSubmissionResult(
                acceptedCount, duplicateCount, rejectedCount, queueSaturated);
    }
}

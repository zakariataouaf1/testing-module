package com.stockflow.common;

import java.time.Instant;
import java.util.Map;

/** Error body returned by every endpoint. */
public record ApiError(Instant timestamp, int status, String error, String message, Map<String, String> fields) {
}

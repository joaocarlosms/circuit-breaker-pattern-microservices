package org.ms.product.exception;

/** review-service could not be reached, timed out, or answered with a 5xx. */
public class ReviewServiceUnavailableException extends RuntimeException {

    public ReviewServiceUnavailableException(Throwable cause) {
        super("review-service unavailable: " + cause.getMessage(), cause);
    }
}

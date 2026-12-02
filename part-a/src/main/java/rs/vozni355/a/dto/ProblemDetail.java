package rs.vozni355.a.dto;

/**
 * Error body, RFC 9457 style. Field names and order match Spring's ProblemDetail,
 * so Part A and Part B return errors in exactly the same format.
 */
public record ProblemDetail(String type, String title, int status, String detail, String instance) {
}

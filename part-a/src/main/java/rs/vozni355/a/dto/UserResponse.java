package rs.vozni355.a.dto;

import java.time.LocalDateTime;

public record UserResponse(long id, String username, String fullName, LocalDateTime createdAt) {
}

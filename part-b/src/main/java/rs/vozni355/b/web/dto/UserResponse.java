package rs.vozni355.b.web.dto;

import java.time.LocalDateTime;

public record UserResponse(long id, String username, String fullName, LocalDateTime createdAt) {
}

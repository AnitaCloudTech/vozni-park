package rs.vozni355.a.model;

import java.time.LocalDateTime;

public record AppUser(long id, String username, String fullName, LocalDateTime createdAt) {
}

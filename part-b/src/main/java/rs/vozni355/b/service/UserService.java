package rs.vozni355.b.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.vozni355.b.domain.AppUser;
import rs.vozni355.b.repository.UserRepository;
import rs.vozni355.b.web.dto.PageResponse;
import rs.vozni355.b.web.dto.UserRequest;
import rs.vozni355.b.web.dto.UserResponse;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public PageResponse<UserResponse> list(int page, int size) {
        return PageResponse.from(userRepository.findAll(PageRequest.of(page, size, Sort.by("id"))), Mappers::user);
    }

    public UserResponse get(Long id) {
        return userRepository.findById(id)
                .map(Mappers::user)
                .orElseThrow(() -> new ResourceNotFoundException("User " + id + " not found"));
    }

    @Transactional
    public UserResponse create(UserRequest request) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Username '" + username + "' is already taken");
        }
        AppUser saved = userRepository.save(new AppUser(username, request.fullName().trim()));
        return Mappers.user(saved);
    }
}

package rs.vozni355.a.service;

import java.time.LocalDateTime;
import java.util.List;
import rs.vozni355.a.dao.UserDao;
import rs.vozni355.a.db.TransactionRunner;
import rs.vozni355.a.dto.PageResponse;
import rs.vozni355.a.dto.UserRequest;
import rs.vozni355.a.dto.UserResponse;
import rs.vozni355.a.exception.ConflictException;
import rs.vozni355.a.exception.ResourceNotFoundException;

public class UserService {

    private final TransactionRunner tx;
    private final UserDao userDao;

    public UserService(TransactionRunner tx, UserDao userDao) {
        this.tx = tx;
        this.userDao = userDao;
    }

    public PageResponse<UserResponse> list(int page, int size) {
        Checks.paging(page, size);
        return tx.readOnly(c -> {
            long total = userDao.count(c);
            List<UserResponse> items = userDao.findPage(c, size, (long) page * size).stream()
                    .map(Mappers::user).toList();
            return PageResponse.of(items, page, size, total);
        });
    }

    public UserResponse get(long id) {
        return tx.readOnly(c -> userDao.findById(c, id)
                .map(Mappers::user)
                .orElseThrow(() -> new ResourceNotFoundException("User " + id + " not found")));
    }

    public UserResponse create(UserRequest request) {
        Checks.user(request);
        String username = request.username().trim();
        return tx.inTransaction(c -> {
            if (userDao.usernameTaken(c, username)) {
                throw new ConflictException("Username '" + username + "' is already taken");
            }
            long id = userDao.insert(c, username, request.fullName().trim(), LocalDateTime.now());
            return Mappers.user(userDao.findById(c, id).orElseThrow());
        });
    }
}

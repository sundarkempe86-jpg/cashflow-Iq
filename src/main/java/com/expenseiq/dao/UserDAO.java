package com.expenseiq.dao;

import com.expenseiq.model.User;
import java.util.Optional;

public interface UserDAO {
    void insert(User user);
    Optional<User> findByUsername(String username);
    Optional<User> findById(int userId);
}


package com.example.demo.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.model.AccountStatus;
import com.example.demo.model.Role;
import com.example.demo.model.User;
import com.example.demo.repository.UserRepository;

/**
 * Comprobaciones de cuenta a partir del usuario del JWT. El rol y el estado se leen de la BD,
 * no del token, para que un cambio de estado surta efecto aunque el token siga vigente.
 */
@Component
public class AccountGuard {

    private final UserRepository users;

    public AccountGuard(UserRepository users) {
        this.users = users;
    }

    /** Usuario existente, habilitado y ACTIVE. */
    public User requireActive(String username) {

        User user = users.findByUsernameOrEmail(username, username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        if (!user.isEnabled() || user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cuenta no activa");
        }

        return user;
    }

    /** Usuario ACTIVE con rol ADMIN. */
    public User requireAdmin(String username) {

        User user = requireActive(username);

        if (user.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Se requiere rol de administrador");
        }

        return user;
    }
}

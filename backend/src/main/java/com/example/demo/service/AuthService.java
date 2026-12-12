package com.example.demo.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.LoginResponse;
import com.example.demo.dto.MeResponse;
import com.example.demo.dto.RegisterRequest;
import com.example.demo.model.AccountStatus;
import com.example.demo.model.Role;
import com.example.demo.model.User;
import com.example.demo.repository.UserRepository;

/**
 * Maneja la lógica de gestión de cuentas: registro, login y datos del usuario autenticado.
 */
@Service
public class AuthService {

	private final UserRepository users;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;

	public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
	}

	/** Registro libre de un INDIVIDUAL: cuenta ACTIVE desde el primer momento. */
	@Transactional
	public void register(RegisterRequest req) {
		createUser(req.username(), req.email(), req.password(), Role.INDIVIDUAL, AccountStatus.ACTIVE);
	}

	/** Un ADMIN autenticado crea otro ADMIN (el rol lo fija el backend, nunca el cliente). */
	@Transactional
	public void createAdmin(RegisterRequest req) {
		createUser(req.username(), req.email(), req.password(), Role.ADMIN, AccountStatus.ACTIVE);
	}

	/**
	 * Crea un usuario con la contraseña cifrada. Comprueba duplicados de usuario y
	 * correo. Lo usan el registro individual, el de técnico y la creación de admins.
	 */
	@Transactional
	public User createUser(String rawUsername, String rawEmail, String rawPassword, Role role,
			AccountStatus status) {
		String username = rawUsername.trim();
		String email = rawEmail.trim().toLowerCase();

		if (users.existsByUsername(username)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El usuario ya existe");
		}
		if (users.existsByEmail(email)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado");
		}

		User user = new User(username, email, passwordEncoder.encode(rawPassword), role);
		user.setAccountStatus(status);
		return users.save(user);
	}

	public LoginResponse login(LoginRequest req) {

	    String login = req.username().trim();

	    User user = users.findByUsernameOrEmail(login, login)
	            .orElseThrow(() -> new ResponseStatusException(
	                    HttpStatus.UNAUTHORIZED, "Credenciales incorrectas"));

	    if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
	        throw new ResponseStatusException(
	                HttpStatus.UNAUTHORIZED, "Credenciales incorrectas");
	    }

	    if (!user.isEnabled()) {
	        throw new ResponseStatusException(
	                HttpStatus.FORBIDDEN, "Cuenta deshabilitada");
	    }

	    if (user.getAccountStatus() == AccountStatus.PENDING) {
	        throw new ResponseStatusException(
	                HttpStatus.FORBIDDEN, "Cuenta pendiente de aprobación");
	    }

	    if (user.getAccountStatus() == AccountStatus.REJECTED) {
	        throw new ResponseStatusException(
	                HttpStatus.FORBIDDEN, "Cuenta rechazada");
	    }

	    return new LoginResponse(
	            jwtService.generate(user),
	            user.getRole().name()
	    );
	}

	public MeResponse me(String username) {
	    User user = users.findByUsernameOrEmail(username, username)
	            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));

	    return new MeResponse(
	            user.getUsername(),
	            user.getEmail(),
	            user.getRole().name(),
	            user.getAccountStatus().name()
	    );
	}
}
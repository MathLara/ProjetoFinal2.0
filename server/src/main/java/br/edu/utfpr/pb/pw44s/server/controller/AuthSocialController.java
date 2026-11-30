package br.edu.utfpr.pb.pw44s.server.controller;

import br.edu.utfpr.pb.pw44s.server.model.AuthProvider;
import br.edu.utfpr.pb.pw44s.server.model.User;
import br.edu.utfpr.pb.pw44s.server.repository.UserRepository;
import br.edu.utfpr.pb.pw44s.server.security.SecurityConstants;
import br.edu.utfpr.pb.pw44s.server.security.dto.AuthenticationResponse;
import br.edu.utfpr.pb.pw44s.server.security.dto.UserResponseDTO;
import br.edu.utfpr.pb.pw44s.server.security.social.GoogleTokenVerifier;
import br.edu.utfpr.pb.pw44s.server.service.UserService;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken.Payload;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

@Slf4j
@Tag(name = "Authentication")
@RestController
@RequestMapping("auth-social")
public class AuthSocialController {

    private static final int DISPLAY_NAME_MAX = 50;
    private static final int DISPLAY_NAME_MIN = 4;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final GoogleTokenVerifier googleTokenVerifier;
    private final UserRepository userRepository;
    private final UserService userService;

    public AuthSocialController(GoogleTokenVerifier googleTokenVerifier,
                                UserRepository userRepository,
                                UserService userService) {
        this.googleTokenVerifier = googleTokenVerifier;
        this.userRepository = userRepository;
        this.userService = userService;
    }

    @Operation(summary = "Login com o Google",
            description = "Recebe o ID Token do Google no header Auth-Id-Token (\"Bearer <idToken>\"), "
                    + "cadastra o usuário no primeiro acesso (ROLE_USER) e retorna o JWT da API.")
    @PostMapping
    public ResponseEntity<?> auth(
            @Parameter(description = "ID Token do Google no formato \"Bearer <idToken>\"")
            @RequestHeader(value = "Auth-Id-Token", required = false) String idToken) {

        if (idToken == null || idToken.isBlank()) {
            return error(HttpStatus.UNAUTHORIZED, "Token do Google não informado.");
        }

        Payload payload;
        try {
            payload = googleTokenVerifier.verify(idToken.replace(SecurityConstants.TOKEN_PREFIX, ""));
        } catch (Exception e) {
            log.warn("ID Token do Google rejeitado: {}", e.getMessage());
            return error(HttpStatus.UNAUTHORIZED, "Token do Google inválido.");
        }

        String email = payload.getEmail();
        if (email == null || !Boolean.TRUE.equals(payload.getEmailVerified())) {
            return error(HttpStatus.UNAUTHORIZED, "A conta Google não possui e-mail verificado.");
        }

        email = email.trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findUserByUsername(email);
        if (user == null) {
            user = userService.register(newGoogleUser(email, (String) payload.get("name")));
        } else if (user.getProvider() != AuthProvider.google) {
            return error(HttpStatus.CONFLICT,
                    "Já existe uma conta com este e-mail cadastrada com usuário e senha. Entre com a senha.");
        }

        if (!user.isEnabled()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                    "code", "CONTA_INATIVA",
                    "message", "Sua conta ainda não foi ativada. Aguarde um administrador ativá-la."));
        }

        String token = JWT.create()
                .withSubject(user.getUsername())
                .withExpiresAt(new Date(System.currentTimeMillis() + SecurityConstants.EXPIRATION_TIME))
                .sign(Algorithm.HMAC512(SecurityConstants.SECRET));

        return ResponseEntity.ok(new AuthenticationResponse(token, new UserResponseDTO(user)));
    }

    private User newGoogleUser(String email, String name) {
        User user = new User();
        user.setUsername(email);
        user.setDisplayName(displayName(email, name));
        user.setPassword(randomPassword());
        user.setProvider(AuthProvider.google);
        return user;
    }

    private String randomPassword() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String displayName(String email, String name) {
        String value = (name == null || name.trim().length() < DISPLAY_NAME_MIN) ? email : name.trim();
        return value.length() > DISPLAY_NAME_MAX ? value.substring(0, DISPLAY_NAME_MAX) : value;
    }

    private ResponseEntity<Map<String, String>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}

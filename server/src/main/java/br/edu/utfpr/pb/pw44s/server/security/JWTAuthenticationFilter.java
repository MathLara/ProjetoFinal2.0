package br.edu.utfpr.pb.pw44s.server.security;

import br.edu.utfpr.pb.pw44s.server.dto.AuthRequestDTO;
import br.edu.utfpr.pb.pw44s.server.model.User;
import br.edu.utfpr.pb.pw44s.server.security.dto.AuthenticationResponse;
import br.edu.utfpr.pb.pw44s.server.security.dto.UserResponseDTO;
import br.edu.utfpr.pb.pw44s.server.service.AuthService;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NoArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Date;
import java.util.Map;


@NoArgsConstructor
public class JWTAuthenticationFilter
        extends UsernamePasswordAuthenticationFilter {
    private AuthenticationManager authenticationManager;
    private AuthService authService;
    private PasswordEncoder passwordEncoder;

    public JWTAuthenticationFilter(AuthenticationManager authenticationManager,
                                   AuthService authService,
                                   PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.authService = authService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public Authentication attemptAuthentication(HttpServletRequest request,
                                                HttpServletResponse response) throws AuthenticationException {
        AuthRequestDTO credentials;
        try {
            credentials = new ObjectMapper().readValue(request.getInputStream(), AuthRequestDTO.class);
        } catch (Exception e) {
            throw new BadCredentialsException("Requisição de login inválida", e);
        }
        if (credentials.getUsername() == null || credentials.getPassword() == null) {
            throw new BadCredentialsException("Usuário e senha são obrigatórios");
        }

        User user = (User) authService.loadUserByUsername(credentials.getUsername());

        if (!user.isEnabled()) {
            if (passwordEncoder.matches(credentials.getPassword(), user.getPassword())) {
                throw new DisabledException("Conta aguardando ativação");
            }
            throw new BadCredentialsException("Usuário ou senha inválidos");
        }

        return authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        credentials.getUsername(),
                        credentials.getPassword(),
                        user.getAuthorities()
                )
        );
    }

    @Override
    protected void successfulAuthentication(HttpServletRequest request,
                                            HttpServletResponse response,
                                            FilterChain chain,
                                            Authentication authResult) throws IOException, ServletException {

        User user = (User) authService.loadUserByUsername(authResult.getName());
        String token = JWT.create()
                .withSubject(authResult.getName())
                .withExpiresAt(
                        new Date(System.currentTimeMillis() + SecurityConstants.EXPIRATION_TIME)
                )
                .sign(Algorithm.HMAC512(SecurityConstants.SECRET));
        response.setContentType("application/json");
        response.getWriter().write(
                new ObjectMapper().writeValueAsString(
                        new AuthenticationResponse(token, new UserResponseDTO(user)))
        );
    }

    @Override
    protected void unsuccessfulAuthentication(HttpServletRequest request,
                                              HttpServletResponse response,
                                              AuthenticationException failed) throws IOException, ServletException {
        boolean inactive = failed instanceof DisabledException;
        response.setStatus(inactive ? HttpServletResponse.SC_FORBIDDEN : HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        Map<String, String> body = inactive
                ? Map.of("code", "CONTA_INATIVA",
                         "message", "Sua conta ainda não foi ativada. Aguarde um administrador ativá-la.")
                : Map.of("code", "CREDENCIAIS_INVALIDAS", "message", "Usuário ou senha inválidos.");
        response.getWriter().write(new ObjectMapper().writeValueAsString(body));
    }

    @Override
    protected AuthenticationSuccessHandler getSuccessHandler() {
        return super.getSuccessHandler();
    }
}

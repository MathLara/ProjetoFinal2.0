package br.edu.utfpr.pb.pw44s.server.service;

import br.edu.utfpr.pb.pw44s.server.error.ConflictException;
import br.edu.utfpr.pb.pw44s.server.model.AuthProvider;
import br.edu.utfpr.pb.pw44s.server.model.Authority;
import br.edu.utfpr.pb.pw44s.server.model.User;
import br.edu.utfpr.pb.pw44s.server.repository.AuthorityRepository;
import br.edu.utfpr.pb.pw44s.server.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Service
public class UserService {

    private static final String ROLE_USER = "ROLE_USER";

    private final UserRepository userRepository;
    private final AuthorityRepository authorityRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       AuthorityRepository authorityRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.authorityRepository = authorityRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(User user) {
        String email = user.getUsername().trim().toLowerCase(Locale.ROOT);
        if (userRepository.findUserByUsername(email) != null) {
            throw new ConflictException("Já existe um usuário cadastrado com este e-mail.");
        }
        user.setUsername(email);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        if (user.getProvider() == null) {
            user.setProvider(AuthProvider.local);
        }
        user.setAtivo(false);
        user.setUserAuthorities(new HashSet<>());
        return userRepository.save(user);
    }

    @Transactional
    public User save(User user) {
        user.setPassword( passwordEncoder.encode(user.getPassword()) );

        if (user.getProvider() == null) {
            user.setProvider(AuthProvider.local);
        }
        if (user.getEmail() == null && user.getUsername() != null && user.getUsername().contains("@")) {
            user.setEmail(user.getUsername());
        }

        if (user.getUserAuthorities() == null || user.getUserAuthorities().isEmpty()) {
            Authority roleUser = authorityRepository.findByAuthority(ROLE_USER);
            if (roleUser == null) {
                roleUser = authorityRepository.save(new Authority(null, ROLE_USER));
            }
            Set<Authority> authorities = new HashSet<>();
            authorities.add(roleUser);
            user.setUserAuthorities(authorities);
        }

        return userRepository.save(user);
    }

}

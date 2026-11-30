package br.edu.utfpr.pb.pw44s.server.service;

import br.edu.utfpr.pb.pw44s.server.dto.PageResponse;
import br.edu.utfpr.pb.pw44s.server.dto.UsuarioAdminDTO;
import br.edu.utfpr.pb.pw44s.server.error.BusinessRuleException;
import br.edu.utfpr.pb.pw44s.server.error.NotFoundException;
import br.edu.utfpr.pb.pw44s.server.event.UsuarioAtivadoEvent;
import br.edu.utfpr.pb.pw44s.server.model.Authority;
import br.edu.utfpr.pb.pw44s.server.model.User;
import br.edu.utfpr.pb.pw44s.server.model.enums.Perfil;
import br.edu.utfpr.pb.pw44s.server.repository.AuthorityRepository;
import br.edu.utfpr.pb.pw44s.server.repository.UserRepository;
import br.edu.utfpr.pb.pw44s.server.util.PageableUtils;
import jakarta.persistence.criteria.Predicate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static br.edu.utfpr.pb.pw44s.server.util.AuditLog.AUDIT;

@Service
public class UsuarioAdminService {

    private static final Map<String, String> ORDENACAO = Map.of(
            "id", "id", "nome", "displayName", "email", "email", "ativo", "ativo");

    private final UserRepository userRepository;
    private final AuthorityRepository authorityRepository;
    private final ApplicationEventPublisher events;

    public UsuarioAdminService(UserRepository userRepository,
                               AuthorityRepository authorityRepository,
                               ApplicationEventPublisher events) {
        this.userRepository = userRepository;
        this.authorityRepository = authorityRepository;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PageResponse<UsuarioAdminDTO> listar(String busca, Boolean ativo, Pageable pageable) {
        Pageable restrito = PageableUtils.restrictSort(pageable, ORDENACAO, Sort.by("displayName").ascending());

        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicados = new ArrayList<>();
            if (busca != null && !busca.isBlank()) {
                String like = "%" + busca.trim().toLowerCase(Locale.ROOT) + "%";
                predicados.add(cb.or(
                        cb.like(cb.lower(root.get("displayName")), like),
                        cb.like(cb.lower(root.get("email")), like),
                        cb.like(cb.lower(root.get("username")), like)));
            }
            if (ativo != null) {
                predicados.add(cb.equal(root.get("ativo"), ativo));
            }
            return cb.and(predicados.toArray(new Predicate[0]));
        };

        Page<User> pagina = userRepository.findAll(spec, restrito);
        return PageResponse.of(pagina, UsuarioAdminService::toDto);
    }

    @Transactional
    public UsuarioAdminDTO alterarAtivo(Long id, boolean ativo, String usuarioLogado) {
        User user = buscar(id);
        proibirAutoAlteracao(user, usuarioLogado, "o próprio estado de ativação");

        if (user.isAtivo() == ativo) {
            return toDto(user);
        }
        if (ativo && perfilDe(user) == null) {
            throw new BusinessRuleException("Atribua um perfil ao usuário antes de ativá-lo.");
        }

        user.setAtivo(ativo);
        userRepository.save(user);
        AUDIT.info("USUARIO {} id={} email={} por={}", ativo ? "ATIVADO" : "DESATIVADO",
                user.getId(), user.getEmail(), usuarioLogado);

        if (ativo) {
            events.publishEvent(new UsuarioAtivadoEvent(user.getDisplayName(), user.getEmail(),
                    perfilDe(user).name()));
        }
        return toDto(user);
    }

    @Transactional
    public UsuarioAdminDTO alterarPerfil(Long id, Perfil perfil, String usuarioLogado) {
        User user = buscar(id);
        proibirAutoAlteracao(user, usuarioLogado, "o próprio perfil");

        Authority authority = authorityRepository.findByAuthority(perfil.getAuthority());
        if (authority == null) {
            throw new NotFoundException("Perfil não encontrado.");
        }
        Perfil anterior = perfilDe(user);
        Set<Authority> authorities = new HashSet<>();
        authorities.add(authority);
        user.setUserAuthorities(authorities);
        userRepository.save(user);

        AUDIT.info("USUARIO PERFIL id={} email={} de={} para={} por={}", user.getId(), user.getEmail(),
                anterior, perfil, usuarioLogado);
        return toDto(user);
    }

    private User buscar(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new NotFoundException("Usuário não encontrado."));
    }

    private void proibirAutoAlteracao(User user, String usuarioLogado, String o) {
        if (user.getUsername().equalsIgnoreCase(usuarioLogado)) {
            throw new BusinessRuleException("Você não pode alterar " + o + ".");
        }
    }

    static Perfil perfilDe(User user) {
        if (user.getUserAuthorities() == null) {
            return null;
        }
        for (Perfil perfil : Perfil.values()) {
            boolean tem = user.getUserAuthorities().stream()
                    .anyMatch(a -> perfil.getAuthority().equals(a.getAuthority()));
            if (tem) {
                return perfil;
            }
        }
        return null;
    }

    static UsuarioAdminDTO toDto(User user) {
        return new UsuarioAdminDTO(user.getId(), user.getDisplayName(), user.getEmail(), perfilDe(user),
                user.isAtivo(), user.getProvider());
    }
}

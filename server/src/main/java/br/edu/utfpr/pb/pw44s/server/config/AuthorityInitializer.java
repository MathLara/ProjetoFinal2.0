package br.edu.utfpr.pb.pw44s.server.config;

import br.edu.utfpr.pb.pw44s.server.model.Authority;
import br.edu.utfpr.pb.pw44s.server.model.enums.Perfil;
import br.edu.utfpr.pb.pw44s.server.repository.AuthorityRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AuthorityInitializer implements ApplicationRunner {

    private final AuthorityRepository authorityRepository;

    public AuthorityInitializer(AuthorityRepository authorityRepository) {
        this.authorityRepository = authorityRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (Perfil perfil : Perfil.values()) {
            if (authorityRepository.findByAuthority(perfil.getAuthority()) == null) {
                authorityRepository.save(new Authority(null, perfil.getAuthority()));
                log.info("Permissão {} criada", perfil.getAuthority());
            }
        }
    }
}

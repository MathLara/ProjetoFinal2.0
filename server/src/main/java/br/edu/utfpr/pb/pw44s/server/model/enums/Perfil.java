package br.edu.utfpr.pb.pw44s.server.model.enums;

import java.util.Arrays;
import java.util.Optional;

public enum Perfil {
    ADMIN("ROLE_ADMIN"),
    OPERADOR("ROLE_OPERADOR"),
    VISUALIZADOR("ROLE_VISUALIZADOR"),
    CLIENTE("ROLE_USER");

    private final String authority;

    Perfil(String authority) {
        this.authority = authority;
    }

    public String getAuthority() {
        return authority;
    }

    public static Optional<Perfil> fromAuthority(String authority) {
        return Arrays.stream(values()).filter(p -> p.authority.equals(authority)).findFirst();
    }
}

package tn.iit.gestionstages.web.rest.dto.response;

import tn.iit.gestionstages.metier.enums.Role;

public record SessionResponse(Long id, String email, Role role, CsrfResponse csrf) {
    public record CsrfResponse(String headerName, String token) {}
}

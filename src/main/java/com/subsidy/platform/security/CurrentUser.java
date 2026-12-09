package com.subsidy.platform.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Who is calling the API right now, read from their login token. */
@Component
public class CurrentUser {

    private Jwt jwt() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken token) {
            return token.getToken();
        }
        return null; // no user, e.g. a background job
    }

    public Long id() {
        return longClaim("uid");
    }

    /** Null means state-level user (can see every district). */
    public Long districtId() {
        return longClaim("districtId");
    }

    public Long beneficiaryId() {
        return longClaim("beneficiaryId");
    }

    public boolean hasRole(String role) {
        Jwt jwt = jwt();
        if (jwt == null) {
            return false;
        }
        List<String> roles = jwt.getClaimAsStringList("roles");
        return roles != null && (roles.contains(role) || roles.contains("ROLE_" + role));
    }

    /** Officers tied to a district may only act on that district's applications. */
    public void checkDistrict(Long applicationDistrictId) {
        if (jwt() == null) {
            return;
        }
        Long mine = districtId();
        if (mine != null && !mine.equals(applicationDistrictId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You can only act on applications in your own district");
        }
    }

    /** Beneficiaries may only access and act on their own beneficiary records. */
    public void checkBeneficiary(Long targetBeneficiaryId) {
        if (jwt() == null) {
            return;
        }
        if (hasRole("BENEFICIARY")) {
            Long myBeneficiaryId = beneficiaryId();
            if (myBeneficiaryId == null || !myBeneficiaryId.equals(targetBeneficiaryId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Access denied: unauthorized beneficiary access");
            }
        }
    }

    private Long longClaim(String name) {
        Jwt jwt = jwt();
        if (jwt == null) {
            return null;
        }
        Object value = jwt.getClaim(name);
        return (value instanceof Number n) ? n.longValue() : null;
    }
}
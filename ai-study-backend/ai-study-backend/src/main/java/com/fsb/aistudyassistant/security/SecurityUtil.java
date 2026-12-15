package com.fsb.aistudyassistant.security;

import com.fsb.aistudyassistant.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtil {
    private SecurityUtil() { }

    /** Id de l'utilisateur connecte (extrait du JWT). */
    public static Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Object principal = auth == null ? null : auth.getPrincipal();
        if (principal instanceof Long) {
            return (Long) principal;
        }
        throw new ApiException(HttpStatus.UNAUTHORIZED, "Non authentifie");
    }
}

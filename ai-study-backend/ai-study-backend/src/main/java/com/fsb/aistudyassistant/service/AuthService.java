package com.fsb.aistudyassistant.service;

import com.fsb.aistudyassistant.dto.Dtos.AuthResponse;
import com.fsb.aistudyassistant.dto.Dtos.LoginRequest;
import com.fsb.aistudyassistant.dto.Dtos.RefreshRequest;
import com.fsb.aistudyassistant.dto.Dtos.RegisterRequest;
import com.fsb.aistudyassistant.entity.RefreshToken;
import com.fsb.aistudyassistant.entity.Role;
import com.fsb.aistudyassistant.entity.User;
import com.fsb.aistudyassistant.exception.ApiException;
import com.fsb.aistudyassistant.repository.RefreshTokenRepository;
import com.fsb.aistudyassistant.repository.UserRepository;
import com.fsb.aistudyassistant.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
@Transactional
public class AuthService {
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final long refreshDays;
    private final SecureRandom random = new SecureRandom();

    public AuthService(UserRepository userRepository, RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder, JwtService jwtService,
            @Value("${jwt.refresh-expiration-days}") long refreshDays) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshDays = refreshDays;
    }

    /**
     * Un nouveau compte n'a AUCUNE matiere : l'etudiant cree les siennes depuis
     * l'application.
     */
    public AuthResponse register(RegisterRequest r) {
        String email = r.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Cet email est deja utilise");
        }
        User user = new User();
        user.setFirstName(r.firstName().trim());
        user.setLastName(r.lastName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(r.password()));
        user.setRole(Role.STUDENT);
        user = userRepository.save(user);
        return issueTokens(user);
    }

    public AuthResponse login(LoginRequest r) {

        User user = userRepository.findByEmail(
                r.email().trim().toLowerCase()).orElseThrow(
                        () -> new ApiException(
                                HttpStatus.NOT_FOUND,
                                "Ce compte n'existe pas. Veuillez vous inscrire."));

        if (!passwordEncoder.matches(r.password(), user.getPassword())) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "Mot de passe incorrect.");
        }

        return issueTokens(user);
    }

    /** Rotation : l'ancien refresh token est supprime, un nouveau est emis. */
    public AuthResponse refresh(RefreshRequest r) {
        RefreshToken stored = refreshTokenRepository.findByToken(r.refreshToken())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token invalide"));
        if (stored.getExpiryDate().isBefore(LocalDateTime.now())) {
            refreshTokenRepository.delete(stored);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token expire");
        }
        User user = stored.getUser();
        refreshTokenRepository.delete(stored);
        return issueTokens(user);
    }

    private AuthResponse issueTokens(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String refreshValue = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken rt = new RefreshToken();
        rt.setToken(refreshValue);
        rt.setUser(user);
        rt.setExpiryDate(LocalDateTime.now().plusDays(refreshDays));
        refreshTokenRepository.save(rt);

        return new AuthResponse(jwtService.generateAccessToken(user), refreshValue);
    }
}

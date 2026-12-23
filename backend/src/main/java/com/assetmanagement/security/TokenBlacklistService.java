package com.assetmanagement.security;

import com.assetmanagement.entity.TokenBlacklist;
import com.assetmanagement.repository.TokenBlacklistRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private final TokenBlacklistRepository tokenBlacklistRepository;

    @Transactional
    public void blacklistToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) return;
        String hash = sha256(rawToken);
        if (!tokenBlacklistRepository.existsByTokenHash(hash)) {
            tokenBlacklistRepository.save(TokenBlacklist.builder()
                    .tokenHash(hash)
                    .expiresAt(LocalDateTime.now().plusDays(1))
                    .build());
        }
    }

    @Transactional(readOnly = true)
    public boolean isBlacklisted(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) return false;
        return tokenBlacklistRepository.existsByTokenHash(sha256(rawToken));
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(encoded);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}

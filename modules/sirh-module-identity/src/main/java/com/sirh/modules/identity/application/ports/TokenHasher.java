package com.sirh.modules.identity.application.ports;

public interface TokenHasher {

    String generateOpaqueRefreshToken();

    String generateSixDigitOtp();

    String sha256Hex(String rawValue);

    boolean constantTimeEquals(String hashA, String hashB);
}

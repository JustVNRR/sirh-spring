package com.sirh.buildingblocks.application;

public interface DataProtectorService {

    byte[] encryptBytes(byte[] plaintext);

    byte[] decryptBytes(byte[] ciphertext);

    String encryptString(String plaintext);

    String decryptString(String ciphertext);
}

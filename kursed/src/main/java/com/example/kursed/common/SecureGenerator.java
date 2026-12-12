package com.example.kursed.common;


import java.security.SecureRandom;


public class SecureGenerator  {
    private static final int RANGE_START = 33;
    private static final int RANGE_FINISH = 127;
    private static final int MIN_LENGTH = 12;
    private static final int MAX_LENGTH = 20;
    private static final String INVALID_PASSWORD_LENGTH = "Invalid password length";

    private static final SecureRandom random = new SecureRandom();

    public static String generatePassword(int length) {
        if (length < MIN_LENGTH || length > MAX_LENGTH) {
            throw new IllegalArgumentException(INVALID_PASSWORD_LENGTH);
        }

        char[] password = new char[length];
        for (int i = 0; i < length; i++) {
            password[i] = (char) random.nextInt(
                RANGE_START,
                RANGE_FINISH
            );
        }
        return new String(password);
    }

}

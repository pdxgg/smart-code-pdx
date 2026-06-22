package com.example.codefavorites.config;

public class ConfigTransferException extends Exception {
    public ConfigTransferException(String message) {
        super(message);
    }

    public ConfigTransferException(String message, Throwable cause) {
        super(message, cause);
    }
}

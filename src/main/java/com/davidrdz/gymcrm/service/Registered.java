package com.davidrdz.gymcrm.service;

public record Registered<T>(T profile, String rawPassword) {

    @Override
    public String toString() {
        return "Registered[profile=" + profile + ", rawPassword=***]";
    }
}
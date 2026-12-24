package edu.college.skillshare.security;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager {
    private final ConcurrentHashMap<String,Integer> sessions = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    public String create(int studentId) {
        byte[] bytes = new byte[32]; random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token, studentId); return token;
    }
    public Integer getStudentId(String token) { return token == null ? null : sessions.get(token); }
    public void remove(String token) { if (token != null) sessions.remove(token); }
}

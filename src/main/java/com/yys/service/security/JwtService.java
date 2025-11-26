package com.yys.service.security;


import com.yys.entity.user.AiUser;
import com.yys.security.CustomUserDetails;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Service
public class JwtService {
    private static final String SECRET_KEY = "swerrr7";

    public String generateToken(AiUser user) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userName", user.getUserName());
        claims.put("userPwd", user.getUserPwd());
        claims.put("userId", String.valueOf(user.getUserId()));

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(user.getUserName())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 1000 * 60 * 60 * 24))
                .signWith(SignatureAlgorithm.HS256, SECRET_KEY)
                .compact();
    }

    public Claims extractClaims(String token) {
        return Jwts.parser()
                .setSigningKey(SECRET_KEY)
                .parseClaimsJws(token)
                .getBody();
    }

    public String extractUsername(String token) {
        return extractClaims(token).get("userName", String.class);
    }

    public String extractUserId(String token) {
        Object userIdObject = extractClaims(token).get("userId");
        if (userIdObject instanceof Integer) {
            return String.valueOf(userIdObject);
        } else if (userIdObject instanceof String) {
            return (String) userIdObject;
        } else {
            throw new IllegalArgumentException("Unexpected user ID type");
        }
    }


    public String extractuserPwd(String token) {
        return extractClaims(token).get("userPwd", String.class);
    }

    public AiUser extractUserDetails(String token) {
        Claims claims = extractClaims(token);
        String userId = claims.get("userId", String.class);
        String userName = claims.getSubject();


        AiUser user = new AiUser();
        user.setUserId(Integer.valueOf(userId));
        user.setUserName(userName);
        user.setUserPwd(claims.get("userPwd", String.class));

        return user;
    }

    public boolean isTokenExpired(String token) {
        return extractClaims(token).getExpiration().before(new Date());
    }

    public  boolean validateToken(String token, CustomUserDetails userDetails) {
        final String username = extractUsername(token);
        return (username.equals(userDetails.getUsername()) && !isTokenExpired(token));
    }
}

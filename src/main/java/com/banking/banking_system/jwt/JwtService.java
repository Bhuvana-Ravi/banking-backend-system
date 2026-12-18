package com.banking.banking_system.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Date;

@Service
public class JwtService {

    @Value("${jwt.secret-key}")
    private String secretKey;

    @Value("${jwt.expiration}")
    private long expiration;


//    public JwtService() {
//        try{
//            KeyGenerator keyGen= KeyGenerator.getInstance("HmacSHA256");
//            SecretKey sk=keyGen.generateKey();
//            secretKey=Base64.getEncoder().encodeToString(sk.getEncoded());
//        }catch(NoSuchAlgorithmException e){
//            throw new RuntimeException();
//        }
//
//    }

    public String generateToken(String email){

        return Jwts.builder()
                .subject(email)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSignInKey())
                .compact();
    }

    private Claims extractAllClaims(String token){
        return Jwts.parser()
                .verifyWith(getSignInKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractUsername(String token){
        return extractAllClaims(token).getSubject();
    }

    public boolean isTokenValid(String token, UserDetails userDetails){
         try{
             Claims claims = extractAllClaims(token);

             String username= claims.getSubject();

             Date expiration= claims.getExpiration();

             return username.equals(userDetails.getUsername())
                     && expiration != null
                     && expiration.after(new Date());
         }catch (JwtException | IllegalArgumentException exception){
             return false;
         }
    }

    private SecretKey getSignInKey(){
        byte[] keyBytes= Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }


}

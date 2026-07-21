package com.example.devify_backend.security;
import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;



@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

  private final JwtService jwtService;
  private final CustomUserDetailsService customUserDetailsService;

  public JwtAuthenticationFilter(JwtService jwtService , CustomUserDetailsService customUserDetailsService) {
    this.jwtService = jwtService;
    this.customUserDetailsService = customUserDetailsService;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request,
      HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {

    String authHeader = request.getHeader(SecurityConstants.AUTHORIZATION_HEADER);

    if (authHeader == null || !authHeader.startsWith(SecurityConstants.BEARER_PREFIX)) {
      filterChain.doFilter(request, response);
      return;
    }

    String token = authHeader.substring(SecurityConstants.BEARER_PREFIX.length());


    String email = jwtService.extractEmail(token);
    //System.out.println("token: " + token);

    if (email != null &&
        SecurityContextHolder.getContext().getAuthentication() == null) {

     UserDetails userDetails =
        customUserDetailsService.loadUserByUsername(email);

UsernamePasswordAuthenticationToken authentication =
        new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities()
        );
          //System.out.println("Authenticated user: " + email);
      SecurityContextHolder.getContext()
          .setAuthentication(authentication);
          //System.out.println("Authentication set for user: " + email);
    }

    filterChain.doFilter(request, response);
    
  }
}
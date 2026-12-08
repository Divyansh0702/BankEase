package com.bankease.security;

import com.bankease.customer.Customer;
import com.bankease.customer.CustomerRepository;
import com.bankease.customer.CustomerStatus;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final CustomerRepository customerRepository;

    public JwtAuthenticationFilter(JwtService jwtService, CustomerRepository customerRepository) {
        this.jwtService = jwtService;
        this.customerRepository = customerRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ") && SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = header.substring(7);
            if (jwtService.isValid(token)) {
                try {
                    customerRepository.findByEmailIgnoreCase(jwtService.extractEmail(token))
                            .filter(customer -> customer.getStatus() == CustomerStatus.ACTIVE)
                            .ifPresent(customer -> authenticate(customer));
                } catch (RuntimeException ignored) {
                    SecurityContextHolder.clearContext();
                }
            }
        }
        chain.doFilter(request, response);
    }

    private void authenticate(Customer customer) {
        var authority = new SimpleGrantedAuthority("ROLE_" + customer.getRole().name());
        var authentication = new UsernamePasswordAuthenticationToken(customer.getEmail(), null, List.of(authority));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
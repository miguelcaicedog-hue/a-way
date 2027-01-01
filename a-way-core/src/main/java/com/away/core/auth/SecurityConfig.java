package com.away.core.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import javax.servlet.http.HttpServletResponse;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf().disable()
                .cors()
                .and()
                .authorizeRequests()
                .antMatchers(HttpMethod.GET, "/api/health").permitAll()
                .antMatchers(HttpMethod.GET, "/api/version").permitAll()
                .antMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .antMatchers(HttpMethod.POST, "/api/auth/identificar").permitAll()
                .antMatchers(HttpMethod.POST, "/api/auth/invitacion").permitAll()
                .antMatchers(HttpMethod.POST, "/api/auth/invitacion/completar").permitAll()
                .antMatchers(HttpMethod.POST, "/api/auth/segundo-factor").permitAll()
                .antMatchers(HttpMethod.POST, "/api/auth/cancelar-segundo-factor").permitAll()
                .antMatchers(HttpMethod.POST, "/api/auth/olvide-clave").permitAll()
                .antMatchers(HttpMethod.GET, "/api/auth/politica-clave").permitAll()
                .antMatchers(HttpMethod.GET, "/api/suscripciones/planes").permitAll()
                .antMatchers(HttpMethod.POST, "/api/suscripciones/iniciar").permitAll()
                .antMatchers(HttpMethod.POST, "/api/suscripciones/confirmar").permitAll()
                .antMatchers(HttpMethod.POST, "/api/suscripciones/reenviar").permitAll()
                .antMatchers(HttpMethod.GET, "/api/tiktok/oauth/callback").permitAll()
                .anyRequest().authenticated()
                .and()
                .exceptionHandling()
                .authenticationEntryPoint((request, response, exception) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"error\":\"unauthorized\"}");
                })
                .and()
                .sessionManagement()
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
}

package com.stepcare.config;

import com.stepcare.common.security.DevAuthenticationFilter;
import com.stepcare.core.usuario.UsuarioRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

public class SecurityConfig {

    /** Rotas sem autenticação: são os próprios pontos de entrada de quem ainda não tem conta/token. */
    private static final String[] PUBLIC_ENDPOINTS = {
            "/api/familias",                       // onboarding: cria a família + o usuário Responsável
            "/api/familias/autocuidado",           // onboarding de autocuidado: família + usuário + paciente de si mesmo
            "/api/cuidadores/auto-cadastro",       // auto-cadastro do Cuidador (vínculo vem depois)
            "/api/cuidadores/convites/*/aceitar",  // aceite de convite = auto-registro do Cuidador
            "/api/auth/login"                      // login com e-mail e senha
    };

    /**
     * Perfil de desenvolvimento sem Keycloak: autenticação simulada via DevAuthenticationFilter.
     * Ativo por padrão (spring.profiles.active=dev em application.yml) enquanto o ambiente
     * Keycloak não é decidido.
     */
    @Configuration
    @Profile("dev")
    public static class DevSecurityConfig {

        @Bean
        public SecurityFilterChain devFilterChain(HttpSecurity http, UsuarioRepository usuarioRepository) throws Exception {
            http
                    .cors(Customizer.withDefaults())
                    .csrf(AbstractHttpConfigurer::disable)
                    .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                    .authorizeHttpRequests(auth -> auth
                            .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                            .anyRequest().authenticated())
                    .addFilterBefore(new DevAuthenticationFilter(usuarioRepository), UsernamePasswordAuthenticationFilter.class);
            return http.build();
        }
    }

    /**
     * Perfil "real": OAuth2 Resource Server validando o JWT emitido pelo Keycloak. Ativo em qualquer
     * perfil diferente de "dev". Requer spring.security.oauth2.resourceserver.jwt.issuer-uri configurado
     * (ex.: em uma application-prod.yml, apontando para o realm do Keycloak) — sem isso a aplicação não sobe.
     */
    @Configuration
    @Profile("!dev")
    public static class OidcSecurityConfig {

        @Bean
        public SecurityFilterChain oidcFilterChain(HttpSecurity http) throws Exception {
            http
                    .cors(Customizer.withDefaults())
                    .csrf(AbstractHttpConfigurer::disable)
                    .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                    .authorizeHttpRequests(auth -> auth
                            .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                            .anyRequest().authenticated())
                    .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
            return http.build();
        }
    }
}

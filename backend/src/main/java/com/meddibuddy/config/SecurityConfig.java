package com.meddibuddy.config;
import com.meddibuddy.security.*;import org.springframework.context.annotation.*;import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;import org.springframework.security.config.annotation.web.builders.HttpSecurity;import org.springframework.security.config.http.SessionCreationPolicy;import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;import org.springframework.security.crypto.password.PasswordEncoder;import org.springframework.security.web.SecurityFilterChain;import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;import org.springframework.web.cors.*;import java.util.List;
@Configuration @EnableMethodSecurity public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean SecurityFilterChain filterChain(HttpSecurity http,JwtService jwt)throws Exception{return http.csrf(c->c.disable()).cors(c->{}).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS)).authorizeHttpRequests(a->a.requestMatchers("/api/auth/**","/api/health","/api/public/**","/uploads/**","/api/doctors","/api/doctors/**","/swagger-ui/**","/swagger-ui.html","/v3/api-docs/**","/h2-console/**").permitAll().requestMatchers("/api/admin/**").hasRole("ADMIN").requestMatchers("/api/doctor/**").hasAnyRole("DOCTOR","ADMIN").anyRequest().authenticated()).headers(h->h.frameOptions(f->f.sameOrigin()).contentTypeOptions(c->{}).contentSecurityPolicy(c->c.policyDirectives("frame-ancestors 'self'"))).addFilterBefore(new JwtAuthFilter(jwt),UsernamePasswordAuthenticationFilter.class).build();}
 @Bean CorsConfigurationSource corsConfigurationSource(@org.springframework.beans.factory.annotation.Value("${app.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173}") String allowedOrigins){
   CorsConfiguration c=new CorsConfiguration();
   c.setAllowedOrigins(java.util.Arrays.stream(allowedOrigins.split(",")).map(String::trim).filter(v->!v.isBlank()).toList());
   c.setAllowedMethods(List.of("GET","POST","PATCH","PUT","DELETE","OPTIONS"));
   c.setAllowedHeaders(List.of("Authorization","Content-Type"));
   c.setExposedHeaders(List.of("Authorization"));
   UrlBasedCorsConfigurationSource s=new UrlBasedCorsConfigurationSource();
   s.registerCorsConfiguration("/**",c);
   return s;
 }
}


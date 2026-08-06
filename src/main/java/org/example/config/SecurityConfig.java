package org.example.config;

import org.example.tools.JwtFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Autowired
    private JwtFilter jwtFilter;
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.cors(Customizer.withDefaults()) // 开启 CORS 支持
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        //白名单
                        .antMatchers( "/api/Orders/**","/api/Corders/**","/api/hr/**","/api/repair/**","/api/fl/login","/api/fl/print/**",
                                "/api/storageRecord/**","/api/exam/**","/api/lend/**","/api/register/**","/api/repack/**","/api/feishu/**").permitAll()
                        //认证名单
                        //.antMatchers("/api/fl/selectFlDetailList","/api/fl/addFlDetail","/api/fl/selectUserlList").authenticated()
                        //其余
                        .anyRequest().authenticated()
                );
        http.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

}

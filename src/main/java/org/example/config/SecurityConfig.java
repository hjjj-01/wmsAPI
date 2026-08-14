package org.example.config;

import org.example.tools.JwtFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
// 权限控制：启用 Controller/Service 上的 @PreAuthorize。
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class SecurityConfig {
    @Autowired
    private JwtFilter jwtFilter;
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.cors(Customizer.withDefaults()) // 开启 CORS 支持
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // 只有 /Main 和 /system 两个后台由前端路由及接口上的
                        // @PreAuthorize 共同控制；其余历史业务系统默认匿名可用。
                        .antMatchers("/api/auth/me").authenticated()
                        // 未标注 @PreAuthorize 的接口保持原有的匿名访问行为。
                        .anyRequest().permitAll()
                );
        
        http.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

}

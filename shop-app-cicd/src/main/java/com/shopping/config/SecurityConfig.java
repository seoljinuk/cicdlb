package com.shopping.config;

import java.io.IOException;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

import jakarta.servlet.http.HttpServletResponse;

// 로그인과 권한에 대한 설정입니다.
// 화면은 React가 만들므로, 화면 이동(redirect) 대신 상태 코드와 JSON으로 응답합니다.
@Configuration
public class SecurityConfig {

    // 로그인에 실패했을 때 보내는 문구입니다.
    private static final String LOGIN_FAIL_JSON =
            "{\"message\":\"이메일 또는 비밀번호가 올바르지 않습니다.\"}";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // 주소별 접근 권한
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/home", "/api/members/join", "/api/members/login",
                        "/api/members/me", "/error").permitAll()
                // 상품 목록과 상세의 조회(GET)는 로그인하지 않아도 가능합니다.
                .requestMatchers(HttpMethod.GET, "/api/products", "/api/products/*").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/**").authenticated()
                .anyRequest().permitAll()
            )
            // CSRF : 토큰을 쿠키(XSRF-TOKEN)로 보내고, React는 요청 헤더(X-XSRF-TOKEN)로 돌려보냅니다.
            .csrf(csrf -> csrf.spa())
            // 로그인 : POST /api/members/login (form 형식의 email, password)
            .formLogin(form -> form
                .loginProcessingUrl("/api/members/login")
                .usernameParameter("email")             // 아이디 대신 이메일 사용
                .passwordParameter("password")
                .successHandler((request, response, authentication) ->
                        response.setStatus(HttpServletResponse.SC_OK))
                .failureHandler((request, response, exception) ->
                        writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, LOGIN_FAIL_JSON))
                .permitAll()
            )
            // 로그아웃 : POST /api/members/logout
            .logout(logout -> logout
                .logoutUrl("/api/members/logout")
                .logoutSuccessHandler((request, response, authentication) ->
                        response.setStatus(HttpServletResponse.SC_OK))
            )
            // 로그인하지 않고 권한이 필요한 주소를 요청하면 로그인 화면 대신 401을 보냅니다.
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
            );
        return http.build();
    }

    // 비밀번호를 암호화하고 비교하는 객체입니다.
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // 상태 코드와 JSON 문자열을 응답합니다.
    private static void writeJson(HttpServletResponse response, int status, String json) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(json);
    }
}

package io.adana.infinite.security.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import io.adana.infinite.security.filter.JwtAuthorizationFilter;
import lombok.RequiredArgsConstructor;

/**
 * @author sakura
 * @date 2020/7/29 8:48
 * @description: security central configurationsl
 *               <p>
 *               1.spring-security 5.7 new feature, remove the deprecated class 2.custom some configurations updated.
 *
 *               </p>
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class WebSecurityConfig {

    private final AuthenticationEntryPoint point;

    private final AccessDeniedHandler accessDeniedHandler;

    private final JwtAuthorizationFilter jwtFilter;

    /**
     * configure the permission controller of urls.
     *
     * @param http Spring Security's XML &lt;http&gt; element in the namespace configuration
     * @throws Exception some exceptions
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf().disable().sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS).and()
            .authorizeRequests().antMatchers("/admin/user/login.do").anonymous().antMatchers(HttpMethod.GET, "/info/*")
            .permitAll().antMatchers(HttpMethod.GET, "/other/*").permitAll().anyRequest().authenticated();

        http.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        http.exceptionHandling().accessDeniedHandler(accessDeniedHandler).authenticationEntryPoint(point);
        http.cors();
        return http.build();
    }

    /**
     * ignore the rquest url of swagger.
     *
     * @return {@link WebSecurityCustomizer}
     */
    @Bean
    public WebSecurityCustomizer webSecurityCustomizer() {
        return web -> web.ignoring().antMatchers(HttpMethod.GET, "/swagger**/**", "/admin/**", "/**/*.html",
            "/**/*.css", "/**/*.js", "/swagger-ui.html", "/webjars/**", "/v3/**", "/doc.html");
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();

        // todo
        // provider.setUserDetailsService();
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    /**
     * verify the user by the userid and password.
     *
     * @param config configurations
     * @return {@link AuthenticationManager}
     */
    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * Encrypt the password
     *
     * @return BCryptPasswordEncoder
     */
    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

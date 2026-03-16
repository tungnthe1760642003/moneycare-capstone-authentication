package core.common.identity.authentication.configuration;

import core.common.identity.authentication.security.jwt.JwtAuthenticationEntryPoint;
import core.common.identity.authentication.security.jwt.JwtAuthenticationFilter;
import core.common.identity.authentication.security.service.UserDetailsServiceImpl;
import core.common.identity.authentication.service.CustomOAuth2UserService;
import core.common.identity.authentication.service.OAuth2LoginFailureHandler;
import core.common.identity.authentication.service.OAuth2LoginSuccessHandlerProxy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizationRequestRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class SecurityConfiguration {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint unauthorizedHandler;
    private final CustomOAuth2UserService customOAuth2UserService;
    private final OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> zaloTokenClient;
    private final ClientRegistrationRepository clientRegistrationRepository;
    private final OAuth2LoginSuccessHandlerProxy oAuth2LoginSuccessHandlerProxy;
    private final OAuth2LoginFailureHandler oAuth2LoginFailureHandler;
    private final UserDetailsServiceImpl userDetailsServiceImpl;
    private final PasswordEncoder passwordEncoder;


    @Bean
    public HttpSessionOAuth2AuthorizationRequestRepository auth2RequestRepo() {
        return new HttpSessionOAuth2AuthorizationRequestRepository();
    }
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsServiceImpl);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.asList(
                "http://localhost:3000",
                "https://mc.money-care.com.vn",
                "https://portal.money-care.com.vn",
                "https://guest-chat.money-care.com.vn"
        ));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH", "HEAD"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true);
        configuration.setExposedHeaders(Arrays.asList("Authorization", "Set-Cookie"));
        configuration.setMaxAge(3600L);
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        var zaloResolver = new ZaloAuthorizationRequestResolver(clientRegistrationRepository, "/oauth2/authorization");

        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e.authenticationEntryPoint(unauthorizedHandler))
                //  Quan trọng: TẮT logout mặc định để controller /logout của m hoạt động
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(org.springframework.http.HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(
                                "/zalo_verifier*.html",  // Cho phép truy cập file xác thực
                                "/css/**", "/js/**", "/images/**",
                                "/register", "/login", "/logout", "/otp/**",
                                "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html",
                                "/forgot-password/**", "/actuator/**",
                                "/oauth2/**", "/login/oauth2/**"
                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .oauth2Login(oauth -> oauth
                        .loginPage("/en/sign-in")
                        .authorizationEndpoint(a -> a.authorizationRequestResolver(zaloResolver)
                                // GẮN repository dùng HttpSession để không bị authorization_request_not_found
                                .authorizationRequestRepository(auth2RequestRepo()))

                        .userInfoEndpoint(u -> u.userService(customOAuth2UserService))
                        .tokenEndpoint(t -> t.accessTokenResponseClient(zaloTokenClient))
                        .successHandler(oAuth2LoginSuccessHandlerProxy)
                       // .defaultSuccessUrl("https://portal.money-care.com.vn/vi/chat")
                        .failureHandler(oAuth2LoginFailureHandler)
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

}

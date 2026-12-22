package radio.config;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

import lombok.extern.slf4j.Slf4j;
import radio.constant.RoleConstant;
import radio.repository.UserRepository;

@Configuration
@EnableWebSecurity
@Slf4j
public class SecurityConfig {
	
	@Autowired UserRepository userRepository;

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
        		.authorizeHttpRequests(auth -> auth
					.requestMatchers("/signin", "/signup", "/css/**", "/js/**", "/img/**", "/favicon.ico", "/accessDenied", "/manifest.json", "/robots.txt").permitAll()
					.requestMatchers("/upload", "/albums/upload", "/albums/upload/preview", "/albums/upload/temp").hasAuthority("ROLE_" + RoleConstant.UPLOAD_TRACKS)
					.requestMatchers("/albums/*/cover", "/albums/*/cover/delete").hasAuthority("ROLE_" + RoleConstant.UPLOAD_COVER)
					.requestMatchers("/users", "/users/**").hasAuthority("ROLE_" + RoleConstant.USERS)
					.anyRequest().authenticated())
        		.exceptionHandling(ex -> ex
					.accessDeniedPage("/accessDenied"))
				.csrf(csrf -> csrf
					.ignoringRequestMatchers("/console/**"))
				.headers(httpSecurityHeadersConfigurer -> httpSecurityHeadersConfigurer.frameOptions(frameOptionsConfig -> {
				                    frameOptionsConfig.disable();
					}))
				.formLogin(form -> form
					.loginPage("/signin")
					.failureUrl("/signin?wrong-password=true")
					.defaultSuccessUrl("/albums")
					.usernameParameter("username")
					.passwordParameter("password")
					.permitAll())
				.logout(logout -> logout
					.logoutRequestMatcher(PathPatternRequestMatcher.withDefaults().matcher("/signout"))
					.logoutSuccessUrl("/signin")
					.permitAll());

        return http.build();
    }

    @Bean
    UserDetailsService userDetailsService() {
        return new UserDetailsService() {

            @Override
            public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
                radio.model.User user = userRepository.findByUsername(username);

                if (user != null) {
                    List<GrantedAuthority> authorities = user.getRoles().stream()
                            .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName()))
                            .collect(Collectors.toList());
                    return new User(username, user.getPassword(), user.isEnabled(), true, true, true, authorities);
                } else {
                    log.warn("unsuccessful authentication, nonexistent user {}", username);
                    throw new UsernameNotFoundException("could not find the user " + username);
                }
            }
        };
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
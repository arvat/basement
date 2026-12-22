package radio.config;

import java.util.HashSet;
import java.util.UUID;

import org.apache.commons.lang3.RandomStringUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import radio.model.User;
import radio.repository.RoleRepository;
import radio.repository.UserRepository;

/**
 * Creates the first administrator when the database has no users, so that no
 * default password or invitation token has to be shipped with the sources.
 */
@Component
public class AdminInitializer implements ApplicationRunner {

	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final PasswordEncoder passwordEncoder;
	private final String username;
	private final String configuredPassword;

	public AdminInitializer(
			UserRepository userRepository,
			RoleRepository roleRepository,
			PasswordEncoder passwordEncoder,
			@Value("${admin.username}") String username,
			@Value("${admin.password}") String configuredPassword) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.passwordEncoder = passwordEncoder;
		this.username = username;
		this.configuredPassword = configuredPassword;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (userRepository.count() > 0) {
			return;
		}

		boolean generated = StringUtils.isBlank(configuredPassword);
		String password = generated ? RandomStringUtils.secure().nextAlphanumeric(16) : configuredPassword;

		userRepository.save(User.builder()
				.username(username)
				.password(passwordEncoder.encode(password))
				.token(UUID.randomUUID().toString())
				.roles(new HashSet<>(roleRepository.findAll()))
				.build());

		if (generated) {
			// Standard output only: the logger also writes to console.log.
			System.out.println("Created administrator '" + username + "' with password: " + password);
		}
	}
}

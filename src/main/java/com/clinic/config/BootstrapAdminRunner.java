
package com.clinic.config;

import com.clinic.model.entity.User;
import com.clinic.model.enums.Role;
import com.clinic.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
@Profile("!test")
public class BootstrapAdminRunner implements CommandLineRunner {

  private final UserRepository users;
  private final PasswordEncoder encoder;

  private final String username;
  private final String email;
  private final String password;

  public BootstrapAdminRunner(
          UserRepository users,
          PasswordEncoder encoder,
          @Value("${app.bootstrap-admin.username:}") String username,
          @Value("${app.bootstrap-admin.email:}") String email,
          @Value("${app.bootstrap-admin.password:}") String password
  ) {
   this.users = users;
   this.encoder = encoder;
   this.username = username;
   this.email = email;
   this.password = password;
  }

  @Override
  public void run(String... args) {

   if (users.count() > 0) {
    return;
   }

   if (username.isBlank()
           || email.isBlank()
           || password.isBlank()
           || password.length() < 12) {

     throw new IllegalStateException(
             "Valid bootstrap admin credentials are required for an empty database"
     );
   }

   User admin = User.create(
           username.trim(),
           email.trim().toLowerCase(Locale.ROOT),
           encoder.encode(password),
           Role.ADMIN
   );

   users.save(admin);
  }
}
